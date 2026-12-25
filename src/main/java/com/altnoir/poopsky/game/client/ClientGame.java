package com.altnoir.poopsky.game.client;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.Game;
import com.altnoir.poopsky.game.GameDefinition;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.util.GameUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

public class ClientGame extends Game {
    protected static final Identifier SCORE_BOARD = PoopSky.loc("textures/gui/score_board.png");
    private static final int RESULT_TEXT_OFFSET = 30;

    @Nullable
    private GameDefinition definition;

    @Nullable
    private BlockPos arcadeMachinePos;

    public void setGameDefinition(GameDefinition definition) {
        this.definition = definition;
    }

    public void setArcadeMachine(BlockPos pos) {
        this.arcadeMachinePos = pos;
    }

    /** 街机屏幕关闭（退盘/登出）时回调，用于释放客户端资源（如停止游戏音乐）。 */
    public void onRemoved() {
    }

    public boolean isArcadeGame() {
        return arcadeMachinePos != null;
    }

    public String getGameName() {
        return definition == null ? getClass().getSimpleName() : definition.gameName();
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, int posX, int posY) {
        extractRenderState(graphics, posX, posY, 1.0F);
    }

    protected static void label(GuiGraphicsExtractor graphics, Component text, int center, int y, int width, int color) {
        Font font = Minecraft.getInstance().font;
        int length = font.width(text);
        float scale = Math.min(1.0F, (float) width / Math.max(1, length));
        graphics.pose().pushMatrix();
        graphics.pose().translate(center, y);
        graphics.pose().scale(scale);
        graphics.text(font, text, -length / 2, 0, opaque(color), false);
        graphics.pose().popMatrix();
    }

    protected void extractBackground(GuiGraphicsExtractor graphics, int posX, int posY) {
        if (getBackground() != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, getBackground(), posX, posY,
                    0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        }
    }

    protected void renderGame(GuiGraphicsExtractor graphics, int posX, int posY) {
    }

    protected void renderGame(GuiGraphicsExtractor graphics, int posX, int posY, float partialTick) {
        renderGame(graphics, posX, posY);
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, int posX, int posY, float partialTick) {
        if (stage == GameStage.START && definition != null) {
            Identifier cover = PoopSky.loc("textures/games/cover/" + definition.id() + ".png");
            graphics.blit(RenderPipelines.GUI_TEXTURED, cover, posX, posY, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
            label(graphics, Component.translatable("gamedisks." + definition.id()), posX + WIDTH / 2, posY + 129, 170, 0xFFF0C7);
        } else {
            extractBackground(graphics, posX, posY);
            renderGame(graphics, posX, posY, partialTick);
        }
        renderOverlay(graphics, posX, posY);
    }

    public void renderOverlay(GuiGraphicsExtractor graphics, int posX, int posY) {
        Font font = Minecraft.getInstance().font;
        GameStage stage = getStage();

        if (stage == GameStage.PLAYING) {
            if (showScore()) {
                Component score = (scoreText() ? Component.translatable("gui.gamingconsole.score").append(": ") : Component.empty()).append(String.valueOf(getScore()));
                graphics.text(font, score, posX + 2, posY + 2, 0xFF373737, false);
                graphics.text(font, score, posX + 1, posY + 1, opaque(scoreColor()), false);
            }
            return;
        }

        if (showPressAnyKey()) {
            Component pressAnyKey = Component.translatable("gui.gamingconsole.press_any_key");
            int offset = isPromptRaised() ? 1 : 0;
            drawCentered(graphics, font, pressAnyKey, posX + 1, posY + HEIGHT - font.lineHeight - 1 - offset, 0x373737);
            drawCentered(graphics, font, pressAnyKey, posX, posY + HEIGHT - font.lineHeight - 2 - offset, 0xFFFFFF);
        }

        if (stage != GameStage.DIED && stage != GameStage.WON) {
            return;
        }

        graphics.nextStratum();
        graphics.blit(RenderPipelines.GUI_TEXTURED, SCORE_BOARD,
                posX + (WIDTH - 140) / 2, posY + (HEIGHT - 100) / 2, 0, 0, 140, 100, 140, 100);

        boolean died = stage == GameStage.DIED;
        drawResult(graphics, font, posX, posY, died);

        Component score = resultScore();
        drawCentered(graphics, font, score, posX, posY + RESULT_TEXT_OFFSET + 35 + font.lineHeight, getColor(score));

        int bestScore = Math.max(getScore(), arcadeBestScore());
        boolean record = getScore() > 0 && getScore() == bestScore;
        Component best = Component.translatable(record ? "gui.gamingconsole.new_best_score" : "gui.gamingconsole.best_score")
                .append(": ").append(String.valueOf(bestScore))
                .withStyle(record ? ChatFormatting.GREEN : ChatFormatting.YELLOW);

        drawCentered(graphics, font, best, posX, posY + RESULT_TEXT_OFFSET + 50 + font.lineHeight, getColor(best));
    }

    protected Component resultScore() {
        return Component.translatable("gui.gamingconsole.score").append(": ").append(String.valueOf(getScore()))
                .withStyle(ChatFormatting.YELLOW);
    }

    private void drawResult(GuiGraphicsExtractor graphics, Font font, int x, int y, boolean died) {
        Component shadow = Component.translatable(died ? "gui.gamingconsole.died" : "gui.gamingconsole.won")
                .withStyle(ChatFormatting.BOLD, died ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GREEN);

        int color = getColor(shadow);
        drawCentered(graphics, font, shadow, x, y + RESULT_TEXT_OFFSET + 29, color);
        drawCentered(graphics, font, shadow, x, y + RESULT_TEXT_OFFSET + 31, color);
        drawCentered(graphics, font, shadow, x, y + RESULT_TEXT_OFFSET + 30, color);
        drawCentered(graphics, font, shadow, x + 1, y + RESULT_TEXT_OFFSET + 30, color);
        drawCentered(graphics, font, shadow, x - 1, y + RESULT_TEXT_OFFSET + 30, color);

        Component text = Component.translatable(died ? "gui.gamingconsole.died" : "gui.gamingconsole.won")
                .withStyle(ChatFormatting.BOLD, died ? ChatFormatting.RED : ChatFormatting.GREEN);

        drawCentered(graphics, font, text, x, y + RESULT_TEXT_OFFSET + 30, getColor(text));
    }

    protected int arcadeBestScore() {
        return isArcadeGame() ? GameUtils.getArcadeBestScore(arcadeMachinePos, getGameName()) : 0;
    }

    private void drawCentered(GuiGraphicsExtractor graphics, Font font, Component component, int x, int y, int color) {
        graphics.text(font, component, x + (WIDTH - font.width(component.getVisualOrderText())) / 2, y, color, false);
    }

    private int getColor(Component component) {
        return opaque(component.getStyle().getColor() == null ? 0xFFFFFF : component.getStyle().getColor().getValue());
    }

    private static int opaque(int color) {
        return color | 0xFF000000;
    }

    public Identifier getBackground() {
        return null;
    }

    public boolean showScore() {
        return true;
    }

    public boolean showPressAnyKey() {
        return true;
    }

    public int scoreColor() {
        return 0xFFFFFF;
    }

    public boolean scoreText() {
        return true;
    }

    public boolean requiresPerFrameRender() {
        return false;
    }
}
