package com.battlecraft.pneumaticexpress.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;

public record PipeAirflowData(
        BlockPos pos,
        Direction openFace,
        Direction flowDirection,
        float speed,
        boolean isOutlet,
        boolean isInternalPipe
) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeEnum(openFace);
        buf.writeEnum(flowDirection);
        buf.writeFloat(speed);
        buf.writeBoolean(isOutlet);
        buf.writeBoolean(isInternalPipe);
    }

    public static PipeAirflowData decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction openFace = buf.readEnum(Direction.class);
        Direction flowDirection = buf.readEnum(Direction.class);
        float speed = buf.readFloat();
        boolean isOutlet = buf.readBoolean();
        boolean isInternalPipe = buf.readBoolean();
        return new PipeAirflowData(pos, openFace, flowDirection, speed, isOutlet, isInternalPipe);
    }
}
