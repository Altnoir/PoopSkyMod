package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.model.PopSweepGameState;
import com.altnoir.poopsky.init.PoKeyBoardInput;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class ClientPopSweepGame extends ClientGame {
    private static final Identifier BOARD = PoopSky.loc("textures/games/background/pop_sweep.png");
    private static final Identifier TILES = PoopSky.loc("textures/games/sprite/pop_sweep_tiles.png");
    private static final int CURSOR = 13;
    private static final int COLUMNS = 7;
    private static final int STEP = 15;
    private static final int SIZE = PopSweepGameState.SIZE;

    private byte[] cells = new byte[PopSweepGameState.CELLS];
    private byte[] previous;
    private int cursor;
    private int flags;
    private int opened;
    private long revealStart;

    private static void sprite(GuiGraphicsExtractor graphics, int tile, int x, int y, int size) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TILES, x, y, tile % COLUMNS * 16.0F, tile / COLUMNS * 16.0F, size, size, 16, 16, COLUMNS * 16, 32);
    }

    @Override
    public void applySnapshot(CompoundTag tag) {
        if (tag == null) return;
        byte[] updated = tag.getByteArray("cells").orElseGet(() -> new byte[0]);
        if (updated.length != PopSweepGameState.CELLS) return;

        GameStage oldStage = stage;
        super.applySnapshot(tag);
        int newOpened = tag.getIntOr("opened", 0);
        if (oldStage == GameStage.PLAYING && (newOpened > opened || stage == GameStage.DIED)) {
            previous = cells;
            revealStart = System.nanoTime();
        } else if (oldStage == GameStage.PLAYING || stage == GameStage.START) {
            previous = null;
        }
        cells = updated;
        opened = newOpened;
        cursor = tag.getIntOr("cursor", 0);
        flags = tag.getIntOr("flags", 0);
    }

    @Override
    public Identifier getBackground() {
        return BOARD;
    }

    private static void drawCell(GuiGraphicsExtractor graphics, int tile, int index, int x, int y) {
        sprite(graphics, tile, x + 10 + index % SIZE * STEP, y + 11 + index / SIZE * STEP, 16);
    }

    @Override
    protected void renderGame(GuiGraphicsExtractor graphics, int x, int y) {
        long elapsed = (System.nanoTime() - revealStart) / 1_000_000L;
        boolean playing = stage == GameStage.PLAYING;
        if (elapsed >= (playing ? 180 : 900)) previous = null;
        for (int i = 0; i < cells.length; i++) {
            int tile = cells[i];
            if (previous != null) {
                int distance = Math.max(Math.abs(i % SIZE - cursor % SIZE), Math.abs(i / SIZE - cursor / SIZE));
                if (elapsed < 20L * distance) tile = previous[i];
            }
            int sprite = switch (tile) {
                case PopSweepGameState.HIT -> PopSweepGameState.POP;
                case PopSweepGameState.WRONG_FLAG -> 12;
                default -> tile;
            };
            drawCell(graphics, sprite, i, x, y);
        }
        if (playing) {
            drawCell(graphics, CURSOR, cursor, x, y);
        }

        sprite(graphics, PopSweepGameState.POP, x + 165, y + 35, 18);
        label(graphics, Component.literal(String.valueOf(PopSweepGameState.POP_COUNT - flags)), x + 199, y + 40, 25, 0x8E351E);
        Component reveal = PoKeyBoardInput.ARCADE_BUTTON1.getTranslatedKeyMessage();
        Component flag = PoKeyBoardInput.ARCADE_BUTTON2.getTranslatedKeyMessage();
        label(graphics, Component.translatable("gui.gamingconsole.pop_sweep.reveal", reveal), x + 188, y + 65, 54, 0x61412B);
        label(graphics, Component.translatable("gui.gamingconsole.pop_sweep.flag", flag), x + 188, y + 81, 54, 0x61412B);
    }

    @Override
    public boolean showScore() {
        return false;
    }

    @Override
    public void renderOverlay(GuiGraphicsExtractor graphics, int x, int y) {
        if (!requiresPerFrameRender()) super.renderOverlay(graphics, x, y);
    }

    @Override
    public boolean requiresPerFrameRender() {
        return previous != null;
    }
}
