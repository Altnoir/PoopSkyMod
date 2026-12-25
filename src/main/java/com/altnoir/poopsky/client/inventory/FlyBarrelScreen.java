package com.altnoir.poopsky.client.inventory;

import net.minecraft.client.renderer.RenderPipelines;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.FlyBarrelBlockEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

public class FlyBarrelScreen extends AbstractContainerScreen<FlyBarrelMenu> {
    private static final Identifier CONTAINER_BACKGROUND = PoopSky.loc("textures/gui/fly_barrel.png");
    private static final int TANK_X = 8;
    private static final int TANK_Y = 8;
    private static final int TANK_WIDTH = 160;
    private static final int TANK_HEIGHT = 37;
    private static final int PROGRESS_X = 48;
    private static final int PROGRESS_Y = 19;
    private static final int PROGRESS_U = 176;
    private static final int PROGRESS_V = 0;
    private static final int PROGRESS_WIDTH = 26;
    private static final int PROGRESS_HEIGHT = 16;

    public FlyBarrelScreen(FlyBarrelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 132);
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(CONTAINER_BACKGROUND, x, y, 0, 0, this.imageWidth, this.imageHeight);
        this.renderFluid(graphics, x, y);
        graphics.blit(CONTAINER_BACKGROUND, x + 25, y + 19, 25, 133, 126, 18);

        int maxProgress = this.menu.getMaxProgress();
        int progress = this.menu.getProgress();
        if (maxProgress > 0) {
            int progressWidth = Math.min(PROGRESS_WIDTH, (int) ((float) progress / maxProgress * PROGRESS_WIDTH + 0.5F));
            if (progressWidth >= 0) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, CONTAINER_BACKGROUND,
                        this.leftPos + PROGRESS_X, this.topPos + PROGRESS_Y,
                        PROGRESS_U, PROGRESS_V, progressWidth, PROGRESS_HEIGHT, 256, 256);
            }
        }
    }

    private void renderFluid(GuiGraphicsExtractor graphics, int x, int y) {
        int amount = Mth.clamp(this.menu.getFluidAmount(), 0, FlyBarrelBlockEntity.FLUID_CAPACITY);
        if (amount == 0) {
            return;
        }
        int height = Mth.ceil((float) amount * TANK_HEIGHT / FlyBarrelBlockEntity.FLUID_CAPACITY);
        FluidStack fluid = new FluidStack(this.menu.getFluid(), amount);
        IClientFluidTypeExtensions extensions = IClientFluidTypeExtensions.of(fluid.getFluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(extensions.getStillTexture(fluid));
        int tint = extensions.getTintColor(fluid);
        float red = ARGB.red(tint) / 255.0F;
        float green = ARGB.green(tint) / 255.0F;
        float blue = ARGB.blue(tint) / 255.0F;
        float alpha = ARGB.alpha(tint) / 255.0F;

        int left = x + TANK_X;
        int bottom = y + TANK_Y + TANK_HEIGHT;
        graphics.enableScissor(left, bottom - height, left + TANK_WIDTH, bottom);
        RenderSystem.enableBlend();
        for (int dx = 0; dx < TANK_WIDTH; dx += 16) {
            for (int dy = 0; dy < height; dy += 16) {
                graphics.blit(left + dx, bottom - dy - 16, 0, 16, 16, sprite, red, green, blue, alpha);
            }
        }
        graphics.flush();
        RenderSystem.disableBlend();
        graphics.disableScissor();
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (mouseX >= this.leftPos + PROGRESS_X && mouseX < this.leftPos + PROGRESS_X + PROGRESS_WIDTH &&
                mouseY >= this.topPos + PROGRESS_Y && mouseY < this.topPos + PROGRESS_Y + PROGRESS_HEIGHT) {
            int maxProgress = this.menu.getMaxProgress();
            int progress = this.menu.getProgress();
            if (maxProgress > 0) {
                float percent = (float) progress / maxProgress * 100.0F;
                graphics.setTooltipForNextFrame(this.font,
                        Component.literal(String.format("%.1f%%", percent)).withStyle(ChatFormatting.GRAY), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    }
}
