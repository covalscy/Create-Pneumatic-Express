package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class PneumaticPacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CreatePneumaticExpress.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;
    private static int nextId() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(SyncPneumaticItemPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPneumaticItemPacket::encode)
                .decoder(SyncPneumaticItemPacket::decode)
                .consumerMainThread(SyncPneumaticItemPacket::handle)
                .add();

        CHANNEL.messageBuilder(RemovePneumaticItemPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RemovePneumaticItemPacket::encode)
                .decoder(RemovePneumaticItemPacket::decode)
                .consumerMainThread(RemovePneumaticItemPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncPipeAirflowPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncPipeAirflowPacket::encode)
                .decoder(SyncPipeAirflowPacket::decode)
                .consumerMainThread(SyncPipeAirflowPacket::handle)
                .add();
    }

    public static void sendToTrackingChunk(Level level, BlockPos pos, Object packet) {
        if (level instanceof ServerLevel serverLevel) {
            CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> serverLevel.getChunkAt(pos)), packet);
        }
    }
}
