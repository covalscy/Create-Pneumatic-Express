package com.battlecraft.pneumaticexpress.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class PneumaticItem {
    private final UUID id;
    private ItemStack itemStack;
    private BlockPos currentPos;
    private Direction prevMovementDirection;
    private Direction movementDirection;
    private float progress;
    private float prevProgress;
    private float travelDistance;
    private float prevTravelDistance;
    private float speed; // Blocks per tick
    private boolean removed;

    public PneumaticItem(UUID id, ItemStack itemStack, BlockPos currentPos, Direction movementDirection, float speed) {
        this.id = id;
        this.itemStack = itemStack;
        this.currentPos = currentPos;
        this.prevMovementDirection = movementDirection;
        this.movementDirection = movementDirection;
        this.progress = 0.0f;
        this.prevProgress = 0.0f;
        this.travelDistance = 0.0f;
        this.prevTravelDistance = 0.0f;
        this.speed = Math.max(0.0f, speed);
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

    public Direction getPrevMovementDirection() {
        return prevMovementDirection;
    }

    public void setPrevMovementDirection(Direction prevMovementDirection) {
        this.prevMovementDirection = prevMovementDirection;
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

    public float getTravelDistance() {
        return travelDistance;
    }

    public void setTravelDistance(float travelDistance) {
        this.travelDistance = travelDistance;
    }

    public float getPrevTravelDistance() {
        return prevTravelDistance;
    }

    public void setPrevTravelDistance(float prevTravelDistance) {
        this.prevTravelDistance = prevTravelDistance;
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
        this.prevTravelDistance = this.travelDistance;
        if (this.speed > 0.0f && this.progress < 0.99f) {
            this.progress += this.speed;
            this.travelDistance += this.speed;
        }
    }

    public float getInterpolatedTravelDistance(float partialTicks) {
        return prevTravelDistance + (travelDistance - prevTravelDistance) * partialTicks;
    }

    public Vec3 getInterpolatedPosition(float partialTicks) {
        float p = Mth.clamp(prevProgress + (progress - prevProgress) * partialTicks, 0.0f, 1.0f);
        double cx = currentPos.getX() + 0.5;
        double cy = currentPos.getY() + 0.5;
        double cz = currentPos.getZ() + 0.5;

        if (prevMovementDirection == movementDirection) {
            double offset = p - 0.5;
            return new Vec3(
                    cx + movementDirection.getStepX() * offset,
                    cy + movementDirection.getStepY() * offset,
                    cz + movementDirection.getStepZ() * offset
            );
        }

        // Smooth quadratic Bezier arc from entry face -> block center -> exit face
        double entryX = cx - prevMovementDirection.getStepX() * 0.5;
        double entryY = cy - prevMovementDirection.getStepY() * 0.5;
        double entryZ = cz - prevMovementDirection.getStepZ() * 0.5;
        double exitX = cx + movementDirection.getStepX() * 0.5;
        double exitY = cy + movementDirection.getStepY() * 0.5;
        double exitZ = cz + movementDirection.getStepZ() * 0.5;

        double inv = 1.0 - p;
        double w0 = inv * inv;
        double w1 = 2.0 * inv * p;
        double w2 = p * p;
        return new Vec3(
                w0 * entryX + w1 * cx + w2 * exitX,
                w0 * entryY + w1 * cy + w2 * exitY,
                w0 * entryZ + w1 * cz + w2 * exitZ
        );
    }

    public CompoundTag serializeNBT(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", id);
        tag.put("Item", itemStack.saveOptional(registries));
        tag.putLong("Pos", currentPos.asLong());
        tag.putInt("PrevDir", prevMovementDirection.get3DDataValue());
        tag.putInt("Dir", movementDirection.get3DDataValue());
        tag.putFloat("Progress", progress);
        tag.putFloat("TravelDistance", travelDistance);
        tag.putFloat("Speed", speed);
        return tag;
    }

    public static PneumaticItem deserializeNBT(CompoundTag tag, HolderLookup.Provider registries) {
        UUID id = tag.getUUID("Id");
        ItemStack stack = ItemStack.parseOptional(registries, tag.getCompound("Item"));
        BlockPos pos = BlockPos.of(tag.getLong("Pos"));
        Direction dir = Direction.from3DDataValue(tag.getInt("Dir"));
        Direction prevDir = tag.contains("PrevDir") ? Direction.from3DDataValue(tag.getInt("PrevDir")) : dir;
        float speed = tag.getFloat("Speed");
        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setPrevMovementDirection(prevDir);
        item.setProgress(tag.getFloat("Progress"));
        item.setPrevProgress(tag.getFloat("Progress"));
        float dist = tag.getFloat("TravelDistance");
        item.setTravelDistance(dist);
        item.setPrevTravelDistance(dist);
        return item;
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeUUID(id);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, itemStack);
        buf.writeBlockPos(currentPos);
        buf.writeEnum(prevMovementDirection);
        buf.writeEnum(movementDirection);
        buf.writeFloat(progress);
        buf.writeFloat(prevProgress);
        buf.writeFloat(travelDistance);
        buf.writeFloat(speed);
    }

    public static PneumaticItem decode(RegistryFriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
        BlockPos pos = buf.readBlockPos();
        Direction prevDir = buf.readEnum(Direction.class);
        Direction dir = buf.readEnum(Direction.class);
        float progress = buf.readFloat();
        float prevProgress = buf.readFloat();
        float travelDistance = buf.readFloat();
        float speed = buf.readFloat();

        PneumaticItem item = new PneumaticItem(id, stack, pos, dir, speed);
        item.setPrevMovementDirection(prevDir);
        item.setProgress(progress);
        item.setPrevProgress(prevProgress);
        item.setTravelDistance(travelDistance);
        item.setPrevTravelDistance(travelDistance);
        return item;
    }
}
