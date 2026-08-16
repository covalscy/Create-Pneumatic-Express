package com.battlecraft.pneumaticexpress.network.packet;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SyncPipeAirflowPayload(BlockPos sourcePos, List<PipeAirflowData> airflows) implements CustomPacketPayload {
    public static final Type<SyncPipeAirflowPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(CreatePneumaticExpress.MOD_ID, "sync_pipe_airflow"));

    public static final StreamCodec<FriendlyByteBuf, SyncPipeAirflowPayload> STREAM_CODEC =
            StreamCodec.ofMember(
                    (payload, buf) -> {
                        buf.writeBlockPos(payload.sourcePos());
                        buf.writeVarInt(payload.airflows().size());
                        for (PipeAirflowData data : payload.airflows()) {
                            data.encode(buf);
                        }
                    },
                    buf -> {
                        BlockPos source = buf.readBlockPos();
                        int size = buf.readVarInt();
                        List<PipeAirflowData> list = new ArrayList<>(size);
                        for (int i = 0; i < size; i++) {
                            list.add(PipeAirflowData.decode(buf));
                        }
                        return new SyncPipeAirflowPayload(source, list);
                    }
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SyncPipeAirflowPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            ClientPneumaticManager.get().syncAirflows(payload.sourcePos(), payload.airflows());
        });
    }
}
