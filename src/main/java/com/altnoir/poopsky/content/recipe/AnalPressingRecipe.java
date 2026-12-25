package com.altnoir.poopsky.content.recipe;

import com.altnoir.poopsky.impl.PoAdvancements;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.p.HardToiletBlock;
import com.altnoir.poopsky.init.PoRecipes;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.function.Predicate;

public record AnalPressingRecipe(Ingredient input, Conversion conversion) implements Recipe<SingleRecipeInput> {
    public AnalPressingRecipe(Ingredient input, Block output, Block replaceTarget, int radius) {
        this(input, new BlockConversion(output, replaceTarget, radius));
    }

    @Nullable
    public static AnalPressingRecipe find(Level level, ItemStack material, BlockState target) {
        var input = new SingleRecipeInput(material);
        return level.getRecipeManager().getAllRecipesFor(PoRecipes.ANAL_PRESSING.type().get()).stream()
                .filter(holder -> holder.value().matchesTarget(target) && holder.value().matches(input, level))
                .min(Comparator.comparing(RecipeHolder::id))
                .map(RecipeHolder::value)
                .orElse(null);
    }

    private boolean matchesTarget(BlockState state) {
        return conversion instanceof BlockConversion blocks
                ? state.is(blocks.replaceTarget()) : state.getBlock() instanceof HardToiletBlock;
    }

    @Override
    public ItemStack assemble(SingleRecipeInput recipeInput, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return conversion instanceof BlockConversion blocks ? new ItemStack(blocks.output()) : ItemStack.EMPTY;
    }

    public boolean applyConversion(Level level, Player player, BlockPos centerPos, Direction.Axis normal, Predicate<BlockPos> canReplace) {
        if (conversion == Structure.HARD_TOILET) {
            if (!(level instanceof ServerLevel server) || !ToiletPortal.activate(server, centerPos, canReplace)) return false;
            PoAdvancements.TOILET_PORTAL.award(player);
            return true;
        }
        BlockConversion blocks = (BlockConversion) conversion;
        boolean changed = false;
        var result = blocks.output().defaultBlockState();
        int radius = blocks.radius();
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                BlockPos targetPos = switch (normal) {
                    case X -> centerPos.offset(0, u, v);
                    case Y -> centerPos.offset(u, 0, v);
                    case Z -> centerPos.offset(u, v, 0);
                };
                if (level.isInWorldBounds(targetPos) && level.hasChunkAt(targetPos)
                        && level.getBlockState(targetPos).is(blocks.replaceTarget()) && canReplace.test(targetPos)) {
                    changed |= level.setBlockAndUpdate(targetPos, result);
                }
            }
        }
        return changed;
    }

    @Override
    public boolean matches(SingleRecipeInput recipeInput, Level level) {
        return input.test(recipeInput.item());
    }

    public enum Structure implements Conversion {
        HARD_TOILET
    }

    public sealed interface Conversion permits BlockConversion, Structure {}

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public RecipeType<AnalPressingRecipe> getType() {
        return PoRecipes.ANAL_PRESSING.type().get();
    }

    @Override
    public RecipeSerializer<AnalPressingRecipe> getSerializer() {
        return PoRecipes.ANAL_PRESSING.serializer().get();
    }

    public record BlockConversion(Block output, Block replaceTarget, int radius) implements Conversion {}

    public static class Serializer implements RecipeSerializer<AnalPressingRecipe> {

        public static final MapCodec<AnalPressingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(AnalPressingRecipe::input),
                        conversionCodec().forGetter(AnalPressingRecipe::conversion)
                ).apply(instance, AnalPressingRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, AnalPressingRecipe> STREAM_CODEC =
                ByteBufCodecs.fromCodecWithRegistriesTrusted(CODEC.codec());

        private static MapCodec<Conversion> conversionCodec() {
            MapCodec<BlockConversion> blockCodec = RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("output").forGetter(BlockConversion::output),
                            BuiltInRegistries.BLOCK.byNameCodec().optionalFieldOf("replace_target", Blocks.STONE).forGetter(BlockConversion::replaceTarget),
                            Codec.INT.optionalFieldOf("radius", 1).forGetter(BlockConversion::radius)
                    ).apply(instance, BlockConversion::new));
            // 普通冲压保留原方块 ID 格式，结构目标与结果必须成对出现。
            MapCodec<Structure> portalCodec = Codec.mapPair(
                    portalType("hard_toilet").fieldOf("replace_target"),
                    portalType("toilet_end_portal").fieldOf("output")
            ).xmap(Pair::getFirst, type -> Pair.of(type, type));
            return Codec.mapEither(blockCodec, portalCodec)
                    .xmap(either -> either.map(blocks -> blocks, structure -> structure),
                            conversion -> conversion instanceof BlockConversion blocks ? Either.left(blocks) : Either.right((Structure) conversion));
        }

        private static Codec<Structure> portalType(String id) {
            return Codec.stringResolver(type -> id, name -> id.equals(name) ? Structure.HARD_TOILET : null)
                    .fieldOf("type").codec();
        }

        @Override
        public MapCodec<AnalPressingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AnalPressingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
