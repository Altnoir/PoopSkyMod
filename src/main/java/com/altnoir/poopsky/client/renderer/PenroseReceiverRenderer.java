package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.content.block.p.PenroseReceiverBlock;
import com.altnoir.poopsky.impl.PenroseProgress;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.TreeModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.tree.TreeBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Locale;

public final class PenroseReceiverRenderer implements BlockEntityRenderer<PenroseReceiverBlockEntity, PenroseReceiverRenderer.State> {
    private static final String KEY = "gui.poopsky.penrose_receiver.";
    private static final RenderType RING = RenderTypes.entityCutout(PoopSky.loc("textures/models/penrose_ring.png"));
    private static final int GOLD = 0xFFFFCE59;
    private static final int BRIGHT = LightCoordsUtil.FULL_BRIGHT;
    // The recessed face in penrose_receiver.json is at Z = -6, measured from the block's Z = 8 center.
    private static final double BACK_PANEL_Z = (8.0 - (-6.0)) / 16.0;
    private static final double PANEL_CLEARANCE = 1.0 / 256.0;
    private final Font font;
    private TreeBedrockModel model;
    private TreeModelInstance ring;

    public PenroseReceiverRenderer(BlockEntityRendererProvider.Context context) {
        font = context.font();
    }

    private static void background(Matrix4f matrix, VertexConsumer out) {
        out.addVertex(matrix, 0, 0, 0).setUv(0, 0);
        out.addVertex(matrix, 0, 200, 0).setUv(0, 1);
        out.addVertex(matrix, 200, 200, 0).setUv(1, 1);
        out.addVertex(matrix, 200, 0, 0).setUv(1, 0);
    }

    private static String percent(int amount, int total) {
        long value = Math.round(1000.0 * amount / total);
        if (amount < total) value = Math.min(999, value);
        return value / 10 + "." + value % 10 + "%";
    }

    private static String power(long value) {
        if (value < 1000) return value + " FE/t";
        if (value < 1_000_000) return String.format(Locale.ROOT, "%.1f kFE/t", value / 1e3);
        if (value < 1_000_000_000) return String.format(Locale.ROOT, "%.1f MFE/t", value / 1e6);
        return String.format(Locale.ROOT, "%.1f GFE/t", value / 1e9);
    }

    private static Component label(String key, String value, int color) {
        return Component.translatable(KEY + key).append(" ").append(Component.literal(value).withColor(color));
    }

    private static void segment(VertexConsumer out, Matrix4f matrix, Matrix4f projection, float x, float y,
                                float x2, float y2, float z, int color) {
        var a = projection.transformPosition(x, y, z, new Vector3f());
        var b = projection.transformPosition(x2, y2, z, new Vector3f());
        line(out, matrix, a.x, a.y, b.x, b.y, 0.85F, color);
    }

    private static void line(VertexConsumer out, Matrix4f matrix, float x, float y, float x2, float y2, float width, int color) {
        float scale = width * 0.5F / Math.max(0.001F, (float) Math.hypot(x2 - x, y2 - y));
        float dx = (y2 - y) * scale, dy = (x - x2) * scale;
        out.addVertex(matrix, x - dx, y - dy, 8).setColor(color);
        out.addVertex(matrix, x2 - dx, y2 - dy, 8).setColor(color);
        out.addVertex(matrix, x2 + dx, y2 + dy, 8).setColor(color);
        out.addVertex(matrix, x + dx, y + dy, 8).setColor(color);
    }

    private static void frame(VertexConsumer out, Matrix4f matrix, float x, float y, float right, float bottom, int color) {
        rect(out, matrix, x, y, right, y + 0.8F, color);
        rect(out, matrix, x, bottom - 0.8F, right, bottom, color);
        rect(out, matrix, x, y + 0.8F, x + 0.8F, bottom - 0.8F, color);
        rect(out, matrix, right - 0.8F, y + 0.8F, right, bottom - 0.8F, color);
    }

    private static void rect(VertexConsumer out, Matrix4f matrix, float x, float y, float right, float bottom, int color) {
        out.addVertex(matrix, x, bottom, 8).setColor(color);
        out.addVertex(matrix, right, bottom, 8).setColor(color);
        out.addVertex(matrix, right, y, 8).setColor(color);
        out.addVertex(matrix, x, y, 8).setColor(color);
    }

    @Override
    public AABB getRenderBoundingBox(PenroseReceiverBlockEntity block) {
        return new AABB(block.getBlockPos()).inflate(1);
    }

