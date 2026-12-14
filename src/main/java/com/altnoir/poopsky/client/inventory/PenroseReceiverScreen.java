package com.altnoir.poopsky.client.inventory;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.impl.PenroseProgress;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class PenroseReceiverScreen extends AbstractContainerScreen<PenroseReceiverMenu> {
    private static final ResourceLocation BACKGROUND = PoopSky.loc("textures/gui/penrose_receiver.png");
    private static final ResourceLocation BLUEPRINT = PoopSky.loc("textures/gui/penrose_receiver_blueprint.png");
    private static final int BACKGROUND_WIDTH = 282;
    private static final int BACKGROUND_HEIGHT = 156;
    private static final int BLUEPRINT_WIDTH = 124;
    private static final int BLUEPRINT_HEIGHT = 74;
    private static final int BLUEPRINT_COLUMNS = 4;
    private static final int BLUEPRINT_ROWS = 3;
    private static final int TEXT_COLOR = 0xFF323232;
    private static final int LABEL_COLOR = 0xFF55534F;
    private static final int GOLD_TEXT = 0xFF785022;
    private static final int BLUEPRINT_TEXT = 0xFFDCE4E5;
    private static final int BLUEPRINT_GOLD = 0xFFF1C67F;
    private static final int DETAILS_LEFT = 149;
    private static final int PANEL_RIGHT = 270;
    private static final String KEY_PREFIX = "gui.poopsky.penrose_receiver.";

    private final NumberFormat integerFormat = NumberFormat.getIntegerInstance(Locale.ROOT);
    private int lastMaterials = -1;
    private int stage;
    private String totalPercentage;
    private String stagePercentage;
    private String stageMaterials;
    private Component nextPart;
    private Component stageTarget;
    private Component materialsLeft;

    public PenroseReceiverScreen(PenroseReceiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = BACKGROUND_WIDTH;
        imageHeight = BACKGROUND_HEIGHT;
    }

    private static String percentage(int amount, int total, int precision, RoundingMode rounding) {
        return BigDecimal.valueOf(amount * 100L)
                .divide(BigDecimal.valueOf(total), precision, rounding)
                .stripTrailingZeros().toPlainString() + "%";
    }

    private static Component label(String key) {
        return Component.translatable(KEY_PREFIX + key);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        if (!menu.hasActiveBlackHole()) {
            return;
        }
        updateProgress();
        int u = stage % BLUEPRINT_COLUMNS * BLUEPRINT_WIDTH;
        int v = stage / BLUEPRINT_COLUMNS * BLUEPRINT_HEIGHT;
        graphics.blit(BLUEPRINT, leftPos + 13, topPos + 33, u, v, BLUEPRINT_WIDTH, BLUEPRINT_HEIGHT,
                BLUEPRINT_WIDTH * BLUEPRINT_COLUMNS, BLUEPRINT_HEIGHT * BLUEPRINT_ROWS);
        if (stage < PenroseProgress.MAX_STAGE) {
            graphics.fill(leftPos + 150, topPos + 61, leftPos + 152, topPos + 84, 0xFFC08C47);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawFitted(graphics, title, 12, 10, 126, 1.0F, TEXT_COLOR);
        if (menu.hasActiveBlackHole()) {
            renderConstruction(graphics);
        } else {
            drawFitted(graphics, label("black_hole_missing"), 155, 64, 109, 1.5F, TEXT_COLOR);
        }

        int ratedPower = menu.getPower();
        String power = ratedPower == Integer.MAX_VALUE ? "∞" : integerFormat.format(ratedPower);
        renderPower(graphics, "generation", power, 18);
        renderPower(graphics, "output", integerFormat.format(menu.getPreviousOutput()), 150);
    }

    private void renderConstruction(GuiGraphics graphics) {
        renderRow(graphics, "progress", Component.literal(totalPercentage), DETAILS_LEFT, PANEL_RIGHT, 10, LABEL_COLOR);
        graphics.fill(18, 112, 21, 115, 0xFFBFC7BE);
        drawFitted(graphics, label("built"), 24, 109, 44, 1.0F, BLUEPRINT_TEXT);

        if (stage < PenroseProgress.MAX_STAGE) {
            graphics.fill(71, 112, 74, 115, 0xFFD6A760);
            drawFitted(graphics, label("pending"), 77, 109, 57, 1.0F, BLUEPRINT_GOLD);
            drawFitted(graphics, label("next_stage"), DETAILS_LEFT, 33, 121, 1.0F, LABEL_COLOR);
            drawFitted(graphics, nextPart, DETAILS_LEFT, 47, 121, 1.0F, GOLD_TEXT);

            renderStageCount(graphics);
            renderRow(graphics, "stage_progress", Component.literal(stagePercentage), DETAILS_LEFT, PANEL_RIGHT, 98, GOLD_TEXT);
            renderRow(graphics, "materials_left", materialsLeft, DETAILS_LEFT, PANEL_RIGHT, 110, TEXT_COLOR);
        } else {
            drawFitted(graphics, label("complete"), 155, 64, 109, 2.0F, TEXT_COLOR);
        }
    }

    private void renderStageCount(GuiGraphics graphics) {
        int targetX = 264 - font.width(stageTarget);
        int countSpace = targetX - 161;
        Component count = Component.literal(stageMaterials);
        if (font.width(count) > countSpace) {
            drawFitted(graphics, count, 155, 62, 109, 1.25F, TEXT_COLOR);
            graphics.drawString(font, stageTarget, targetX, 75, LABEL_COLOR, false);
        } else {
            drawFitted(graphics, count, 155, 64, countSpace, 2.0F, TEXT_COLOR);
            graphics.drawString(font, stageTarget, targetX, 71, LABEL_COLOR, false);
        }
    }

    private void updateProgress() {
        int materials = menu.getMaterials();
        if (materials == lastMaterials) {
            return;
        }
        lastMaterials = materials;
        stage = PenroseProgress.stageForMaterials(materials);
        totalPercentage = percentage(materials, PenroseProgress.MAX_MATERIALS, 7, RoundingMode.HALF_UP);

        if (stage < PenroseProgress.MAX_STAGE) {
            nextPart = switch (stage) {
                case 0 -> label("part.frame");
                case PenroseProgress.MAX_STAGE - 1 -> label("part.ring");
                default -> Component.translatable(KEY_PREFIX + "part.membrane", stage, PenroseProgress.MEMBRANES);
            };
            int stageStart = PenroseProgress.materialsForStage(stage);
            int stageEnd = PenroseProgress.materialsForStage(stage + 1);
            int installed = materials - stageStart;
            int required = stageEnd - stageStart;
            // Round down so a stage never displays 100% before its part is installed.
            stagePercentage = percentage(installed, required, 5, RoundingMode.DOWN);
            stageMaterials = integerFormat.format(installed);
            stageTarget = Component.literal("/ ").append(materialCount(required));
            materialsLeft = materialCount(stageEnd - materials);
        }
    }

    private Component materialCount(int count) {
        return Component.translatable(KEY_PREFIX + "material_count", integerFormat.format(count));
    }

    private void renderPower(GuiGraphics graphics, String key, String value, int left) {
        drawFitted(graphics, label(key), left, 126, 114, 1.0F, LABEL_COLOR);
        Component amount = Component.literal(value + " FE/t");
        int amountX = left + Math.max(0, 114 - font.width(amount));
        drawFitted(graphics, amount, amountX, 135, left + 114 - amountX, 1.0F, TEXT_COLOR);
    }

    private void renderRow(GuiGraphics graphics, String key, Component value, int left, int right, int y, int valueColor) {
        int valueX = right - font.width(value);
        drawFitted(graphics, label(key), left, y, valueX - left - 6, 1.0F, LABEL_COLOR);
        graphics.drawString(font, value, valueX, y, valueColor, false);
    }

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int width, float maxScale, int color) {
        float scale = Math.min(maxScale, (float) width / Math.max(1, font.width(text)));
        if (scale == 1.0F) {
            graphics.drawString(font, text, x, y, color, false);
            return;
        }
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y + (maxScale - scale) * font.lineHeight / 2.0F, 0.0F);
        pose.scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        pose.popPose();
    }
}
