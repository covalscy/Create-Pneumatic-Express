package com.battlecraft.pneumaticexpress.mixin;

import com.battlecraft.pneumaticexpress.network.PneumaticNetwork;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FluidPipeBlock.class, remap = false)
public class FluidPipeBlockMixin {

    @Inject(method = "onRemove", at = @At("HEAD"))
    private void createPneumatics$onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving, CallbackInfo ci) {
        if (!world.isClientSide && world instanceof ServerLevel serverLevel
                && state.getBlock() != newState.getBlock()
                && !PneumaticNetwork.isPipeBlockState(newState)) {
            PneumaticNetworkManager.get().dropItemsAtPipe(serverLevel, pos);
        }
    }

    @Inject(method = "onPlace", at = @At("HEAD"))
    private void createPneumatics$onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean isMoving, CallbackInfo ci) {
        // Pipe topology is refreshed by PumpBlockEntityMixin
    }
}
