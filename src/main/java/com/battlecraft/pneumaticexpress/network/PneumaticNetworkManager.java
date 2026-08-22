package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class PneumaticNetworkManager {
    private static final PneumaticNetworkManager INSTANCE = new PneumaticNetworkManager();

    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> networksByDimension = new HashMap<>();
    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> pipeIndexByDimension = new HashMap<>();

    public static PneumaticNetworkManager get() {
        return INSTANCE;
    }

    public PneumaticNetwork getOrCreateNetwork(Level level, BlockPos sourcePos) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        return dimNetworks.computeIfAbsent(sourcePos, PneumaticNetwork::new);
    }

    public PneumaticNetwork findNetworkForPipe(ServerLevel level, BlockPos pos) {
        Map<BlockPos, PneumaticNetwork> pipeIndex = pipeIndexByDimension.get(level.dimension());
        if (pipeIndex != null) {
            return pipeIndex.get(pos);
        }
        return null;
    }

    public void rebuildPipeIndex(Level level) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        Map<BlockPos, PneumaticNetwork> newIndex = new HashMap<>();
        if (dimNetworks != null) {
            for (PneumaticNetwork net : dimNetworks.values()) {
                for (BlockPos pipePos : net.getPipeBlocks()) {
                    newIndex.put(pipePos, net);
                }
            }
        }
        pipeIndexByDimension.put(level.dimension(), newIndex);
    }

    public void onPumpUpdate(Level level, PumpBlockEntity pump) {
        if (level.isClientSide) return;

        BlockPos pos = pump.getBlockPos();
        PneumaticNetwork network = getOrCreateNetwork(level, pos);
        network.updatePumpNetwork(level, pump);
    }

    public void onValveUpdate(Level level, BlockPos valvePos) {
        if (level.isClientSide) return;

        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks == null || dimNetworks.isEmpty()) return;

        Set<PneumaticNetwork> networksToUpdate = new HashSet<>();

        if (level instanceof ServerLevel serverLevel) {
            PneumaticNetwork directNet = findNetworkForPipe(serverLevel, valvePos);
            if (directNet != null) {
                networksToUpdate.add(directNet);
            }

            for (Direction dir : Direction.values()) {
                BlockPos neighbor = valvePos.relative(dir);
                PneumaticNetwork neighborNet = findNetworkForPipe(serverLevel, neighbor);
                if (neighborNet != null) {
                    networksToUpdate.add(neighborNet);
                }
            }
        }

        for (PneumaticNetwork net : dimNetworks.values()) {
            if (net.getPipeBlocks().contains(valvePos)) {
                networksToUpdate.add(net);
            }
        }

        for (PneumaticNetwork net : networksToUpdate) {
            BlockPos pumpPos = net.getSourcePos();
            if (level.getBlockEntity(pumpPos) instanceof PumpBlockEntity pumpBE) {
                net.updatePumpNetwork(level, pumpBE);
            }
        }
    }

    public void onSourceRemoved(Level level, BlockPos sourcePos) {
        if (level.isClientSide) return;

        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks != null) {
            dimNetworks.remove(sourcePos);
            rebuildPipeIndex(level);
            if (level instanceof ServerLevel serverLevel) {
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(sourcePos),
                        new com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
            }
        }
    }

    public void tickServer(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
            if (dimNetworks == null || dimNetworks.isEmpty()) continue;

            Iterator<Map.Entry<BlockPos, PneumaticNetwork>> iterator = dimNetworks.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<BlockPos, PneumaticNetwork> entry = iterator.next();
                BlockPos sourcePos = entry.getKey();
                PneumaticNetwork network = entry.getValue();

                if (!level.isLoaded(sourcePos)) continue;

                BlockEntity be = level.getBlockEntity(sourcePos);
                if (!(be instanceof KineticBlockEntity kbe) || be.isRemoved() || Math.abs(kbe.getSpeed()) < 0.1f) {
                    iterator.remove();
                    rebuildPipeIndex(level);
                    PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(sourcePos),
                            new com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
                    continue;
                }

                network.tick(level);
            }
        }
    }
}
