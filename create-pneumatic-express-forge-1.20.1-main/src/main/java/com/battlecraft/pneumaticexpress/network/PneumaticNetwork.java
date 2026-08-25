package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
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
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

public class PneumaticNetwork {
    private final BlockPos sourcePos;
    private final Set<BlockPos> pipeBlocks = new HashSet<BlockPos>();
    private final Map<BlockPos, Integer> pipeDistances = new HashMap<BlockPos, Integer>();
    private final Map<BlockPos, Integer> junctionRoundRobin = new ConcurrentHashMap<BlockPos, Integer>();
    private final List<PneumaticItem> activeItems = new CopyOnWriteArrayList<PneumaticItem>();
    private final Queue<PneumaticItem> incomingItems = new ConcurrentLinkedQueue<PneumaticItem>();
    private final List<PipeAirflowData> airflowPoints = new ArrayList<PipeAirflowData>();
    private final Set<BlockPos> openInlets = new HashSet<BlockPos>();
    private final Set<BlockPos> openOutlets = new HashSet<BlockPos>();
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
        return this.sourcePos;
    }

    public float getSourceSpeedMagnitude() {
        return Math.abs(this.sourceSpeed);
    }

    public void addItem(PneumaticItem item) {
        this.incomingItems.add(item);
    }

    public void updatePumpNetwork(Level level, PumpBlockEntity pump) {
        BlockPos intakePos;
        BlockState state;
        Direction front;
        int prevPipeCount = this.pipeBlocks.size();
        int prevAirflowCount = this.airflowPoints.size();
        this.pipeBlocks.clear();
        this.pipeDistances.clear();
        this.airflowPoints.clear();
        this.openInlets.clear();
        this.openOutlets.clear();
        this.sourceSpeed = pump.getSpeed();
        if (Math.abs(this.sourceSpeed) < 0.1f) {
            PneumaticNetworkManager.get().rebuildPipeIndex(level);
            return;
        }
        BlockState pumpState = pump.getBlockState();
        if (!(pumpState.getBlock() instanceof PumpBlock)) {
            PneumaticNetworkManager.get().rebuildPipeIndex(level);
            return;
        }
        Direction dischargeDir = front = (Direction)pumpState.getValue((Property)PumpBlock.FACING);
        Direction intakeDir = front.getOpposite();
        this.pumpDischargeDir = dischargeDir;
        this.pumpIntakeDir = intakeDir;
        float speedMagnitude = Math.min(0.6f, Math.max(0.06f, Math.abs(this.sourceSpeed) / 240.0f));
        int maxRange = Math.min(36, Math.max(6, Math.round(Math.abs(this.sourceSpeed) / 256.0f * 36.0f)));
        this.pipeBlocks.add(this.sourcePos);
        this.pipeDistances.put(this.sourcePos, 0);
        BlockPos dischargeStart = this.sourcePos.relative(dischargeDir);
        if (PneumaticNetwork.isPneumaticPipe(level, dischargeStart)) {
            LinkedList<BlockPos> queue = new LinkedList<BlockPos>();
            this.pipeBlocks.add(dischargeStart);
            this.pipeDistances.put(dischargeStart, 1);
            if (!(level.getBlockState(dischargeStart).getBlock() instanceof PumpBlock)) {
                queue.add(dischargeStart);
            }
            while (!queue.isEmpty() && this.pipeBlocks.size() < 128) {
                BlockPos current = (BlockPos)queue.poll();
                int currentDist = this.pipeDistances.getOrDefault(current, 1);
                if (currentDist >= maxRange) continue;
                state = level.getBlockState(current);
                for (Direction dir : Direction.values()) {
                    BlockPos neighbor;
                    if (!PneumaticNetwork.canPipeConnectInDirection(state, dir) || (neighbor = current.relative(dir)).equals((Object)this.sourcePos) || !PneumaticNetwork.isPneumaticPipe(level, neighbor) || !PneumaticNetwork.canPipeConnectInDirection(level.getBlockState(neighbor), dir.getOpposite()) || this.pipeDistances.containsKey(neighbor)) continue;
                    this.pipeBlocks.add(neighbor);
                    this.pipeDistances.put(neighbor, currentDist + 1);
                    if (level.getBlockState(neighbor).getBlock() instanceof PumpBlock) continue;
                    queue.add(neighbor);
                }
            }
        }
        if (!PneumaticNetwork.isPneumaticPipe(level, intakePos = this.sourcePos.relative(intakeDir))) {
            this.openInlets.add(this.sourcePos);
            this.airflowPoints.add(new PipeAirflowData(this.sourcePos, intakeDir, intakeDir.getOpposite(), speedMagnitude, false, false));
        }
        for (BlockPos pos : this.pipeBlocks) {
            state = level.getBlockState(pos);
            int dist = this.pipeDistances.getOrDefault(pos, 0);
            for (Direction dir : Direction.values()) {
                int nextDist;
                BlockPos neighbor;
                if (!PneumaticNetwork.canPipeConnectInDirection(state, dir) || (neighbor = pos.relative(dir)).equals((Object)this.sourcePos)) continue;
                if (!PneumaticNetwork.isPneumaticPipe(level, neighbor)) {
                    if (pos.equals((Object)this.sourcePos)) {
                        if (dir != dischargeDir) continue;
                        this.openOutlets.add(pos);
                        this.airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, false));
                        continue;
                    }
                    if (dist <= 0) continue;
                    this.openOutlets.add(pos);
                    this.airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, false));
                    continue;
                }
                if (!this.pipeBlocks.contains(neighbor) || (nextDist = this.pipeDistances.getOrDefault(neighbor, 0).intValue()) <= dist) continue;
                this.airflowPoints.add(new PipeAirflowData(pos, dir, dir, speedMagnitude, true, true));
            }
        }
        PneumaticNetworkManager.get().rebuildPipeIndex(level);
        if ((this.pipeBlocks.size() != prevPipeCount || this.airflowPoints.size() != prevAirflowCount) && level instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)level;
            PneumaticPacketHandler.sendToTrackingChunk(serverLevel, this.sourcePos, new SyncPipeAirflowPayload(this.sourcePos, new ArrayList<PipeAirflowData>(this.airflowPoints)));
        }
    }

    public void tick(ServerLevel level) {
        PneumaticItem incoming;
        if (Math.abs(this.sourceSpeed) < 0.1f || this.pipeBlocks.isEmpty()) {
            return;
        }
        ++this.tickCounter;
        float itemSpeed = Math.min(0.13f, Math.max(0.015f, Math.abs(this.sourceSpeed) / 960.0f));
        if (this.syncCooldown-- <= 0) {
            this.syncCooldown = 30;
            if (!this.airflowPoints.isEmpty()) {
                PneumaticPacketHandler.sendToTrackingChunk(level, this.sourcePos, new SyncPipeAirflowPayload(this.sourcePos, new ArrayList<PipeAirflowData>(this.airflowPoints)));
            }
        }
        if (this.extractionCooldown > 0) {
            --this.extractionCooldown;
        }
        if (!this.openInlets.isEmpty()) {
            this.handleInlets(level, itemSpeed);
        }
        while ((incoming = this.incomingItems.poll()) != null) {
            this.activeItems.add(incoming);
            PneumaticPacketHandler.sendToTrackingChunk(level, incoming.getCurrentPos(), new SyncPneumaticItemPayload(incoming));
        }
        if (this.activeItems.isEmpty()) {
            return;
        }
        boolean syncTick = this.tickCounter % 6 == 0;
        ArrayList<PneumaticItem> toRemove = new ArrayList<PneumaticItem>();
        for (PneumaticItem item : this.activeItems) {
            item.setSpeed(itemSpeed);
            item.tick();
            if (syncTick) {
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(), new SyncPneumaticItemPayload(item));
            }
            if (!(item.getProgress() >= 1.0f)) continue;
            BlockPos nextPos = item.getCurrentPos().relative(item.getMovementDirection());
            if (this.pipeBlocks.contains(nextPos)) {
                Direction nextDir = this.pickNextDirection((Level)level, nextPos, item.getMovementDirection(), item.getItemStack());
                if (nextDir != null) {
                    item.setCurrentPos(nextPos);
                    item.setPrevProgress(item.getPrevProgress() - 1.0f);
                    item.setProgress(item.getProgress() - 1.0f);
                    item.setMovementDirection(nextDir);
                    PneumaticPacketHandler.sendToTrackingChunk(level, nextPos, new SyncPneumaticItemPayload(item));
                    continue;
                }
                boolean handedOver = this.handleOutlet(level, item, nextPos);
                if (handedOver) {
                    toRemove.add(item);
                    continue;
                }
                item.setProgress(0.99f);
                item.setPrevProgress(0.99f);
                continue;
            }
            boolean depositedOrEjected = this.handleOutlet(level, item, nextPos);
            if (depositedOrEjected) {
                toRemove.add(item);
                continue;
            }
            item.setProgress(0.99f);
            item.setPrevProgress(0.99f);
        }
        if (!toRemove.isEmpty()) {
            this.activeItems.removeAll(toRemove);
        }
    }

    private void handleInlets(ServerLevel level, float itemSpeed) {
        block0: for (BlockPos pipePos : this.openInlets) {
            IItemHandler handler;
            Direction dir;
            BlockPos externalPos;
            if (!level.hasChunkAt(pipePos) || PneumaticNetwork.isPneumaticPipe((Level)level, externalPos = pipePos.relative(dir = this.pumpIntakeDir)) || externalPos.equals((Object)this.sourcePos)) continue;
            Vec3 nozzleFace = Vec3.atCenterOf((Vec3i)pipePos).add((double)dir.getStepX() * 0.5, (double)dir.getStepY() * 0.5, (double)dir.getStepZ() * 0.5);
            AABB suctionBox = new AABB(nozzleFace.x, nozzleFace.y, nozzleFace.z, nozzleFace.x, nozzleFace.y, nozzleFace.z).inflate(0.4).expandTowards((double)dir.getStepX() * 1.0, (double)dir.getStepY() * 1.0, (double)dir.getStepZ() * 1.0);
            List<ItemEntity> nearbyItems = level.getEntitiesOfClass(ItemEntity.class, suctionBox);
            for (ItemEntity entity : nearbyItems) {
                if (!entity.isAlive() || entity.getItem().isEmpty()) continue;
                Vec3 itemPos = entity.position();
                Vec3 toNozzle = nozzleFace.subtract(itemPos);
                double dist = toNozzle.length();
                if (dist < 1.3) {
                    double pullForce = Math.max(0.08, (1.3 - dist) / 1.3 * 0.18);
                    entity.setDeltaMovement(entity.getDeltaMovement().scale(0.6).add(toNozzle.normalize().scale(pullForce)));
                }
                if (!(dist < 0.5) && !(itemPos.distanceToSqr(nozzleFace) < 0.3)) continue;
                ItemStack stack = entity.getItem().copy();
                entity.discard();
                level.playSound(null, pipePos, (SoundEvent)ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.9f, 1.2f);
                Direction initialDir = dir.getOpposite();
                PneumaticItem pItem = new PneumaticItem(UUID.randomUUID(), stack, pipePos, initialDir, itemSpeed);
                this.addItem(pItem);
                break;
            }
            if (this.extractionCooldown > 0 || (handler = getItemHandler(level, externalPos, dir.getOpposite())) == null) continue;
            for (int slot = 0; slot < handler.getSlots(); ++slot) {
                int calculatedCooldown;
                ItemStack extracted = handler.extractItem(slot, 64, false);
                if (extracted.isEmpty()) continue;
                level.playSound(null, pipePos, (SoundEvent)ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.7f, 1.2f);
                Direction initialDir = dir.getOpposite();
                PneumaticItem pItem = new PneumaticItem(UUID.randomUUID(), extracted, pipePos, initialDir, itemSpeed);
                this.addItem(pItem);
                float rpm = Math.abs(this.sourceSpeed);
                this.extractionCooldown = calculatedCooldown = Math.max(12, Math.round(12.0f + (256.0f - Math.min(256.0f, rpm)) * 0.083333336f));
                continue block0;
            }
        }
    }

    private boolean handleOutlet(ServerLevel level, PneumaticItem item, BlockPos outletTargetPos) {
        Direction dir = item.getMovementDirection();
        BlockState targetState = level.getBlockState(outletTargetPos);
        if (targetState.getBlock() instanceof PumpBlock && !outletTargetPos.equals((Object)this.sourcePos)) {
            PneumaticNetwork downstream = PneumaticNetworkManager.get().getOrCreateNetwork((Level)level, outletTargetPos);
            Direction downstreamFlow = downstream.getFlowDirectionAt((Level)level, outletTargetPos, dir, item.getItemStack());
            if (downstreamFlow != null && downstream.getSourceSpeedMagnitude() > 0.1f) {
                float speed = downstream.getEffectiveSpeed();
                PneumaticItem handedOver = new PneumaticItem(UUID.randomUUID(), item.getItemStack(), outletTargetPos, downstreamFlow, speed);
                downstream.addItem(handedOver);
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(), new RemovePneumaticItemPayload(item.getId()));
                return true;
            }
            return false;
        }
        IItemHandler targetHandler = getItemHandler(level, outletTargetPos, dir.getOpposite());
        if (targetHandler != null) {
            ItemStack remainder = ItemHandlerHelper.insertItem((IItemHandler)targetHandler, (ItemStack)item.getItemStack(), (boolean)true);
            if (remainder.isEmpty()) {
                ItemHandlerHelper.insertItem((IItemHandler)targetHandler, (ItemStack)item.getItemStack(), (boolean)false);
                PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(), new RemovePneumaticItemPayload(item.getId()));
                return true;
            }
            if (remainder.getCount() < item.getItemStack().getCount()) {
                int insertedCount = item.getItemStack().getCount() - remainder.getCount();
                ItemStack inserted = item.getItemStack().split(insertedCount);
                ItemHandlerHelper.insertItem((IItemHandler)targetHandler, (ItemStack)inserted, (boolean)false);
                return false;
            }
            return false;
        }
        if (targetState.isAir() || !targetState.isSolid()) {
            this.ejectItem(level, item, dir);
            PneumaticPacketHandler.sendToTrackingChunk(level, item.getCurrentPos(), new RemovePneumaticItemPayload(item.getId()));
            return true;
        }
        return false;
    }

    private static IItemHandler getItemHandler(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? null : blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
    }

    private void ejectItem(ServerLevel level, PneumaticItem item, Direction exitDirection) {
        Vec3 spawnPos = Vec3.atCenterOf((Vec3i)item.getCurrentPos()).add((double)exitDirection.getStepX() * 0.75, (double)exitDirection.getStepY() * 0.75, (double)exitDirection.getStepZ() * 0.75);
        ItemEntity entity = new ItemEntity((Level)level, spawnPos.x, spawnPos.y, spawnPos.z, item.getItemStack());
        double force = Math.min(0.4, Math.max(0.1, (double)Math.abs(this.sourceSpeed) / 640.0));
        entity.setDeltaMovement((double)exitDirection.getStepX() * force + (level.random.nextDouble() - 0.5) * 0.02, (double)exitDirection.getStepY() * force + (level.random.nextDouble() - 0.5) * 0.02 + 0.05, (double)exitDirection.getStepZ() * force + (level.random.nextDouble() - 0.5) * 0.02);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity((Entity)entity);
        level.playSound(null, item.getCurrentPos(), (SoundEvent)ModSounds.PNEUMATIC_SHOOT.get(), SoundSource.BLOCKS, 0.8f, 1.0f + (level.random.nextFloat() - 0.5f) * 0.2f);
    }

    private Direction pickNextDirection(Level level, BlockPos pos, Direction currentDir, ItemStack itemStack) {
        int nextIndex;
        BlockState state = level.getBlockState(pos);
        int currentDist = this.pipeDistances.getOrDefault(pos, 0);
        ArrayList<Direction> prioritySmartDirections = new ArrayList<Direction>();
        ArrayList<Direction> normalDirections = new ArrayList<Direction>();
        for (Direction d : Direction.values()) {
            if (d == currentDir.getOpposite() || !PneumaticNetwork.canPipeConnectInDirection(state, d)) continue;
            BlockPos next = pos.relative(d);
            boolean isValidFlow = false;
            if (this.pipeBlocks.contains(next)) {
                if (!PneumaticNetwork.canPipeConnectInDirection(level.getBlockState(next), d.getOpposite())) continue;
                int nextDist = this.pipeDistances.getOrDefault(next, 0);
                if (nextDist > currentDist) {
                    isValidFlow = true;
                }
            } else if (currentDist >= 0 || pos.equals((Object)this.sourcePos) && d == this.pumpDischargeDir) {
                isValidFlow = true;
            }
            if (!isValidFlow) continue;
            FilteringBehaviour filter = (FilteringBehaviour)BlockEntityBehaviour.get((BlockGetter)level, (BlockPos)next, (BehaviourType)FilteringBehaviour.TYPE);
            if (filter != null) {
                ItemStack filterItem = filter.getFilter();
                if (filterItem == null || filterItem.isEmpty() || itemStack == null || itemStack.isEmpty() || !filter.test(itemStack)) continue;
                prioritySmartDirections.add(d);
                continue;
            }
            normalDirections.add(d);
        }
        if (!prioritySmartDirections.isEmpty()) {
            if (prioritySmartDirections.size() == 1) {
                return (Direction)prioritySmartDirections.get(0);
            }
            prioritySmartDirections.sort(Comparator.comparingInt(Enum::ordinal));
            int lastIndex = this.junctionRoundRobin.getOrDefault(pos, 0);
            nextIndex = (lastIndex + 1) % prioritySmartDirections.size();
            this.junctionRoundRobin.put(pos, nextIndex);
            return (Direction)prioritySmartDirections.get(nextIndex);
        }
        if (!normalDirections.isEmpty()) {
            if (normalDirections.size() == 1) {
                return (Direction)normalDirections.get(0);
            }
            normalDirections.sort(Comparator.comparingInt(Enum::ordinal));
            int lastIndex = this.junctionRoundRobin.getOrDefault(pos, 0);
            nextIndex = (lastIndex + 1) % normalDirections.size();
            this.junctionRoundRobin.put(pos, nextIndex);
            return (Direction)normalDirections.get(nextIndex);
        }
        return null;
    }

    public float getEffectiveSpeed() {
        return Math.min(0.13f, Math.max(0.015f, Math.abs(this.sourceSpeed) / 960.0f));
    }

    public Direction getFlowDirectionAt(Level level, BlockPos pos, Direction insertionSide, ItemStack stack) {
        Direction incoming = insertionSide != null ? insertionSide.getOpposite() : Direction.UP;
        Direction picked = this.pickNextDirection(level, pos, incoming, stack);
        if (picked != null) {
            return picked;
        }
        BlockState state = level.getBlockState(pos);
        int currentDist = this.pipeDistances.getOrDefault(pos, 0);
        for (Direction d : Direction.values()) {
            BlockPos next;
            if (!PneumaticNetwork.canPipeConnectInDirection(state, d) || this.pipeDistances.getOrDefault(next = pos.relative(d), 0) <= currentDist) continue;
            return d;
        }
        return null;
    }

    public static boolean isPipeCarryingFluid(Level level, BlockPos pos) {
        FluidTransportBehaviour transport = (FluidTransportBehaviour)BlockEntityBehaviour.get((BlockGetter)level, (BlockPos)pos, (BehaviourType)FluidTransportBehaviour.TYPE);
        if (transport != null && transport.interfaces != null) {
            for (PipeConnection conn : transport.interfaces.values()) {
                if (!conn.hasFlow() || conn.getProvidedFluid().isEmpty()) continue;
                return true;
            }
        }
        return false;
    }

    public static boolean isPneumaticPipe(Level level, BlockPos pos) {
        if (PneumaticNetwork.isPipeCarryingFluid(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof FluidPipeBlock || state.getBlock() instanceof EncasedPipeBlock || state.getBlock() instanceof GlassFluidPipeBlock || state.getBlock() instanceof SmartFluidPipeBlock || state.getBlock() instanceof AxisPipeBlock || state.getBlock() instanceof IAxisPipe || state.getBlock() instanceof PumpBlock;
    }

    public static boolean canPipeConnectInDirection(BlockState state, Direction direction) {
        if (state.getBlock() instanceof FluidPipeBlock) {
            return FluidPipeBlock.isOpenAt((BlockState)state, (Direction)direction);
        }
        if (state.getBlock() instanceof EncasedPipeBlock) {
            return (Boolean)state.getValue((Property)EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(direction));
        }
        if (state.getBlock() instanceof IAxisPipe) {
            return ((IAxisPipe)state.getBlock()).getAxis(state) == direction.getAxis();
        }
        if ((state.getBlock() instanceof GlassFluidPipeBlock || state.getBlock() instanceof AxisPipeBlock) && state.hasProperty((Property)AxisPipeBlock.AXIS)) {
            return state.getValue((Property)AxisPipeBlock.AXIS) == direction.getAxis();
        }
        if (state.getBlock() instanceof PumpBlock && state.hasProperty((Property)PumpBlock.FACING)) {
            return ((Direction)state.getValue((Property)PumpBlock.FACING)).getAxis() == direction.getAxis();
        }
        return false;
    }

    public Set<BlockPos> getPipeBlocks() {
        return this.pipeBlocks;
    }

    public List<PneumaticItem> getActiveItems() {
        return this.activeItems;
    }
}
