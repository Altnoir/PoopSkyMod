package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.impl.PenroseProgress;
import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class VoidBlackHoleRenderer {
    private static final float OPENING_DURATION_TICKS = 150.0F;
    // Virtual world center (0, -12000, 0). Keep the sky pass independent of chunk render distance.
    private static final float CORE_DEPTH = 12_000.0F;
    private static final Vector3f CORE_DIRECTION = new Vector3f();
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
    private static ShaderInstance receiverSkyShader;
    private static final float DRAIN_TICKS = 50.0F;
    private static boolean active;
    private static int penrosePreviewStage;
    private static int penroseBuiltStage;
    private static long activationTick = -1L;
    private static float inverseRadiusScale = 1.0F;
    private static Matrix4f skyProjection;
    private static int drainingStage;
    private static long drainStart;
    private static float previousEdge;

    private VoidBlackHoleRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_black_hole"), PoRenderTypes.voidBlackHole().format()),
                    instance -> shader = instance
            );
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("penrose_receiver_sky"), PoRenderTypes.receiverSky().format()),
                    instance -> receiverSkyShader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the void sky shaders", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static ShaderInstance getReceiverSkyShader() {
        return receiverSkyShader;
    }

    public static void setState(boolean active, long activationTick, int radiusDegrees,
                                int penrosePreviewStage, int penroseBuiltStage) {
        VoidBlackHoleRenderer.active = active;
        if (!active) {
            drainingStage = 0;
        }
        VoidBlackHoleRenderer.activationTick = activationTick;
        VoidBlackHoleRenderer.penrosePreviewStage = penrosePreviewStage;
        VoidBlackHoleRenderer.penroseBuiltStage = penroseBuiltStage;
        int radius = Mth.clamp(radiusDegrees, VoidBlackHoleSavedData.INITIAL_RADIUS_DEGREES, VoidBlackHoleSavedData.MAX_RADIUS_DEGREES);
        inverseRadiusScale = (float) (INITIAL_RADIUS_TANGENT / Math.tan(Math.toRadians(radius)));
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        skyProjection = null;
        setState(false, -1L, VoidBlackHoleSavedData.INITIAL_RADIUS_DEGREES, 0, 0);
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        // Capture the world lens before GameRenderer multiplies in view bobbing.
        // The hand pass fires this event again with a different FOV.
        if (active && event.usedConfiguredFov()) {
            skyProjection = event.getRenderer().getProjectionMatrix(event.getFOV());
        }
    }

    static int penroseStage() {
        return penrosePreviewStage > 0 ? penrosePreviewStage : penroseBuiltStage;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        int penroseStage = penroseStage();
        boolean showStructure = penroseStage > 0;
        if (!active || shader == null || event.getStage() != (showStructure ? PENROSE_STAGE : RENDER_STAGE)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD
                || event.getCamera().getFluidInCamera() != FogType.NONE
                || minecraft.player != null && minecraft.player.hasEffect(MobEffects.BLINDNESS)) {
            return;
        }

        // Reconstruct a world-space sky direction for each screen pixel without camera translation.
        Matrix4f projection = skyProjection != null ? skyProjection : event.getProjectionMatrix();
        SKY_ROTATION.set(event.getModelViewMatrix()).setTranslation(0.0F, 0.0F, 0.0F);
        INVERSE_SKY_MATRIX.set(projection).mul(SKY_ROTATION).invert();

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
        long gameTime = minecraft.level.getGameTime();
        boolean renderRing = showStructure && VoidPenroseBlockRenderer.isReady();
        float edge = diskEdge(renderRing ? penroseStage : 0, gameTime, partialTick);
        float openingProgress = 1.0F;
        if (!showStructure && activationTick >= 0L) {
            float elapsed = minecraft.level.getGameTime() - activationTick + partialTick;
            openingProgress = Mth.clamp(elapsed / OPENING_DURATION_TICKS, 0.0F, 1.0F);
        }
        if (openingProgress <= 0.0F) {
            return;
        }
        // Only the installation has parallax. Stars stay at infinity.
        var eye = event.getCamera().getPosition();
        CORE_DIRECTION.set((float) -eye.x, (float) -Math.max(1.0, CORE_DEPTH + eye.y), (float) -eye.z);
        float distance = CORE_DIRECTION.length();
        CORE_DIRECTION.div(distance);
        float apparentInverseScale = inverseRadiusScale * distance / CORE_DEPTH;
        shader.safeGetUniform("CoreDirection").set(CORE_DIRECTION.x, CORE_DIRECTION.y, CORE_DIRECTION.z);
        shader.safeGetUniform("InverseSkyMatrix").set(INVERSE_SKY_MATRIX);
        shader.safeGetUniform("OpeningProgress").set(openingProgress);
        shader.safeGetUniform("InverseRadiusScale").set(apparentInverseScale);
        shader.safeGetUniform("DiskEdge").set(edge);

        RenderType type = showStructure ? PoRenderTypes.penroseSky() : PoRenderTypes.voidBlackHole();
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
        if (renderRing) {
            VoidPenroseBlockRenderer.render(SKY_ROTATION, projection, CORE_DIRECTION, gameTime,
                    partialTick, apparentInverseScale, penroseStage, edge);
        }
    }

    // In shadow radii. Zero selects the unbuilt sky. Both the gas and the
    // intake streams follow this same edge, even across rapid stage changes.
    private static float diskEdge(int stage, long gameTime, float partialTick) {
        if (stage == 0) {
            drainingStage = 0;
            return 0.0F;
        }
        if (drainingStage != stage) {
            previousEdge = drainingStage == 0 ? targetEdge(stage) : currentEdge(gameTime, partialTick);
            drainingStage = stage;
            drainStart = gameTime;
        }
        return currentEdge(gameTime, partialTick);
    }

    private static float currentEdge(long gameTime, float partialTick) {
        float t = Mth.clamp((gameTime - drainStart + partialTick) / DRAIN_TICKS, 0.0F, 1.0F);
        return Mth.lerp(t * t * (3.0F - 2.0F * t), previousEdge, targetEdge(drainingStage));
    }

    private static float targetEdge(int stage) {
        return 1.0F + 0.13F * (PenroseProgress.MAX_STAGE - stage);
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
