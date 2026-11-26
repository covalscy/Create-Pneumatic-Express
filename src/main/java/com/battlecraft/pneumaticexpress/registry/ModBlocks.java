package com.battlecraft.pneumaticexpress.registry;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.block.TransparentFluidPipeBlock;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreatePneumaticExpress.MOD_ID);

    public static final DeferredBlock<TransparentFluidPipeBlock> TRANSPARENT_FLUID_PIPE =
            BLOCKS.register("transparent_fluid_pipe", () -> new TransparentFluidPipeBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK)
                            .forceSolidOff()
                            .noOcclusion()
            ));

    public static final DeferredBlock<TransparentFluidPipeBlock> CLEAR_FLUID_PIPE =
            registerGlassPipe("clear_fluid_pipe");

    public static final DeferredBlock<TransparentFluidPipeBlock> FROSTED_FLUID_PIPE =
            registerGlassPipe("frosted_fluid_pipe");

    public static final Map<DyeColor, DeferredBlock<TransparentFluidPipeBlock>> COLORED_FROSTED_PIPES =
            createColoredFrostedPipes();

    private static DeferredBlock<TransparentFluidPipeBlock> registerGlassPipe(String name) {
        return BLOCKS.register(name, () -> new TransparentFluidPipeBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK)
                        .sound(SoundType.GLASS)
                        .forceSolidOff()
                        .noOcclusion()
        ));
    }

    private static Map<DyeColor, DeferredBlock<TransparentFluidPipeBlock>> createColoredFrostedPipes() {
        Map<DyeColor, DeferredBlock<TransparentFluidPipeBlock>> map = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            if (color == DyeColor.WHITE) {
                continue;
            }
            map.put(color, registerGlassPipe(color.getSerializedName() + "_frosted_fluid_pipe"));
        }
        return Collections.unmodifiableMap(map);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
