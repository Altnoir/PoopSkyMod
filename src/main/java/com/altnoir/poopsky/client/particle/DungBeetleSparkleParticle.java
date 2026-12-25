package com.altnoir.poopsky.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class DungBeetleSparkleParticle extends SimpleAnimatedParticle {
    private DungBeetleSparkleParticle(ClientLevel level, double x, double y, double z,
                                     double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z, sprites, 0.0F);
        this.setParticleSpeed(vx, 0.018 + Math.abs(vy), vz);
        this.quadSize *= 0.65F;
        this.lifetime = 9 + this.random.nextInt(5);
        this.setSpriteFromAge(sprites);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz, RandomSource random) {
            return new DungBeetleSparkleParticle(level, x, y, z, vx, vy, vz, this.sprites);
        }
    }
}
