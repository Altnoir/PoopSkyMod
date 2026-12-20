package com.altnoir.poopsky.compat.farmersdelight;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.abysslib.reginth.providers.ReginthRecipeProvider;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import vectorwing.farmersdelight.client.recipebook.CookingPotRecipeBookTab;
import vectorwing.farmersdelight.common.registry.ModItems;
import vectorwing.farmersdelight.common.tag.CommonTags;
import vectorwing.farmersdelight.data.builder.CookingPotRecipeBuilder;
import vectorwing.farmersdelight.data.builder.CuttingBoardRecipeBuilder;

public class FarmersDelightRecipeGen {

    public static void buildRecipes(RecipeOutput output) {
        CookingPotRecipeBuilder.cookingPotRecipe(PoItems.POOP_VEGETABLE_STICKS.get(), 1, 100, 0.35F)
                .addIngredient(CommonTags.Items.CROPS_CABBAGE)
                .addIngredient(PoItems.POOP.get())
                .setRecipeBookTab(CookingPotRecipeBookTab.MEALS)
                .unlockedBy(getItemName(PoItems.POOP.get()), has(PoItems.POOP.get()))
                .save(output, loc("cooking/poop_vegetable_sticks"));

        CookingPotRecipeBuilder.cookingPotRecipe(PoItems.POOP_SOUP.get(), 1, 200, 1.0F, Items.BOWL)
                .addIngredient(PoItems.POOP.get())
                .addIngredient(PoTags.Items.MAGGOTS)
                .addIngredient(PoItems.URINE_BOTTLE.get())
                .setRecipeBookTab(CookingPotRecipeBookTab.MEALS)
                .unlockedBy(getItemName(PoItems.POOP.get()), has(PoItems.POOP.get()))
                .save(output, loc("cooking/poop_soup"));

        CookingPotRecipeBuilder.cookingPotRecipe(PoItems.POOP_DUMPLINGS.get(), 1, 80, 0.35F)
                .addIngredient(ItemTags.LEAVES)
                .addIngredient(PoItems.POOP_BALL.get())
                .setRecipeBookTab(CookingPotRecipeBookTab.MEALS)
                .unlockedBy("has_poop_ball", has(PoItems.POOP_BALL.get()))
                .save(output, loc("cooking/poop_dumplings"));

        CuttingBoardRecipeBuilder.cuttingRecipe(
                        Ingredient.of(PoItems.POOBURGER_MEAT.get()),
                        Ingredient.of(CommonTags.Items.TOOLS_KNIFE),
                        PoItems.POOP_PASTA.get(), 2)
                .unlockedBy(getItemName(PoItems.POOBURGER_MEAT.get()), has(PoItems.POOBURGER_MEAT.get()))
                .save(output, loc("cutting/poop_pasta"));

        CuttingBoardRecipeBuilder.cuttingRecipe(
                        Ingredient.of(PoItems.POP_TNT_MINECART.get()),
                        Ingredient.of(ItemTags.HOES),
                        Items.MINECART, 1)
                .addResult(PoBlocks.POP)
                .unlockedBy(getItemName(PoItems.POP_TNT_MINECART.get()), has(PoItems.POP_TNT_MINECART.get()))
                .save(output, loc("cutting/poop_tnt_minecart"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ModItems.ORGANIC_COMPOST.get())
                .requires(ItemTags.DIRT)
                .requires(PoItems.POOP.get())
                .requires(PoItems.POOP.get())
                .requires(PoItems.POOP.get())
                .requires(PoItems.POOP.get())
                .unlockedBy(getItemName(PoItems.POOP.get()), has(PoItems.POOP.get()))
                .save(output, loc("organic_compost_from_poop"));
    }

    public static String getItemName(ItemLike itemLike) {
        return ReginthRecipeProvider.getItemName(itemLike);
    }

    private static Criterion<InventoryChangeTrigger.TriggerInstance> has(ItemLike itemLike) {
        return ReginthRecipeProvider.has(itemLike);
    }

    public static ResourceLocation loc(String path) {
        return AbyssLib.modloc(PoMods.FARMERSDELIGHT.id(), path);
    }
}
