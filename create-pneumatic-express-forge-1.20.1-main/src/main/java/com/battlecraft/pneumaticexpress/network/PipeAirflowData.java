package com.battlecraft.pneumaticexpress.network;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;

public record PipeAirflowData(BlockPos pos, Direction openFace, Direction flowDirection, float speed, boolean isOutlet, boolean isInternalPipe) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeEnum((Enum)this.openFace);
        buf.writeEnum((Enum)this.flowDirection);
        buf.writeFloat(this.speed);
        buf.writeBoolean(this.isOutlet);
        buf.writeBoolean(this.isInternalPipe);
    }

    public static PipeAirflowData decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        Direction openFace = (Direction)buf.readEnum(Direction.class);
        Direction flowDirection = (Direction)buf.readEnum(Direction.class);
        float speed = buf.readFloat();
        boolean isOutlet = buf.readBoolean();
        boolean isInternalPipe = buf.readBoolean();
        return new PipeAirflowData(pos, openFace, flowDirection, speed, isOutlet, isInternalPipe);
    }
}

