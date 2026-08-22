package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.network.packet.RemovePneumaticItemPacket;
import com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPacket;
import com.battlecraft.pneumaticexpress.network.packet.SyncPneumaticItemPacket;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pipes.AxisPipeBlock;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.IAxisPipe;
import com.simibubi.create.content.fluids.pipes.SmartFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;

public class PneumaticNetwork {
    private final BlockPos sourcePos;
    private final Set<BlockPos> pipeBlocks = new HashSet<>();
    private final Map<BlockPos, Integer> pipeDistances = new HashMap<>();
    private final Map<BlockPos, Integer> junctionRoundRobin = new ConcurrentHashMap<>();
    private final List<PneumaticItem> activeItems = new CopyOnWriteArrayList<>();
    private final Queue<PneumaticItem> incomingItems = new ConcurrentLinkedQueue<>();
    private final List<PipeAirflowData> airflowPoints = new ArrayList<>();
    private final Set<BlockPos> openInlets = new HashSet<>();
    private final Set<BlockPos> openOutlets = new HashSet<>();

    private float sourceSpeed = 0.0f;
    private Direction pumpDischargeDir = Direction.NORTH;
    private Direction pumpIntakeDir = Direction.SOUTH;
    private int syncCooldown = 0;
    private int extractionCooldown = 0;
    private int tickCounter = 0;

    public PneumaticNetwork(BlockPos sourcePos) {
        this.sourcePos = sourcePos;
    }

    public BlockPos getSourcePos() {
        return sourcePos;
    }

    public float getSourceSpeedMagnitude() {
        return Math.abs(sourceSpeed);
    }

    public void addItem(PneumaticItem item) {
        incomingItems.add(item);
    }