    @Override
    public boolean shouldRender(PenroseReceiverBlockEntity block, Vec3 eye) {
        if (block.getBlockState().getValue(PenroseReceiverBlock.PART) != PenroseReceiverPart.C_MIDDLE) return false;
        Vec3 delta = eye.subtract(Vec3.atCenterOf(block.getBlockPos()));
        return delta.lengthSqr() < 48 * 48 && delta.dot(block.facing().getUnitVec3()) > 1.5;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PenroseReceiverBlockEntity block, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(block, state, partial, camera, overlay);
        if (block.getLevel() == null) return;
        state.data = block.display();
        state.yaw = block.facing().toYRot();
        state.stage = VoidBlackHoleRenderer.penroseStage();
        state.time = block.getLevel().getGameTime();
        state.partial = partial;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var data = state.data;
        if (data == null) return;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        // 200 screen units span the two-block window. Positive Z points toward the viewer.
        pose.translate(-1, 1, BACK_PANEL_Z + PANEL_CLEARANCE);
        pose.scale(0.01F, -0.01F, 0.001F);
        collector.submitCustomGeometry(pose, PoRenderTypes.receiverSky(), (point, out) -> background(point.pose(), out));
        // Leave room for the back half of the projected ring in front of the sky.
        pose.translate(0, 0, 9);
        if (!data.complete() || !data.active()) {
            Component message = Component.translatable(data.complete() ? KEY + "black_hole_missing"
                    : "message.poopsky.penrose_receiver.incomplete");
            text(pose, collector, message, 100, 95, 180, 0.5F);
        } else {
            renderRing(pose, collector, state.stage, state.time, state.partial);
            readings(pose, collector, data, state.stage);
        }
        pose.popPose();
    }

