package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.item.PoItemTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

public class GameDiskItem extends Item implements PoItemTooltip {
    private final Component name;

    public GameDiskItem(Properties properties, Component name) {
        super(properties.stacksTo(1));
        this.name = name;
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.accept(name);
    }
}
