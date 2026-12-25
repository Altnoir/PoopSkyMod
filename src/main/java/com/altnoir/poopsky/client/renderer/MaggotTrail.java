package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.impl.WormNetwork;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.init.PoItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Arrays;

final class MaggotTrail {
    private static final MaggotModelRenderer MODEL = new MaggotModelRenderer();
    private static final Identifier SPARK = PoopSky.loc("maggot_spark");

    static void draw(MultiBufferSource buffers, PoseStack pose, Link link, Vec3[] path, double time, int preview,
                     WormRenderer.View view) {
        Minecraft mc = Minecraft.getInstance();
        Quaternionf camera = view == null ? mc.gameRenderer.getMainCamera().rotation() : view.camera();
        boolean highlight = view != null || preview != 0 || mc.player != null && mc.player.isHolding(PoItems.ITEM_ROUNDWORM.get());
        double[] distances = new double[path.length];
        for (int i = 1; i < path.length; i++) {
            distances[i] = distances[i - 1] + path[i].distanceTo(path[i - 1]);
        }
        double length = distances[path.length - 1];
        float size = view == null ? 1 : view.magnification();
        int count = Math.max(3, (int) (length * 2.8 / size));
        double seed = (link.id.hashCode() & 255) / 256.0;
        var spark = mc.getGuiSprites().getSprite(SPARK);
        VertexConsumer out = spark.wrap(buffers.getBuffer(RenderTypes.entityTranslucent(spark.atlasLocation())));
        for (int i = 0; i < count; i++) {
            double d = (i + (time * 0.018 + seed) % 1) / count * length;
            double shimmer = 0.5 + 0.5 * Math.sin(time * 0.13 + i * 4.2 + seed * 17);
            int alpha = (int) ((highlight ? 140 : 45) + shimmer * (highlight ? 110 : 96));
            int tint = preview == 0 ? 0xFFE3A5 : preview & 0xFFFFFF;
            float radius = (float) ((highlight ? 0.052 : 0.027) + 0.032 * shimmer);
            spark(out, pose, camera, sample(path, distances, d), radius * size, alpha << 24 | tint);
        }
        if (view != null) {
            double d = (time / 48 % 1) * length;
            Vec3 tangent = sample(path, distances, Math.min(length, d + 0.12))
                    .subtract(sample(path, distances, Math.max(0, d - 0.12)));
            float fade = (float) Math.min(1, Math.min(d, length - d) / (0.4 * size));
            if (fade > 0.05F) drawCarrier(buffers, pose, camera, sample(path, distances, d), tangent,
                    ItemStack.EMPTY, 1.65F * size * fade, (float) (time % 1000));
            return;
        }
        for (var batch : link.dispatches) {
            double travelled = (time - batch.tick()) * WormNetwork.CARRIER_SPEED;
            if (travelled < 0 || travelled > length + 1.2 || batch.cargo().isEmpty()) continue;
            if (travelled >= length) {
                float fade = (float) (1 - (travelled - length) / 1.2);
                var flash = spark.wrap(buffers.getBuffer(RenderTypes.entityTranslucent(spark.atlasLocation())));
                spark(flash, pose, camera, path[path.length - 1], 0.21F * fade, (int) (255 * fade) << 24 | 0xFFF4BC);
                continue;
            }
            Vec3 position = sample(path, distances, travelled);
            Vec3 tangent = sample(path, distances, Math.min(length, travelled + 0.12))
                    .subtract(sample(path, distances, Math.max(0, travelled - 0.12)));
            float scale = Mth.clamp((float) (Math.min(travelled, length - travelled) / 0.26), 0.2F, 1);
            float age = (float) (time - batch.tick() + seed * 10);
            drawCarrier(buffers, pose, camera, position, tangent, batch.cargo(), scale, age);
        }
    }

    // Use arc length rather than the Bézier parameter so a carrier never stalls near a socket.
    private static Vec3 sample(Vec3[] path, double[] distances, double distance) {
        int index = Arrays.binarySearch(distances, distance);
        if (index >= 0) return path[index];
        int end = -index - 1;
        double t = (distance - distances[end - 1]) / (distances[end] - distances[end - 1]);
        return path[end - 1].lerp(path[end], t);
    }

    private static void drawCarrier(MultiBufferSource buffers, PoseStack pose, Quaternionf camera, Vec3 position,
                                    Vec3 tangent, ItemStack cargo, float scale, float age) {
        Minecraft mc = Minecraft.getInstance();
        // The larva faces local -Z. Keep the middle segment on the curve and its back under the cargo.
        float yaw = (float) Math.atan2(-tangent.x, -tangent.z);
        float pitch = (float) Math.atan2(tangent.y, tangent.horizontalDistance());
        Quaternionf orientation = new Quaternionf().rotationYXZ(yaw, pitch, 0);
        pose.pushPose();
        pose.translate(position.x, position.y, position.z);
        pose.mulPose(orientation);
        float size = 0.64F * scale;
        pose.scale(size, size, size);
        pose.translate(0, -2 / 16.0, -1 / 16.0);
        MODEL.render(pose, buffers, DyeColor.WHITE, age, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        if (!cargo.isEmpty()) {
            pose.translate(0, 6.5 / 16.0, 1 / 16.0);
            pose.mulPose(orientation.conjugate());
            pose.mulPose(camera);
            pose.scale(0.38F, 0.38F, 0.38F);
            mc.getItemRenderer().renderStatic(cargo, ItemDisplayContext.GUI, LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, 0);
        }
        pose.popPose();
    }

    private static void spark(VertexConsumer out, PoseStack pose, Quaternionf camera, Vec3 point, float size, int color) {
        pose.pushPose();
        pose.translate(point.x, point.y, point.z);
        pose.mulPose(camera);
        Matrix4f matrix = pose.last().pose();
        vertex(out, matrix, -size, -size, 0, 1, color);
        vertex(out, matrix, size, -size, 1, 1, color);
        vertex(out, matrix, size, size, 1, 0, color);
        vertex(out, matrix, -size, size, 0, 0, color);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, float x, float y, int u, int v, int color) {
        out.addVertex(matrix, x, y, 0).setColor(color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 0, 1);
    }
}
