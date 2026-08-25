package com.battlecraft.pneumaticexpress.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

public class PipeAirSuctionParticle
extends SimpleAnimatedParticle {
    private final SpriteSet spriteSet;

    protected PipeAirSuctionParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet, 0.0f);
        this.spriteSet = spriteSet;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.quadSize = 0.03f;
        this.lifetime = 6 + level.random.nextInt(4);
        this.hasPhysics = false;
        this.rCol = 0.95f;
        this.gCol = 0.95f;
        this.bCol = 0.95f;
        this.alpha = 0.2f;
        this.setSpriteFromAge(spriteSet);
    }

    @NotNull
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        float progress = (float)this.age / (float)this.lifetime;
        this.quadSize = 0.03f + 0.09f * progress;
        this.alpha = 0.2f + 0.45f * progress;
        int index = Math.max(0, Math.min(7, 7 - (int)(progress * 8.0f)));
        this.setSprite(this.spriteSet.get(index, 8));
    }

    public static class Provider
    implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
            return new PipeAirSuctionParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}

