package com.battlecraft.pneumaticexpress.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

public class PipeAirSuctionParticle extends SimpleAnimatedParticle {
    private final SpriteSet spriteSet;

    protected PipeAirSuctionParticle(ClientLevel level, double x, double y, double z,
                                     double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet, 0.0f);
        this.spriteSet = spriteSet;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.quadSize = 0.03f; // Starts very compact
        this.lifetime = 6 + level.random.nextInt(4); // Short lifetime (6-9 ticks)
        this.hasPhysics = false;
        this.rCol = 0.95f;
        this.gCol = 0.95f;
        this.bCol = 0.95f;
        this.alpha = 0.20f;
        setSpriteFromAge(spriteSet);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }

        this.move(this.xd, this.yd, this.zd);

        // Progress from 0.0 to 1.0 (approaching the pipe mouth)
        float progress = (float) this.age / (float) this.lifetime;

        // Scale up from 0.03 to 0.12 ("от меньшего к большему")
        this.quadSize = 0.03f + 0.09f * progress;

        // Concentrates and becomes more visible as it gathers into the nozzle
        this.alpha = 0.20f + 0.45f * progress;

        // Animate sprite converging (7 -> 0)
        int index = Math.max(0, Math.min(7, 7 - (int) (progress * 8.0f)));
        this.setSprite(this.spriteSet.get(index, 8));
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new PipeAirSuctionParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}
