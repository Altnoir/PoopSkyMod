package com.altnoir.poopsky.compat.jade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.CobblestonerBlockEntity;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.content.block.p.CobblestonerBlock;
import com.altnoir.poopsky.content.block.p.MealPlateBlock;
import com.altnoir.poopsky.content.block.p.PenroseReceiverBlock;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.JadeUI;

import java.util.List;

@WailaPlugin
public final class PoJadePlugin implements IWailaPlugin, IBlockComponentProvider {
    private static final Identifier UID = PoopSky.loc("cobblestoner_output");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PenroseJadeDataProvider.INSTANCE, PenroseReceiverBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PenroseJadeProvider.INSTANCE, PenroseReceiverBlock.class);
        registration.registerBlockComponent(this, CobblestonerBlock.class);
        var mealPlate = new MealPlateProvider();
        registration.registerBlockComponent(mealPlate, MealPlateBlock.class);
        registration.registerBlockIcon(mealPlate, MealPlateBlock.class);
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!(accessor.getBlockEntity() instanceof CobblestonerBlockEntity cobblestoner)) {
            return;
        }
        ItemStack result = cobblestoner.getDisplayStack();
        if (!result.isEmpty()) {
            tooltip.add(List.of(JadeUI.smallItem(result), JadeUI.text(result.getHoverName())));
        }
    }

    @Override
    public Identifier getUid() {
        return UID;
    }
}
