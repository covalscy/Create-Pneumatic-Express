package com.battlecraft.pneumaticexpress.client;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes.ComponentPartials;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public class ModPartialModels {
    public record PipeModelSet(
            Map<ComponentPartials, Map<Direction, PartialModel>> attachments
    ) {}

    public static final PipeModelSet TRANSPARENT_PIPE = createPipeModelSet("transparent_fluid_pipe");
    public static final PipeModelSet CLEAR_PIPE = createPipeModelSet("clear_fluid_pipe");
    public static final PipeModelSet FROSTED_PIPE = createPipeModelSet("frosted_fluid_pipe");
    public static final PipeModelSet TINTED_FROSTED_PIPE = createPipeModelSet("tinted_frosted_pipe");

    private static PipeModelSet createPipeModelSet(String folder) {
        Map<ComponentPartials, Map<Direction, PartialModel>> attachments = new EnumMap<>(ComponentPartials.class);
        for (ComponentPartials type : ComponentPartials.values()) {
            Map<Direction, PartialModel> byDir = new EnumMap<>(Direction.class);
            String typeName = type.name().toLowerCase(Locale.ROOT);
            for (Direction dir : Direction.values()) {
                byDir.put(dir, block(folder + "/" + typeName + "/" + dir.getSerializedName()));
            }
            attachments.put(type, byDir);
        }
        return new PipeModelSet(attachments);
    }

    private static PartialModel block(String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreatePneumaticExpress.MOD_ID, "block/" + path));
    }

    public static void init() {
        // Trigger static initialization during client setup
    }
}
