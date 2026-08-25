package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record SyncPipeAirflowPayload(BlockPos sourcePos, List<PipeAirflowData> airflows) {
    public static void encode(SyncPipeAirflowPayload payload, FriendlyByteBuf buf) {
        buf.writeBlockPos(payload.sourcePos);
        buf.writeVarInt(payload.airflows.size());
        payload.airflows.forEach(data -> data.encode(buf));
    }
    public static SyncPipeAirflowPayload decode(FriendlyByteBuf buf) {
        BlockPos source = buf.readBlockPos();
        int size = buf.readVarInt();
        List<PipeAirflowData> data = new ArrayList<>(size);
        for (int i = 0; i < size; i++) data.add(PipeAirflowData.decode(buf));
        return new SyncPipeAirflowPayload(source, data);
    }
    public static void handle(SyncPipeAirflowPayload payload, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> ClientPneumaticManager.get().syncAirflows(payload.sourcePos, payload.airflows));
        context.get().setPacketHandled(true);
    }
}
