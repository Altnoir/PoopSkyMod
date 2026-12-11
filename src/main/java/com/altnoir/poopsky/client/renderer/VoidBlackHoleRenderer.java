package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.ClientConfig;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.impl.PenroseProgress;
import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class VoidBlackHoleRenderer {
    private static final float OPENING_DURATION_TICKS = 150.0F;
    private static final double INITIAL_RADIUS_TANGENT = Math.tan(Math.toRadians(VoidBlackHoleSavedData.INITIAL_RADIUS_DEGREES));
    // Iris composites the sky separately. The vanilla pass can wait for solid and cutout depth.
    private static final RenderLevelStageEvent.Stage RENDER_STAGE = PoMods.IRIS.isLoaded()
            ? RenderLevelStageEvent.Stage.AFTER_SKY : RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS;
    private static final RenderLevelStageEvent.Stage PENROSE_STAGE = PoMods.IRIS.isLoaded()
            ? RenderLevelStageEvent.Stage.AFTER_LEVEL : RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS;
    private static final float[] VIEWPORT_X = {-1.0F, 1.0F, 1.0F, -1.0F};
    private static final float[] VIEWPORT_Y = {-1.0F, -1.0F, 1.0F, 1.0F};
    private static final Matrix4f SKY_ROTATION = new Matrix4f();
    private static final Matrix4f INVERSE_SKY_MATRIX = new Matrix4f();

    private static ShaderInstance shader;
    private static ShaderInstance legacyShader;
    private static boolean active;
    private static int penrosePreviewStage;
    private static int penroseBuiltStage;
    private static long activationTick = -1L;
    private static float inverseRadiusScale = 1.0F;

    private VoidBlackHoleRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_black_hole"), PoRenderTypes.voidBlackHole(false).format()),
                    instance -> shader = instance
            );
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_black_hole_legacy"), PoRenderTypes.voidBlackHole(true).format()),
                    instance -> legacyShader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the void black hole shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static ShaderInstance getLegacyShader() {
        return legacyShader;
    }

    public static void setState(boolean active, long activationTick, int radiusDegrees,
                                int penrosePreviewStage, int penroseBuiltStage) {
        VoidBlackHoleRenderer.active = active;
        VoidBlackHoleRenderer.activationTick = activationTick;
        VoidBlackHoleRenderer.penrosePreviewStage = penrosePreviewStage;
        VoidBlackHoleRenderer.penroseBuiltStage = penroseBuiltStage;
        int radius = Mth.clamp(radiusDegrees, VoidBlackHoleSavedData.INITIAL_RADIUS_DEGREES, VoidBlackHoleSavedData.MAX_RADIUS_DEGREES);
        inverseRadiusScale = (float) (INITIAL_RADIUS_TANGENT / Math.tan(Math.toRadians(radius)));
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        setState(false, -1L, VoidBlackHoleSavedData.INITIAL_RADIUS_DEGREES, 0, 0);
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        boolean preview = penrosePreviewStage > 0;
        int penroseStage = preview ? penrosePreviewStage : penroseBuiltStage;
        boolean showStructure = penroseStage > 0;
        if (!active || event.getStage() != (showStructure ? PENROSE_STAGE : RENDER_STAGE)) {
            return;
        }
        boolean complete = penroseStage == PenroseProgress.MAX_STAGE;
        boolean legacy = complete || ClientConfig.useLegacyVoidBlackHole();
        ShaderInstance activeShader = legacy ? legacyShader : shader;
        if (activeShader == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD
                || event.getCamera().getFluidInCamera() != FogType.NONE
                || minecraft.player != null && minecraft.player.hasEffect(MobEffects.BLINDNESS)) {
            return;
        }

        // Reconstruct a world-space sky direction for each screen pixel without camera translation.
        SKY_ROTATION.set(event.getModelViewMatrix()).setTranslation(0.0F, 0.0F, 0.0F);
        INVERSE_SKY_MATRIX.set(event.getProjectionMatrix()).mul(SKY_ROTATION).invert();

        // The unnormalized ray height is affine in screen coordinates, even when the camera rolls.
        float slopeX = INVERSE_SKY_MATRIX.m01();
        float slopeY = INVERSE_SKY_MATRIX.m11();
        float centerHeight = INVERSE_SKY_MATRIX.m31();
        float heightRange = Math.abs(slopeX) + Math.abs(slopeY);
        if (centerHeight >= heightRange) {
            return;
        }

        // A built shell surrounds the fully grown horizon, including after a debug reactivation.
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float openingProgress = 1.0F;
        if (!showStructure && activationTick >= 0L) {
            float elapsed = minecraft.level.getGameTime() - activationTick + partialTick;
            openingProgress = Mth.clamp(elapsed / OPENING_DURATION_TICKS, 0.0F, 1.0F);
        }
        if (openingProgress <= 0.0F) {
            return;
        }
        activeShader.safeGetUniform("InverseSkyMatrix").set(INVERSE_SKY_MATRIX);
        activeShader.safeGetUniform("OpeningProgress").set(openingProgress);
        activeShader.safeGetUniform("InverseRadiusScale").set(inverseRadiusScale);
        activeShader.safeGetUniform("ShowAccretion").set(showStructure ? 0 : 1);

        RenderType type = showStructure ? PoRenderTypes.penroseSky(legacy) : PoRenderTypes.voidBlackHole(legacy);
        BufferBuilder buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        // The far plane passes the depth test only where terrain left the sky visible.
        if (centerHeight <= -heightRange) {
            buffer.addVertex(-1.0F, -1.0F, 1.0F);
            buffer.addVertex(3.0F, -1.0F, 1.0F);
            buffer.addVertex(-1.0F, 3.0F, 1.0F);
        } else {
            addLowerSky(buffer, slopeX, slopeY, centerHeight);
        }
        var sky = buffer.build();
        if (sky != null) {
            type.draw(sky);
        }
        if (showStructure && VoidPenroseBlockRenderer.isReady()) {
            VoidPenroseBlockRenderer.render(SKY_ROTATION, event.getProjectionMatrix(), minecraft.level.getGameTime(),
                    partialTick, inverseRadiusScale, penroseStage);
        }
    }

    private static void addLowerSky(BufferBuilder buffer, float slopeX, float slopeY, float centerHeight) {
        float previousX = VIEWPORT_X[3];
        float previousY = VIEWPORT_Y[3];
        float previousHeight = slopeX * previousX + slopeY * previousY + centerHeight;
        for (int corner = 0; corner < VIEWPORT_X.length; corner++) {
            float x = VIEWPORT_X[corner];
            float y = VIEWPORT_Y[corner];
            float height = slopeX * x + slopeY * y + centerHeight;
            if ((previousHeight < 0.0F) != (height < 0.0F)) {
                float crossing = previousHeight / (previousHeight - height);
                buffer.addVertex(Mth.lerp(crossing, previousX, x), Mth.lerp(crossing, previousY, y), 1.0F);
            }
            if (height < 0.0F) {
                buffer.addVertex(x, y, 1.0F);
            }
            previousX = x;
            previousY = y;
            previousHeight = height;
        }
    }
}
