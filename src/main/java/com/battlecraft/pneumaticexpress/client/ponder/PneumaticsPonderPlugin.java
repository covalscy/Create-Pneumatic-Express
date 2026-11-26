package com.battlecraft.pneumaticexpress.client.ponder;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.battlecraft.pneumaticexpress.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class PneumaticsPonderPlugin implements PonderPlugin {

    @Override
    public String getModId() {
        return CreatePneumaticExpress.MOD_ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        java.util.List<ResourceLocation> pipeComponents = new java.util.ArrayList<>(java.util.List.of(
                AllBlocks.MECHANICAL_PUMP.getId(),
                AllBlocks.FLUID_PIPE.getId(),
                AllBlocks.GLASS_FLUID_PIPE.getId(),
                AllBlocks.ENCASED_FLUID_PIPE.getId(),
                ModBlocks.TRANSPARENT_FLUID_PIPE.getId(),
                ModBlocks.CLEAR_FLUID_PIPE.getId(),
                ModBlocks.FROSTED_FLUID_PIPE.getId()
        ));
        ModBlocks.COLORED_FROSTED_PIPES.values().forEach(holder -> pipeComponents.add(holder.getId()));
        helper.forComponents(pipeComponents)
                .addStoryBoard("pneumatic_pump_transport", PneumaticsPonderScenes::pumpTransport, AllCreatePonderTags.LOGISTICS, AllCreatePonderTags.FLUIDS);

        helper.forComponents(
                AllBlocks.SMART_FLUID_PIPE.getId()
        ).addStoryBoard("pneumatic_smart_pipe_sorting", PneumaticsPonderScenes::smartPipeSorting, AllCreatePonderTags.LOGISTICS, AllCreatePonderTags.FLUIDS);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        // Tag associations
    }
}
