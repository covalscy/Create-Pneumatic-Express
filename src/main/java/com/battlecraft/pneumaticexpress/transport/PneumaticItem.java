package com.battlecraft.pneumaticexpress.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class PneumaticItem {
    private final UUID id;
    private ItemStack itemStack;
    private BlockPos currentPos;
    private Direction movementDirection;
    private float progress;
    private float prevProgress;
    private float speed; // Blocks per tick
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
        return id;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    public BlockPos getCurrentPos() {
        return currentPos;
    }

    public void setCurrentPos(BlockPos currentPos) {
        this.currentPos = currentPos;
    }

    public Direction getMovementDirection() {
        return movementDirection;
    }

    public void setMovementDirection(Direction movementDirection) {
        this.movementDirection = movementDirection;
    }

    public float getProgress() {
        return progress;
    }

    public void setProgress(float progress) {
        this.progress = progress;
    }

    public float getPrevProgress() {
        return prevProgress;
    }

    public void setPrevProgress(float prevProgress) {
        this.prevProgress = prevProgress;
    }

    public float getSpeed() {
        return speed;
    }

    public void setSpeed(float speed) {
        this.speed = speed;
    }

    public boolean isRemoved() {
        return removed;
    }

    public void setRemoved(boolean removed) {
        this.removed = removed;
    }

    public void tick() {
        this.prevProgress = this.progress;
        this.progress += this.speed;
    }

    public Vec3 getInterpolatedPosition(float partialTicks) {
        float p = prevProgress + (progress - prevProgress) * partialTicks;
        double cx = currentPos.getX() + 0.5;
        double cy = currentPos.getY() + 0.5;
        double cz = currentPos.getZ() + 0.5;

        // Continuous linear interpolation along movement axis
        double offset = (p - 0.5);
        return new Vec3(
                cx + movementDirection.getStepX() * offset,
                cy + movementDirection.getStepY() * offset,
                cz + movementDirection.getStepZ() * offset
        );
    }

    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.put("Item", itemStack.saveOptional(registries));
        tag.putLong("Pos", currentPos.asLong());
        tag.putInt("Dir", movementDirection.get3DDataValue());
        tag.putFloat("Progress", progress);
        tag.putFloat("Speed", speed);
        return tag;
    }

    public static PneumaticItem deserializeNBT(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("Item"));
        BlockPos pos = BlockPos.of(tag.getLong("Pos"));
        Direction dir = Direction.from3DDataValue(tag.getInt("Dir"));
        float speed = tag.getFloat("Speed");
        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setProgress(tag.getFloat("Progress"));
        item.setPrevProgress(tag.getFloat("Progress"));
        return item;
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(id);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemStack);
        buf.writeBlockPos(currentPos);
        buf.writeEnum(movementDirection);
        buf.writeFloat(progress);
        buf.writeFloat(prevProgress);
        buf.writeFloat(speed);
    }

    public static PneumaticItem decode(RegistryFriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        BlockPos pos = buf.readBlockPos();
        Direction dir = buf.readEnum(Direction.class);
        float progress = buf.readFloat();
        float prevProgress = buf.readFloat();
        float speed = buf.readFloat();

        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setProgress(progress);
        item.setPrevProgress(prevProgress);
        return item;
    }
}
