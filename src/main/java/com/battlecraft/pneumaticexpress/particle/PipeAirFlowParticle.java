package com.battlecraft.pneumaticexpress.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

public class PipeAirFlowParticle extends SimpleAnimatedParticle {
    private final SpriteSet spriteSet;

    protected PipeAirFlowParticle(ClientLevel level, double x, double y, double z,
                                  double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet, 0.0f);
        this.spriteSet = spriteSet;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.quadSize = 0.12f; // Compact particle size
        this.lifetime = 6 + level.random.nextInt(4); // Short lifetime (6-9 ticks)
        this.hasPhysics = false;
        this.rCol = 0.96f;
        this.gCol = 0.96f;
        this.bCol = 0.96f;
        this.alpha = 0.60f;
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

        // Progress from 0.0 to 1.0
        float progress = (float) this.age / (float) this.lifetime;

        // Shrink slightly as it fades
        this.quadSize = 0.12f * (1.0f - 0.3f * progress);

        // Smoothly fade out over lifetime
        this.alpha = 0.60f * (1.0f - progress * progress);

        // Animate sprite index (0..7)
        int index = Math.min(7, (int) (progress * 8.0f));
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
            return new PipeAirFlowParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}
