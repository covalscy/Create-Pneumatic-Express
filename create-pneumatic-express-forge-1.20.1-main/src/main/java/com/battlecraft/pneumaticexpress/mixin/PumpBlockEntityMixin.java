package com.battlecraft.pneumaticexpress.mixin;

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

@Mixin(value={PumpBlockEntity.class}, remap=false)
public abstract class PumpBlockEntityMixin
extends KineticBlockEntity {
    private int createPneumatics$pumpCooldown = 0;

    public PumpBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method={"onSpeedChanged"}, at={@At(value="TAIL")})
    private void createPneumatics$onPumpSpeedChanged(float prevSpeed, CallbackInfo ci) {
        if (this.level != null && !this.level.isClientSide) {
            PneumaticNetworkManager.get().onPumpUpdate(this.level, (PumpBlockEntity)(Object)this);
        }
    }

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void createPneumatics$onPumpTick(CallbackInfo ci) {
        if (this.level != null && !this.level.isClientSide && this.createPneumatics$pumpCooldown-- <= 0) {
            this.createPneumatics$pumpCooldown = 40;
            if (Math.abs(this.getSpeed()) > 0.1f) {
                PneumaticNetworkManager.get().onPumpUpdate(this.level, (PumpBlockEntity)(Object)this);
            }
        }
    }
}

