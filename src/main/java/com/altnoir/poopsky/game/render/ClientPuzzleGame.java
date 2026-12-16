package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.client.ClientGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

abstract class ClientPuzzleGame extends ClientGame {
    @Override
    public void renderOverlay(GuiGraphics graphics, int x, int y) {
        if (stage == GameStage.START) {
            super.renderOverlay(graphics, x, y);
            return;
        }
        if (stage == GameStage.PLAYING || requiresPerFrameRender()) return;

        graphics.flush();
        graphics.fill(x + 8, y + 9, x + 148, y + 149, 0xA0181614);
        graphics.flush();
        // 原街机结算板四周有透明留白，仅放大中央面板，保留右侧栏。
        graphics.blit(SCORE_BOARD, x + 13, y + 29, 130, 98, 34.0F, 25.0F, 72, 50, 140, 100);
        renderResultIcon(graphics, x + 62, y + 34);

        boolean won = stage == GameStage.WON;
        Component result = Component.translatable(won ? "gui.gamingconsole.won" : "gui.gamingconsole.died");
        Component points = resultPoints();
        label(graphics, result, x + 78, y + 71, 110, won ? 0x55FF55 : 0xFF5555);
        label(graphics, points, x + 78, y + 87, 110, 0xFFFF55);
        label(graphics, Component.translatable("gui.gamingconsole.press_any_key"), x + 78,
                y + 104 - (isPromptRaised() ? 1 : 0), 106, 0xFFFFFF);
    }

    protected abstract void renderResultIcon(GuiGraphics graphics, int x, int y);

    protected abstract Component resultPoints();
}
