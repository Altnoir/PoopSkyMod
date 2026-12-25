package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.model.StarMergeGameState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class ClientStarMergeGame extends ClientGame {
    private static final Identifier BOARD = PoopSky.loc("textures/games/background/star_merge.png");
    private static final Identifier TILES = PoopSky.loc("textures/games/sprite/star_merge_tiles.png");
    private static final int TILE_SIZE = 32;
    private static final int STEP = 35;
    private static final int SLIDE_MS = 95;
    private static final int POP_MS = 110;
    private static final int RESULT_MS = 600;
    private static final int SCORE_HOLD_MS = 500;
    private static final int CONVERSION_MS = 1000;

    private StarMergeGameState state = new StarMergeGameState();
    private StarMergeGameState previous;
    private long moveStart;
    private long resultStart;
    private boolean converting;
    private int unmergedTiles;

    private static int column(int index) {
        return 10 + index % StarMergeGameState.SIZE * STEP;
    }

    private static int row(int index) {
        return 11 + index / StarMergeGameState.SIZE * STEP;
    }

    private static void tile(GuiGraphicsExtractor graphics, int rank, int x, int y, int size) {
        int u = (rank - 1) % 4 * TILE_SIZE;
        int v = (rank - 1) / 4 * TILE_SIZE;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TILES, x, y, (float) u, (float) v, size, size, TILE_SIZE, TILE_SIZE, 128, 96);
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
        GameStage oldStage = stage;
        super.applySnapshot(tag);
        if (stage != oldStage) {
            resultStart = 0;
            converting = stage == GameStage.WON || stage == GameStage.DIED;
        }
    }

    @Override
    public Identifier getBackground() {
        return BOARD;
    }

    @Override
    protected void renderGame(GuiGraphicsExtractor graphics, int x, int y) {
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
        label(graphics, Component.translatable("gui.gamingconsole.score"), center, y + 36, 50, 0x61412B);
        label(graphics, Component.literal(String.valueOf(score)), center, y + 49, 50, 0x342525);
        label(graphics, Component.translatable("gui.gamingconsole.next"), center, y + 69, 50, 0x624832);
        tile(graphics, state.next(), center - 11, y + 81, 22);
    }

    @Override
    public boolean showScore() {
        return false;
    }

    @Override
    public void renderOverlay(GuiGraphicsExtractor graphics, int x, int y) {
        if (previous == null) super.renderOverlay(graphics, x, y);
    }

    @Override
    protected Component resultScore() {
        // 从结算窗口首次绘制时计时，最后一步的合并动画不占用计分时间。
        long now = System.nanoTime();
        if (resultStart == 0) resultStart = now;
        long elapsed = (now - resultStart) / 1_000_000L;
        if (elapsed < SCORE_HOLD_MS) return super.resultScore();

        int tokens = score / StarMergeGameState.POINTS_PER_TOKEN;
        double remaining = Math.max(0, 1.0 - (double) (elapsed - SCORE_HOLD_MS) / CONVERSION_MS);
        int value = tokens + (int) Math.ceil((score - tokens) * remaining * remaining);
        converting = remaining > 0;
        return Component.translatable(converting ? "gui.gamingconsole.score" : "gui.gamingconsole.token_points")
                .append(": ").append(String.valueOf(value))
                .withStyle(ChatFormatting.YELLOW);
    }

    @Override
    public boolean requiresPerFrameRender() {
        return previous != null || converting;
    }
}
