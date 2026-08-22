package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncPipeAirflowPacket {
    private final BlockPos sourcePos;
    private final List<PipeAirflowData> airflows;

    public SyncPipeAirflowPacket(BlockPos sourcePos, List<PipeAirflowData> airflows) {
        this.sourcePos = sourcePos;
        this.airflows = airflows;
    }

    public BlockPos getSourcePos() {
        return sourcePos;
    }

    public List<PipeAirflowData> getAirflows() {
        return airflows;
    }

    public static void encode(SyncPipeAirflowPacket packet, FriendlyByteBuf buf) {
        buf.writeBlockPos(packet.sourcePos);
        buf.writeVarInt(packet.airflows.size());
        for (PipeAirflowData data : packet.airflows) {
            data.encode(buf);
        }
    }

    public static SyncPipeAirflowPacket decode(FriendlyByteBuf buf) {
        BlockPos source = buf.readBlockPos();
        int size = buf.readVarInt();
        List<PipeAirflowData> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(PipeAirflowData.decode(buf));
        }
        return new SyncPipeAirflowPacket(source, list);
    }

    public static void handle(SyncPipeAirflowPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ClientPneumaticManager.get().syncAirflows(packet.getSourcePos(), packet.getAirflows());
        });
        ctx.get().setPacketHandled(true);
    }
}