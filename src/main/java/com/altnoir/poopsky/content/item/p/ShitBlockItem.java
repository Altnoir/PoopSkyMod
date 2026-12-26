package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.item.PoItemTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

public class ShitBlockItem extends BlockItem implements PoItemTooltip {
    public ShitBlockItem(Block block, Properties properties) {
        super(block, properties.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).build()));
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.poopsky.equippable",
                Component.translatable("tooltip.poopsky.equipment_slot.head")).withStyle(ChatFormatting.GRAY));
    }
}
