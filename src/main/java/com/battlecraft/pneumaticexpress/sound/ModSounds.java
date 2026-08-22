package com.battlecraft.pneumaticexpress.sound;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CreatePneumaticExpress.MOD_ID);

    public static final RegistryObject<SoundEvent> PNEUMATIC_SUCTION = registerSound("pneumatic_suction");
    public static final RegistryObject<SoundEvent> PNEUMATIC_SHOOT = registerSound("pneumatic_shoot");
    public static final RegistryObject<SoundEvent> PNEUMATIC_WHOOSH = registerSound("pneumatic_whoosh");

    private static RegistryObject<SoundEvent> registerSound(String name) {
        ResourceLocation id = new ResourceLocation(CreatePneumaticExpress.MOD_ID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
