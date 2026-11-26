package com.battlecraft.pneumaticexpress.mixin;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.registry.ModBlocks;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;
import java.util.Locale;

@Mixin(value = FluidPipeBlockEntity.class, remap = false)
public abstract class FluidPipeBlockEntityMixin extends SmartBlockEntity implements IHaveGoggleInformation {

    public FluidPipeBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        PipeAirflowData flow = ClientPneumaticManager.get().getAirflowAt(this.worldPosition);
        if (flow == null) {
            // Not part of an active pneumatic airflow network. Let Create handle fluid information.
            return false;
        }

        BlockState state = getBlockState();
        Component title;
        if (state.is(ModBlocks.CLEAR_FLUID_PIPE.get())) {
            title = Component.translatable("create_pneumatic_express.goggles.clear_pipe_title");
        } else if (state.is(ModBlocks.FROSTED_FLUID_PIPE.get())) {
            title = Component.translatable("create_pneumatic_express.goggles.frosted_pipe_title");
        } else if (state.is(ModBlocks.TRANSPARENT_FLUID_PIPE.get())) {
            title = Component.translatable("create_pneumatic_express.goggles.transparent_pipe_title");
        } else if (state.getBlock() instanceof com.battlecraft.pneumaticexpress.block.TransparentFluidPipeBlock) {
            title = state.getBlock().getName();
        } else {
            title = Component.translatable("create_pneumatic_express.goggles.pipe_title");
        }
        tooltip.add(Component.literal("  ").append(title.copy().withStyle(ChatFormatting.GOLD)));

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.mode").withStyle(ChatFormatting.GRAY))
                .append(Component.translatable(flow.isOutlet() ? "create_pneumatic_express.goggles.pressure" : "create_pneumatic_express.goggles.vacuum")
                        .withStyle(flow.isOutlet() ? ChatFormatting.GREEN : ChatFormatting.LIGHT_PURPLE)));

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.direction").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(flow.flowDirection().getName().toUpperCase(Locale.ROOT)).withStyle(ChatFormatting.AQUA)));

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.flow_speed").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(String.format(Locale.ROOT, "%.1f ", flow.speed() * 20.0f))
                        .append(Component.translatable("create_pneumatic_express.goggles.blocks_per_sec")).withStyle(ChatFormatting.WHITE)));

        List<PneumaticItem> items = ClientPneumaticManager.get().getItemsAt(this.worldPosition);
        if (!items.isEmpty()) {
            tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.items_inside").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(String.valueOf(items.size())).withStyle(ChatFormatting.YELLOW)));
        }
        return true;
    }
}
