package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPneumaticItemPacket {
    private final PneumaticItem item;

    public SyncPneumaticItemPacket(PneumaticItem item) {
        this.item = item;
    }

    public PneumaticItem getItem() {
        return item;
    }

    public static void encode(SyncPneumaticItemPacket packet, FriendlyByteBuf buf) {
        packet.item.encode(buf);
    }

    public static SyncPneumaticItemPacket decode(FriendlyByteBuf buf) {
        return new SyncPneumaticItemPacket(PneumaticItem.decode(buf));
    }

    public static void handle(SyncPneumaticItemPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientPneumaticManager.get().syncItem(packet.getItem());
        });
        ctx.get().setPacketHandled(true);
    }
}