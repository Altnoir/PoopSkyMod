package com.altnoir.poopsky.client;

import com.altnoir.poopsky.content.block.entity.RoundwormConnectorEntity;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.impl.network.WormActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.altnoir.poopsky.impl.network.WormActionPayload.*;

public final class WormScreen extends Screen {
    private final RoundwormConnectorEntity port;
    private int page, x, y;
    private Button pause, mode, clear;

    private WormScreen(RoundwormConnectorEntity port) {
        super(port.getBlockState().getBlock().getName());
        this.port = port;
    }

    public static void open(RoundwormConnectorEntity port) {
        Minecraft.getInstance().setScreen(new WormScreen(port));
    }

    private Link current() {
        if (port.view.isEmpty()) return null;
        page = Math.floorMod(page, port.view.size());
        return port.view.get(page);
    }

    private void send(int action) {
        Link link = current();
        if (link != null) PacketDistributor.sendToServer(new WormActionPayload(port.getBlockPos(), link.id, action));
    }

    private Button button(int left, int top, int width, String text, Runnable run) {
        return addRenderableWidget(Button.builder(Component.literal(text), b -> run.run())
                .bounds(x + left, y + top, width, 18).build());
    }

    @Override
    protected void init() {
        x = width / 2 - 100;
        y = height / 2 - 106;
        button(8, 6, 22, "<", () -> page--);
        button(170, 6, 22, ">", () -> page++);
        button(8, 48, 58, "", () -> send(REVERSE)).setMessage(Component.translatable("gui.poopsky.worm.reverse"));
        pause = button(70, 48, 60, "", () -> send(PAUSE));
        button(134, 48, 58, "×", () -> {
            if (hasShiftDown()) send(REMOVE);
        }).setTooltip(Tooltip.create(Component.translatable("gui.poopsky.worm.remove")));
        mode = button(8, 70, 90, "", () -> send(MODE));
        clear = button(102, 70, 90, "", () -> send(CLEAR));
        clear.setMessage(Component.translatable("gui.poopsky.worm.clear"));
    }

    @Override
    public void tick() {
        if (port.isRemoved() || minecraft.player == null || !minecraft.player.canInteractWithBlock(port.getBlockPos(), 1)
                || current() == null) onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        int h = current() != null && current().kind == 2 ? 74 : 212;
        g.fill(x, y, x + 200, y + h, 0xFF252029);
        g.renderOutline(x, y, 200, h, 0xFFC68A86);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        Link link = current();
        if (link == null) return;
        mode.visible = clear.visible = link.kind != 2;
        mode.setMessage(Component.translatable("gui.poopsky.worm." + (link.deny ? "deny" : "allow")));
        pause.setMessage(Component.translatable("gui.poopsky.worm." + (link.paused ? "resume" : "pause")));
        super.render(g, mx, my, partial);
        g.drawCenteredString(font, title.copy().append("  " + (page + 1) + "/" + port.view.size()), x + 100, y + 11, 0xFFDFCC);
        var pos = port.getBlockPos();
        g.renderItem(link.item().getDefaultInstance(), x + 10, y + 28);
        g.drawCenteredString(font, (link.from.pos().equals(pos) ? "→  " : "←  ") + link.other(pos).machine().toShortString(),
                x + 105, y + 32, 0xFFFFFF);
        if (mx >= x + 10 && mx < x + 26 && my >= y + 28 && my < y + 44) {
            g.renderTooltip(font, link.item().getDefaultInstance(), mx, my);
        }
        if (link.kind == 2) return;
        ItemStack hover = ItemStack.EMPTY;
        for (int i = 0; i < 45; i++) {
            int sx = x + 19 + 18 * (i % 9);
            int sy = y + (i < 9 ? 94 : 122 + 18 * ((i - 9) / 9));
            g.fill(sx, sy, sx + 17, sy + 17, i < 9 ? 0xFF68444B : 0xFF473C46);
            ItemStack stack = ItemStack.EMPTY;
            if (i >= 9) stack = minecraft.player.getInventory().getItem(i % 36);
            else if (i < link.filters.size()) {
                var id = ResourceLocation.parse(link.filters.get(i));
                var icon = link.kind == 0 ? BuiltInRegistries.ITEM.get(id) : BuiltInRegistries.FLUID.get(id).getBucket();
                if (icon != null) stack = icon.getDefaultInstance();
            }
            g.renderItem(stack, sx, sy);
            if (mx >= sx && mx < sx + 17 && my >= sy && my < sy + 17) hover = stack;
        }
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int dx = (int) mx - x - 19, dy = (int) my - y - 122;
        if (button == 0 && current() != null && current().kind != 2 && dx >= 0 && dx < 162 && dy >= -28 && dy < -10) {
            send(36 + dx / 18);
            return true;
        }
        if (button == 0 && current() != null && current().kind != 2 && dx >= 0 && dx < 162 && dy >= 0 && dy < 72) {
            send((9 + dy / 18 * 9 + dx / 18) % 36);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
