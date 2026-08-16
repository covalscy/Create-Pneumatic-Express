package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record RemovePneumaticItemPayload(UUID itemId) implements CustomPacketPayload {
    public static final Type<RemovePneumaticItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreatePneumaticExpress.MOD_ID, "remove_pneumatic_item"));

    public static final StreamCodec<FriendlyByteBuf, RemovePneumaticItemPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                    (payload, buf) -> buf.writeUUID(payload.itemId()),
                    buf -> new RemovePneumaticItemPayload(buf.readUUID())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RemovePneumaticItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientPneumaticManager.get().removeItem(payload.itemId());
        });
    }
}
