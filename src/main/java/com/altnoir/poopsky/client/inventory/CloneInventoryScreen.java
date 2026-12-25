package com.altnoir.poopsky.client.inventory;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;

public final class CloneInventoryScreen extends AbstractContainerScreen<CloneInventoryMenu> {
    private static final Identifier CHEST = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Identifier[] ICONS = {InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD};

    public CloneInventoryScreen(CloneInventoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 204;
        inventoryLabelY = 109;
    }

    @Override
    protected void extractBackground(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(CHEST, leftPos, topPos, 0, 0, 176, 107);
        graphics.blit(CHEST, leftPos, topPos + 107, 0, 126, 176, 96);
        graphics.fill(leftPos + 97, topPos + 17, leftPos + 169, topPos + 35, 0xFFC6C6C6);
        for (int i = 0; i < ICONS.length; i++) {
            if (!menu.getSlot(i).hasItem()) {
                graphics.blit(leftPos + 8 + 18 * i, topPos + 18, 0, 16, 16,
                        minecraft.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(ICONS[i]));
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
