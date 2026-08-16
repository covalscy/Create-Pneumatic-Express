package com.battlecraft.pneumaticexpress.network;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public class PneumaticNetworkManager {
    private static final PneumaticNetworkManager INSTANCE = new PneumaticNetworkManager();

    private final Map<ResourceKey<Level>, Map<BlockPos, PneumaticNetwork>> networksByDimension = new HashMap<>();

    public static PneumaticNetworkManager get() {
        return INSTANCE;
    }

    public PneumaticNetwork getOrCreateNetwork(Level level, BlockPos sourcePos) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.computeIfAbsent(level.dimension(), k -> new HashMap<>());
        return dimNetworks.computeIfAbsent(sourcePos, PneumaticNetwork::new);
    }

    public PneumaticNetwork findNetworkForPipe(ServerLevel level, BlockPos pos) {
        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks == null || dimNetworks.isEmpty()) return null;

        for (PneumaticNetwork network : dimNetworks.values()) {
            if (network.getPipeBlocks().contains(pos)) {
                return network;
            }
        }
        return null;
    }

    public void onPumpUpdate(Level level, PumpBlockEntity pump) {
        if (level.isClientSide) return;

        BlockPos pos = pump.getBlockPos();
        PneumaticNetwork network = getOrCreateNetwork(level, pos);
        network.updatePumpNetwork(level, pump);
    }

    public void onSourceRemoved(Level level, BlockPos sourcePos) {
        if (level.isClientSide) return;

        Map<BlockPos, PneumaticNetwork> dimNetworks = networksByDimension.get(level.dimension());
        if (dimNetworks != null) {
            dimNetworks.remove(sourcePos);
            net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(new com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload(sourcePos, java.util.Collections.emptyList()));
            CreatePneumaticExpress.LOGGER.info("[Pneumatics Debug] Removed network at source pos {}", sourcePos);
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
                    net.neoforged.neoforge.network.PacketDistributor.sendToAllPlayers(new com.battlecraft.pneumaticexpress.network.packet.SyncPipeAirflowPayload(sourcePos, java.util.Collections.emptyList()));
                    continue;
                }

                network.tick(level);
            }
        }
    }
}
