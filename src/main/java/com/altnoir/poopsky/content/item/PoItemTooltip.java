package com.altnoir.poopsky.content.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.function.Consumer;

public interface PoItemTooltip {
    void appendPoopSkyTooltip(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                             Consumer<Component> lines, TooltipFlag flag);

    static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof PoItemTooltip item) {
            var display = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
            if (!display.hideTooltip()) {
                item.appendPoopSkyTooltip(stack, event.getContext(), display, event.getToolTip()::add, event.getFlags());
            }
        }
    }
}
