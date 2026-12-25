package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.compat.iris.IrisCompat;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BlackHoleLens {
    public static final float RADIUS = 1.2F;
    private static final List<Vector3f> CENTERS = new ArrayList<>();
    private static final List<Vector3f> BEHIND_TRANSLUCENT = new ArrayList<>();
    private static final RandomSource MODEL_RANDOM = RandomSource.create();
    private static final Comparator<Vector3f> FAR_FIRST = Comparator.comparingDouble((Vector3f v) -> v.lengthSquared()).reversed();
    private static final Matrix4f CLIP_MATRIX = new Matrix4f();
    private static final Vector4f CORNER = new Vector4f();
    private static final PoseStack.Pose IDENTITY = new PoseStack().last();
    private static ShaderInstance shader;
    private static TextureTarget snapshot;
    private static boolean collecting;
    private static boolean shaderPack;
    private static boolean savedOpaqueDepth;

    private BlackHoleLens() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("black_hole_lens"), PoRenderTypes.blackHoleLens().format()),
                    instance -> shader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the black hole lens shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    static boolean queue(PoseStack pose, float x, float y, float z) {
        if (!collecting) return false;
        CENTERS.add(pose.last().pose().transformPosition(x, y, z, new Vector3f()));
        return true;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            CENTERS.clear();
            BEHIND_TRANSLUCENT.clear();
            collecting = true;
            savedOpaqueDepth = false;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            collecting = false;
            if (CENTERS.isEmpty()) return;
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            shaderPack = PoMods.IRIS.isLoaded() && IrisCompat.isShaderPackInUse();
            CENTERS.sort(FAR_FIRST);
            CLIP_MATRIX.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
            if (shaderPack) {
                savedOpaqueDepth = capture(main, true, CENTERS);
                return;
            }

            // Let vanilla composite foreground water and glass over the sphere.
            // Lenses in front of water need the fully composited shoreline instead.
            Vec3 camera = event.getCamera().getPosition();
            CENTERS.removeIf(center -> {
                if (hasLens(center) && !behindTranslucent(camera, center)) return false;
                BEHIND_TRANSLUCENT.add(center);
                return true;
            });
            if (!BEHIND_TRANSLUCENT.isEmpty()) {
                drawScene(main, BEHIND_TRANSLUCENT);
            }
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && !CENTERS.isEmpty()) {
            // Fabulous and shader packs finish compositing after the particle pass.
            var view = RenderSystem.getModelViewStack();
            view.pushMatrix().mul(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            try {
                if (!shaderPack) {
                    drawScene(Minecraft.getInstance().getMainRenderTarget(), CENTERS);
                    return;
                }
                if (savedOpaqueDepth) {
                    var body = BlackHoleRenderer.getShader();
                    body.setSampler("OpaqueDepth", snapshot.getDepthTextureId());
                    body.safeGetUniform("BehindTranslucent").set(1);
                    try {
                        drawProxies(PoRenderTypes.filteredBlackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, CENTERS);
                    } finally {
                        body.safeGetUniform("BehindTranslucent").set(0);
                        body.setSampler("OpaqueDepth", null);
                    }
                }
                drawProxies(PoRenderTypes.blackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, CENTERS);
            } finally {
                view.popMatrix();
                RenderSystem.applyModelViewMatrix();
                CENTERS.clear();
            }
        }
    }

    private static boolean behindTranslucent(Vec3 camera, Vector3f center) {
        Minecraft mc = Minecraft.getInstance();
        return BlockGetter.traverseBlocks(camera, camera.add(center.x, center.y, center.z), mc.level, (level, pos) -> {
            var state = level.getBlockState(pos);
            if (state.isAir()) return null;
            if (!state.getFluidState().isEmpty()) return true;
            if (!state.canOcclude() && state.getRenderShape() == RenderShape.MODEL) {
                var model = mc.getBlockRenderer().getBlockModel(state);
                MODEL_RANDOM.setSeed(state.getSeed(pos));
                if (model.getRenderTypes(state, MODEL_RANDOM, ModelData.EMPTY).contains(RenderType.translucent())) {
                    return true;
                }
            }
            return null;
        }, level -> false);
    }

    private static void drawScene(RenderTarget main, List<Vector3f> centers) {
        if (shader == null || !capture(main, false, centers)) {
            drawProxies(PoRenderTypes.blackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, centers);
            return;
        }
        shader.setSampler("SceneColor", snapshot.getColorTextureId());
        shader.setSampler("SceneDepth", snapshot.getDepthTextureId());
        shader.safeGetUniform("LensRadius").set(RADIUS);
        drawProxies(PoRenderTypes.blackHoleLens(), RADIUS, centers);

        // Use the same pre-lens depth for the silhouette without rewriting world depth.
        var body = BlackHoleRenderer.getShader();
        body.setSampler("OpaqueDepth", snapshot.getDepthTextureId());
        body.safeGetUniform("LensRadius").set(RADIUS);
        try {
            drawProxies(PoRenderTypes.blackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, centers);
        } finally {
            body.safeGetUniform("LensRadius").set(0.0F);
            body.setSampler("OpaqueDepth", null);
        }
    }

    private static boolean capture(RenderTarget main, boolean depthOnly, List<Vector3f> centers) {
        if (!main.useDepth || GL30.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main.frameBufferId) return false;
        // Every deflected ray stays inside the projected proxy. Copy just the union,
        // plus a texel border for filtering. Near-plane intersections need the full view.
        float left = 1, bottom = 1, right = -1, top = -1;
        bounds:
        for (Vector3f center : centers) {
            if (!depthOnly && !hasLens(center)) continue;
            for (int i = 0; i < 8; i++) {
                CORNER.set(center.x + ((i & 1) == 0 ? -RADIUS : RADIUS),
                        center.y + ((i & 2) == 0 ? -RADIUS : RADIUS),
                        center.z + ((i & 4) == 0 ? -RADIUS : RADIUS), 1);
                CLIP_MATRIX.transform(CORNER);
                if (CORNER.w <= 0.05F) {
                    left = bottom = -1;
                    right = top = 1;
                    break bounds;
                }
                float x = CORNER.x / CORNER.w;
                float y = CORNER.y / CORNER.w;
                left = Math.min(left, x);
                right = Math.max(right, x);
                bottom = Math.min(bottom, y);
                top = Math.max(top, y);
            }
        }
        if (left >= right || bottom >= top) return false;
        int x0 = Math.max(0, (int) ((left + 1) * 0.5F * main.viewWidth) - 2);
        int x1 = Math.min(main.viewWidth, (int) ((right + 1) * 0.5F * main.viewWidth) + 3);
        int y0 = Math.max(0, (int) ((bottom + 1) * 0.5F * main.viewHeight) - 2);
        int y1 = Math.min(main.viewHeight, (int) ((top + 1) * 0.5F * main.viewHeight) + 3);
        try {
            if (snapshot == null || snapshot.width != main.width || snapshot.height != main.height
                    || snapshot.isStencilEnabled() != main.isStencilEnabled()) {
                release();
                snapshot = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
                if (main.isStencilEnabled()) snapshot.enableStencil();
                snapshot.setFilterMode(GL30.GL_LINEAR);
            }
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            if (depthOnly) {
                // A pack may use a different depth format, which rules out a depth blit.
                GlStateManager._bindTexture(snapshot.getDepthTextureId());
                GL30.glCopyTexSubImage2D(GL30.GL_TEXTURE_2D, 0, x0, y0, x0, y0, x1 - x0, y1 - y0);
                GlStateManager._bindTexture(0);
            } else {
                GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, snapshot.frameBufferId);
                GlStateManager._glBlitFrameBuffer(x0, y0, x1, y1, x0, y0, x1, y1,
                        GL30.GL_COLOR_BUFFER_BIT | GL30.GL_DEPTH_BUFFER_BIT, GL30.GL_NEAREST);
            }
        } finally {
            main.bindWrite(false);
        }

        return true;
    }

    private static boolean hasLens(Vector3f center) {
        float distanceSquared = center.lengthSquared();
        return distanceSquared > 0.5F * 0.5F && distanceSquared < 32 * 32;
    }

    private static void drawProxies(RenderType type, float extent, List<Vector3f> centers) {
        var buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        boolean lens = type == PoRenderTypes.blackHoleLens();
        for (Vector3f center : centers) {
            if (lens && !hasLens(center)) continue;
            BlackHoleRenderer.emitProxy(buffer, IDENTITY, center.x, center.y, center.z, extent);
        }
        type.draw(buffer.buildOrThrow());
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        collecting = false;
        CENTERS.clear();
        BEHIND_TRANSLUCENT.clear();
        release();
    }

    private static void release() {
        if (snapshot != null) {
            snapshot.destroyBuffers();
            snapshot = null;
        }
    }
}
