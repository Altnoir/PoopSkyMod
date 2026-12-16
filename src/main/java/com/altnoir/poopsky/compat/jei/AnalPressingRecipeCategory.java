package com.altnoir.poopsky.compat.jei;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.item.p.ToiletBlockItem;
import com.altnoir.poopsky.content.recipe.AnalPressingRecipe;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

public class AnalPressingRecipeCategory implements IRecipeCategory<RecipeHolder<AnalPressingRecipe>> {
    public static final RecipeType<RecipeHolder<AnalPressingRecipe>> TYPE = RecipeType.createRecipeHolderType(PoopSky.loc("anal_pressing"));

    private static final int HEIGHT = 18;
    private static final int INPUT1_X = 1;
    private static final int INPUT1_Y = 1;
    private static final int PLUS_X = INPUT1_X + 24;
    private static final int PLUS_Y = INPUT1_Y + 2;
    private static final int INPUT2_X = PLUS_X + 22;
    private static final int INPUT2_Y = INPUT1_Y;
    private static final int ARROW_X = INPUT2_X + 24;
    private static final int ARROW_Y = INPUT2_Y + 1;
    private static final int OUTPUT_X = ARROW_X + 31;
    private static final int OUTPUT_Y = INPUT1_Y;
    private static final int WIDTH = OUTPUT_X + 17;

    private final IDrawable icon;
    private final Component title;
    private final IDrawable arrow;
    private final IDrawable plus;
    private final IDrawable slot;

    public AnalPressingRecipeCategory(IJeiHelpers helpers, IDrawable arrow, IDrawable plus) {
        var guiHelper = helpers.getGuiHelper();
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(PoItems.KING_OF_DRAGON_FRUIT.get()));
        this.title = Component.translatable("jei.category." + PoopSky.MOD_ID + ".anal_pressing");
        this.plus = plus;
        this.arrow = arrow;
        this.slot = guiHelper.getSlotDrawable();
    }

    @Override
    public RecipeType<RecipeHolder<AnalPressingRecipe>> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    private static int area(AnalPressingRecipe.BlockConversion blocks) {
        int side = 2 * blocks.radius() + 1;
        return side * side;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<AnalPressingRecipe> recipeHolder, IFocusGroup focuses) {
        var recipe = recipeHolder.value();
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT1_X, INPUT1_Y).addIngredients(recipe.input());
        var target = builder.addSlot(RecipeIngredientRole.INPUT, INPUT2_X, INPUT2_Y);
        if (recipe.conversion() instanceof AnalPressingRecipe.BlockConversion blocks) {
            target.addItemStack(new ItemStack(blocks.replaceTarget(), area(blocks)));
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y).addItemStack(new ItemStack(blocks.output()));
        } else {
            var toilets = ToiletType.getByCategory(ToiletType.Category.HARD).values().stream()
                    .map(type -> ToiletBlockItem.withType(PoBlocks.HARD_TOILET.get(), type).copyWithCount(9))
                    .toList();
            target.addItemStacks(toilets)
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("jei.poopsky.anal_pressing_portal")));
            // 只用框架图标表示世界中的传送门，避免把它列为可合成物品。
            var portal = new ItemStack(Items.END_PORTAL_FRAME);
            portal.set(DataComponents.CUSTOM_NAME, Component.translatable("jei.poopsky.toilet_end_portal"));
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, OUTPUT_X, OUTPUT_Y).addItemStack(portal);
        }
    }

    @Override
    public void draw(RecipeHolder<AnalPressingRecipe> recipeHolder, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        this.slot.draw(guiGraphics, INPUT1_X - 1, INPUT1_Y - 1);
        this.plus.draw(guiGraphics, PLUS_X, PLUS_Y);
        this.slot.draw(guiGraphics, INPUT2_X - 1, INPUT2_Y - 1);
        this.arrow.draw(guiGraphics, ARROW_X, ARROW_Y);
        this.slot.draw(guiGraphics, OUTPUT_X - 1, OUTPUT_Y - 1);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<AnalPressingRecipe> recipeHolder, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
        var recipe = recipeHolder.value();
        if (mouseX >= ARROW_X && mouseX < ARROW_X + 22
                && mouseY >= ARROW_Y && mouseY < ARROW_Y + 15) {
            var text = recipe.conversion() instanceof AnalPressingRecipe.BlockConversion blocks
                    ? Component.translatable("jei.poopsky.anal_pressing_replace", area(blocks))
                    : Component.translatable("jei.poopsky.anal_pressing_portal");
            tooltip.add(text.withStyle(ChatFormatting.GRAY));
        }
    }
}
