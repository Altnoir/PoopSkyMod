package com.altnoir.poopsky.content.recipe;

import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.*;

public class PFlyRecipes {
    public record JeiMutationRecipe(FlyType.Type parent1, FlyType.Type parent2, FlyType.Type result, float chance) {}

    public static ItemStack getProduct(Level level, FlyType.Type type) {
        return getBarrelRecipe(level, type).map(FlyBarrelRecipe::resultStack).orElse(ItemStack.EMPTY);
    }

    public static Optional<FlyBarrelRecipe> getBarrelRecipe(Level level, FlyType.Type type) {
        if (level == null) return Optional.empty();
        var entries = index(level).barrels.get(type.id());
        return entries == null ? Optional.empty() : Optional.of(entries.getFirst().holder().value());
    }

    public static Optional<RecipeHolder<FlyBarrelRecipe>> getBarrelRecipe(Level level, FlyType.Type type, FluidStack fluid) {
        if (level == null || fluid.isEmpty()) return Optional.empty();
        var entries = index(level).barrels.get(type.id());
        if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
                BarrelEntry entry = entries.get(i);
                if (fluid.getFluid().isSame(entry.fluid())) return Optional.of(entry.holder());
            }
        }
        return Optional.empty();
    }

    private static final BreedingMatch NO_MATCH = new BreedingMatch(0, null);
    private static final BreedingMatch COPY_WITH_POOP = new BreedingMatch(1, null);
    private static final BreedingMatch COPY_WITH_SHIT = new BreedingMatch(2, null);
    private static final BreedingMatch COPY_WITH_FECES = new BreedingMatch(3, null);

    public static BreedingMatch findBreedingMatch(Level level, FlyType.Type parent1, FlyType.Type parent2, int materialLevel) {
        var partners = index(level).breeding.get(parent1.id());
        var grades = partners == null ? null : partners.get(parent2.id());
        // A known pair must still satisfy its mutation recipe's material tier.
        if (grades != null) return grades.getOrDefault(materialLevel, NO_MATCH);
        return switch (materialLevel) {
            case 1 -> COPY_WITH_POOP;
            case 2 -> COPY_WITH_SHIT;
            case 3 -> COPY_WITH_FECES;
            default -> NO_MATCH;
        };
    }
    private static volatile Index serverIndex;
    private static volatile Index clientIndex;

    private static Index index(Level level) {
        RecipeManager recipes = level.getRecipeManager();
        // 1.21.1 replaces the immutable byName map on reload, including replaceRecipes on the same manager.
        var snapshot = recipes.getRecipes();
        Index cached = level.isClientSide ? clientIndex : serverIndex;
        if (cached != null && cached.snapshot.get() == snapshot) return cached;
        Index next = new Index(recipes, snapshot);
        if (level.isClientSide) clientIndex = next;
        else serverIndex = next;
        return next;
    }

    private record BarrelEntry(RecipeHolder<FlyBarrelRecipe> holder, Fluid fluid) {}

    private static final class Index {
        private final WeakReference<Object> snapshot;
        private final Map<String, List<BarrelEntry>> barrels = new HashMap<>();
        private final Map<String, Map<String, Map<Integer, BreedingMatch>>> breeding = new HashMap<>();

        private Index(RecipeManager recipes, Object snapshot) {
            this.snapshot = new WeakReference<>(snapshot);
            for (var holder : recipes.getAllRecipesFor(PoRecipes.FLY_BARREL.type().get())) {
                FlyBarrelRecipe recipe = holder.value();
                barrels.computeIfAbsent(recipe.flyTypeId(), ignored -> new ArrayList<>())
                        .add(new BarrelEntry(holder, recipe.fluidInputs().toStack().getFluid()));
            }
            for (var holder : recipes.getAllRecipesFor(PoRecipes.BREEDING_CHEST.type().get())) {
                BreedingChestRecipe recipe = holder.value();
                addPair(recipe.parent1(), recipe.parent2(), recipe);
                addPair(recipe.parent2(), recipe.parent1(), recipe);
            }
        }

        private void addPair(String first, String second, BreedingChestRecipe recipe) {
            breeding.computeIfAbsent(first, ignored -> new HashMap<>())
                    .computeIfAbsent(second, ignored -> new HashMap<>())
                    .putIfAbsent(recipe.level(), new BreedingMatch(1, recipe));
        }
    }

    public record BreedingMatch(int offspringPerFood, @Nullable BreedingChestRecipe recipe) {
        public boolean canBreed() {
            return offspringPerFood > 0;
        }

        public FlyType.Type roll(Level level, FlyType.Type parent1, FlyType.Type parent2) {
            if (recipe != null && level.random.nextFloat() < recipe.chance()) {
                return FlyType.byId(recipe.result());
            }
            return level.random.nextBoolean() ? parent1 : parent2;
        }
    }
}
