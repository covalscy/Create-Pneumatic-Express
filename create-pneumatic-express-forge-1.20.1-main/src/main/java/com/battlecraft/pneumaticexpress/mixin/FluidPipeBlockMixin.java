package com.battlecraft.pneumaticexpress.mixin;

import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla overrides are SRG-mapped on Forge 1.20.1; retaining remap=false would fail the mixin at load.
@Mixin(FluidPipeBlock.class)
public class FluidPipeBlockMixin {
    @Inject(method={"onRemove"}, at={@At(value="HEAD")})
    private void createPneumatics$onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving, CallbackInfo ci) {
    }

    @Inject(method={"onPlace"}, at={@At(value="HEAD")})
    private void createPneumatics$onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean isMoving, CallbackInfo ci) {
    }
}
