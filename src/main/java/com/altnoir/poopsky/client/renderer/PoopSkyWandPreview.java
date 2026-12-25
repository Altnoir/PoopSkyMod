package com.altnoir.poopsky.client.renderer;

import net.minecraft.server.level.progress.LevelLoadListener.Stage;
import com.altnoir.poopsky.content.item.p.PoopSkyWandItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.model.data.ModelData;
import org.joml.Vector3f;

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

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || preview == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!active(mc) || mc.level == null || preview.state().getRenderShape() != RenderShape.MODEL) return;

        var pos = preview.pos();
        if (!event.getFrustum().isVisible(new AABB(pos))) return;
        var camera = event.getCamera().getPosition();
        var poses = event.getPoseStack();
        poses.pushPose();
        try {
            poses.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            var buffers = mc.renderBuffers().bufferSource();
            var solid = buffers.getBuffer(Sheets.solidBlockSheet());
            var overlay = buffers.getBuffer(RenderType.debugStructureQuads());
            // 沿视线将标记略微前移。纯色批次只测试深度，不写回，避免共面的斜纹和底色相互遮挡。
            var markingPose = poses.last().copy();
            markingPose.pose().scaleLocal(0.99975586F, 0.99975586F, 0.99975586F);
            var state = preview.state();
            var model = mc.getBlockRenderer().getBlockModel(state);
            int light = LevelRenderer.getLightColor(mc.level, pos);
            // 整数刻先取模再插值，长时间运行时仍能平滑移动。只改变标记，保留方块本身的光照。
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            float phase = (event.getRenderTick() % PULSE_TICKS + partial) / PULSE_TICKS;
            float pulse = 0.5F - 0.5F * Mth.cos(Mth.TWO_PI * phase);
            int wash = ARGB.color(Math.round(14 + 44 * pulse), 255, 118, 0);
            int stripe = ARGB.color(Math.round(24 + 34 * pulse), 255, 147, 0);
            float scroll = (event.getRenderTick() % SCROLL_TICKS + partial) / SCROLL_TICKS * STRIPE_GAP;
            long seed = state.getSeed(pos);
            RANDOM.setSeed(seed);
            for (var layer : model.getRenderTypes(state, RANDOM, ModelData.EMPTY)) {
                // null 对应不参与面剔除的四边形，楼梯、栅栏等模型也需要这一组。
                for (int i = 0; i <= FACES.length; i++) {
                    Direction face = i < FACES.length ? FACES[i] : null;
                    RANDOM.setSeed(seed);
                    for (var quad : model.getQuads(state, face, RANDOM, ModelData.EMPTY, layer)) {
                        int color = quad.isTinted() ? mc.getBlockColors().getColor(state, mc.level, pos, quad.getTintIndex()) : -1;
                        solid.putBulkData(poses.last(), quad, ARGB.red(color) / 255.0F,
                                ARGB.green(color) / 255.0F, ARGB.blue(color) / 255.0F,
                                1.0F, light, OverlayTexture.NO_OVERLAY);
                        drawMarkings(markingPose, overlay, quad, wash, stripe, scroll);
                    }
                }
            }
            buffers.endBatch(Sheets.solidBlockSheet());
            buffers.endBatch(RenderType.debugStructureQuads());
        } finally {
            poses.popPose();
        }
    }

    private static void drawMarkings(PoseStack.Pose pose, VertexConsumer out, BakedQuad quad,
                                     int wash, int stripe, float scroll) {
        int[] data = quad.getVertices();
        for (int i = 0; i < 4; i++) {
            int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
            POINTS[i].set(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]),
                    Float.intBitsToFloat(data[offset + 2]));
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
