package com.battlecraft.pneumaticexpress.mixin;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.network.PneumaticNetworkManager;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlock;
import com.simibubi.create.content.fluids.pipes.valve.FluidValveBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Locale;

@Mixin(value = FluidValveBlockEntity.class, remap = false)
public abstract class FluidValveBlockEntityMixin extends KineticBlockEntity implements IHaveGoggleInformation {

    @Unique
    private boolean createPneumatics$lastOpenState = true;

    public FluidValveBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void createPneumatics$onValveTick(CallbackInfo ci) {
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            if (state.getBlock() instanceof FluidValveBlock && state.hasProperty(FluidValveBlock.ENABLED)) {
                boolean currentOpen = state.getValue(FluidValveBlock.ENABLED);
                if (currentOpen != createPneumatics$lastOpenState) {
                    createPneumatics$lastOpenState = currentOpen;
                    PneumaticNetworkManager.get().onValveUpdate(level, this.worldPosition);
                }
            }
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockState state = getBlockState();
        boolean isOpen = state.getBlock() instanceof FluidValveBlock
                && state.hasProperty(FluidValveBlock.ENABLED)
                && state.getValue(FluidValveBlock.ENABLED);

        PipeAirflowData flow = ClientPneumaticManager.get().getAirflowAt(this.worldPosition);
        List<PneumaticItem> items = ClientPneumaticManager.get().getItemsAt(this.worldPosition);

        if (flow == null && items.isEmpty() && isOpen) {
            return false;
        }

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.valve_title").withStyle(ChatFormatting.GOLD)));

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.status").withStyle(ChatFormatting.GRAY))
                .append(Component.translatable(isOpen ? "create_pneumatic_express.goggles.valve_open" : "create_pneumatic_express.goggles.valve_closed")
                        .withStyle(isOpen ? ChatFormatting.GREEN : ChatFormatting.RED)));

        if (flow != null && isOpen) {
            tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.mode").withStyle(ChatFormatting.GRAY))
                    .append(Component.translatable(flow.isOutlet() ? "create_pneumatic_express.goggles.pressure" : "create_pneumatic_express.goggles.vacuum")
                            .withStyle(flow.isOutlet() ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE)));

            tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.direction").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(flow.flowDirection().getName().toUpperCase(Locale.ROOT)).withStyle(ChatFormatting.AQUA)));

            tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.flow_speed").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(String.format(Locale.ROOT, "%.1f ", flow.speed() * 20.0f))
                            .append(Component.translatable("create_pneumatic_express.goggles.blocks_per_sec")).withStyle(ChatFormatting.WHITE)));
        }

        if (!items.isEmpty()) {
            tooltip.add(Component.literal("  ").append(Component.translatable(isOpen ? "create_pneumatic_express.goggles.items_inside" : "create_pneumatic_express.goggles.items_waiting").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(String.valueOf(items.size())).withStyle(ChatFormatting.YELLOW)));
        }

        return true;
    }
}
