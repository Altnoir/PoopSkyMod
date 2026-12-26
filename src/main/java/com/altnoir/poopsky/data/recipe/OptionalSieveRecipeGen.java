package com.altnoir.poopsky.data.recipe;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.init.PoBlocks;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.*;
import net.minecraft.advancements.criterion.ImpossibleTrigger;
import net.minecraft.advancements.criterion.InventoryChangeTrigger;
import net.minecraft.advancements.criterion.RecipeUnlockedTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.WithConditions;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class OptionalSieveRecipeGen implements DataProvider {
    private static final AdvancementHolder RECIPE_ROOT = Advancement.Builder.recipeAdvancement()
            .addCriterion("impossible", CriteriaTriggers.IMPOSSIBLE.createCriterion(new ImpossibleTrigger.TriggerInstance()))
            .build(Identifier.withDefaultNamespace("recipes/root"));
    private final PackOutput.PathProvider recipes;
    private final PackOutput.PathProvider advancements;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public OptionalSieveRecipeGen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
        advancements = output.createPathProvider(PackOutput.Target.DATA_PACK, "advancement");
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return registries.thenCompose(lookup -> CompletableFuture.allOf(
                sieve(cache, lookup, PoMods.FARMERSDELIGHT, "orgenic_compost_has_farmersdelight", "farmersdelight:organic_compost", 200,
                        new Drop("minecraft:dirt", 1, 1), new Drop("farmersdelight:tree_bark", 2, 0.5F), new Drop("farmersdelight:straw", 2, 0.5F)),
                sieve(cache, lookup, PoMods.FARMERSDELIGHT, "rich_soil_has_farmersdelight", "farmersdelight:rich_soil", 200,
                        new Drop("farmersdelight:onion", 1, 0.5F), new Drop("farmersdelight:tomato_seeds", 1, 0.5F),
                        new Drop("farmersdelight:cabbage_seeds", 1, 0.5F), new Drop("farmersdelight:rice", 1, 0.5F)),
                sieve(cache, lookup, PoMods.CREATE, "poop_block_has_create", "poopsky:poop_block", 200,
                        new Drop("minecraft:iron_nugget", 8, 1), new Drop("create:zinc_nugget", 8, 1),
                        new Drop("minecraft:iron_nugget", 8, 0.5F), new Drop("create:zinc_nugget", 8, 0.5F),
                        new Drop("minecraft:raw_iron", 1, 0.5F), new Drop("create:raw_zinc", 1, 0.5F)),
                sieve(cache, lookup, PoMods.CREATE, "raw_poop_block_has_create", "poopsky:raw_poop_block", 100,
                        new Drop("minecraft:copper_nugget", 8, 1), new Drop("minecraft:copper_nugget", 8, 0.75F),
                        new Drop("minecraft:raw_copper", 1, 0.5F), new Drop("minecraft:redstone", 2, 0.75F),
                        new Drop("minecraft:redstone", 1, 0.5F), new Drop("minecraft:amethyst_shard", 1, 0.25F))));
    }

    private CompletableFuture<?> sieve(CachedOutput cache, HolderLookup.Provider lookup, PoMods mod, String name,
                                        String input, int processingTime, Drop... drops) {
        Identifier recipeId = PoopSky.loc("sieve/" + name);
        var condition = new ModLoadedCondition(mod.id());
        var recipe = new JsonObject();
        recipe.add("neoforge:conditions", ICondition.LIST_CODEC.encodeStart(JsonOps.INSTANCE, List.of(condition)).getOrThrow());
        recipe.addProperty("type", "poopsky:sieve");
        recipe.addProperty("input", input);
        if (processingTime != 200) recipe.addProperty("processingTime", processingTime);
        var outputs = new JsonArray();
        for (Drop drop : drops) {
            var item = new JsonObject();
            item.addProperty("id", drop.item);
            if (drop.count != 1) item.addProperty("count", drop.count);
            var entry = new JsonObject();
            entry.add("item", item);
            entry.addProperty("chance", drop.chance);
            outputs.add(entry);
        }
        recipe.add("outputs", outputs);
        return CompletableFuture.allOf(DataProvider.saveStable(cache, recipe, recipes.json(recipeId)),
                saveUnlock(cache, lookup, advancements, mod, recipeId, "sieve", "sieve_stable", PoBlocks.SIEVE));
    }

    public static CompletableFuture<?> saveUnlock(CachedOutput cache, HolderLookup.Provider lookup,
                                                    PackOutput.PathProvider advancements, PoMods mod, Identifier recipeId,
                                                    String folder, String criterion, ItemLike item) {
        var recipe = ResourceKey.create(Registries.RECIPE, recipeId);
        String path = recipeId.getPath();
        if (!path.startsWith(folder + "/")) path = folder + "/" + path;
        var advancementId = Identifier.fromNamespaceAndPath(recipeId.getNamespace(), "recipes/" + path);
        var advancement = Advancement.Builder.recipeAdvancement()
                .parent(RECIPE_ROOT)
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipe))
                .addCriterion(criterion, InventoryChangeTrigger.TriggerInstance.hasItems(item))
                .requirements(AdvancementRequirements.Strategy.OR)
                .rewards(AdvancementRewards.Builder.recipe(recipe))
                .build(advancementId);
        return DataProvider.saveStable(cache, lookup, Advancement.CONDITIONAL_CODEC,
                Optional.of(new WithConditions<>(advancement.value(), new ModLoadedCondition(mod.id()))),
                advancements.json(advancementId));
    }

    @Override
    public String getName() {
        return "PoopSky optional sieve recipes";
    }

    private record Drop(String item, int count, float chance) {}
}
