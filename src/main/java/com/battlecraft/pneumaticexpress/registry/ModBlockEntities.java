package com.battlecraft.pneumaticexpress.registry;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreatePneumaticExpress.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPipeBlockEntity>> TRANSPARENT_FLUID_PIPE =
            BLOCK_ENTITIES.register("transparent_fluid_pipe", () -> {
                List<Block> validBlocks = new ArrayList<>();
                validBlocks.add(ModBlocks.TRANSPARENT_FLUID_PIPE.get());
                validBlocks.add(ModBlocks.CLEAR_FLUID_PIPE.get());
                validBlocks.add(ModBlocks.FROSTED_FLUID_PIPE.get());
                ModBlocks.COLORED_FROSTED_PIPES.values().forEach(holder -> validBlocks.add(holder.get()));
                return BlockEntityType.Builder.of(
                        (pos, state) -> new FluidPipeBlockEntity(ModBlockEntities.TRANSPARENT_FLUID_PIPE.get(), pos, state),
                        validBlocks.toArray(Block[]::new)
                ).build(null);
            });

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
