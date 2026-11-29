package com.altnoir.poopsky.compat.jei;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.compat.jei.create.FanDigestingCategory;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.recipe.ToiletShapedRecipe;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoComponents;
import com.altnoir.poopsky.init.PoItems;
import com.altnoir.poopsky.init.PoRecipes;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class PSJEIPlugin implements IModPlugin {
    private static final ResourceLocation PS_JEI_TEXTURE = PoopSky.loc("textures/gui/jei/enr_jei.png");
    private final List<CreateRecipeCategory<?>> createCategories = new ArrayList<>();

    @Override
    public ResourceLocation getPluginUid() {
        return PoopSky.loc("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var helper = registration.getJeiHelpers().getGuiHelper();
        var arrow = helper.createDrawable(PS_JEI_TEXTURE, 0, 18, 22, 15);
        var arrow2 = helper.createDrawable(PS_JEI_TEXTURE, 0, 33, 22, 15);
        var plus = helper.createDrawable(PS_JEI_TEXTURE, 22, 18, 13, 13);
        var commandIcon = helper.createDrawable(PS_JEI_TEXTURE, 35, 18, 15, 15);

        registration.addRecipeCategories(
                new CompooperRecipeCategory(registration.getJeiHelpers(), arrow),
                new SieveRecipeCategory(registration.getJeiHelpers(), arrow),
                new FlyBarrelRecipeCategory(registration.getJeiHelpers(), arrow),
                new BreedingChestRecipeCategory(registration.getJeiHelpers(), arrow),
                new POPExplosionRecipeCategory(registration.getJeiHelpers(), arrow, arrow2),
                new AnalPressingRecipeCategory(registration.getJeiHelpers(), arrow, plus),
                new IgneousExtruderRecipeCategory(registration.getJeiHelpers(), arrow, plus),
                new AltarRecipeCategory(registration.getJeiHelpers(), arrow, commandIcon),
                new LiquidInteractionRecipeCategory(registration.getJeiHelpers(), arrow, plus),
                new ArcadeLootRecipeCategory(registration.getJeiHelpers()));

        if (PoMods.CREATE.isLoaded()) {
            createCategories.clear();
            createCategories.add(FanDigestingCategory.create());
            registration.addRecipeCategories(createCategories.toArray(IRecipeCategory[]::new));
        }
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(PoItems.FLY.get(), new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack itemStack, UidContext context) {
                return itemStack.get(PoComponents.FLY_TYPE.get());
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack itemStack, UidContext context) {
                String flyType = itemStack.get(PoComponents.FLY_TYPE.get());
                return flyType != null ? flyType : "";
            }
        });

        ISubtypeInterpreter<ItemStack> toiletSubtypeInterpreter = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack itemStack, UidContext context) {
                ToiletType toiletType = itemStack.get(PoComponents.TOILET_TYPE.get());
                return toiletType != null ? toiletType.id() : null;
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack itemStack, UidContext context) {
                ToiletType toiletType = itemStack.get(PoComponents.TOILET_TYPE.get());
                return toiletType != null ? toiletType.id() : "";
            }
        };
        registration.registerSubtypeInterpreter(PoBlocks.WOODEN_TOILET.asItem(), toiletSubtypeInterpreter);
        registration.registerSubtypeInterpreter(PoBlocks.HARD_TOILET.asItem(), toiletSubtypeInterpreter);
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addExtension(ToiletShapedRecipe.class, new ToiletCraftingExtension());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Level level = Minecraft.getInstance().level;
        RecipeManager recipeManager = level.getRecipeManager();

        // Load other recipes
        registration.addRecipes(CompooperRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.COMPOOPER.type().get()));
        registration.addRecipes(SieveRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.SIEVE.type().get()));
        registration.addRecipes(POPExplosionRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.POP_EXPLOSION.type().get()));
        registration.addRecipes(AnalPressingRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.ANAL_PRESSING.type().get()));
        registration.addRecipes(IgneousExtruderRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.IGNEOUS_EXTRUDER.type().get()));
        registration.addRecipes(AltarRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.ALTAR.type().get()));
        registration.addRecipes(FlyBarrelRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.FLY_BARREL.type().get()));
        registration.addRecipes(BreedingChestRecipeCategory.TYPE, recipeManager.getAllRecipesFor(PoRecipes.BREEDING_CHEST.type().get()));

        registration.addRecipes(LiquidInteractionRecipeCategory.TYPE, LiquidInteractionRecipes.all());
        registration.addRecipes(ArcadeLootRecipeCategory.TYPE, ArcadeLootRecipes.all());

        PSJEIInfo.register(registration);

        if (PoMods.CREATE.isLoaded()) {
            createCategories.forEach(category -> category.registerRecipes(registration));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.COMPOOPER.get()), CompooperRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.URINE_COMPOOPER.get()), CompooperRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.WATER_COMPOOPER.get()), CompooperRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.POWDER_SNOW_COMPOOPER.get()), CompooperRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.LAVA_COMPOOPER.get()), CompooperRecipeCategory.TYPE);

        registration.addRecipeCatalyst(new ItemStack(PoBlocks.SIEVE.get()), SieveRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.FLY_BARREL.get()), FlyBarrelRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.BREEDING_CHEST.get()), BreedingChestRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.POP.get()), POPExplosionRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.IGNEOUS_EXTRUDER.get()), IgneousExtruderRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoBlocks.OMINOUS_ALTAR.get()), AltarRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoItems.KING_OF_DRAGON_FRUIT.get()), AnalPressingRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoItems.DRAGON_BREATH_CHILI.get()), AnalPressingRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(PoItems.DRAGON_FRUIT_PLUNGER.get()), AnalPressingRecipeCategory.TYPE);

        registration.addRecipeCatalyst(new ItemStack(PoItems.URINE_BUCKET.get()), LiquidInteractionRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(Items.WATER_BUCKET), LiquidInteractionRecipeCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(Items.LAVA_BUCKET), LiquidInteractionRecipeCategory.TYPE);
        for (var arcade : PoBlocks.getArcadeBlocks()) {
            registration.addRecipeCatalyst(new ItemStack(arcade.get()), ArcadeLootRecipeCategory.TYPE);
        }

        if (PoMods.CREATE.isLoaded()) {
            createCategories.forEach(category -> category.registerCatalysts(registration));
        }
    }
}