    public void updatePumpNetwork(Level level, PumpBlockEntity pump) {
        int prevPipeCount = pipeBlocks.size();
        int prevAirflowCount = airflowPoints.size();

        pipeBlocks.clear();
        pipeDistances.clear();
        airflowPoints.clear();
        openInlets.clear();
        openOutlets.clear();

        this.sourceSpeed = pump.getSpeed();

        if (Math.abs(sourceSpeed) < 0.1f) {
            PneumaticNetworkManager.get().rebuildPipeIndex(level);
            return;
        }

        BlockState pumpState = pump.getBlockState();
        if (!(pumpState.getBlock() instanceof PumpBlock)) {
            PneumaticNetworkManager.get().rebuildPipeIndex(level);
            return;
        }

        Direction front = pumpState.getValue(PumpBlock.FACING);
        Direction dischargeDir = front;
        Direction intakeDir = front.getOpposite();
        this.pumpDischargeDir = dischargeDir;
        this.pumpIntakeDir = intakeDir;

        float speedMagnitude = Math.min(0.6f, Math.max(0.06f, Math.abs(sourceSpeed) / 240.0f));
        int maxRange = Math.min(36, Math.max(6, Math.round((Math.abs(sourceSpeed) / 256.0f) * 36.0f)));

        pipeBlocks.add(sourcePos);
        pipeDistances.put(sourcePos, 0);

        // 1. Traverse Discharge branch strictly downstream (forward: +1, +2, +3... up to maxRange)
        BlockPos dischargeStart = sourcePos.relative(dischargeDir);
        if (isPneumaticPipe(level, dischargeStart)) {
            Queue<BlockPos> queue = new LinkedList<>();
            pipeBlocks.add(dischargeStart);
            pipeDistances.put(dischargeStart, 1);
            BlockState startState = level.getBlockState(dischargeStart);
            if (!(startState.getBlock() instanceof PumpBlock) && isValveOpen(startState)) {
                queue.add(dischargeStart);
            }

            while (!queue.isEmpty() && pipeBlocks.size() < 128) {
                BlockPos current = queue.poll();
                int currentDist = pipeDistances.getOrDefault(current, 1);
                if (currentDist >= maxRange) continue;

                BlockState state = level.getBlockState(current);

                for (Direction dir : Direction.values()) {
                    if (canPipeConnectInDirection(state, dir)) {
                        BlockPos neighbor = current.relative(dir);
                        if (neighbor.equals(sourcePos)) continue;

                        if (isPneumaticPipe(level, neighbor) && !pipeDistances.containsKey(neighbor)) {
                            pipeBlocks.add(neighbor);
                            pipeDistances.put(neighbor, currentDist + 1);

                            BlockState neighborState = level.getBlockState(neighbor);
                            if (!(neighborState.getBlock() instanceof PumpBlock) && isValveOpen(neighborState)) {
                                queue.add(neighbor);
                            }
                        }
                    }
                }
            }
        }

        // 2. Intake check: only suck from intake if intake face is NOT connected to a pipe (open air or chest)
        BlockPos intakePos = sourcePos.relative(intakeDir);
        if (!isPneumaticPipe(level, intakePos)) {
            openInlets.add(sourcePos);
            airflowPoints.add(new PipeAirflowData(
                    sourcePos,
                    intakeDir,
                    intakeDir.getOpposite(),
                    speedMagnitude,
                    false,
                    false
            ));
        }

        // 3. Outlets and downstream internal debug vectors (ONLY spawn external particles if NOT a pipe!)
        for (BlockPos pos : pipeBlocks) {
            BlockState state = level.getBlockState(pos);
            int dist = pipeDistances.getOrDefault(pos, 0);

            for (Direction dir : Direction.values()) {
                if (canPipeConnectInDirection(state, dir)) {
                    BlockPos neighbor = pos.relative(dir);
                    if (neighbor.equals(sourcePos)) continue;

                    if (!isPneumaticPipe(level, neighbor)) {
                        if (pos.equals(sourcePos)) {
                            if (dir == dischargeDir) {
                                openOutlets.add(pos);
                                airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, false));
                            }
                        } else if (dist > 0 && isValveOpen(state)) {
                            openOutlets.add(pos);
                            airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, false));
                        }
                    } else if (pipeBlocks.contains(neighbor)) {
                        int nextDist = pipeDistances.getOrDefault(neighbor, 0);
                        if (nextDist > dist) {
                            if (isValveOpen(state)) {
                                airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, true));
                            }
                        }
                    }
                }
            }
        }

        PneumaticNetworkManager.get().rebuildPipeIndex(level);

        if (pipeBlocks.size() != prevPipeCount || airflowPoints.size() != prevAirflowCount) {
            if (level instanceof ServerLevel serverLevel) {
                PneumaticPacketHandler.sendToTrackingChunk(serverLevel, sourcePos,
                        new SyncPipeAirflowPacket(sourcePos, new ArrayList<>(airflowPoints)));
            }
        }
    }

    public void tick(ServerLevel level) {
        if (Math.abs(sourceSpeed) < 0.1f || pipeBlocks.isEmpty()) {
            return;
        }

        tickCounter++;
        float itemSpeed = Math.min(0.13f, Math.max(0.015f, Math.abs(sourceSpeed) / 960.0f));

        // Periodic airflow sync to players tracking this chunk
        if (syncCooldown-- <= 0) {
            syncCooldown = 30;
            if (!airflowPoints.isEmpty()) {
                PneumaticPacketHandler.sendToTrackingChunk(level, sourcePos,
                        new SyncPipeAirflowPacket(sourcePos, new ArrayList<>(airflowPoints)));
            }
        }

        if (extractionCooldown > 0) {
            extractionCooldown--;
        }

        if (!openInlets.isEmpty()) {
            handleInlets(level, itemSpeed);
        }

        PneumaticItem incoming;
        while ((incoming = incomingItems.poll()) != null) {
            activeItems.add(incoming);
            PneumaticPacketHandler.sendToTrackingChunk(level, incoming.getCurrentPos(),
                    new SyncPneumaticItemPacket(incoming));
        }

        if (activeItems.isEmpty()) {
            return;
        }

        boolean syncTick = (tickCounter % 6 == 0);
        List<PneumaticItem> toRemove = new ArrayList<>();

        for (PneumaticItem item : activeItems) {
            item.setSpeed(itemSpeed);
            item.tick();

            if (syncTick) {
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(),
                        new SyncPneumaticItemPacket(item));
            }

            if (item.getProgress() >= 1.0f) {
                BlockPos nextPos = item.getCurrentPos().relative(item.getMovementDirection());

                if (pipeBlocks.contains(nextPos)) {
                    Direction nextDir = pickNextDirection(level, nextPos, item.getMovementDirection(), item.getItemStack());
                    if (nextDir != null) {
                        item.setCurrentPos(nextPos);
                        item.setPrevProgress(item.getPrevProgress() - 1.0f);
                        item.setProgress(item.getProgress() - 1.0f);
                        item.setMovementDirection(nextDir);
                        // Send instant sync on block transition/turn for buttery smooth rendering
                        PneumaticPacketHandler.sendToTrackingChunk(level, nextPos,
                                new SyncPneumaticItemPacket(item));
                    } else {
                        boolean handedOver = handleOutlet(level, item, nextPos);
                        if (handedOver) {
                            toRemove.add(item);
                        } else {
                            item.setProgress(0.99f);
                            item.setPrevProgress(0.99f);
                        }
                    }
                } else {
                    boolean depositedOrEjected = handleOutlet(level, item, nextPos);
                    if (depositedOrEjected) {
                        toRemove.add(item);
                    } else {
                        item.setProgress(0.99f);
                        item.setPrevProgress(0.99f);
                    }
                }
            }
        }

        if (!toRemove.isEmpty()) {
            activeItems.removeAll(toRemove);
        }
    }

    private void handleInlets(ServerLevel level, float itemSpeed) {
        for (BlockPos pipePos : openInlets) {
            if (!level.hasChunkAt(pipePos)) continue;

            Direction dir = pumpIntakeDir;
            BlockPos externalPos = pipePos.relative(dir);
            if (isPneumaticPipe(level, externalPos) || externalPos.equals(sourcePos)) continue;

            Vec3 nozzleFace = Vec3.atCenterOf(pipePos).add(
                    dir.getStepX() * 0.5,
                    dir.getStepY() * 0.5,
                    dir.getStepZ() * 0.5
            );

            AABB suctionBox = new AABB(nozzleFace.x, nozzleFace.y, nozzleFace.z, nozzleFace.x, nozzleFace.y, nozzleFace.z)
                    .inflate(0.40)
                    .expandTowards(dir.getStepX() * 1.0, dir.getStepY() * 1.0, dir.getStepZ() * 1.0);

            List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, suctionBox);

            for (ItemEntity entity : nearbyItems) {
                if (!entity.isAlive() || entity.getItem().isEmpty()) continue;

                Vec3 itemPos = entity.position();
                Vec3 toNozzle = nozzleFace.subtract(itemPos);
                double dist = toNozzle.length();

                if (dist < 1.3) {
                    double pullForce = Math.max(0.08, (1.3 - dist) / 1.3 * 0.18);
                    entity.setDeltaMovement(entity.getDeltaMovement().scale(0.60).add(toNozzle.normalize().scale(pullForce)));
                }

                if (dist < 0.50 || itemPos.distanceToSqr(nozzleFace) < 0.30) {
                    ItemStack stack = entity.getItem().copy();
                    entity.discard();

                    level.playSound(null, pipePos, ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.9f, 1.2f);
                    Direction initialDir = dir.getOpposite();
                    PneumaticItem pItem = new PneumaticItem(UUID.randomUUID(), stack, pipePos, initialDir, itemSpeed);
                    addItem(pItem);
                    break;
                }
            }

            if (extractionCooldown <= 0) {
                BlockEntity extBe = level.getBlockEntity(externalPos);
                if (extBe != null) {
                    IItemHandler handler = extBe.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).resolve().orElse(null);
                    if (handler != null) {
                        for (int slot = 0; slot < handler.getSlots(); slot++) {
                            ItemStack extracted = handler.extractItem(slot, 64, false);
                            if (!extracted.isEmpty()) {
                                level.playSound(null, pipePos, ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.7f, 1.2f);
                                Direction initialDir = dir.getOpposite();
                                PneumaticItem pItem = new PneumaticItem(UUID.randomUUID(), extracted, pipePos, initialDir, itemSpeed);
                                addItem(pItem);

                                float rpm = Math.abs(sourceSpeed);
                                int calculatedCooldown = Math.max(12, Math.round(12.0f + (256.0f - Math.min(256.0f, rpm)) * (20.0f / 240.0f)));
                                extractionCooldown = calculatedCooldown;
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean handleOutlet(ServerLevel level, PneumaticItem item, BlockPos outletTargetPos) {
        Direction dir = item.getMovementDirection();

        // 1. Handover to downstream Pump network (Pump acts as directional relay / booster)
        BlockState targetState = level.getBlockState(outletTargetPos);
        if (targetState.getBlock() instanceof PumpBlock && !outletTargetPos.equals(sourcePos)) {
            PneumaticNetwork downstream = PneumaticNetworkManager.get().getOrCreateNetwork(level, outletTargetPos);
            Direction downstreamFlow = downstream.getFlowDirectionAt(level, outletTargetPos, dir, item.getItemStack());
            if (downstreamFlow != null && downstream.getSourceSpeedMagnitude() > 0.1f) {
                float speed = downstream.getEffectiveSpeed();
                PneumaticItem handedOver = new PneumaticItem(UUID.randomUUID(), item.getItemStack(), outletTargetPos, downstreamFlow, speed);
                downstream.addItem(handedOver);
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(),
                        new RemovePneumaticItemPacket(item.getId()));
                return true;
            }
            return false;
        }

        // 2. Standard outlet (container or open air)
        BlockEntity targetBe = level.getBlockEntity(outletTargetPos);
        IItemHandler targetHandler = targetBe != null ? targetBe.getCapability(ForgeCapabilities.ITEM_HANDLER, dir.getOpposite()).resolve().orElse(null) : null;

        if (targetHandler != null) {
            ItemStack remainder = ItemHandlerHelper.insertItem(targetHandler, item.getItemStack(), true);
            if (remainder.isEmpty()) {
                ItemHandlerHelper.insertItem(targetHandler, item.getItemStack(), false);
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(),
                        new RemovePneumaticItemPacket(item.getId()));
                return true;
            } else if (remainder.getCount() < item.getItemStack().getCount()) {
                int insertedCount = item.getItemStack().getCount() - remainder.getCount();
                ItemStack inserted = item.getItemStack().split(insertedCount);
                ItemHandlerHelper.insertItem(targetHandler, inserted, false);
                return false;
            } else {
                return false;
            }
        } else {
            if (targetState.isAir() || !targetState.isSolid()) {
                ejectItem(level, item, dir);
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(),
                        new RemovePneumaticItemPacket(item.getId()));
                return true;
            }
            return false;
        }
    }

    private void ejectItem(ServerLevel level, PneumaticItem item, Direction exitDirection) {
        Vec3 spawnPos = Vec3.atCenterOf(item.getCurrentPos()).add(
                exitDirection.getStepX() * 0.75,
                exitDirection.getStepY() * 0.75,
                exitDirection.getStepZ() * 0.75
        );

        ItemEntity entity = new ItemEntity(level, spawnPos.x, spawnPos.y, spawnPos.z, item.getItemStack());
        double force = Math.min(0.40, Math.max(0.10, Math.abs(sourceSpeed) / 640.0));
        entity.setDeltaMovement(
                exitDirection.getStepX() * force + (level.random.nextDouble() - 0.5) * 0.02,
                exitDirection.getStepY() * force + (level.random.nextDouble() - 0.5) * 0.02 + 0.05,
                exitDirection.getStepZ() * force + (level.random.nextDouble() - 0.5) * 0.02
        );
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);

        level.playSound(null, item.getCurrentPos(), ModSounds.PNEUMATIC_SHOOT.get(), SoundSource.BLOCKS, 0.8f, 1.0f + (level.random.nextFloat() - 0.5f) * 0.2f);
    }

    private Direction pickNextDirection(Level level, BlockPos pos, Direction currentDir, ItemStack itemStack) {
        BlockState state = level.getBlockState(pos);
        if (!isValveOpen(state)) {
            return null;
        }

        int currentDist = pipeDistances.getOrDefault(pos, 0);

        List<Direction> prioritySmartDirections = new ArrayList<>();
        List<Direction> normalDirections = new ArrayList<>();

        for (Direction d : Direction.values()) {
            if (d == currentDir.getOpposite()) continue;

            if (canPipeConnectInDirection(state, d)) {
                BlockPos next = pos.relative(d);
                boolean isValidFlow = false;

                if (pipeBlocks.contains(next)) {
                    int nextDist = pipeDistances.getOrDefault(next, 0);
                    if (nextDist > currentDist) isValidFlow = true;
                } else if (currentDist >= 0 || (pos.equals(sourcePos) && d == pumpDischargeDir)) {
                    isValidFlow = true;
                }

                if (!isValidFlow) continue;

                // Smart Fluid Pipe filtering
                FilteringBehaviour filter = BlockEntityBehaviour.get(level, next, FilteringBehaviour.TYPE);
                if (filter != null) {
                    ItemStack filterItem = filter.getFilter();
                    if (filterItem == null || filterItem.isEmpty()) {
                        continue;
                    }

                    if (itemStack != null && !itemStack.isEmpty() && filter.test(itemStack)) {
                        prioritySmartDirections.add(d);
                    }
                } else {
                    normalDirections.add(d);
                }
            }
        }

        // Priority 1: Matching Smart Fluid Pipe
        if (!prioritySmartDirections.isEmpty()) {
            if (prioritySmartDirections.size() == 1) return prioritySmartDirections.get(0);
            prioritySmartDirections.sort(Comparator.comparingInt(Direction::ordinal));
            int lastIndex = junctionRoundRobin.getOrDefault(pos, 0);
            int nextIndex = (lastIndex + 1) % prioritySmartDirections.size();
            junctionRoundRobin.put(pos, nextIndex);
            return prioritySmartDirections.get(nextIndex);
        }

        // Priority 2: Standard Pipe branches
        if (!normalDirections.isEmpty()) {
            if (normalDirections.size() == 1) return normalDirections.get(0);
            normalDirections.sort(Comparator.comparingInt(Direction::ordinal));
            int lastIndex = junctionRoundRobin.getOrDefault(pos, 0);
            int nextIndex = (lastIndex + 1) % normalDirections.size();
            junctionRoundRobin.put(pos, nextIndex);
            return normalDirections.get(nextIndex);
        }

        return null;
    }

    public float getEffectiveSpeed() {
        return Math.min(0.13f, Math.max(0.015f, Math.abs(sourceSpeed) / 960.0f));
    }

    public Direction getFlowDirectionAt(Level level, BlockPos pos, Direction insertionSide, ItemStack stack) {
        Direction incoming = insertionSide != null ? insertionSide.getOpposite() : Direction.UP;
        Direction picked = pickNextDirection(level, pos, incoming, stack);
        if (picked != null) {
            return picked;
        }

        BlockState state = level.getBlockState(pos);
        if (!isValveOpen(state)) {
            return null;
        }

        int currentDist = pipeDistances.getOrDefault(pos, 0);

        for (Direction d : Direction.values()) {
            if (canPipeConnectInDirection(state, d)) {
                BlockPos next = pos.relative(d);
                if (pipeDistances.getOrDefault(next, 0) > currentDist) return d;
            }
        }
        return null;
    }

    public static boolean isValve(BlockState state) {
        return state.getBlock() instanceof FluidValveBlock;
    }

    public static boolean isValveOpen(BlockState state) {
        if (state.getBlock() instanceof FluidValveBlock) {
            return state.hasProperty(FluidValveBlock.ENABLED) && state.getValue(FluidValveBlock.ENABLED);
        }
        return true;
    }

    public static boolean isPipeCarryingFluid(Level level, BlockPos pos) {
        FluidTransportBehaviour transport = BlockEntityBehaviour.get(level, pos, FluidTransportBehaviour.TYPE);
        if (transport != null && transport.interfaces != null) {
            for (PipeConnection conn : transport.interfaces.values()) {
                if (conn.hasFlow() && !conn.getProvidedFluid().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isPneumaticPipe(Level level, BlockPos pos) {
        if (isPipeCarryingFluid(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof FluidPipeBlock
                || state.getBlock() instanceof EncasedPipeBlock
                || state.getBlock() instanceof GlassFluidPipeBlock
                || state.getBlock() instanceof SmartFluidPipeBlock
                || state.getBlock() instanceof FluidValveBlock
                || state.getBlock() instanceof AxisPipeBlock
                || state.getBlock() instanceof IAxisPipe
                || state.getBlock() instanceof PumpBlock;
    }

    public static boolean canPipeConnectInDirection(BlockState state, Direction direction) {
        if (state.getBlock() instanceof FluidPipeBlock) {
            return FluidPipeBlock.isOpenAt(state, direction);
        }
        if (state.getBlock() instanceof EncasedPipeBlock) {
            return state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(direction));
        }
        if (state.getBlock() instanceof FluidValveBlock) {
            return FluidValveBlock.getPipeAxis(state) == direction.getAxis();
        }
        if (state.getBlock() instanceof IAxisPipe) {
            return ((IAxisPipe) state.getBlock()).getAxis(state) == direction.getAxis();
        }
        if (state.getBlock() instanceof GlassFluidPipeBlock || state.getBlock() instanceof AxisPipeBlock) {
            if (state.hasProperty(AxisPipeBlock.AXIS)) {
                return state.getValue(AxisPipeBlock.AXIS) == direction.getAxis();
            }
        }
        if (state.getBlock() instanceof PumpBlock) {
            if (state.hasProperty(PumpBlock.FACING)) {
                return state.getValue(PumpBlock.FACING).getAxis() == direction.getAxis();
            }
        }
        return false;
    }

    public Set<BlockPos> getPipeBlocks() {
        return pipeBlocks;
    }

    public List<PneumaticItem> getActiveItems() {
        return activeItems;
    }
}
