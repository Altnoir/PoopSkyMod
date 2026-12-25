package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.content.block.entity.AnusBlockEntity;
import com.altnoir.poopsky.content.block.p.AnusBlock;
import com.altnoir.poopsky.content.block.renderer.GlassJarBlockEntityRenderer;
import com.altnoir.poopsky.content.item.p.RoundwormPipeItem;
import com.altnoir.poopsky.impl.WormNetwork;
import com.altnoir.poopsky.impl.WormNetwork.Flow;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.impl.WormNetwork.Port;
import com.altnoir.poopsky.init.PoComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

public final class WormRenderer implements BlockEntityRenderer<AnusBlockEntity, WormRenderer.State> {
    private static final double FLUID_RADIUS = 0.079;
    private static final int RESTING = 0xFFFFDFBA;
    private static final double TICKS_PER_BLOCK = 5;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final double FACE_OFFSET = 0.5 - AnusBlock.DEPTH / 16.0;

    public WormRenderer(BlockEntityRendererProvider.Context context) {}

    public static void preview(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof RoundwormPipeItem item)) return;
        var start = stack.get(PoComponents.WORM_START);
        if (start == null) return;
        var tag = start.copyTag();
        if (!mc.level.dimension().identifier().toString().equals(tag.getStringOr("Dim", ""))) return;
        Port a = new Port(BlockPos.of(tag.getLongOr("Pos", 0L)), Direction.from3DDataValue(tag.getIntOr("Face", 0)));
        if (!a.pos().closerToCenterThan(mc.player.position(), WormNetwork.RANGE + 8)) return;
        if (!a.equals(Port.at(mc.level, a.pos()))) return;
        var pose = event.getPoseStack();
        var collector = event.getSubmitNodeCollector();
        Vec3 relative = Vec3.atLowerCornerOf(a.pos()).subtract(event.getLevelRenderState().cameraRenderState.pos);
        pose.pushPose();
        pose.translate(relative.x, relative.y, relative.z);
        Vec3 n = a.face().getUnitVec3();
        Vec3 right = n.cross(n.y == 0 ? UP : EAST).scale(0.25);
        Vec3 up = n.cross(right);
        Vec3 center = new Vec3(0.5, 0.5, 0.5).subtract(n.scale(FACE_OFFSET - 0.001));
        collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (point, out) -> {
        var matrix = point.pose();
        vertex(out, matrix, center.subtract(right).subtract(up), 0xA068FFD4);
        vertex(out, matrix, center.add(right).subtract(up), 0xA068FFD4);
        vertex(out, matrix, center.add(right).add(up), 0xA068FFD4);
        vertex(out, matrix, center.subtract(right).add(up), 0xA068FFD4);
        });
        if (mc.player.isShiftKeyDown() && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            Port b = Port.at(mc.level, hit.getBlockPos());
            if (b != null && !a.pos().equals(b.pos())) {
                boolean valid = a.pos().distSqr(b.pos()) <= WormNetwork.RANGE * WormNetwork.RANGE
                        && !a.machine().equals(b.machine())
                        && mc.level.getBlockEntity(b.pos()) instanceof AnusBlockEntity target
                        && target.view.size() < WormNetwork.LIMIT;
                if (mc.level.getBlockEntity(a.pos()) instanceof AnusBlockEntity source) {
                    valid &= source.view.size() < WormNetwork.LIMIT;
                    for (Link link : source.view) {
                        if (link.kind == item.kind() && link.other(a.pos()).equals(b)) {
                            valid = false;
                            break;
                        }
                    }
                }
                Link preview = new Link(mc.player.getUUID(), a, b, item.kind(), false);
                tube(collector, pose, preview, mc.level.getGameTime(), valid ? 0x8868FFD4 : 0x88FF4141);
            }
        }
        pose.popPose();
    }

    // Use the local connector's complete list, including incoming branches. UUID order
    // keeps a socket on the same side after flow reversal or a chunk reload.
    private static Vec3 socket(Port port, Link current, Vec3 normal) {
        Vec3 center = new Vec3(0.5, 0.5, 0.5).subtract(normal.scale(FACE_OFFSET));
        var level = Minecraft.getInstance().level;
        if (level == null || !level.hasChunkAt(port.pos())
                || !(level.getBlockEntity(port.pos()) instanceof AnusBlockEntity connector)) return center;
        int rank = 0, count = 1;
        for (Link link : connector.view) {
            int order = Integer.compare(current.kind, link.kind);
            if (order == 0) order = link.id.compareTo(current.id);
            if (order == 0) continue;
            if (order < 0) rank++;
            count++;
        }
        if (count == 1) return center;
        Vec3 right = normal.cross(normal.y == 0 ? UP : EAST);
        Vec3 vertical = normal.cross(right);
        int outer = count <= 7 ? Math.min(6, count) : Math.min(count - 1, 11);
        boolean inner = rank >= outer;
        int size = inner ? count - outer : outer;
        if (size == 1) return center;
        double angle = 2 * Math.PI * (inner ? rank - outer + 0.5 : rank) / size;
        double radius = inner ? 0.075 : current.kind == 2 ? 0.13 : 0.16;
        return center.add(right.scale(radius * Math.cos(angle))).add(vertical.scale(radius * Math.sin(angle)));
    }

    private static void tube(SubmitNodeCollector collector, PoseStack pose, Link link, double time, int preview) {
        tube(collector, pose, link, time, preview, null);
    }

    // Return the rendered centerline in source-port coordinates for picking in the mini viewport.
    static Vec3[] tube(SubmitNodeCollector collector, PoseStack pose, Link link, double time, int preview, View view) {
        Vec3 n = link.from.face().getUnitVec3();
        Vec3 m = link.to.face().getUnitVec3();
        Vec3 a = socket(link.from, link, n);
        Vec3 b = Vec3.atLowerCornerOf(link.to.pos().subtract(link.from.pos())).add(socket(link.to, link, m));
        Vec3 delta = b.subtract(a);
        double length = delta.length();
        Vec3 lateral = delta.cross(Math.abs(delta.normalize().y) > 0.95 ? EAST : UP).normalize();
        Vec3 up = lateral.cross(delta.normalize());
        double bend = Math.min(link.kind == 0 ? 0.45 : 1.8, length * 0.35);
        double age = time - link.pulse;
        boolean energy = link.kind == 2;
        boolean fluid = link.kind == 1;
        Vec3 camera = view == null ? Minecraft.getInstance().gameRenderer.getMainCamera().position()
                .subtract(Vec3.atLowerCornerOf(link.from.pos()))
                : new Vec3(view.camera().transform(new Vector3f(0, 0, 10000)));
        double distance = view == null ? Math.max(0, camera.distanceTo(new Vec3(0.5, 0.5, 0.5)) - length) : 0;
        int steps = 12 + (int) (length * (distance < 24 ? 6 : 3));
        // Continuous oscillations with independent phases avoid frame-to-frame random jitter.
        double seed = (link.id.hashCode() & 65535) / 65536.0;
        double clock = time * (0.037 + seed * 0.021) + seed * 73;
        double sway = Math.min(1, length * 0.35);
        double radius = FLUID_RADIUS * (view == null ? 1 : view.magnification());
        double thickness = energy ? radius * 1.5 : radius;
        double arcLength = 0;
        int baseColor = preview != 0 ? preview : 0xFFFFFFFF;
        Vec3[] path = new Vec3[steps + 1];
        double[] widths = link.kind == 0 ? null : new double[steps + 1];
        int[] colors = link.kind == 0 ? null : new int[steps + 1];
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps, u = 1 - t;
            double phase = link.kind * 2.094 + t * 5 + time * (fluid ? 0.025 : 0.012);
            double wave = Math.sin(t * length * 3.2 - time * (energy ? 0.08 : 0.16) + seed * 31);
            double envelope = 4 * t * u;
            double dx = Math.cos(phase) * 0.19 + wave * 0.045;
            double dy = Math.sin(phase) * 0.19;
            if (!fluid) {
                dx *= 0.55;
                dy *= 0.55;
            } else {
                dx += sway * (0.12 * Math.sin(clock + t * 7) + 0.045 * Math.cos(clock * 1.73 - t * 11));
                dy += sway * (0.10 * Math.sin(clock * 0.71 - t * 5) + 0.04 * wave);
            }
            Vec3 point = a.lerp(b, t * t * (3 - 2 * t))
                    .add(n.scale(3 * bend * t * u * u)).add(m.scale(3 * bend * t * t * u))
                    .add(lateral.scale(dx * envelope))
                    .add(up.scale(dy * envelope))
                    .add(0, -Math.min(length * 0.22, 5) * t * u, 0);
            path[i] = point;
            if (link.kind == 0) continue;
            if (view != null) {
                // The GUI shows direction even when the source is idle or out of client tracking range.
                double pulse = Math.pow(0.5 + 0.5 * Math.cos(12 * t - time * 0.24), 5);
                widths[i] = thickness * (1 + 0.27 * pulse);
                colors[i] = energy ? ARGB.srgbLerp((float) pulse, 0xFF992D48, 0xFFFFE599) : RESTING;
                continue;
            }
            colors[i] = baseColor;
            if (energy) {
                if (i > 0) arcLength += point.distanceTo(path[i - 1]);
                double strength = 0;
                for (var dispatch : link.dispatches) {
                    double offset = (time - dispatch.tick()) * 0.4 - arcLength;
                    if (Math.abs(offset) < 0.7) strength = Math.max(strength, 1 - offset * offset / 0.49);
                }
                widths[i] = thickness + envelope * (wave * 0.005 + strength * 0.032);
                if (preview == 0) colors[i] = ARGB.srgbLerp((float) strength, 0xFF992D48, 0xFFFFF5C8);
            } else {
                double bulge = link.displayFluid.isEmpty() ? 0 : Math.exp(-Math.pow((t - age % 12 / 11) * 10, 2));
                widths[i] = thickness + envelope * (wave * 0.008 + bulge * 0.015);
            }
        }
        if (link.kind == 0) {
            MaggotTrail.draw(collector, pose, link, path, time, preview, view);
            return path;
        }
        if (fluid && preview == 0 && view == null) tintFlow(link, path, colors, time);
        WormRibbon ribbon = new WormRibbon(steps, radius * 2 / 8);
        ribbon.build(path, widths, colors, camera);
        ribbon.draw(collector, pose, link.kind);
        return path;
    }

    @Override
    public AABB getRenderBoundingBox(AnusBlockEntity port) {
        AABB bounds = new AABB(port.getBlockPos());
        for (var link : port.view) bounds = bounds.minmax(new AABB(link.other(port.getBlockPos()).pos()));
        return bounds.inflate(3);
    }

    private static void tintFlow(Link link, Vec3[] path, int[] colors, double time) {
        // Each point shows the inlet state at the time its contents left the source.
        // Walk the changes backwards once, even if several short bursts are in flight.
        var changes = link.flowHistory;
        int index = changes.size() - 1;
        int current = index >= 0 ? tint(changes.get(index)) : RESTING;
        int previous = index > 0 ? tint(changes.get(index - 1)) : RESTING;
        double sample = time;
        for (int i = 0; i < path.length; i++) {
            if (i > 0) sample -= path[i].distanceTo(path[i - 1]) * TICKS_PER_BLOCK;
            while (index >= 0 && changes.get(index).tick() > sample) {
                index--;
                current = previous;
                previous = index > 0 ? tint(changes.get(index - 1)) : RESTING;
            }
            float blend = index < 0 ? 1 : Mth.clamp((float) ((sample - changes.get(index).tick()) / 2), 0, 1);
            colors[i] = ARGB.srgbLerp(blend, previous, current);
        }
    }

    private static int tint(Flow change) {
        if (change.fluid().isEmpty()) return RESTING;
        int liquid = GlassJarBlockEntityRenderer.getFluidColor(change.fluid());
        return ARGB.srgbLerp(0.72F, RESTING, liquid | 0xFF000000);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 v, int color) {
        out.addVertex(matrix, (float) v.x, (float) v.y, (float) v.z).setColor(color);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AnusBlockEntity port, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(port, state, partial, camera, overlay);
        state.time = port.getLevel().getGameTime() + partial;
        state.links = port.view.stream().filter(link -> link.from.pos().equals(port.getBlockPos())).toList();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var link : state.links) tube(collector, pose, link, state.time, 0);
    }

    public static class State extends BlockEntityRenderState {
        private double time;
        private List<Link> links = List.of();
    }

    @Override
    public int getViewDistance() {
        return 64 + WormNetwork.RANGE;
    }

    record View(Quaternionf camera, float pixelsPerBlock) {
        float magnification() {
            return Mth.clamp(19 / pixelsPerBlock, 1, 4);
        }
    }
}
