package com.altnoir.poopsky.data;

import com.altnoir.poopsky.PoopSky;
import net.minecraft.client.renderer.texture.atlas.sources.DirectoryLister;
import net.minecraft.client.renderer.texture.atlas.sources.SingleFile;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.data.SpriteSourceProvider;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class AtlasGen extends SpriteSourceProvider {
    public AtlasGen(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, PoopSky.MOD_ID);
    }

    @Override
    protected void gather() {
        atlas(Identifier.withDefaultNamespace("blocks"))
                .addSource(new DirectoryLister("entity/snail", "entity/snail/"));
        atlas(Identifier.withDefaultNamespace("mob_effects"))
                .addSource(new SingleFile(
                        Identifier.withDefaultNamespace("mob_effect/wither"),
                        Optional.of(PoopSky.loc("death_blight"))));
    }
}
