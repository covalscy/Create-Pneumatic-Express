package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record RemovePneumaticItemPayload(UUID itemId) {
    public static void encode(RemovePneumaticItemPayload payload, FriendlyByteBuf buf) { buf.writeUUID(payload.itemId); }
    public static RemovePneumaticItemPayload decode(FriendlyByteBuf buf) { return new RemovePneumaticItemPayload(buf.readUUID()); }
    public static void handle(RemovePneumaticItemPayload payload, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientPneumaticManager.get().removeItem(payload.itemId));
        context.get().setPacketHandled(true);
    }
}
