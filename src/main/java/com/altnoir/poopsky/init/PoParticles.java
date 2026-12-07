package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.util.entry.RegistryEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullSupplier;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.particle.LeavesParticleOptions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public final class PoParticles {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final RegistryEntry<ParticleType<?>, SimpleParticleType> POOP_PARTICLE = registerSimpleParticle(
            "poop_particle");
    public static final RegistryEntry<ParticleType<?>, SimpleParticleType> TOILET_PARTICLE = registerSimpleParticle(
            "toilet_particle");
    public static final RegistryEntry<ParticleType<?>, SimpleParticleType> DEATH_BLIGHT = registerSimpleParticle(
            "death_blight");
    public static final RegistryEntry<ParticleType<?>, SimpleParticleType> DUNG_BEETLE_SPARKLE =
            registerSimpleParticle("dung_beetle_sparkle");
    public static final RegistryEntry<ParticleType<?>, SimpleParticleType> DUNG_BEETLE_GOLD_SPARKLE =
            registerSimpleParticle("dung_beetle_gold_sparkle");

    public static final RegistryEntry<ParticleType<?>, ParticleType<LeavesParticleOptions>> LEAVES_PARTICLE = registerParticle(
            "leaves_particle", PoParticles::createLeavesParticleType);

    private static RegistryEntry<ParticleType<?>, SimpleParticleType> registerSimpleParticle(String name) {
        return REGISTRATE.simple(name, Registries.PARTICLE_TYPE, () -> new SimpleParticleType(false));
    }

    private static <T extends ParticleType<?>> RegistryEntry<ParticleType<?>, T> registerParticle(String name, NonNullSupplier<T> type) {
        return REGISTRATE.simple(name, Registries.PARTICLE_TYPE, type);
    }

    private static ParticleType<LeavesParticleOptions> createLeavesParticleType() {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<LeavesParticleOptions> codec() {
                return LeavesParticleOptions.CODEC;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, LeavesParticleOptions> streamCodec() {
                return LeavesParticleOptions.STREAM_CODEC;
            }
        };
    }

    public static void register() {
    }
}
