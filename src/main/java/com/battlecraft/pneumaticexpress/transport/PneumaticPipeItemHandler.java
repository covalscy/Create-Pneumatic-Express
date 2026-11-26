package com.battlecraft.pneumaticexpress.transport;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.network.PneumaticNetwork;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PneumaticPipeItemHandler implements IItemHandler {
    private final Level level;
    private final BlockPos pipePos;
    private final Direction side;

    public PneumaticPipeItemHandler(Level level, BlockPos pipePos, Direction side) {
        this.level = level;
        this.pipePos = pipePos;
        this.side = side != null ? side : Direction.UP;
    }

    @Override
    public int getSlots() {
        return 1;
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || level.isClientSide) {
            return stack;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return stack;
        }

        PneumaticNetwork network = PneumaticNetworkManager.get().findNetworkForPipe(serverLevel, pipePos);
        if (network == null || network.getSourceSpeedMagnitude() < 0.1f) {
            return stack;
        }

        Direction flowDir = network.getFlowDirectionAt(serverLevel, pipePos, side, stack);
        if (flowDir == null) {
            return stack;
        }

        if (simulate) {
            return ItemStack.EMPTY;
        }

        ItemStack insertedStack = stack.copy();
        float speed = network.getEffectiveSpeed();
        PneumaticItem item = new PneumaticItem(UUID.randomUUID(), insertedStack, pipePos, flowDir, speed);
        network.addItem(item);
        PneumaticNetworkManager.get().markDirty(serverLevel);

        serverLevel.playSound(null, pipePos, ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.8f, 1.25f);
        CreatePneumaticExpress.LOGGER.info("[Pneumatics] Injected item {} via Chute/Funnel into pipe at {} flowing {}", insertedStack, pipePos, flowDir);
        return ItemStack.EMPTY;
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return true;
    }
}
