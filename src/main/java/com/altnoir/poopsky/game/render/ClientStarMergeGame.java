package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.model.StarMergeGameState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ClientStarMergeGame extends ClientPuzzleGame {
    private static final ResourceLocation BOARD = PoopSky.loc("textures/games/background/star_merge.png");
    private static final ResourceLocation TILES = PoopSky.loc("textures/games/sprite/star_merge_tiles.png");
    private static final int TILE_SIZE = 32;
    private static final int STEP = 35;
    private static final int SLIDE_MS = 95;
    private static final int POP_MS = 110;
    private static final int RESULT_MS = 600;

    private StarMergeGameState state = new StarMergeGameState();
    private StarMergeGameState previous;
    private long moveStart;
    private int unmergedTiles;

    private static int column(int index) {
        return 10 + index % StarMergeGameState.SIZE * STEP;
    }

    private static int row(int index) {
        return 11 + index / StarMergeGameState.SIZE * STEP;
    }

    private static void tile(GuiGraphics graphics, int rank, int x, int y, int size) {
        int u = (rank - 1) % 4 * TILE_SIZE;
        int v = (rank - 1) / 4 * TILE_SIZE;
        graphics.blit(TILES, x, y, size, size, (float) u, (float) v, TILE_SIZE, TILE_SIZE, 128, 96);
    }

    @Override
    public void applySnapshot(CompoundTag tag) {
        if (tag == null || !tag.contains("tiles")) return;
        var updated = new StarMergeGameState();
        updated.readSnapshot(tag);
        // 旁观者首次加载或跳过中间帧时直接展示服务端棋盘。
        if (stage == GameStage.PLAYING && updated.turn() == state.turn() + 1) {
            previous = state;
            moveStart = System.nanoTime();
            unmergedTiles = 0;
            for (int i = 0; i < StarMergeGameState.CELLS; i++) {
                if (previous.tile(i) == 0) continue;
                int target = updated.destination(i);
                if (updated.tile(target) == previous.tile(i)) unmergedTiles |= 1 << target;
            }
        } else if (updated.turn() != state.turn() || stage == GameStage.START) {
            previous = null;
        }
        state = updated;
        super.applySnapshot(tag);
    }

    @Override
    public ResourceLocation getBackground() {
        return BOARD;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int x, int y) {
        boolean playing = stage == GameStage.PLAYING;
        long elapsed = (System.nanoTime() - moveStart) / 1_000_000L;
        if (elapsed >= (playing ? SLIDE_MS + POP_MS : RESULT_MS)) previous = null;
        if (previous != null && elapsed < SLIDE_MS) {
            float remaining = 1.0F - (float) elapsed / SLIDE_MS;
            for (int i = 0; i < StarMergeGameState.CELLS; i++) {
                if (previous.tile(i) == 0) continue;
                int to = state.destination(i);
                float t = remaining * remaining;
                int dx = Math.round((column(i) - column(to)) * t);
                int dy = Math.round((row(i) - row(to)) * t);
                tile(graphics, previous.tile(i), x + column(to) + dx, y + row(to) + dy, TILE_SIZE);
            }
        } else {
            float progress = Math.min(1.0F, (float) (elapsed - SLIDE_MS) / POP_MS);
            int pop = previous == null ? 0 : 2 * (int) Math.round(2 * Math.sin(progress * Math.PI));
            for (int i = 0; i < StarMergeGameState.CELLS; i++) {
                if (state.tile(i) == 0) continue;
                int extra = (unmergedTiles & (1 << i)) == 0 ? pop : 0;
                tile(graphics, state.tile(i), x + column(i) - extra / 2, y + row(i) - extra / 2, TILE_SIZE + extra);
            }
        }

        int center = x + 188;
        int unit = StarMergeGameState.POINTS_PER_TOKEN;
        int remainder = score % unit;
        int bar = Math.round(50.0F * remainder / unit);
        if (bar > 0) graphics.fill(x + 163, y + 94, x + 163 + bar, y + 98, 0xFFFFBD4D);
        if (playing) tile(graphics, state.next(), x + 177, y + 128, 22);
        label(graphics, Component.translatable("gui.gamingconsole.score"), center, y + 36, 50, 0x61412B);
        label(graphics, Component.literal(String.valueOf(score)), center, y + 49, 50, 0x342525);
        label(graphics, Component.translatable("gui.gamingconsole.token_points"), center, y + 69, 50, 0x68412B);
        label(graphics, Component.literal(String.valueOf(score / unit)), center, y + 82, 50, 0x964315);
        label(graphics, Component.literal(remainder + "/" + unit), center, y + 101, 50, 0x61371D);
        if (playing) {
            label(graphics, Component.translatable("gui.gamingconsole.next"), center, y + 116, 56, 0x624832);
        } else {
            graphics.fill(x + 171, y + 127, x + 205, y + 151, 0xFFA4784D);
            graphics.fill(x + 172, y + 128, x + 204, y + 150, 0xFF593724);
            label(graphics, Component.translatable("gui.gamingconsole.best_score"), center, y + 116, 56, 0x624832);
            label(graphics, Component.literal(String.valueOf(Math.max(score, arcadeBestScore()))), center, y + 135, 30, 0xFFF0C7);
        }
    }

    @Override
    protected void renderResultIcon(GuiGraphics graphics, int x, int y) {
        tile(graphics, state.highestRank(), x, y, TILE_SIZE);
    }

    @Override
    protected Component resultPoints() {
        boolean record = score > 0 && score >= arcadeBestScore();
        return Component.translatable(record ? "gui.gamingconsole.new_best_score" : "gui.gamingconsole.score")
                .append("  " + score);
    }

    @Override
    public boolean requiresPerFrameRender() {
        return previous != null;
    }
}
