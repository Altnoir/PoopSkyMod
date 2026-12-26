package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.item.PoItemTooltip;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

import java.util.function.Consumer;

public class SnailShellItem extends Item implements PoItemTooltip {
    private final Identifier texture;

    public SnailShellItem(String color, Properties properties) {
        super(properties.humanoidArmor(ArmorMaterials.TURTLE_SCUTE, ArmorType.CHESTPLATE)
                .durability(240).repairable(PoTags.Items.SNAIL_SHELLS)
                .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                        .setEquipSound(PoSoundEvents.ITEM_SNAIL_SHELL_EQUIP).build()));
        this.texture = PoopSky.loc("textures/entity/snail/" + color + "_snail.png");
    }

    public Identifier texture() {
        return texture;
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.poopsky.equippable", Component.translatable("tooltip.poopsky.equipment_slot.chest")).withStyle(ChatFormatting.GRAY));
    }
}
