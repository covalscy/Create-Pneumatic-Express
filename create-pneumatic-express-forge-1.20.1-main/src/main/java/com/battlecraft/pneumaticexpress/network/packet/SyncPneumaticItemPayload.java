package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record SyncPneumaticItemPayload(PneumaticItem item) {
    public static void encode(SyncPneumaticItemPayload payload, FriendlyByteBuf buf) { payload.item.encode(buf); }
    public static SyncPneumaticItemPayload decode(FriendlyByteBuf buf) { return new SyncPneumaticItemPayload(PneumaticItem.decode(buf)); }
    public static void handle(SyncPneumaticItemPayload payload, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientPneumaticManager.get().syncItem(payload.item));
        context.get().setPacketHandled(true);
    }
}
