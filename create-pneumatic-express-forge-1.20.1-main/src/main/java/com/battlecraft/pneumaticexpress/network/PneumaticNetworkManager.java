package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.network.PneumaticNetwork;
import com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload;
import com.battlecraft.pneumaticexpress.network.packet.PneumaticPacketHandler;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public class PneumaticNetworkManager {
    private static final PneumaticNetworkManager INSTANCE = new PneumaticNetworkManager();
    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> networksByDimension = new HashMap<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>>();
    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> pipeIndexByDimension = new HashMap<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>>();

    public static PneumaticNetworkManager get() {
        return INSTANCE;
    }

    public PneumaticNetwork getOrCreateNetwork(Level level, BlockPos sourcePos) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = this.networksByDimension.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        return dimNetworks.computeIfAbsent(sourcePos, PneumaticNetwork::new);
    }

    public PneumaticNetwork findNetworkForPipe(ServerLevel level, BlockPos pos) {
        Map<BlockPos, PneumaticNetwork> pipeIndex = this.pipeIndexByDimension.get(level.dimension());
        if (pipeIndex != null) {
            return pipeIndex.get(pos);
        }
        return null;
    }

    public void rebuildPipeIndex(Level level) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = this.networksByDimension.get(level.dimension());
        HashMap<BlockPos, PneumaticNetwork> newIndex = new HashMap<BlockPos, PneumaticNetwork>();
        if (dimNetworks != null) {
            for (PneumaticNetwork net : dimNetworks.values()) {
                for (BlockPos pipePos : net.getPipeBlocks()) {
                    newIndex.put(pipePos, net);
                }
            }
        }
        this.pipeIndexByDimension.put((ResourceKey<Level>)level.dimension(), newIndex);
    }

    public void onPumpUpdate(Level level, PumpBlockEntity pump) {
        if (level.isClientSide) {
            return;
        }
        BlockPos pos = pump.getBlockPos();
        PneumaticNetwork network = this.getOrCreateNetwork(level, pos);
        network.updatePumpNetwork(level, pump);
    }

    public void onSourceRemoved(Level level, BlockPos sourcePos) {
        if (level.isClientSide) {
            return;
        }
        Map<BlockPos, PneumaticNetwork> dimNetworks = this.networksByDimension.get(level.dimension());
        if (dimNetworks != null) {
            dimNetworks.remove(sourcePos);
            this.rebuildPipeIndex(level);
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                PneumaticPacketHandler.sendToTrackingChunk(serverLevel, sourcePos, new SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
            }
        }
    }

    public void tickServer(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Map<BlockPos, PneumaticNetwork> dimNetworks = this.networksByDimension.get(level.dimension());
            if (dimNetworks == null || dimNetworks.isEmpty()) continue;
            Iterator<Map.Entry<BlockPos, PneumaticNetwork>> iterator = dimNetworks.entrySet().iterator();
            while (iterator.hasNext()) {
                PneumaticNetwork network;
                block5: {
                    BlockPos sourcePos;
                    block4: {
                        Map.Entry<BlockPos, PneumaticNetwork> entry = iterator.next();
                        sourcePos = entry.getKey();
                        network = entry.getValue();
                        if (!level.isLoaded(sourcePos)) continue;
                        BlockEntity be = level.getBlockEntity(sourcePos);
                        if (!(be instanceof KineticBlockEntity)) break block4;
                        KineticBlockEntity kbe = (KineticBlockEntity)be;
                        if (!be.isRemoved() && !(Math.abs(kbe.getSpeed()) < 0.1f)) break block5;
                    }
                    iterator.remove();
                    this.rebuildPipeIndex((Level)level);
                    PneumaticPacketHandler.sendToTrackingChunk(level, sourcePos, new SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
                    continue;
                }
                network.tick(level);
            }
        }
    }
}

