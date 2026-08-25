package com.battlecraft.pneumaticexpress.transport;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class PneumaticItem {
    private final UUID id;
    private ItemStack itemStack;
    private BlockPos currentPos;
    private Direction movementDirection;
    private float progress;
    private float prevProgress;
    private float speed;
    private boolean removed;

    public PneumaticItem(UUID id, ItemStack itemStack, BlockPos currentPos, Direction movementDirection, float speed) {
        this.id = id;
        this.itemStack = itemStack;
        this.currentPos = currentPos;
        this.movementDirection = movementDirection;
        this.progress = 0.0f;
        this.prevProgress = 0.0f;
        this.speed = Math.max(0.01f, speed);
        this.removed = false;
    }

    public UUID getId() {
        return this.id;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    public BlockPos getCurrentPos() {
        return this.currentPos;
    }

    public void setCurrentPos(BlockPos currentPos) {
        this.currentPos = currentPos;
    }

    public Direction getMovementDirection() {
        return this.movementDirection;
    }

    public void setMovementDirection(Direction movementDirection) {
        this.movementDirection = movementDirection;
    }

    public float getProgress() {
        return this.progress;
    }

    public void setProgress(float progress) {
        this.progress = progress;
    }

    public float getPrevProgress() {
        return this.prevProgress;
    }

    public void setPrevProgress(float prevProgress) {
        this.prevProgress = prevProgress;
    }

    public float getSpeed() {
        return this.speed;
    }

    public void setSpeed(float speed) {
        this.speed = speed;
    }

    public boolean isRemoved() {
        return this.removed;
    }

    public void setRemoved(boolean removed) {
        this.removed = removed;
    }

    public void tick() {
        this.prevProgress = this.progress;
        this.progress += this.speed;
    }

    public Vec3 getInterpolatedPosition(float partialTicks) {
        float p = this.prevProgress + (this.progress - this.prevProgress) * partialTicks;
        double cx = (double)this.currentPos.getX() + 0.5;
        double cy = (double)this.currentPos.getY() + 0.5;
        double cz = (double)this.currentPos.getZ() + 0.5;
        double offset = (double)p - 0.5;
        return new Vec3(cx + (double)this.movementDirection.getStepX() * offset, cy + (double)this.movementDirection.getStepY() * offset, cz + (double)this.movementDirection.getStepZ() * offset);
    }

    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", this.id);
        tag.put("Item", this.itemStack.save(new CompoundTag()));
        tag.putLong("Pos", this.currentPos.asLong());
        tag.putInt("Dir", this.movementDirection.get3DDataValue());
        tag.putFloat("Progress", this.progress);
        tag.putFloat("Speed", this.speed);
        return tag;
    }

    public static PneumaticItem deserializeNBT(CompoundTag tag) {
        UUID id = tag.getUUID("Id");
        ItemStack stack = ItemStack.of(tag.getCompound("Item"));
        BlockPos pos = BlockPos.of((long)tag.getLong("Pos"));
        Direction dir = Direction.from3DDataValue((int)tag.getInt("Dir"));
        float speed = tag.getFloat("Speed");
        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setProgress(tag.getFloat("Progress"));
        item.setPrevProgress(tag.getFloat("Progress"));
        return item;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(this.id);
        buf.writeItem(this.itemStack);
        buf.writeBlockPos(this.currentPos);
        buf.writeEnum((Enum)this.movementDirection);
        buf.writeFloat(this.progress);
        buf.writeFloat(this.prevProgress);
        buf.writeFloat(this.speed);
    }

    public static PneumaticItem decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        ItemStack stack = buf.readItem();
        BlockPos pos = buf.readBlockPos();
        Direction dir = (Direction)buf.readEnum(Direction.class);
        float progress = buf.readFloat();
        float prevProgress = buf.readFloat();
        float speed = buf.readFloat();
        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setProgress(progress);
        item.setPrevProgress(prevProgress);
        return item;
    }
}
