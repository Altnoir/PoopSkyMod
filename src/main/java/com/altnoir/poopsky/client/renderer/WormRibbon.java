package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class WormRibbon {
    private static final Identifier FLUID = PoopSky.loc("roundworm_pipe_fluid");
    private static final Identifier ENERGY = PoopSky.loc("roundworm_pipe_energy");
    private final Edge[] edges;
    private final double tileLength;
    WormRibbon(int steps, double pixelSize) {
        edges = new Edge[steps + 1];
        // Both sprites repeat every 32 pixels, independent of their widths and pulses.
        tileLength = 32 * pixelSize;
    }

    private static void quad(VertexConsumer out, Matrix4f matrix, TextureAtlasSprite sprite, Edge a, Edge b, float v0, float v1) {
        float top = sprite.getV(v0);
        float bottom = sprite.getV(v1);
        vertex(out, matrix, a.left, sprite.getU0(), top, a.color);
        vertex(out, matrix, a.right, sprite.getU1(), top, a.color);
        vertex(out, matrix, b.right, sprite.getU1(), bottom, b.color);
        vertex(out, matrix, b.left, sprite.getU0(), bottom, b.color);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 point, float u, float v, int color) {
        out.addVertex(matrix, (float) point.x, (float) point.y, (float) point.z)
                .setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    void build(Vec3[] path, double[] widths, int[] colors, Vec3 eye) {
        Vec3 previous = null;
        double distance = 0;
        for (int i = 0; i < path.length; i++) {
            Vec3 point = path[i];
            if (i > 0) distance += point.distanceTo(path[i - 1]);
            Vec3 tangent = path[Math.min(i + 1, path.length - 1)].subtract(path[Math.max(0, i - 1)]).normalize();
            Vec3 side = tangent.cross(eye.subtract(point).normalize());
            // Looking down the tube makes the cross product singular. Keep the previous
            // edge orientation through the turn so neighboring quads never cross.
            if (side.lengthSqr() < 1.0E-6) {
                side = previous != null ? previous : tangent.cross(Math.abs(tangent.y) < 0.95
                        ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
            }
            side = side.normalize();
            if (previous != null && previous.dot(side) < 0) side = side.reverse();
            previous = side;
            Vec3 offset = side.scale(widths[i]);
            edges[i] = new Edge(point.subtract(offset), point.add(offset), (float) (distance / tileLength), colors[i]);
        }
    }

    void draw(SubmitNodeCollector collector, PoseStack poses, int kind) {
        Identifier skin = kind == 1 ? FLUID : ENERGY;
        // The GUI atlas animates narrow sprites without reducing the block atlas mip level.
        var sprite = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(skin);
        collector.submitCustomGeometry(poses, RenderTypes.entityCutout(sprite.atlasLocation()), (pose, vertices) -> {
            var matrix = pose.pose();
            for (int i = 1; i < edges.length; i++) {
                Edge a = edges[i - 1], b = edges[i];
                // Split at tile boundaries and map each tile into the sprite's atlas rectangle.
                int tile = (int) a.v;
                while (tile + 1 < b.v) {
                    Edge seam = a.split(b, tile + 1);
                    quad(vertices, matrix, sprite, a, seam, a.v - tile, 1);
                    a = seam;
                    tile++;
                }
                quad(vertices, matrix, sprite, a, b, a.v - tile, b.v - tile);
            }
        });
    }

    private record Edge(Vec3 left, Vec3 right, float v, int color) {
        Edge split(Edge end, int boundary) {
            float fraction = (boundary - v) / (end.v - v);
            return new Edge(left.lerp(end.left, fraction), right.lerp(end.right, fraction), boundary,
                    ARGB.srgbLerp(fraction, color, end.color));
        }
    }
}
