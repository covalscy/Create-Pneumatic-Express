package com.battlecraft.pneumaticexpress.particle;

import com.battlecraft.pneumaticexpress.CreatePneumaticExpress;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, CreatePneumaticExpress.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIPE_AIR_FLOW =
            PARTICLE_TYPES.register("pipe_air_flow", () -> new SimpleParticleType(true));

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PIPE_AIR_SUCTION =
            PARTICLE_TYPES.register("pipe_air_suction", () -> new SimpleParticleType(true));

    public static void register(IEventBus bus) {
        PARTICLE_TYPES.register(bus);
    }
}
