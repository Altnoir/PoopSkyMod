package com.altnoir.poopsky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.GlowParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.particles.SimpleParticleType;

public class DungBeetleGoldParticle extends GlowParticle {
    private DungBeetleGoldParticle(ClientLevel level, double x, double y, double z,
                                   double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, 0.0, 0.0, 0.0, sprites);
        this.setColor(1.0F, 0.72F, 0.22F);
        this.setParticleSpeed(vx * 0.005, vy * 0.005, vz * 0.005);
        this.setLifetime(10 + level.getRandom().nextInt(30));
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz, net.minecraft.util.RandomSource random) {
            return new DungBeetleGoldParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
