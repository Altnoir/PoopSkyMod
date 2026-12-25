package com.altnoir.poopsky.content.recipe;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.criterion.RecipeUnlockedTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class AltarRecipeBuilder implements RecipeBuilder {
    private static final String RECIPE_TYPE = PoRecipes.ALTAR.folder();

    private final Ingredient input;
    private final Optional<ItemStackTemplate> result;
    private final List<Ingredient> pedestals = new ArrayList<>();
    private final Map<String, Criterion<?>> criteria = new LinkedHashMap<>();
    private Optional<FluidStackTemplate> fluid = Optional.empty();
    private int duration = 200;
    private String command = "";
    private String description = "";

    private AltarRecipeBuilder(Ingredient input, Optional<ItemStackTemplate> result) {
        this.input = input;
        this.result = result;
    }

    public static AltarRecipeBuilder altar(ItemLike input, ItemLike result) {
        return altar(Ingredient.of(input), result);
    }

    public static AltarRecipeBuilder altar(Ingredient input, ItemLike result) {
        return altar(input, result, 1);
    }

    public static AltarRecipeBuilder altar(Ingredient input, ItemLike result, int count) {
        return new AltarRecipeBuilder(input, Optional.of(new ItemStackTemplate(result.asItem(), count)));
    }

    public static AltarRecipeBuilder altar(ItemLike input) {
        return new AltarRecipeBuilder(Ingredient.of(input), Optional.empty());
    }

    public AltarRecipeBuilder pedestals(ItemLike... items) {
        for (ItemLike item : items) {
            pedestals.add(Ingredient.of(item));
        }
        return this;
    }

    public AltarRecipeBuilder pedestal(Ingredient ingredient) {
        pedestals.add(ingredient);
        return this;
    }

    public AltarRecipeBuilder pedestal(HolderGetter<Item> lookup, TagKey<Item> tag) {
        pedestals.add(Ingredient.of(lookup.getOrThrow(tag)));
        return this;
    }

    public AltarRecipeBuilder fluid(Fluid fluid, int amount) {
        this.fluid = Optional.of(new FluidStackTemplate(fluid, amount));
        return this;
    }

    public AltarRecipeBuilder duration(int duration) {
        this.duration = duration;
        return this;
    }

    public AltarRecipeBuilder command(String command) {
        this.command = command;
        return this;
    }

    public AltarRecipeBuilder description(String description) {
        this.description = description;
        return this;
    }

    @Override
    public @NotNull RecipeBuilder unlockedBy(String name, Criterion<?> criterion) {
        this.criteria.put(name, criterion);
        return this;
    }

    @Override
    public @NotNull RecipeBuilder group(@Nullable String group) {
        return this;
    }

    @Override
    public @NotNull ResourceKey<Recipe<?>> defaultId() {
        return ResourceKey.create(Registries.RECIPE, PoopSky.loc(RECIPE_TYPE + "/" + AbyssLib.getItemPath(result.map(template -> template.item().value()).orElse(Items.AIR))));
    }

    public void save(@NotNull RecipeOutput recipeOutput, @NotNull String id) {
        Identifier recipeId = PoopSky.loc(RECIPE_TYPE + "/" + id);
        save(recipeOutput, ResourceKey.create(Registries.RECIPE, recipeId));
    }

    @Override
    public void save(@NotNull RecipeOutput recipeOutput, @NotNull ResourceKey<Recipe<?>> id) {
        ensureValid(id.identifier());
        Advancement.Builder advancementBuilder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        criteria.forEach(advancementBuilder::addCriterion);

        AltarRecipe recipe = new AltarRecipe(input, List.copyOf(pedestals), fluid, duration, result, command, description);
        recipeOutput.accept(id, recipe, advancementBuilder.build(id.identifier().withPrefix("recipes/")));
    }

    private void ensureValid(Identifier id) {
        if (pedestals.isEmpty() || pedestals.size() > 8) {
            throw new IllegalStateException("Altar recipe must have 1 to 8 pedestals: " + id);
        }
        if (duration <= 0) {
            throw new IllegalStateException("Altar recipe duration must be positive: " + id);
        }
        if (result.isEmpty() && command.isBlank()) {
            throw new IllegalStateException("Altar recipe has no result or command: " + id);
        }
    }
}
