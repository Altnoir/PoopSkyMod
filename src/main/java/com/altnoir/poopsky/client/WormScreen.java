package com.altnoir.poopsky.client;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.WormPreview;
import com.altnoir.poopsky.content.block.entity.AnusBlockEntity;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.impl.network.WormActionPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import static com.altnoir.poopsky.impl.network.WormActionPayload.*;

public final class WormScreen extends Screen {
    private static final Identifier BACKGROUND = PoopSky.loc("textures/gui/anus.png");
    private static final int WIDTH = 176, HEIGHT = 238, COMPACT_HEIGHT = 100;
    private static final int FILTER_Y = 124, INVENTORY_Y = 156, HOTBAR_Y = 214;
    private static final int LABEL_COLOR = 0x404040;
    private static final Component ALLOW = Component.translatable("gui.poopsky.worm.allow");
    private static final Component DENY = Component.translatable("gui.poopsky.worm.deny");

    private final AnusBlockEntity port;
    private boolean energyOnly;
    private int page, x, y;
    private Button previous, next, mode, clear;

    private WormScreen(AnusBlockEntity port) {
        super(port.getBlockState().getBlock().getName());
        this.port = port;
    }

    public static void open(AnusBlockEntity port) {
        Minecraft.getInstance().setScreen(new WormScreen(port));
    }

    private Link current() {
        if (port.view.isEmpty()) return null;
        page = Math.floorMod(page, port.view.size());
        return port.view.get(page);
    }

    private void send(int action) {
        Link link = current();
        if (link != null) ClientPacketDistributor.sendToServer(new WormActionPayload(port.getBlockPos(), link.id, action));
    }

    private static WidgetSprites sprites(String path) {
        return new WidgetSprites(Identifier.withDefaultNamespace(path),
                Identifier.withDefaultNamespace(path + "_highlighted"));
    }

    private static ItemStack filterStack(Link link, int index) {
        if (index >= link.filters.size()) return ItemStack.EMPTY;
        var id = Identifier.parse(link.filters.get(index));
        var item = link.kind == 0 ? BuiltInRegistries.ITEM.getValue(id) : BuiltInRegistries.FLUID.getValue(id).getBucket();
        return item == null ? ItemStack.EMPTY : item.getDefaultInstance();
    }

    // The server expects inventory indices 0–35 and filter indices 36–44.
    private static int slotY(int index) {
        if (index >= 36) return FILTER_Y;
        if (index < 9) return HOTBAR_Y;
        return INVENTORY_Y + (index / 9 - 1) * 18;
    }

    private Button filterButton(int left, Component label, int action) {
        return addRenderableWidget(Button.builder(label, b -> send(action))
                .bounds(x + left, y + 98, 79, 20)
                .build());
    }

    @Override
    protected void init() {
        x = (width - WIDTH) / 2;
        // Keep the page arrows under the cursor when cycling between energy and filtered links.
        energyOnly = onlyEnergyLinks();
        y = (height - (energyOnly ? COMPACT_HEIGHT : HEIGHT)) / 2;
        previous = addRenderableWidget(new ImageButton(x + 110, y + 6, 12, 17, sprites("recipe_book/page_backward"),
                b -> page--, Component.translatable("spectatorMenu.previous_page")));
        next = addRenderableWidget(new ImageButton(x + 157, y + 6, 12, 17, sprites("recipe_book/page_forward"),
                b -> page++, Component.translatable("spectatorMenu.next_page")));

        addRenderableWidget(new WormPreview(x + 8, y + 24, port, this::current, i -> page = i, () -> send(REVERSE)));
        mode = filterButton(7, ALLOW, MODE);
        clear = filterButton(90, Component.translatable("gui.poopsky.worm.clear"), CLEAR);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean onlyEnergyLinks() {
        return port.view.stream().allMatch(link -> link.kind == 2);
    }

    @Override
    public void tick() {
        if (port.isRemoved() || minecraft.player == null || !minecraft.player.isWithinBlockInteractionRange(port.getBlockPos(), 1)
                || current() == null) {
            onClose();
        } else if (energyOnly != onlyEnergyLinks()) {
            rebuildWidgets();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(event))) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        super.extractBackground(g, mouseX, mouseY, partial);
        if (mode.visible) {
            g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0, 0, WIDTH, HEIGHT, 256, 256);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0, 0, WIDTH, COMPACT_HEIGHT - 7, 256, 256);
            g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y + COMPACT_HEIGHT - 7, 0, HEIGHT - 7, WIDTH, 7, 256, 256);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
        Link link = current();
        if (link == null || minecraft.player == null) return;
        previous.visible = next.visible = port.view.size() > 1;
        mode.visible = clear.visible = link.kind != 2;
        clear.active = !link.filters.isEmpty();
        mode.setMessage(link.deny ? DENY : ALLOW);
        super.extractRenderState(g, mx, my, partial);

        g.text(font, title, x + 8, y + 10, LABEL_COLOR, false);
        if (next.visible) {
            String count = (page + 1) + "/" + port.view.size();
            g.text(font, count, x + 140 - font.width(count) / 2, y + 10, LABEL_COLOR, false);
        }
        if (link.kind != 2) drawFiltersAndInventory(g, link, mx, my);
    }

    private void drawFiltersAndInventory(GuiGraphicsExtractor g, Link link, int mx, int my) {
        var inventory = minecraft.player.getInventory();
        g.text(font, inventory.getDisplayName(), x + 8, y + 144, LABEL_COLOR, false);
        int hovered = slotAt(mx, my);
        ItemStack tooltip = ItemStack.EMPTY;
        for (int i = 0; i < 45; i++) {
            int sx = x + 8 + 18 * (i % 9);
            int sy = y + slotY(i);
            ItemStack stack = i < 36 ? inventory.getItem(i) : filterStack(link, i - 36);
            g.item(stack, sx, sy);
            if (i < 36) g.itemDecorations(font, stack, sx, sy);
            if (i == hovered) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("container/slot_highlight_front"), sx - 4, sy - 4, 24, 24);
                tooltip = stack;
            }
        }
        if (!tooltip.isEmpty()) g.setTooltipForNextFrame(font, tooltip, mx, my);
    }

    private int slotAt(double mx, double my) {
        double dx = mx - x - 7;
        if (dx < 0 || dx >= 162) return -1;
        for (int row = 0; row < 45; row += 9) {
            double dy = my - y - slotY(row) + 1;
            if (dy >= 0 && dy < 18) return row + (int) dx / 18;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Link link = current();
        if (event.button() == 0 && link != null && link.kind != 2) {
            int slot = slotAt(event.x(), event.y());
            if (slot >= 0) {
                send(slot);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
