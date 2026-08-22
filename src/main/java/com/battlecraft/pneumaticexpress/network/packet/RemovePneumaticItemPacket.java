package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class RemovePneumaticItemPacket {
    private final UUID itemId;

    public RemovePneumaticItemPacket(UUID itemId) {
        this.itemId = itemId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public static void encode(RemovePneumaticItemPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.itemId);
    }

    public static RemovePneumaticItemPacket decode(FriendlyByteBuf buf) {
        return new RemovePneumaticItemPacket(buf.readUUID());
    }

    public static void handle(RemovePneumaticItemPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientPneumaticManager.get().removeItem(packet.getItemId());
        });
        ctx.get().setPacketHandled(true);
    }
}