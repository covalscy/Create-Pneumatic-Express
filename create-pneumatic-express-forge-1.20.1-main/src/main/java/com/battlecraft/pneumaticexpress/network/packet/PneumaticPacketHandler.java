package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Forge 1.20.1 replacement for NeoForge payload registration. */
public final class PneumaticPacketHandler {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(CreatePneumaticExpress.MOD_ID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register(FMLCommonSetupEvent event) {
        int id = 0;
        CHANNEL.messageBuilder(SyncPneumaticItemPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncPneumaticItemPayload::encode).decoder(SyncPneumaticItemPayload::decode)
            .consumerMainThread(SyncPneumaticItemPayload::handle).add();
        CHANNEL.messageBuilder(RemovePneumaticItemPayload.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(RemovePneumaticItemPayload::encode).decoder(RemovePneumaticItemPayload::decode)
            .consumerMainThread(RemovePneumaticItemPayload::handle).add();
        CHANNEL.messageBuilder(SyncPipeAirflowPayload.class, id, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(SyncPipeAirflowPayload::encode).decoder(SyncPipeAirflowPayload::decode)
            .consumerMainThread(SyncPipeAirflowPayload::handle).add();
    }

    public static <T> void sendToTrackingChunk(ServerLevel level, BlockPos pos, T message) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> level.getChunkAt(pos)), message);
    }
}
