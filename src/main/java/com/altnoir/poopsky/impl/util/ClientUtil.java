package com.altnoir.poopsky.impl.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class ClientUtil {
    private ClientUtil() {}

    public static void renderBlock(GuiGraphicsExtractor guiGraphics, BlockState state, float centerX, float centerY, float size) {
        float scale = size / 16.0F;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        pose.translate(centerX - size / 2.0F, centerY - size / 2.0F);
        pose.scale(scale, scale);
        guiGraphics.item(new ItemStack(state.getBlock()), 0, 0);
        pose.popMatrix();
    }
}
