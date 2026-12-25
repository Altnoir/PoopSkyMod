package com.altnoir.poopsky.impl.util;

import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.compat.sable.SableCompat;
import com.altnoir.poopsky.content.block.p.PoopTntBlock;
import com.altnoir.poopsky.content.recipe.POPExplosionRecipe;
import com.altnoir.poopsky.content.recipe.PoRecipeLookup;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoParticles;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public class PoopTntUtil {
    public static void triggerExplosion(Entity entity, int radius) {
        triggerExplosion(entity, radius, null);
    }

    public static void triggerExplosion(Entity entity, int radius, @Nullable ServerPlayer hiddenPlayer) {
        if (!(entity.level() instanceof ServerLevel level)) return;

        BlockPos center = entity.blockPosition();
        Vec3 location = new Vec3(entity.getX(), entity.getY(0.0625), entity.getZ());
        Explosion explosion = new ServerExplosion(level, entity, null, null, location, radius,
                false, Explosion.BlockInteraction.KEEP);
        level.explode(entity, location.x, location.y, location.z, radius, Level.ExplosionInteraction.NONE);

        var transforms = new ExplosionTransforms(PoRecipeLookup.all(level, PoRecipes.POP_EXPLOSION.type().get()), radius);
        scanBlocks(level, center, radius, explosion, transforms, null);
        if (PoMods.SABLE.isLoaded() && PoMods.SABLECOMPANION.isLoaded()) {
            SableCompat.forEachBlastCenter(level, entity.position(), radius,
                    (local, filter) -> scanBlocks(level, local, radius, explosion, transforms, filter));
        }
        spawnPoopParticle(level, entity.getX(), entity.getY(), entity.getZ(), radius, hiddenPlayer);
    }

    private static void scanBlocks(ServerLevel level, BlockPos center, int radius, Explosion explosion,
                                   ExplosionTransforms transforms, @Nullable Predicate<BlockPos> filter) {
        RandomSource random = level.getRandom();
        double radiusSq = (double) radius * radius;
        double innerRadiusSq = radiusSq * 0.64;

        for (int x = -radius; x <= radius; x++) {
            double xSq = (double) x * x;
            if (xSq > radiusSq) continue;

            for (int y = -radius; y <= radius; y++) {
                double xySq = xSq + (double) y * y;
                if (xySq > radiusSq) continue;

                for (int z = -radius; z <= radius; z++) {
                    double distSq = xySq + (double) z * z;

                    if (distSq > radiusSq) continue;
                    if (shouldSkipEdgeBlock(random, distSq, innerRadiusSq, radiusSq)) continue;

                    BlockPos pos = center.offset(x, y, z);
                    if (filter != null && !filter.test(pos)) continue;
                    BlockState state = level.getBlockState(pos);

                    if (state.isAir() || state.getBlock() == Blocks.BEDROCK) continue;

                    handleExplosionBlock(level, pos, state, explosion, transforms, distSq <= innerRadiusSq);
                }
            }
        }
    }

    private static boolean shouldSkipEdgeBlock(RandomSource random, double distSq, double innerRadiusSq, double radiusSq) {
        if (distSq <= innerRadiusSq) return false;

        double edgeFactor = (distSq - innerRadiusSq) / (radiusSq - innerRadiusSq);
        return random.nextDouble() < edgeFactor * 0.6;
    }

    private static void handleExplosionBlock(ServerLevel level, BlockPos pos, BlockState state, Explosion explosion, ExplosionTransforms transforms, boolean inner) {
        if (state.getBlock() instanceof PoopTntBlock poopTntBlock) {
            level.removeBlock(pos, false);
            poopTntBlock.wasExploded(level, pos, explosion);
            return;
        }

        POPExplosionRecipe.Output recipeOutput = transforms.lookup(state.getBlock());
        if (recipeOutput != null) {
            applyRecipeOutput(level, pos, recipeOutput);
            return;
        }

        if (inner) {
            handleInnerExplosionBlock(level, pos, state);
        } else {
            handleOuterExplosionBlock(level, pos, state);
        }
    }

    private static void handleInnerExplosionBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.canBeReplaced() || state.is(PoTags.Blocks.POOP_TNT_DESTROY)) {
            level.destroyBlock(pos, true, null);
        } else if (state.is(PoTags.Blocks.POOP_TNT_REPLACEABLE)) {
            level.setBlockAndUpdate(pos, PoBlocks.POOP_BLOCK.get().defaultBlockState());
        }
    }

    private static void handleOuterExplosionBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(PoTags.Blocks.POOP_TNT_REPLACEABLE)) {
            level.setBlockAndUpdate(pos, PoBlocks.POOP_BLOCK.get().defaultBlockState());
        } else if (state.canBeReplaced()) {
            level.destroyBlock(pos, true, null);
        }
    }

    private static void applyRecipeOutput(Level level, BlockPos pos, POPExplosionRecipe.Output output) {
        if (output.isBlock() && output.block() != null) {
            level.setBlockAndUpdate(pos, output.block().defaultBlockState());
        } else if (output.item() != null) {
            level.destroyBlock(pos, false);
            Block.popResource(level, pos, new ItemStack(output.item()));
        }
    }

    // Matching depends only on the block item and this explosion's radius. Cache misses too.
    private static final class ExplosionTransforms {
        private final List<RecipeHolder<POPExplosionRecipe>> recipes;
        private final int radius;
        private final Map<Block, POPExplosionRecipe.Output> cache = new IdentityHashMap<>();

        private ExplosionTransforms(List<RecipeHolder<POPExplosionRecipe>> recipes, int radius) {
            this.recipes = recipes;
            this.radius = radius;
        }

        private POPExplosionRecipe.@Nullable Output lookup(Block block) {
            if (cache.containsKey(block)) return cache.get(block);
            var input = new SingleRecipeInput(new ItemStack(block.asItem()));
            for (var holder : recipes) {
                if (holder.value().matches(input, radius)) {
                    var output = holder.value().output();
                    cache.put(block, output);
                    return output;
                }
            }
            cache.put(block, null);
            return null;
        }
    }

    private static void spawnPoopParticle(
            ServerLevel level,
            double x,
            double y,
            double z,
            int radius,
            @Nullable ServerPlayer hiddenPlayer
    ) {
        int particleCount = radius * 30;
        double offset = radius * 0.5;
        double speed = 0.4 + level.getRandom().nextDouble() * 0.4;
        level.sendParticles(PoParticles.POOP_PARTICLE.get(), x, y, z, particleCount, offset, offset, offset, speed);

        ParticleOptions explosionParticle = radius <= 2
                ? ParticleTypes.EXPLOSION
                : ParticleTypes.EXPLOSION_EMITTER;
        if (hiddenPlayer == null) {
            level.sendParticles(explosionParticle, x, y, z, radius, offset, offset, offset, speed);
        } else {
            for (ServerPlayer player : level.players()) {
                if (player != hiddenPlayer) {
                    level.sendParticles(
                            player,
                            explosionParticle,
                            false,
                            false,
                            x,
                            y,
                            z,
                            radius,
                            offset,
                            offset,
                            offset,
                            speed
                    );
                }
            }
        }
    }
}
