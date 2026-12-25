package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.content.item.p.PoopSkyWandItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Vector3f;

import java.util.ArrayList;

public final class PoopSkyWandPreview {
    private static final int PULSE_TICKS = 48;
    private static final int SCROLL_TICKS = 16;
    private static final float STRIPE_GAP = 0.25F;
    private static final float STRIPE_WIDTH = 0.06F;
    private static final Vector3f[] POINTS = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    private static final Direction[] FACES = Direction.values();
    private static final RandomSource RANDOM = RandomSource.create();
    private static PoopSkyWandItem.Placement preview;

    private PoopSkyWandPreview() {
    }

    private static boolean active(Minecraft mc) {
        return mc.player != null && mc.player == mc.getCameraEntity() && mc.screen == null && !mc.options.hideGui
                && mc.player.getMainHandItem().getItem() instanceof PoopSkyWandItem;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        preview = active(mc) ? PoopSkyWandItem.findPlacement(mc.player) : null;
    }

    public static void onRenderLevel(SubmitCustomGeometryEvent event) {
        if (preview == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc) || mc.level == null || preview.state().getRenderShape() != RenderShape.MODEL) return;
        var position = preview.pos();
        var camera = event.getLevelRenderState().cameraRenderState;
        if (!camera.cullFrustum.isVisible(new AABB(position))) return;
        var poses = event.getPoseStack();
        var collector = event.getSubmitNodeCollector();
        var level = mc.level;
        var state = preview.state();
        poses.pushPose();
        poses.translate(position.getX() - camera.pos.x, position.getY() - camera.pos.y, position.getZ() - camera.pos.z);
        var block = new BlockModelRenderState();
        mc.getBlockModelResolver().update(block, state, BlockDisplayContext.create());
        block.submit(poses, collector, LevelRenderer.getLightCoords(level, position), OverlayTexture.NO_OVERLAY, 0);

        var parts = new ArrayList<BlockStateModelPart>();
        var model = mc.getModelManager().getBlockStateModelSet().get(state);
        RANDOM.setSeed(state.getSeed(position));
        model.collectParts(level, position, state, RANDOM, parts);
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        long gameTime = level.getGameTime();
        float phase = (gameTime % PULSE_TICKS + partial) / PULSE_TICKS;
        float pulse = 0.5F - 0.5F * Mth.cos(Mth.TWO_PI * phase);
        int wash = ARGB.color(Math.round(14 + 44 * pulse), 255, 118, 0);
        int stripe = ARGB.color(Math.round(24 + 34 * pulse), 255, 147, 0);
        float scroll = (gameTime % SCROLL_TICKS + partial) / SCROLL_TICKS * STRIPE_GAP;
        poses.last().pose().scaleLocal(0.99975586F, 0.99975586F, 0.99975586F);
        collector.submitCustomGeometry(poses, RenderTypes.debugQuads(), (pose, overlay) -> {
            for (var part : parts) {
                for (int i = 0; i <= FACES.length; i++) {
                    Direction face = i < FACES.length ? FACES[i] : null;
                    for (var quad : part.getQuads(face)) drawMarkings(pose, overlay, quad, wash, stripe, scroll);
                }
            }
        });
        poses.popPose();
    }

    private static void drawMarkings(PoseStack.Pose pose, VertexConsumer out, BakedQuad quad,
                                     int wash, int stripe, float scroll) {
        for (int i = 0; i < 4; i++) {
            POINTS[i].set(quad.position(i));
            var point = POINTS[i];
            out.addVertex(pose, point.x, point.y, point.z).setColor(wash);
        }

        // 两个三角面从相反的顶点量距离，反向偏移才能让同一条斜纹连续穿过对角线。
        for (int i = 0; i < 4; i += 2) {
            var origin = POINTS[i];
            var next = POINTS[i + 1];
            var previous = POINTS[(i + 3) % 4];
            float start = i == 0 ? scroll - STRIPE_GAP : -scroll - STRIPE_WIDTH;
            for (float t = start; t < 1; t += STRIPE_GAP) {
                if (t + STRIPE_WIDTH <= 0) continue;
                float low = Math.max(0, t);
                float high = Math.min(1, t + STRIPE_WIDTH);
                stripePoint(pose, out, origin, next, low, stripe);
                stripePoint(pose, out, origin, next, high, stripe);
                stripePoint(pose, out, origin, previous, high, stripe);
                stripePoint(pose, out, origin, previous, low, stripe);
            }
        }
    }

    private static void stripePoint(PoseStack.Pose pose, VertexConsumer out, Vector3f from, Vector3f to, float t, int color) {
        out.addVertex(pose, from.x + t * (to.x - from.x), from.y + t * (to.y - from.y), from.z + t * (to.z - from.z))
                .setColor(color);
    }
}
