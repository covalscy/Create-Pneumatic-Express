package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload;
import com.battlecraft.pneumaticexpress.network.packet.SyncPneumaticItemPayload;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class PneumaticNetworkManager {
    private static final PneumaticNetworkManager INSTANCE = new PneumaticNetworkManager();

    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> networksByDimension = new HashMap<>();
    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> pipeIndexByDimension = new HashMap<>();
    private final Map<ResourceKey<Level>, PneumaticSavedData> savedDataByDimension = new HashMap<>();

    public static PneumaticNetworkManager get() {
        return INSTANCE;
    }

    public Map<BlockPos, PneumaticNetwork> getDimensionNetworksIfPresent(ResourceKey<Level> dimension) {
        return networksByDimension.get(dimension);
    }

    public void ensureLoaded(ServerLevel level) {
        ResourceKey<Level> dim = level.dimension();
        if (savedDataByDimension.containsKey(dim)) {
            return;
        }

        PneumaticSavedData savedData = level.getDataStorage().computeIfAbsent(
                PneumaticSavedData.factory(),
                PneumaticSavedData.DATA_NAME
        );
        savedData.bindDimension(dim);
        savedDataByDimension.put(dim, savedData);

        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.computeIfAbsent(dim, k -> new HashMap<>());
        for (Map.Entry<BlockPos, List<PneumaticItem>> entry : savedData.getPersistedNetworks().entrySet()) {
            PneumaticNetwork network = dimNetworks.computeIfAbsent(entry.getKey(), PneumaticNetwork::new);
            network.restoreItems(entry.getValue());
        }
    }

    public void markDirty(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            ensureLoaded(serverLevel);
            PneumaticSavedData savedData = savedDataByDimension.get(serverLevel.dimension());
            if (savedData != null) {
                savedData.setDirty();
            }
        }
    }

    public void onLevelSave(ServerLevel level) {
        ensureLoaded(level);
        ResourceKey<Level> dim = level.dimension();
        PneumaticSavedData savedData = savedDataByDimension.get(dim);
        if (savedData == null) {
            return;
        }

        boolean hadPersisted = !savedData.getPersistedNetworks().isEmpty();
        Map<BlockPos, PneumaticNetwork> live = networksByDimension.get(dim);
        if (live != null) {
            savedData.updateSnapshot(live);
        }
        boolean hasCurrent = !savedData.getPersistedNetworks().isEmpty();
        if (hadPersisted || hasCurrent) {
            savedData.setDirty();
        }
    }

    public void onLevelUnload(ServerLevel level) {
        onLevelSave(level);
        ResourceKey<Level> dim = level.dimension();
        networksByDimension.remove(dim);
        pipeIndexByDimension.remove(dim);
        savedDataByDimension.remove(dim);
    }

    public PneumaticNetwork getOrCreateNetwork(Level level, BlockPos sourcePos) {
        if (level instanceof ServerLevel serverLevel) {
            ensureLoaded(serverLevel);
        }
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        return dimNetworks.computeIfAbsent(sourcePos, PneumaticNetwork::new);
    }

    public PneumaticNetwork findNetworkForPipe(ServerLevel level, BlockPos pos) {
        ensureLoaded(level);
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
        if (level instanceof ServerLevel serverLevel) {
            ensureLoaded(serverLevel);
        }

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
            if (level.isLoaded(pumpPos) && level.getBlockEntity(pumpPos) instanceof PumpBlockEntity pumpBE) {
                net.updatePumpNetwork(level, pumpBE);
            }
        }
    }

    public void dropItemsAtPipe(ServerLevel level, BlockPos pipePos) {
        ensureLoaded(level);
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks == null || dimNetworks.isEmpty()) return;

        PneumaticNetwork indexed = findNetworkForPipe(level, pipePos);
        if (indexed != null) {
            indexed.dropItemsAt(level, pipePos);
            return;
        }

        for (PneumaticNetwork net : dimNetworks.values()) {
            net.dropItemsAt(level, pipePos);
        }
    }

    public void onSourceRemoved(Level level, BlockPos sourcePos) {
        if (level.isClientSide) return;
        if (level instanceof ServerLevel serverLevel) {
            ensureLoaded(serverLevel);
        }

        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks != null) {
            PneumaticNetwork removed = dimNetworks.remove(sourcePos);
            if (removed != null && level instanceof ServerLevel serverLevel) {
                removed.dropAllItems(serverLevel);
                markDirty(serverLevel);
            }
            rebuildPipeIndex(level);
            if (level instanceof ServerLevel serverLevel) {
                PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(sourcePos),
                        new SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
            }
        }
    }

    public void onChunkWatch(ServerPlayer player, ChunkPos chunkPos, ServerLevel level) {
        ensureLoaded(level);
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks == null || dimNetworks.isEmpty()) {
            return;
        }

        for (PneumaticNetwork net : dimNetworks.values()) {
            boolean touchesChunk = new ChunkPos(net.getSourcePos()).equals(chunkPos);
            if (!touchesChunk) {
                for (BlockPos pipePos : net.getPipeBlocks()) {
                    if (new ChunkPos(pipePos).equals(chunkPos)) {
                        touchesChunk = true;
                        break;
                    }
                }
            }
            if (touchesChunk) {
                List<PipeAirflowData> airflows = net.getAirflowPointsSnapshot();
                if (!airflows.isEmpty()) {
                    PacketDistributor.sendToPlayer(player, new SyncPipeAirflowPayload(net.getSourcePos(), airflows));
                }
            }

            for (PneumaticItem item : net.getActiveItems()) {
                if (new ChunkPos(item.getCurrentPos()).equals(chunkPos)) {
                    PacketDistributor.sendToPlayer(player, new SyncPneumaticItemPayload(item));
                }
            }
        }
    }

    public void tickServer(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            ensureLoaded(level);
            Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
            if (dimNetworks == null || dimNetworks.isEmpty()) continue;

            boolean indexNeedsRebuild = false;
            Iterator<Map.Entry<BlockPos, PneumaticNetwork>> iterator = dimNetworks.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<BlockPos, PneumaticNetwork> entry = iterator.next();
                BlockPos sourcePos = entry.getKey();
                PneumaticNetwork network = entry.getValue();

                if (!level.isLoaded(sourcePos)) continue;

                BlockEntity be = level.getBlockEntity(sourcePos);
                if (!(be instanceof PumpBlockEntity pumpBE) || be.isRemoved()) {
                    network.dropAllItems(level);
                    iterator.remove();
                    indexNeedsRebuild = true;
                    PacketDistributor.sendToPlayersTrackingChunk(level, new ChunkPos(sourcePos),
                            new SyncPipeAirflowPayload(sourcePos, Collections.emptyList()));
                    markDirty(level);
                    continue;
                }

                if (Math.abs(pumpBE.getSpeed()) < 0.1f) {
                    network.onPausedTick(level);
                    if (!network.hasItems()) {
                        iterator.remove();
                        indexNeedsRebuild = true;
                    }
                    continue;
                }

                if (network.getPipeBlocks().isEmpty() || network.getSourceSpeedMagnitude() < 0.1f) {
                    network.updatePumpNetwork(level, pumpBE);
                }

                network.tick(level);
            }

            if (indexNeedsRebuild) {
                rebuildPipeIndex(level);
            }
        }
    }
}
