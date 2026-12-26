package com.altnoir.poopsky.impl.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

public final class PoFeatureUtil {
    private PoFeatureUtil() {
    }

    public static void placePatch(ServerLevel level, BlockPos origin, RandomSource random,
                                  ResourceKey<ConfiguredFeature<?, ?>> feature, int tries,
                                  int xzSpread, int ySpread) {
        level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .get(feature)
                .ifPresent(reference -> {
                    for (int attempt = 0; attempt < tries; attempt++) {
                        int x = random.nextInt(xzSpread + 1) - random.nextInt(xzSpread + 1);
                        int y = random.nextInt(ySpread + 1) - random.nextInt(ySpread + 1);
                        int z = random.nextInt(xzSpread + 1) - random.nextInt(xzSpread + 1);
                        BlockPos target = origin.offset(x, y, z);
                        if (!level.isEmptyBlock(target)) continue;
                        reference.value().place(
                                level,
                                level.getChunkSource().getGenerator(),
                                random,
                                target
                        );
                    }
                });
    }
}
