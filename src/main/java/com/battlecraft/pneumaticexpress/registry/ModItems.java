package com.battlecraft.pneumaticexpress.registry;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CreatePneumaticExpress.MOD_ID);

    public static final DeferredItem<BlockItem> TRANSPARENT_FLUID_PIPE =
            ITEMS.registerSimpleBlockItem("transparent_fluid_pipe", ModBlocks.TRANSPARENT_FLUID_PIPE);

    public static final DeferredItem<BlockItem> CLEAR_FLUID_PIPE =
            ITEMS.registerSimpleBlockItem("clear_fluid_pipe", ModBlocks.CLEAR_FLUID_PIPE);

    public static final DeferredItem<BlockItem> FROSTED_FLUID_PIPE =
            ITEMS.registerSimpleBlockItem("frosted_fluid_pipe", ModBlocks.FROSTED_FLUID_PIPE);

    public static final Map<DyeColor, DeferredItem<BlockItem>> COLORED_FROSTED_PIPES =
            createColoredFrostedPipeItems();

    private static Map<DyeColor, DeferredItem<BlockItem>> createColoredFrostedPipeItems() {
        Map<DyeColor, DeferredItem<BlockItem>> map = new EnumMap<>(DyeColor.class);
        for (Map.Entry<DyeColor, DeferredBlock<com.battlecraft.pneumaticexpress.block.TransparentFluidPipeBlock>> entry :
                ModBlocks.COLORED_FROSTED_PIPES.entrySet()) {
            DyeColor color = entry.getKey();
            map.put(color, ITEMS.registerSimpleBlockItem(color.getSerializedName() + "_frosted_fluid_pipe", entry.getValue()));
        }
        return Collections.unmodifiableMap(map);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
