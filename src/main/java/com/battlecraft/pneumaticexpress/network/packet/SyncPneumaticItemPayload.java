package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SyncPneumaticItemPayload(PneumaticItem item) implements CustomPacketPayload {
    public static final Type<SyncPneumaticItemPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreatePneumaticExpress.MOD_ID, "sync_pneumatic_item"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncPneumaticItemPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                    (payload, buf) -> payload.item.encode(buf),
                    buf -> new SyncPneumaticItemPayload(PneumaticItem.decode(buf))
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPneumaticItemPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientPneumaticManager.get().syncItem(payload.item());
        });
    }
}
