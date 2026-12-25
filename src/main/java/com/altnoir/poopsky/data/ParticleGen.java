package com.altnoir.poopsky.data;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoParticles;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.client.data.ParticleDescriptionProvider;

public final class ParticleGen extends ParticleDescriptionProvider {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    private ParticleGen(PackOutput output) {
        super(output);
    }

    public static void register() {
        REGISTRATE.addDataGenerator(
                ProviderType.GENERIC_CLIENT,
                provider -> provider.add(data -> new ParticleGen(data.output())));
    }

    @Override
    protected void addDescriptions() {
        spriteSet(PoParticles.POOP_PARTICLE.get(), PoopSky.loc("poop_particle"));
        spriteSet(PoParticles.TOILET_PARTICLE.get(), PoopSky.loc("poop_particle"));
        spriteSet(
                PoParticles.DEATH_BLIGHT.get(),
                Identifier.withDefaultNamespace("generic_5"),
                Identifier.withDefaultNamespace("generic_6"),
                Identifier.withDefaultNamespace("generic_7")
        );
        spriteSet(PoParticles.LEAVES_PARTICLE.get(), PoopSky.loc("leaves"), 12, false);
        spriteSet(PoParticles.DUNG_BEETLE_SPARKLE.get(), Identifier.withDefaultNamespace("glitter"), 8, true);
        spriteSet(PoParticles.DUNG_BEETLE_GOLD_SPARKLE.get(), Identifier.withDefaultNamespace("glow"));
    }
}
