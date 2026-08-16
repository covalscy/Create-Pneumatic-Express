package com.battlecraft.pneumaticexpress.sound;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, CreatePneumaticExpress.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> PNEUMATIC_SUCTION = registerSound("pneumatic_suction");
    public static final DeferredHolder<SoundEvent, SoundEvent> PNEUMATIC_SHOOT = registerSound("pneumatic_shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> PNEUMATIC_WHOOSH = registerSound("pneumatic_whoosh");

    private static DeferredHolder<SoundEvent, SoundEvent> registerSound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreatePneumaticExpress.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
