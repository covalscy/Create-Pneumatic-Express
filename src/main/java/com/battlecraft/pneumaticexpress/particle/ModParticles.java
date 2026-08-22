package com.battlecraft.pneumaticexpress.particle;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, CreatePneumaticExpress.MOD_ID);

    public static final RegistryObject<SimpleParticleType> PIPE_AIR_FLOW =
            PARTICLE_TYPES.register("pipe_air_flow", () -> new SimpleParticleType(true));

    public static final RegistryObject<SimpleParticleType> PIPE_AIR_SUCTION =
            PARTICLE_TYPES.register("pipe_air_suction", () -> new SimpleParticleType(true));

    public static void register(IEventBus bus) {
        PARTICLE_TYPES.register(bus);
    }
}
