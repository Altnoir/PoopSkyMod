package com.altnoir.poopsky.content.recipe;

import com.altnoir.poopsky.init.PoRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;

import java.util.List;
import java.util.Optional;

public record AltarRecipe(Ingredient input, List<Ingredient> pedestals, Optional<FluidStackTemplate> fluidTemplate,
                          int duration, Optional<ItemStackTemplate> resultTemplate, String command,
                          String description) implements Recipe<AltarRecipe.Input> {
    public AltarRecipe {
        pedestals = List.copyOf(pedestals);
        if (pedestals.isEmpty() || pedestals.size() > 8 || duration <= 0
                || (resultTemplate.isEmpty() && command.isBlank())) {
            throw new IllegalArgumentException("Invalid altar recipe");
        }
    }

    public FluidStack fluid() {
        return fluidTemplate.map(FluidStackTemplate::create).orElse(FluidStack.EMPTY);
    }

    public boolean requiresFluid() {
        return fluidTemplate.isPresent();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean matches(Input input, Level level) {
        if (!this.input.test(input.center()) || input.items().size() != pedestals.size()) {
            return false;
        }
        return matchIngredients(input.items(), 0, 0);
    }

    private boolean matchIngredients(List<ItemStack> items, int ingredientIndex, int used) {
        if (ingredientIndex == pedestals.size()) {
            return true;
        }
        Ingredient ingredient = pedestals.get(ingredientIndex);
        for (int i = 0; i < items.size(); i++) {
            if ((used & (1 << i)) == 0 && ingredient.test(items.get(i))
                    && matchIngredients(items, ingredientIndex + 1, used | (1 << i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack assemble(Input input) {
        return result();
    }

    public ItemStack result() {
        return resultTemplate.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    public ItemStack getResultItem() {
        return result();
    }

    @Override
    public RecipeSerializer<AltarRecipe> getSerializer() {
        return PoRecipes.ALTAR.serializer().get();
    }

    @Override
    public RecipeType<AltarRecipe> getType() {
        return PoRecipes.ALTAR.type().get();
    }

    public record Input(ItemStack center, List<ItemStack> items) implements RecipeInput {
        public Input {
            items = List.copyOf(items);
        }

        @Override
        public ItemStack getItem(int index) {
            return index == 0 ? center : items.get(index - 1);
        }

        @Override
        public int size() {
            return items.size() + 1;
        }
    }

    public static final RecipeSerializer<AltarRecipe> SERIALIZER =
            new RecipeSerializer<>(Serializer.CODEC, Serializer.STREAM_CODEC);

    private static final class Serializer {
        private static final MapCodec<AltarRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.fieldOf("input").forGetter(AltarRecipe::input),
                Ingredient.CODEC.listOf(1, 8).fieldOf("pedestals").forGetter(AltarRecipe::pedestals),
                FluidStackTemplate.CODEC.optionalFieldOf("fluid").forGetter(AltarRecipe::fluidTemplate),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("duration", 200).forGetter(AltarRecipe::duration),
                ItemStackTemplate.CODEC.optionalFieldOf("result").forGetter(AltarRecipe::resultTemplate),
                Codec.STRING.optionalFieldOf("command", "").forGetter(AltarRecipe::command),
                Codec.STRING.optionalFieldOf("description", "").forGetter(AltarRecipe::description)
        ).apply(instance, AltarRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, AltarRecipe> STREAM_CODEC =
                ByteBufCodecs.fromCodecWithRegistriesTrusted(CODEC.codec());

    }
}
