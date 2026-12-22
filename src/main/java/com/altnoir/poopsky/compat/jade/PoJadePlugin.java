package com.altnoir.poopsky.compat.jade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.content.block.p.PenroseReceiverBlock;
import com.altnoir.poopsky.content.block.entity.CobblestonerBlockEntity;
import com.altnoir.poopsky.content.block.p.CobblestonerBlock;
import com.altnoir.poopsky.content.block.p.MealPlateBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElementHelper;

import java.util.List;

@WailaPlugin
public final class PoJadePlugin implements IWailaPlugin, IBlockComponentProvider {
    private static final ResourceLocation UID = PoopSky.loc("cobblestoner_output");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PenroseJadeProvider.INSTANCE, PenroseReceiverBlockEntity.class);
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
            IElementHelper helper = IElementHelper.get();
            tooltip.add(List.of(helper.smallItem(result), helper.text(result.getHoverName())));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