    private void renderRing(PoseStack pose, SubmitNodeCollector collector, int stage, long gameTime, float partialTick) {
        var resources = BedrockModelResources.getInstance();
        var loaded = resources == null ? null : resources.getTreeModel(PoBedrockModelResources.PENROSE_RING);
        if (loaded == null) return;
        if (loaded != model) {
            model = loaded;
            ring = model.createInstance();
        }
        boolean done = stage == PenroseProgress.MAX_STAGE;
        boolean outer = stage >= PenroseProgress.MAX_STAGE - 1;
        for (int i = 0; i < PenroseProgress.MEMBRANES; i++) {
            var part = ring.getBone("membrane_" + VoidPenroseBlockRenderer.membraneNumber(i));
            if (part != null) part.visible = stage >= i + 2;
        }
        VoidPenroseBlockRenderer.animateRings(ring, stage, gameTime, partialTick);
        float time = VoidPenroseBlockRenderer.frameAngle(gameTime, partialTick);
        // Keep the next bay on the far right of the preview so the leader never crosses the readings.
        int next = stage > 0 && !outer ? VoidPenroseBlockRenderer.membraneNumber(stage - 1) : 1;
        float angle = (next - 1) * Mth.PI / 4;
        float yaw = done ? time : angle - 0.84F + 0.28F * Mth.sin(3 * time);
        // The tilted hoops can span their full diameter vertically. Keep them clear of both text rows.
        float size = done ? 3.1F : outer ? 3.3F : 5.12F;
        Matrix4f projection = new Matrix4f().translation(100, done ? 100 : 94, 0)
                .scale(size, -size, 0.065F * size).rotateX(0.54F).rotateY(yaw);
        pose.pushPose();
        pose.mulPose(new Matrix4f(projection).scale(16).translate(0, -0.5F, 0));
        collector.submitCustomGeometry(pose, RING, (point, out) -> {
            var modelPose = new PoseStack();
            modelPose.last().set(point);
            ring.renderToBuffer(modelPose, out, BRIGHT, OverlayTexture.NO_OVERLAY,
                    1, stage == 0 ? 0.76F : 1, stage == 0 ? 0.3F : 1, 1, true);
        });
        pose.popPose();
        if (done) return;

        collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (point, out) -> {
        var matrix = point.pose();
        int amber = 0xFFFFAD32 + ((int) (35 + 34 * Mth.sin(time * 60)) << 8);
        Vector3f target;
        if (outer) {
            for (float radius : new float[]{19, 22}) {
                for (int i = 0; i < 8; i++) {
                    Matrix4f edge = new Matrix4f(projection).rotateY(i * Mth.PI / 4);
                    segment(out, matrix, edge, -radius * 0.4142F, 0, radius * 0.4142F, 0, -radius, amber);
                }
            }
            target = projection.transformPosition(9, 0, -22, new Vector3f());
        } else {
            projection.rotateY(-angle);
            if (stage > 0) {
                for (int sign : new int[]{-1, 1}) {
                    segment(out, matrix, projection, -5.5F, sign * 3.6F, 5.5F, sign * 3.6F, -14.49F, amber);
                    segment(out, matrix, projection, sign * 5.5F, -3.6F, sign * 5.5F, 3.6F, -14.49F, amber);
                }
            }
            target = projection.transformPosition(0, stage == 0 ? 4 : 2, -14.49F, new Vector3f());
        }
        float x = target.x, y = target.y;
        line(out, matrix, x, y - 1.8F, 162, 19, 0.64F, GOLD);
        line(out, matrix, 162, 19, 194, 19, 0.64F, GOLD);
        for (int sign : new int[]{-1, 1}) {
            line(out, matrix, x, y - 1.8F, x + sign * 1.8F, y, 0.65F, GOLD);
            line(out, matrix, x, y + 1.8F, x + sign * 1.8F, y, 0.65F, GOLD);
        }
        });
    }

    private void readings(PoseStack pose, SubmitNodeCollector collector, PenroseReceiverBlockEntity.Display data, int stage) {
        // Milestones reach the sky before the receiver's next five-tick meter sample.
        int installed = PenroseProgress.stageForMaterials(data.materials()) == stage
                ? data.materials() : PenroseProgress.materialsForStage(stage);
        text(pose, collector, label("progress", percent(installed, PenroseProgress.MAX_MATERIALS), GOLD), 6, 6, 88, 0);
        Component next = switch (stage) {
            case 0 -> Component.translatable(KEY + "part.frame");
            case PenroseProgress.MAX_STAGE - 1 -> Component.translatable(KEY + "part.ring");
            case PenroseProgress.MAX_STAGE -> Component.translatable(KEY + "complete");
            default -> Component.translatable(KEY + "part.membrane", stage, PenroseProgress.MEMBRANES);
        };
        text(pose, collector, next.copy().withColor(GOLD), 194, 6, 91, 1);
        if (stage < PenroseProgress.MAX_STAGE) {
            int start = PenroseProgress.materialsForStage(stage);
            int span = PenroseProgress.materialsForStage(stage + 1) - start;
            Component phase = label("stage_progress", percent(installed - start, span), GOLD);
            float left = 10 + text(pose, collector, phase, 6, 170, 92, 0);
            collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (point, out) -> {
            var matrix = point.pose();
            // Coplanar layers flicker at a distance. Tile the border and the two spans edge to edge.
            frame(out, matrix, left, 170, 194, 178, 0xFFE5C078);
            frame(out, matrix, left + 0.8F, 170.8F, 193.2F, 177.2F, 0xFF180F26);
            float startX = left + 1.6F;
            float filled = Mth.lerp((float) (installed - start) / span, startX, 192.4F);
            if (filled > startX) rect(out, matrix, startX, 171.6F, filled, 176.4F, GOLD);
            rect(out, matrix, filled, 171.6F, 192.4F, 176.4F, 0xFF493060);
            });
        }
        long power = PenroseProgress.powerForMaterials(installed);
        String rate = power == Integer.MAX_VALUE ? "∞ FE/t" : power(power);
        text(pose, collector, label("generation", rate, 0xFF75F5C8), 6, 185, 93, 0);
        text(pose, collector, label("output", power(data.output()), 0xFFFFAE51), 194, 185, 93, 1);
    }

    private float text(PoseStack pose, SubmitNodeCollector collector, Component message, float x, float y, float max, float align) {
        int width = font.width(message);
        float scale = Math.min(1, max / Math.max(1, width));
        pose.pushPose();
        pose.translate(x - width * scale * align, y, 9);
        pose.scale(scale, scale, 1);
        collector.submitText(pose, 0, 0, message.getVisualOrderText(), false, Font.DisplayMode.NORMAL, BRIGHT, 0xFFFFF5DF, 0, 0);
        pose.popPose();
        return width * scale;
    }
    public static final class State extends BlockEntityRenderState {
        private PenroseReceiverBlockEntity.Display data;
        private long time;
        private float partial, yaw;
        private int stage;
    }
}
