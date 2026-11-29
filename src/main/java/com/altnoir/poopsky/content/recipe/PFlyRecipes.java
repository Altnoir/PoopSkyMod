package com.altnoir.poopsky.content.recipe;

import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class PFlyRecipes {
    public record JeiMutationRecipe(FlyType.Type parent1, FlyType.Type parent2, FlyType.Type result, float chance) {}

    public static ItemStack getProduct(Level level, FlyType.Type type) {
        return getBarrelRecipe(level, type).map(FlyBarrelRecipe::resultStack).orElse(ItemStack.EMPTY);
    }

    public static Optional<FlyBarrelRecipe> getBarrelRecipe(Level level, FlyType.Type type) {
        if (level == null) return Optional.empty();
        return level.getRecipeManager()
                .getAllRecipesFor(PoRecipes.FLY_BARREL.type().get())
                .stream()
                .filter(holder -> holder.value().matches(type.id()))
                .findFirst()
                .map(RecipeHolder::value);
    }

    public static Optional<RecipeHolder<FlyBarrelRecipe>> getBarrelRecipe(Level level, FlyType.Type type, FluidStack fluid) {
        if (level == null || fluid.isEmpty()) return Optional.empty();
        return level.getRecipeManager().getAllRecipesFor(PoRecipes.FLY_BARREL.type().get()).stream()
                .filter(holder -> holder.value().matches(type.id()))
                .filter(holder -> fluid.getFluid().isSame(holder.value().fluidInputs().toStack().getFluid()))
                .findFirst();
    }

    public static BreedingMatch findBreedingMatch(Level level, FlyType.Type parent1, FlyType.Type parent2, int materialLevel) {
        List<RecipeHolder<BreedingChestRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(PoRecipes.BREEDING_CHEST.type().get());

        boolean hasRecipeForParents = false;
        for (var holder : recipes) {
            BreedingChestRecipe recipe = holder.value();
            if (recipe.matches(parent1.id(), parent2.id())) {
                if (recipe.level() == materialLevel) return new BreedingMatch(true, recipe);
                hasRecipeForParents = true;
            }
        }
        return new BreedingMatch(!hasRecipeForParents && materialLevel == 1, null);
    }

    public record BreedingMatch(boolean canBreed, @Nullable BreedingChestRecipe recipe) {
        public FlyType.Type roll(Level level, FlyType.Type parent1, FlyType.Type parent2) {
            if (recipe != null && level.random.nextFloat() < recipe.chance()) {
                return FlyType.byId(recipe.result());
            }
            return level.random.nextBoolean() ? parent1 : parent2;
        }
    }
}
