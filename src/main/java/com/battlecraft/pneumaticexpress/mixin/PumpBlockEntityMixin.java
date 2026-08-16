package com.battlecraft.pneumaticexpress.mixin;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PumpBlockEntity.class, remap = false)
public abstract class PumpBlockEntityMixin extends KineticBlockEntity {

    private int createPneumatics$pumpCooldown = 0;

    public PumpBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "onSpeedChanged", at = @At("TAIL"))
    private void createPneumatics$onPumpSpeedChanged(float prevSpeed, CallbackInfo ci) {
        if (level != null && !level.isClientSide) {
            CreatePneumaticExpress.LOGGER.info("[Pneumatics Debug] Pump at {} speed changed to {}", worldPosition, getSpeed());
            PneumaticNetworkManager.get().onPumpUpdate(level, (PumpBlockEntity) (Object) this);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void createPneumatics$onPumpTick(CallbackInfo ci) {
        if (level != null && !level.isClientSide) {
            if (createPneumatics$pumpCooldown-- <= 0) {
                createPneumatics$pumpCooldown = 10;
                if (Math.abs(getSpeed()) > 0.1f) {
                    PneumaticNetworkManager.get().onPumpUpdate(level, (PumpBlockEntity) (Object) this);
                }
            }
        }
    }
}
