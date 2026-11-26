package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.network.packet.RemovePneumaticItemPayload;
import com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload;
import com.battlecraft.pneumaticexpress.network.packet.SyncPneumaticItemPayload;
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
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.PacketDistributor;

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

    public void restoreItems(List<PneumaticItem> items) {
        for (PneumaticItem item : items) {
            if (item != null && !item.getItemStack().isEmpty()) {
                activeItems.add(item);
            }
        }
    }

    public List<PneumaticItem> snapshotAllItems() {
        List<PneumaticItem> snapshot = new ArrayList<>(activeItems.size() + incomingItems.size());
        for (PneumaticItem item : activeItems) {
            if (!item.getItemStack().isEmpty()) {
                snapshot.add(item);
            }
        }
        for (PneumaticItem item : incomingItems) {
            if (!item.getItemStack().isEmpty()) {
                snapshot.add(item);
            }
        }
        return snapshot;
    }

    public boolean hasItems() {
        return !activeItems.isEmpty() || !incomingItems.isEmpty();
    }

    public List<PipeAirflowData> getAirflowPointsSnapshot() {
        return new ArrayList<>(airflowPoints);
    }

    private void drainIncoming(ServerLevel level) {
        boolean added = false;
        PneumaticItem incoming;
        while ((incoming = incomingItems.poll()) != null) {
            activeItems.add(incoming);
            added = true;
            if (level.isLoaded(incoming.getCurrentPos())) {
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(incoming.getCurrentPos()),
                        new SyncPneumaticItemPayload(incoming));
            }
        }
        if (added) {
            PneumaticNetworkManager.get().markDirty(level);
        }
    }

    private void dropSingleItem(ServerLevel level, BlockPos dropPos, PneumaticItem item) {
        if (!item.getItemStack().isEmpty() && level.isLoaded(dropPos)) {
            Containers.dropItemStack(level, dropPos.getX() + 0.5, dropPos.getY() + 0.5, dropPos.getZ() + 0.5, item.getItemStack());
        }
        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                new RemovePneumaticItemPayload(item.getId()));
    }

    public void dropAllItems(ServerLevel level) {
        List<PneumaticItem> all = snapshotAllItems();
        activeItems.clear();
        incomingItems.clear();
        for (PneumaticItem item : all) {
            BlockPos dropPos = level.isLoaded(item.getCurrentPos()) ? item.getCurrentPos() : sourcePos;
            dropSingleItem(level, dropPos, item);
        }
        if (!all.isEmpty()) {
            PneumaticNetworkManager.get().markDirty(level);
        }
    }

    public void dropItemsAt(ServerLevel level, BlockPos pos) {
        boolean changed = false;
        List<PneumaticItem> toDrop = new ArrayList<>();
        for (PneumaticItem item : activeItems) {
            if (pos.equals(item.getCurrentPos())) {
                toDrop.add(item);
            }
        }
        if (!toDrop.isEmpty()) {
            activeItems.removeAll(toDrop);
            for (PneumaticItem item : toDrop) {
                dropSingleItem(level, pos, item);
            }
            changed = true;
        }

        Iterator<PneumaticItem> incomingIt = incomingItems.iterator();
        while (incomingIt.hasNext()) {
            PneumaticItem item = incomingIt.next();
            if (pos.equals(item.getCurrentPos())) {
                incomingIt.remove();
                dropSingleItem(level, pos, item);
                changed = true;
            }
        }

        if (changed) {
            PneumaticNetworkManager.get().markDirty(level);
        }
    }

    public void onPausedTick(ServerLevel level) {
        if (Math.abs(sourceSpeed) >= 0.1f || !airflowPoints.isEmpty() || !openInlets.isEmpty() || !openOutlets.isEmpty()) {
            this.sourceSpeed = 0.0f;
            airflowPoints.clear();
            openInlets.clear();
            openOutlets.clear();
            PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(sourcePos),
                    new SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
        }

        drainIncoming(level);
        if (activeItems.isEmpty()) {
            return;
        }

        tickCounter++;
        boolean syncTick = (tickCounter % 20 == 0);
        List<PneumaticItem> toRemove = new ArrayList<>();

        for (PneumaticItem item : activeItems) {
            item.setSpeed(0.0f);
            item.setPrevProgress(item.getProgress());

            if (level.isLoaded(item.getCurrentPos()) && !isPneumaticPipe(level, item.getCurrentPos())) {
                dropSingleItem(level, item.getCurrentPos(), item);
                toRemove.add(item);
                continue;
            }

            if (syncTick && level.isLoaded(item.getCurrentPos())) {
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                        new SyncPneumaticItemPayload(item));
            }
        }

        if (!toRemove.isEmpty()) {
            activeItems.removeAll(toRemove);
            PneumaticNetworkManager.get().markDirty(level);
        }
    }

    public void updatePumpNetwork(Level level, PumpBlockEntity pump) {
        if (!level.isLoaded(sourcePos)) {
            return;
        }

        float newSpeed = pump.getSpeed();
        if (Math.abs(newSpeed) < 0.1f) {
            if (level instanceof ServerLevel serverLevel) {
                onPausedTick(serverLevel);
            }
            return;
        }

        BlockState pumpState = pump.getBlockState();
        if (!(pumpState.getBlock() instanceof PumpBlock)) {
            pipeBlocks.clear();
            pipeDistances.clear();
            airflowPoints.clear();
            openInlets.clear();
            openOutlets.clear();
            PneumaticNetworkManager.get().rebuildPipeIndex(level);
            return;
        }

        int prevPipeCount = pipeBlocks.size();
        int prevAirflowCount = airflowPoints.size();

        pipeBlocks.clear();
        pipeDistances.clear();
        airflowPoints.clear();
        openInlets.clear();
        openOutlets.clear();

        this.sourceSpeed = newSpeed;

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
        if (level.isLoaded(dischargeStart) && isPneumaticPipe(level, dischargeStart)) {
            Queue<BlockPos> queue = new LinkedList<>();
            pipeBlocks.add(dischargeStart);
            pipeDistances.put(dischargeStart, 1);
            BlockState startState = level.getBlockState(dischargeStart);
            if (!(startState.getBlock() instanceof PumpBlock) && isValveOpen(startState)) {
                queue.add(dischargeStart);
            }

            while (!queue.isEmpty() && pipeBlocks.size() < 128) {
                BlockPos current = queue.poll();
                if (!level.isLoaded(current)) continue;
                int currentDist = pipeDistances.getOrDefault(current, 1);
                if (currentDist >= maxRange) continue;

                BlockState state = level.getBlockState(current);

                for (Direction dir : Direction.values()) {
                    if (canPipeConnectInDirection(state, dir)) {
                        BlockPos neighbor = current.relative(dir);
                        if (neighbor.equals(sourcePos) || !level.isLoaded(neighbor)) continue;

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
        if (level.isLoaded(intakePos) && !isPneumaticPipe(level, intakePos)) {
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
            if (!level.isLoaded(pos)) continue;
            BlockState state = level.getBlockState(pos);
            int dist = pipeDistances.getOrDefault(pos, 0);

            for (Direction dir : Direction.values()) {
                if (canPipeConnectInDirection(state, dir)) {
                    BlockPos neighbor = pos.relative(dir);
                    if (neighbor.equals(sourcePos) || !level.isLoaded(neighbor)) continue;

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
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(sourcePos),
                        new SyncPipeAirflowPayload(sourcePos, new ArrayList<>(airflowPoints)));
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
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(sourcePos),
                        new SyncPipeAirflowPayload(sourcePos, new ArrayList<>(airflowPoints)));
            }
        }

        if (extractionCooldown > 0) {
            extractionCooldown--;
        }

        if (!openInlets.isEmpty()) {
            handleInlets(level, itemSpeed);
        }

        drainIncoming(level);

        if (activeItems.isEmpty()) {
            return;
        }

        boolean syncTick = (tickCounter % 6 == 0);
        List<PneumaticItem> toRemove = new ArrayList<>();

        for (PneumaticItem item : activeItems) {
            if (!level.isLoaded(item.getCurrentPos())) {
                continue;
            }

            if (!isPneumaticPipe(level, item.getCurrentPos())) {
                dropSingleItem(level, item.getCurrentPos(), item);
                toRemove.add(item);
                continue;
            }

            item.setSpeed(itemSpeed);
            item.tick();

            if (syncTick) {
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                        new SyncPneumaticItemPayload(item));
            }

            if (item.getProgress() >= 1.0f) {
                BlockPos nextPos = item.getCurrentPos().relative(item.getMovementDirection());
                if (!level.isLoaded(nextPos)) {
                    item.setProgress(0.99f);
                    item.setPrevProgress(0.99f);
                    continue;
                }

                if (pipeBlocks.contains(nextPos)) {
                    Direction nextDir = pickNextDirection(level, nextPos, item.getMovementDirection(), item.getItemStack());
                    if (nextDir != null) {
                        item.setPrevMovementDirection(item.getMovementDirection());
                        item.setCurrentPos(nextPos);
                        item.setPrevProgress(item.getPrevProgress() - 1.0f);
                        item.setProgress(item.getProgress() - 1.0f);
                        item.setMovementDirection(nextDir);
                        // Send instant sync on block transition/turn for buttery smooth rendering
                        PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(nextPos),
                                new SyncPneumaticItemPayload(item));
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
        PneumaticNetworkManager.get().markDirty(level);
    }

    private void handleInlets(ServerLevel level, float itemSpeed) {
        for (BlockPos pipePos : openInlets) {
            Direction dir = pumpIntakeDir;
            BlockPos externalPos = pipePos.relative(dir);
            if (!level.isLoaded(pipePos) || !level.isLoaded(externalPos)) continue;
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
                IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, externalPos, dir.getOpposite());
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

    private boolean handleOutlet(ServerLevel level, PneumaticItem item, BlockPos outletTargetPos) {
        if (!level.isLoaded(outletTargetPos)) {
            return false;
        }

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
                PneumaticNetworkManager.get().markDirty(level);
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                        new RemovePneumaticItemPayload(item.getId()));
                return true;
            }
            return false;
        }

        // 2. Standard outlet (container or open air)
        IItemHandler targetHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, outletTargetPos, dir.getOpposite());

        if (targetHandler != null) {
            ItemStack remainder = ItemHandlerHelper.insertItem(targetHandler, item.getItemStack(), true);
            if (remainder.isEmpty()) {
                ItemHandlerHelper.insertItem(targetHandler, item.getItemStack(), false);
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                        new RemovePneumaticItemPayload(item.getId()));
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
            if (isPneumaticPipe(level, outletTargetPos)) {
                return false;
            }
            if (targetState.isAir() || !targetState.isSolid()) {
                ejectItem(level, item, dir);
                PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(item.getCurrentPos()),
                        new RemovePneumaticItemPayload(item.getId()));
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
                if (!level.isLoaded(next)) continue;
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
        if (!level.isLoaded(pos)) {
            return null;
        }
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
                if (level.isLoaded(next) && pipeDistances.getOrDefault(next, 0) > currentDist) return d;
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

    public static boolean isPipeBlockState(BlockState state) {
        return state.getBlock() instanceof FluidPipeBlock
                || state.getBlock() instanceof EncasedPipeBlock
                || state.getBlock() instanceof GlassFluidPipeBlock
                || state.getBlock() instanceof SmartFluidPipeBlock
                || state.getBlock() instanceof FluidValveBlock
                || state.getBlock() instanceof AxisPipeBlock
                || state.getBlock() instanceof IAxisPipe
                || state.getBlock() instanceof PumpBlock;
    }

    public static boolean isPneumaticPipe(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || isPipeCarryingFluid(level, pos)) {
            return false;
        }
        return isPipeBlockState(level.getBlockState(pos));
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
