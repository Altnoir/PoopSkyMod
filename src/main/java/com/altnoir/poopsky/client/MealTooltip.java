package com.altnoir.poopsky.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record MealTooltip(List<ItemStack> foods) implements ClientTooltipComponent {
    private static final int COLUMNS = 8;
    private static final int CELL = 18;

    @Override
    public int getHeight(Font font) {
        return Math.ceilDiv(foods.size(), COLUMNS) * CELL;
    }

    @Override
    public int getWidth(Font font) {
        return Math.min(foods.size(), COLUMNS) * CELL;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        for (int i = 0; i < foods.size(); i++) {
            var stack = foods.get(i);
            int left = x + i % COLUMNS * CELL;
            int top = y + i / COLUMNS * CELL;
            graphics.item(stack, left, top);
            graphics.itemDecorations(font, stack, left, top, Integer.toString(stack.getCount()));
        }
    }
}
