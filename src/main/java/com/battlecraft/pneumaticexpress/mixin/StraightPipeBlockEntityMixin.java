package com.battlecraft.pneumaticexpress.mixin;

import com.battlecraft.pneumaticexpress.client.ClientPneumaticManager;
import com.battlecraft.pneumaticexpress.network.PipeAirflowData;
import com.battlecraft.pneumaticexpress.transport.PneumaticItem;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;
import java.util.Locale;

@Mixin(value = StraightPipeBlockEntity.class, remap = false)
public abstract class StraightPipeBlockEntityMixin extends SmartBlockEntity implements IHaveGoggleInformation {

    public StraightPipeBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        PipeAirflowData flow = ClientPneumaticManager.get().getAirflowAt(this.worldPosition);
        if (flow == null) {
            // Not part of an active pneumatic airflow network. Let Create handle fluid information.
            return false;
        }

        tooltip.add(Component.literal("  ").append(Component.translatable("create_pneumatic_express.goggles.glass_pipe_title").withStyle(ChatFormatting.GOLD)));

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
