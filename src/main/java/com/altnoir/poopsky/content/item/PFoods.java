package com.altnoir.poopsky.content.item;

import com.altnoir.poopsky.init.PoEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Items;

public class PFoods {
    public static final FoodProperties SCALE_PELLET = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.2F)
            .alwaysEdible()
            .build();

    public static final FoodProperties POOP = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.2F)
            .effect(() -> new MobEffectInstance(MobEffects.POISON, 100), 0.1F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 300), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .build();
    public static final FoodProperties GOLDEN_POOP = new FoodProperties.Builder()
            .nutrition(4)
            .saturationModifier(1.2F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 300), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200), 1.0F)
            .build();

    public static final FoodProperties MAGGOTS_SEEDS = new FoodProperties.Builder()
            .nutrition(1).saturationModifier(0.4F).fast()
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .build();
    public static final FoodProperties ROUNDWORM = new FoodProperties.Builder()
            .nutrition(1).saturationModifier(0.8F).fast()
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .build();
    public static final FoodProperties BAKED_MAGGOTS = new FoodProperties.Builder()
            .nutrition(1).saturationModifier(0.8F).fast().build();
    public static final FoodProperties SLUG = new FoodProperties.Builder()
            .nutrition(1).saturationModifier(0.4F).fast()
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .build();
    public static final FoodProperties SAPLING_BALL = new FoodProperties.Builder()
            .nutrition(2)
            .saturationModifier(0.2F)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 300), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .build();

    public static final FoodProperties POOP_BREAD = new FoodProperties.Builder()
            .nutrition(6).saturationModifier(0.4F)
            .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 1800, 1), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.POISON, 100), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties POOP_DUMPLINGS = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.6F)
            .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 1800), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.POISON, 100), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();
    public static final FoodProperties POOP_MOONCAKE = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();
    public static final FoodProperties CHILI_POOP_MOONCAKE = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2400), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();
    public static final FoodProperties GOLDEN_POOP_MOONCAKE = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties POOP_SOUP = new FoodProperties.Builder()
            .nutrition(6).saturationModifier(0.6F)
            .usingConvertsTo(Items.BOWL)
            .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.GLOWING, 2400), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties POOP_VEGETABLE_STICKS = new FoodProperties.Builder()
            .nutrition(5).saturationModifier(0.2F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties POOBURGER_MEAT = new FoodProperties.Builder()
            .nutrition(3).saturationModifier(0.4F)
            .effect(() -> new MobEffectInstance(MobEffects.POISON, 200), 0.1F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 1200), 0.75F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 40), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 120), 1.0F)
            .build();

    public static final FoodProperties POOBURGER = burger().build();
    public static final FoodProperties CHILI_POOBURGER = burger()
            .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2400), 1.0F)
            .build();
    public static final FoodProperties GOLDEN_POOBURGER = burger()
            .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, 1), 1.0F)
            .build();
    public static final FoodProperties WITHER_POOBURGER = burger()
            .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400), 1.0F)
            .build();

    private static FoodProperties.Builder burger() {
        return new FoodProperties.Builder()
                .nutrition(8).saturationModifier(0.8F)
                .effect(() -> new MobEffectInstance(PoEffects.SEEDBED_CURSE, 3600), 1.0F)
                .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400), 1.0F)
                .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 1200, 1), 0.5F)
                .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 40), 1.0F)
                .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 120), 1.0F);
    }

    public static final FoodProperties POOPSICLE = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.6F)
            .effect(() -> new MobEffectInstance(PoEffects.SEEDBED_CURSE, 3600), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 1200, 1), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 40), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 120), 1.0F)
            .build();

    public static final FoodProperties POOP_PASTA = new FoodProperties.Builder()
            .nutrition(2).saturationModifier(0.4F)
            .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 200), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 600), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.CONFUSION, 200), 0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties POODDING = new FoodProperties.Builder()
            .nutrition(3).saturationModifier(0.5F)
            .effect(() -> new MobEffectInstance(MobEffects.BLINDNESS, 20), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.DARKNESS, 60), 1.0F)
            .build();

    public static final FoodProperties DRAGON_BREATH_CHILI = new FoodProperties.Builder()
            .nutrition(2).saturationModifier(0.1F).alwaysEdible()
            .effect(() -> new MobEffectInstance(PoEffects.INTESTINAL_SPASM, 9600), 1.0F)
            .effect(() -> new MobEffectInstance(MobEffects.GLOWING, 200), 1.0F)
            .build();
    public static final FoodProperties KING_OF_DRAGON_FRUIT = new FoodProperties.Builder()
            .nutrition(4).saturationModifier(0.3F).fast().alwaysEdible().build();
    public static final FoodProperties FASTING_PILL = new FoodProperties.Builder()
            .nutrition(0)
            .saturationModifier(0.0F)
            .alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.SATURATION, 24000), 1.0F)
            .build();

    public static final FoodProperties URINE_BOTTLE = new FoodProperties.Builder().build();
}
