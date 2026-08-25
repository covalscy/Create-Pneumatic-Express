package com.battlecraft.pneumaticexpress.client.ponder;

import com.battlecraft.pneumaticexpress.client.ponder.PneumaticsPonderScenes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class PneumaticsPonderPlugin
implements PonderPlugin {
    private static final ResourceLocation PNEUMATICS =
            new ResourceLocation("create_pneumatic_express", "pneumatics");

    public String getModId() {
        return "create_pneumatic_express";
    }

    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(new ResourceLocation[]{AllBlocks.MECHANICAL_PUMP.getId(), AllBlocks.FLUID_PIPE.getId(), AllBlocks.GLASS_FLUID_PIPE.getId(), AllBlocks.ENCASED_FLUID_PIPE.getId()}).addStoryBoard("pneumatic_pump_transport", PneumaticsPonderScenes::pumpTransport, new ResourceLocation[]{PNEUMATICS, AllCreatePonderTags.LOGISTICS, AllCreatePonderTags.FLUIDS});
        helper.forComponents(new ResourceLocation[]{AllBlocks.SMART_FLUID_PIPE.getId()}).addStoryBoard("pneumatic_smart_pipe_sorting", PneumaticsPonderScenes::smartPipeSorting, new ResourceLocation[]{PNEUMATICS, AllCreatePonderTags.LOGISTICS, AllCreatePonderTags.FLUIDS});
    }

    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(PNEUMATICS)
                .addToIndex()
                .item(AllBlocks.MECHANICAL_PUMP.get(), true, false)
                .title("Pneumatic Item Transport")
                .description("Moving items through Create fluid pipes with mechanical pumps")
                .register();
        helper.addToTag(PNEUMATICS)
                .add(AllBlocks.MECHANICAL_PUMP.getId())
                .add(AllBlocks.FLUID_PIPE.getId())
                .add(AllBlocks.GLASS_FLUID_PIPE.getId())
                .add(AllBlocks.ENCASED_FLUID_PIPE.getId())
                .add(AllBlocks.SMART_FLUID_PIPE.getId());
    }
}
