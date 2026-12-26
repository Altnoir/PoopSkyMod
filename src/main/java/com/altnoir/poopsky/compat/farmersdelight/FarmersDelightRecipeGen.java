package com.altnoir.poopsky.compat.farmersdelight;

import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.data.recipe.OptionalSieveRecipeGen;
import com.altnoir.poopsky.init.PoItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class FarmersDelightRecipeGen implements DataProvider {
    private final PackOutput.PathProvider output;

    private final PackOutput.PathProvider advancements;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public FarmersDelightRecipeGen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.advancements = output.createPathProvider(PackOutput.Target.DATA_PACK, "advancement");
        this.registries = registries;
        this.output = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public String getName() {
        return "PoopSky Farmer's Delight recipes";
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        var recipes = Map.of(
                "cooking/poop_vegetable_sticks", cooking("poopsky:poop_vegetable_sticks", 100, 0.35F, false,
                        "#c:crops/cabbage", "poopsky:poop"),
                "cooking/poop_soup", cooking("poopsky:poop_soup", 200, 1.0F, true,
                        "poopsky:poop", "#poopsky:maggots", "poopsky:urine_bottle"),
                "cooking/poop_dumplings", cooking("poopsky:poop_dumplings", 80, 0.35F, false,
                        "#minecraft:leaves", "poopsky:poop_ball"),
                "cutting/poop_pasta", cutting("poopsky:pooburger_meat", "#c:tools/knife",
                        stack("poopsky:poop_pasta", 2)),
                "cutting/poop_tnt_minecart", cutting("poopsky:pop_tnt_minecart", "#minecraft:hoes",
                        stack("minecraft:minecart", 1), stack("poopsky:poop_tnt", 1)),
                "organic_compost_from_poop", organicCompost());
        var recipeFiles = CompletableFuture.allOf(recipes.entrySet().stream().map(entry ->
                DataProvider.saveStable(cache, entry.getValue(),
                        output.json(Identifier.fromNamespaceAndPath(PoMods.FARMERSDELIGHT.id(), entry.getKey()))))
                .toArray(CompletableFuture[]::new));
        var unlocks = registries.thenCompose(lookup -> CompletableFuture.allOf(
                OptionalSieveRecipeGen.saveUnlock(cache, lookup, advancements, PoMods.FARMERSDELIGHT,
                        PoMods.FARMERSDELIGHT.rl("organic_compost_from_poop"), "building_blocks", "poop", PoItems.POOP),
                OptionalSieveRecipeGen.saveUnlock(cache, lookup, advancements, PoMods.FARMERSDELIGHT,
                        PoMods.FARMERSDELIGHT.rl("cooking/poop_soup"), "cooking", "poop", PoItems.POOP),
                OptionalSieveRecipeGen.saveUnlock(cache, lookup, advancements, PoMods.FARMERSDELIGHT,
                        PoMods.FARMERSDELIGHT.rl("cooking/poop_vegetable_sticks"), "cooking", "poop", PoItems.POOP),
                OptionalSieveRecipeGen.saveUnlock(cache, lookup, advancements, PoMods.FARMERSDELIGHT,
                        PoMods.FARMERSDELIGHT.rl("cooking/poop_dumplings"), "cooking", "has_poop_ball", PoItems.POOP_BALL)));
        return CompletableFuture.allOf(recipeFiles, unlocks);
    }

    private static JsonObject cooking(String result, int time, float experience, boolean bowl, String... ingredients) {
        var recipe = recipe("farmersdelight:cooking", ingredients);
        recipe.addProperty("cookingtime", time);
        recipe.addProperty("experience", experience);
        recipe.addProperty("recipe_book_tab", "meals");
        if (bowl) recipe.add("container", stack("minecraft:bowl", 1));
        recipe.add("result", stack(result, 1));
        return recipe;
    }

    private static JsonObject cutting(String ingredient, String tool, JsonObject... results) {
        var recipe = recipe("farmersdelight:cutting", ingredient);
        recipe.addProperty("tool", tool);
        var output = new JsonArray();
        for (var result : results) {
            var entry = new JsonObject();
            entry.add("item", result);
            output.add(entry);
        }
        recipe.add("result", output);
        return recipe;
    }

    private static JsonObject organicCompost() {
        var recipe = recipe("minecraft:crafting_shapeless", "#minecraft:dirt", "poopsky:poop", "poopsky:poop",
                "poopsky:poop", "poopsky:poop");
        recipe.addProperty("category", "building");
        recipe.add("result", stack("farmersdelight:organic_compost", 1));
        return recipe;
    }

    private static JsonObject recipe(String type, String... ingredients) {
        var recipe = new JsonObject();
        var condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", PoMods.FARMERSDELIGHT.id());
        var conditions = new JsonArray();
        conditions.add(condition);
        recipe.add("neoforge:conditions", conditions);
        recipe.addProperty("type", type);
        var inputs = new JsonArray();
        Arrays.stream(ingredients).forEach(inputs::add);
        recipe.add("ingredients", inputs);
        return recipe;
    }

    private static JsonObject stack(String id, int count) {
        var stack = new JsonObject();
        stack.addProperty("id", id);
        if (count != 1) stack.addProperty("count", count);
        return stack;
    }
}
