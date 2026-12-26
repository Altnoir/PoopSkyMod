package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.compat.iris.IrisCompat;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BlackHoleLens {
    public static final float RADIUS = 1.2F;
    private static final List<Vector3f> CENTERS = new ArrayList<>();
    private static final List<Vector3f> BEHIND_TRANSLUCENT = new ArrayList<>();
    private static final Comparator<Vector3f> FAR_FIRST = Comparator.comparingDouble((Vector3f v) -> v.lengthSquared()).reversed();
    private static final Matrix4f CLIP_MATRIX = new Matrix4f();
    private static final Vector4f CORNER = new Vector4f();
    private static final PoseStack.Pose IDENTITY = new PoseStack().last();
    private static TextureTarget snapshot;
    private static boolean collecting;
    private static boolean shaderPack;
    private static boolean savedOpaqueDepth;

    private BlackHoleLens() {
    }

    static boolean queue(PoseStack pose, float x, float y, float z) {
        if (!collecting) return false;
        CENTERS.add(pose.last().pose().transformPosition(x, y, z, new Vector3f()));
        return true;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event instanceof RenderLevelStageEvent.AfterSky) {
            CENTERS.clear();
            BEHIND_TRANSLUCENT.clear();
            collecting = true;
            savedOpaqueDepth = false;
        } else if (event instanceof RenderLevelStageEvent.AfterTranslucentFeatures) {
            collecting = false;
            if (CENTERS.isEmpty()) return;
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            shaderPack = PoMods.IRIS.isLoaded() && IrisCompat.isShaderPackInUse();
            CENTERS.sort(FAR_FIRST);
            CLIP_MATRIX.set(event.getLevelRenderState().cameraRenderState.projectionMatrix).mul(event.getModelViewMatrix());
            if (shaderPack) {
                savedOpaqueDepth = capture(main, true, CENTERS);
                return;
            }

            // Let vanilla composite foreground water and glass over the sphere.
            // Lenses in front of water need the fully composited shoreline instead.
            Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
            CENTERS.removeIf(center -> {
                if (hasLens(center) && !behindTranslucent(camera, center)) return false;
                BEHIND_TRANSLUCENT.add(center);
                return true;
            });
            if (!BEHIND_TRANSLUCENT.isEmpty()) {
                drawScene(main, BEHIND_TRANSLUCENT);
            }
        } else if (event instanceof RenderLevelStageEvent.AfterLevel && !CENTERS.isEmpty()) {
            // Fabulous and shader packs finish compositing after the particle pass.
            var view = RenderSystem.getModelViewStack();
            view.pushMatrix().mul(event.getModelViewMatrix());
            try {
                if (!shaderPack) {
                    drawScene(Minecraft.getInstance().getMainRenderTarget(), CENTERS);
                    return;
                }
                if (savedOpaqueDepth) {
                    drawProxies(PoRenderTypes.filteredBlackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, CENTERS);
                }
                drawProxies(PoRenderTypes.blackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, CENTERS);
            } finally {
                view.popMatrix();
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
                var model = mc.getModelManager().getBlockStateModelSet().get(state);
                if (model.hasMaterialFlag(level, pos, state, BakedQuad.FLAG_TRANSLUCENT)) return true;
            }
            return null;
        }, level -> false);
    }

    private static void drawScene(RenderTarget main, List<Vector3f> centers) {
        if (!capture(main, false, centers)) {
            drawProxies(PoRenderTypes.blackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, centers);
            return;
        }
        drawProxies(PoRenderTypes.blackHoleLens(), RADIUS, centers);
        drawProxies(PoRenderTypes.lensedBlackHole(), BlackHoleRenderer.PROXY_HALF_EXTENT, centers);
    }

    private static boolean capture(RenderTarget main, boolean depthOnly, List<Vector3f> centers) {
        if (!main.useDepth) return false;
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
        int x0 = Math.max(0, (int) ((left + 1) * 0.5F * main.width) - 2);
        int x1 = Math.min(main.width, (int) ((right + 1) * 0.5F * main.width) + 3);
        int y0 = Math.max(0, (int) ((bottom + 1) * 0.5F * main.height) - 2);
        int y1 = Math.min(main.height, (int) ((top + 1) * 0.5F * main.height) + 3);
        if (x0 >= x1 || y0 >= y1) return false;
        if (snapshot == null || snapshot.width != main.width || snapshot.height != main.height
                || snapshot.useStencil != main.useStencil) {
            release();
            snapshot = new TextureTarget("PoopSky black hole lens", main.width, main.height, true, main.useStencil);
        }
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(main.getDepthTexture(), snapshot.getDepthTexture(), 0, x0, y0, x0, y0,
                x1 - x0, y1 - y0);
        if (!depthOnly) {
            encoder.copyTextureToTexture(main.getColorTexture(), snapshot.getColorTexture(), 0, x0, y0, x0, y0,
                    x1 - x0, y1 - y0);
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
        var mesh = buffer.build();
        if (mesh == null) return;
        if (type == PoRenderTypes.blackHole()) {
            type.draw(mesh);
            return;
        }
        var nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        PoEffectDraw.draw(type, mesh, pass -> {
            if (lens) {
                var linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                pass.bindTexture("SceneColor", snapshot.getColorTextureView(), linear);
                pass.bindTexture("SceneDepth", snapshot.getDepthTextureView(), nearest);
            } else {
                pass.bindTexture("OpaqueDepth", snapshot.getDepthTextureView(), nearest);
            }
        });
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
