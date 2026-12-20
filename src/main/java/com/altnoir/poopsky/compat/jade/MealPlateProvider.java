package com.altnoir.poopsky.compat.jade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.MealPlateBlockEntity;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

final class MealPlateProvider implements IBlockComponentProvider {
    private static final ResourceLocation UID = PoopSky.loc("meal_plate_contents");
    private static final int COLUMNS = 8;

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public IElement getIcon(BlockAccessor accessor, IPluginConfig config, IElement currentIcon) {
        if (!(accessor.getBlockEntity() instanceof MealPlateBlockEntity plate) || plate.meal().isEmpty()) {
            return null;
        }
        var stack = new ItemStack(PoBlocks.MEAL_PLATE.asItem());
        stack.set(PoComponents.MEAL.get(), plate.meal());
        return IElementHelper.get().item(stack);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof MealPlateBlockEntity plate) || plate.meal().isEmpty()) return;

        var meal = plate.meal();
        var foods = meal.summary();
        int visible = accessor.showDetails() ? foods.size() : Math.min(COLUMNS, foods.size());
        tooltip.add(meal.name());
        var helper = IElementHelper.get();
        for (int i = 0; i < visible; i++) {
            var food = foods.get(i);
            var icon = helper.item(food, 1F, Integer.toString(food.getCount()));
            if (i % COLUMNS == 0) tooltip.add(icon);
            else tooltip.append(icon);
        }
        if (visible < foods.size()) tooltip.append(Component.literal(" +" + (foods.size() - visible)));
    }
}
