package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.recipe.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class PoRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, PoopSky.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE, PoopSky.MOD_ID);

    public static final RecipeEntry<SieveRecipe.Serializer, SieveRecipe> SIEVE = register("sieve", SieveRecipe.Serializer::new);
    public static final RecipeEntry<FlyBarrelRecipe.Serializer, FlyBarrelRecipe> FLY_BARREL = register("fly_barrel", FlyBarrelRecipe.Serializer::new);
    public static final RecipeEntry<BreedingChestRecipe.Serializer, BreedingChestRecipe> BREEDING_CHEST = register("breeding_chest", BreedingChestRecipe.Serializer::new);
    public static final RecipeEntry<POPExplosionRecipe.Serializer, POPExplosionRecipe> POP_EXPLOSION = register("pop_explosion", POPExplosionRecipe.Serializer::new);
    public static final RecipeEntry<AnalPressingRecipe.Serializer, AnalPressingRecipe> ANAL_PRESSING = register("anal_pressing", AnalPressingRecipe.Serializer::new);
    public static final RecipeEntry<CompooperRecipe.Serializer, CompooperRecipe> COMPOOPER = register("compooper", CompooperRecipe.Serializer::new);
    public static final RecipeEntry<CobblestonerRecipe.Serializer, CobblestonerRecipe> COBBLESTONER = register("cobblestoner", CobblestonerRecipe.Serializer::new);
    public static final RecipeEntry<AltarRecipe.Serializer, AltarRecipe> ALTAR = register("ominous_altar", AltarRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ToiletShapedRecipe>> TOILET_SHAPED_SERIALIZER =
            registerSerializer("toilet_shaped", () -> ToiletShapedRecipe.SERIALIZER);

    private static <S extends RecipeSerializer<?>, R extends Recipe<?>> RecipeEntry<S, R> register(String name, Supplier<S> serializerSupplier) {
        DeferredHolder<RecipeSerializer<?>, S> serializer = registerSerializer(name, serializerSupplier);
        DeferredHolder<RecipeType<?>, RecipeType<R>> type = TYPES.register(name, () -> RecipeType.simple(PoopSky.loc(name)));
        return new RecipeEntry<>(serializer, type, name);
    }

    private static <S extends RecipeSerializer<?>> DeferredHolder<RecipeSerializer<?>, S> registerSerializer(String name, Supplier<S> serializerSupplier) {
        return SERIALIZERS.register(name, serializerSupplier);
    }

    public record RecipeEntry<S extends RecipeSerializer<?>, R extends Recipe<?>>(
            DeferredHolder<RecipeSerializer<?>, S> serializer,
            DeferredHolder<RecipeType<?>, RecipeType<R>> type,
            String folder) {
    }

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
        TYPES.register(eventBus);
    }
}
