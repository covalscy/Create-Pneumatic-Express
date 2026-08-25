package com.battlecraft.pneumaticexpress.transport;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.network.PneumaticNetwork;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.sound.ModSounds;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;

public class PneumaticPipeItemHandler
implements IItemHandler {
    private final Level level;
    private final BlockPos pipePos;
    private final Direction side;

    public PneumaticPipeItemHandler(Level level, BlockPos pipePos, Direction side) {
        this.level = level;
        this.pipePos = pipePos;
        this.side = side != null ? side : Direction.UP;
    }

    public int getSlots() {
        return 1;
    }

    @NotNull
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @NotNull
    public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || this.level.isClientSide) {
            return stack;
        }
        Level level = this.level;
        if (!(level instanceof ServerLevel)) {
            return stack;
        }
        ServerLevel serverLevel = (ServerLevel)level;
        PneumaticNetwork network = PneumaticNetworkManager.get().findNetworkForPipe(serverLevel, this.pipePos);
        if (network == null) {
            return stack;
        }
        Direction flowDir = network.getFlowDirectionAt((Level)serverLevel, this.pipePos, this.side, stack);
        if (flowDir == null) {
            return stack;
        }
        if (simulate) {
            return ItemStack.EMPTY;
        }
        ItemStack insertedStack = stack.copy();
        float speed = network.getEffectiveSpeed();
        PneumaticItem item = new PneumaticItem(UUID.randomUUID(), insertedStack, this.pipePos, flowDir, speed);
        network.addItem(item);
        serverLevel.playSound(null, this.pipePos, (SoundEvent)ModSounds.PNEUMATIC_SUCTION.get(), SoundSource.BLOCKS, 0.8f, 1.25f);
        CreatePneumaticExpress.LOGGER.info("[Pneumatics] Injected item {} via Chute/Funnel into pipe at {} flowing {}", new Object[]{insertedStack, this.pipePos, flowDir});
        return ItemStack.EMPTY;
    }

    @NotNull
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    public int getSlotLimit(int slot) {
        return 64;
    }

    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return true;
    }
}

