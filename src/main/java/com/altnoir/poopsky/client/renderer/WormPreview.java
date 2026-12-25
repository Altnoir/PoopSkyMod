package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.content.block.entity.AnusBlockEntity;
import com.altnoir.poopsky.content.block.p.AnusBlock;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

public final class WormPreview extends Button {
    private final Minecraft mc = Minecraft.getInstance();
    private final AnusBlockEntity port;
    private final Supplier<Link> current;
    private final IntConsumer select;
    private final BlockPos origin;
    private final Set<BlockPos> machines = new LinkedHashSet<>();
    private final Quaternionf rotation = new Quaternionf();
    private float yaw, pitch = 0.39F, zoom = 1, scale;
    private float centerX, centerY, panX, panY, focus = 0.15F;
    private long lastFrame;
    private UUID displayed, pressed;
    private double startX, startY;
    private BlockPos pressedMachine;
    private boolean pressedPath, dragged;
    private Vec3[] path;
    private Vec3 pathOffset;

    public WormPreview(int x, int y, AnusBlockEntity port, Supplier<Link> current, IntConsumer select, Runnable reverse) {
        super(x, y, 160, 68, Component.translatable("gui.poopsky.worm.reverse"), b -> reverse.run(), DEFAULT_NARRATION);
        this.port = port;
        this.current = current;
        this.select = select;
        this.origin = port.getBlockPos().relative(port.getBlockState().getValue(AnusBlock.FACING).getOpposite());
        Link link = current.get();
        if (link != null) {
            BlockPos delta = link.other(port.getBlockPos()).machine().subtract(origin);
            yaw = (float) Math.atan2(delta.getZ(), delta.getX()) - 0.38F;
        }
    }

    // All calculations use local coordinates so the preview remains stable near the world border.
    private Vec3 offset(BlockPos pos) {
        return Vec3.atLowerCornerOf(pos.subtract(origin));
    }

    private void frame(Link link) {
        machines.clear();
        machines.add(origin);
        for (Link branch : port.view) machines.add(branch.other(port.getBlockPos()).machine());

        rotation.rotationX(pitch).rotateY(yaw);
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (BlockPos machine : machines) {
            Vector3f p = rotation.transform(offset(machine).toVector3f());
            min.min(p);
            max.max(p);
        }
        float fit = Math.min((width - 6) / (max.x - min.x + 1.6F), (height - 6) / (max.y - min.y + 1.65F));
        scale = fit * zoom;
        Vector3f target = rotation.transform(offset(link.other(port.getBlockPos()).machine()).toVector3f());
        if (!link.id.equals(displayed)) {
            displayed = link.id;
            focus = Mth.clamp(0.15F + (zoom - 1) * 0.5F, 0.15F, 1);
            panX = panY = 0;
        }
        float cx = Mth.lerp(focus, (min.x + max.x) / 2, target.x / 2);
        float cy = Mth.lerp(focus, (min.y + max.y) / 2, target.y / 2);
        if (zoom <= 1) {
            float halfX = (width - 4) / (2 * scale) - 0.8F;
            float halfY = (height - 4) / (2 * scale) - 0.82F;
            cx = Mth.clamp(cx, max.x - halfX, min.x + halfX);
            cy = Mth.clamp(cy, max.y - halfY, min.y + halfY);
        }
        long now = Util.getMillis();
        float blend = lastFrame == 0 || dragged ? 1 : 1 - (float) Math.exp((lastFrame - now) / 85.0);
        lastFrame = now;
        centerX = Mth.lerp(blend, centerX, cx);
        centerY = Mth.lerp(blend, centerY, cy);
        // Rotation can collapse a wide network to a single column. Keep it in reach after zooming.
        panX = Mth.clamp(panX, (centerX - max.x) * scale - width * 0.4F, (centerX - min.x) * scale + width * 0.4F);
        panY = Mth.clamp(panY, (min.y - centerY) * scale - height * 0.4F, (max.y - centerY) * scale + height * 0.4F);
    }

    private float screenX() {
        return getX() + width / 2F + panX - centerX * scale;
    }

    private float screenY() {
        return getY() + height / 2F + panY + centerY * scale;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
        Link link = current.get();
        if (link == null || mc.level == null) return;
        frame(link);
        BlockPos target = link.other(port.getBlockPos()).machine();
        BlockPos hover = isMouseOver(mx, my) && pressed == null ? pickMachine(mx, my) : null;
        g.fillGradient(getX(), getY(), getRight(), getBottom(), 0xFF19191E, 0xFF37383F);
        pathOffset = offset(link.from.pos()).subtract(0.5, 0.5, 0.5);
        g.submitPictureInPictureRenderState(new Viewport(this, link, target, hover,
                mc.level.getGameTime() + partial, getX(), getY(), getRight(), getBottom(), g.peekScissorStack()));
        if (pressed == null && isMouseOver(mx, my) && mc.screen != null) {
            if (hover != null) {
                Component name = mc.level.hasChunkAt(hover) && mc.level.getBlockEntity(hover) instanceof Nameable named
                        ? named.getDisplayName() : state(hover).getBlock().getName();
                String location = String.format(Locale.ROOT, "%s  ·  %.1f m", hover.toShortString(), Math.sqrt(origin.distSqr(hover)));
                g.setTooltipForNextFrame(name.copy().append("\n").append(Component.literal(location).withStyle(ChatFormatting.GRAY)), mx, my);
            } else if (overPath(mx, my)) {
                g.setTooltipForNextFrame(link.item().getName(link.item().getDefaultInstance()).copy().append(" · ").append(getMessage()), mx, my);
            }
        }
    }

    private BlockState state(BlockPos pos) {
        if (mc.level.hasChunkAt(pos)) {
            BlockState state = mc.level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.INVISIBLE) return state;
        }
        return port.getBlockState();
    }

    private void drawViewport(Viewport viewport, PoseStack pose, SubmitNodeCollector collector) {
        pose.pushPose();
        pose.translate(screenX() - (getX() + width / 2F), viewport.y1() - screenY(), 0);
        pose.last().pose().scale(1, 1, Math.min(1, 3.5F / scale));
        pose.scale(scale, scale, scale);
        pose.mulPose(rotation);
        for (BlockPos pos : machines) {
            if (!pos.equals(origin) && !pos.equals(viewport.target)) drawBlock(pose, collector, pos, state(pos), false);
        }
        drawBlock(pose, collector, origin, state(origin), true);
        drawBlock(pose, collector, viewport.target, state(viewport.target), true);
        var link = viewport.link;
        drawBlock(pose, collector, link.from.pos(), port.getBlockState().setValue(AnusBlock.FACING, link.from.face()), true);
        drawBlock(pose, collector, link.to.pos(), port.getBlockState().setValue(AnusBlock.FACING, link.to.face()), true);
        outline(pose, collector, viewport.target, 1, 0.81F, 0.32F);
        if (viewport.hover != null && !viewport.hover.equals(viewport.target)) outline(pose, collector, viewport.hover, 1, 1, 1);
        pose.translate(pathOffset.x, pathOffset.y, pathOffset.z);
        path = WormRenderer.tube(collector, pose, link, viewport.time, 0,
                new WormRenderer.View(rotation.conjugate(new Quaternionf()), scale));
        pose.popPose();
    }

    private void drawBlock(PoseStack pose, SubmitNodeCollector collector, BlockPos pos, BlockState state, boolean selected) {
        Vec3 point = offset(pos);
        pose.pushPose();
        pose.translate(point.x - 0.5, point.y - 0.5, point.z - 0.5);
        var renderState = new BlockModelRenderState();
        mc.getBlockModelResolver().update(renderState, state, BlockDisplayContext.create());
        renderState.submit(pose, collector, selected ? LightCoordsUtil.FULL_BRIGHT : LightCoordsUtil.pack(9, 9),
                OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    public static void registerViewport(RegisterPictureInPictureRenderersEvent event) {
        event.register(Viewport.class, ViewportRenderer::new);
    }

    private record Viewport(WormPreview owner, Link link, BlockPos target, BlockPos hover, double time,
                            int x0, int y0, int x1, int y1, ScreenRectangle scissorArea) implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1;
        }

        @Override
        public ScreenRectangle bounds() {
            return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea);
        }
    }

    private static final class ViewportRenderer extends PictureInPictureRenderer<Viewport> {
        private final FeatureRenderDispatcher features;

        private ViewportRenderer(MultiBufferSource.BufferSource buffers) {
            super(buffers);
            var mc = Minecraft.getInstance();
            features = new FeatureRenderDispatcher(new SubmitNodeStorage(), mc.getModelManager(), buffers,
                    mc.getAtlasManager(), new OutlineBufferSource(), buffers, mc.font, mc.gameRenderer.getGameRenderState());
        }

        @Override
        public Class<Viewport> getRenderStateClass() {
            return Viewport.class;
        }

        @Override
        protected float getTranslateY(int height, int guiScale) {
            return 0;
        }

        @Override
        protected void renderToTexture(Viewport viewport, PoseStack pose) {
            if (viewport.owner.mc.level == null) return;
            viewport.owner.drawViewport(viewport, pose, features.getSubmitNodeStorage());
            features.renderAllFeatures();
            features.endFrame();
        }

        @Override
        protected String getTextureLabel() {
            return "PoopSky roundworm network";
        }

        @Override
        public void close() {
            features.close();
            super.close();
        }
    }

    private AABB bounds(BlockPos pos) {
        var shape = state(pos).getShape(mc.level, pos);
        AABB box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
        return box.move(offset(pos)).move(-0.5, -0.5, -0.5);
    }

    private void outline(PoseStack pose, SubmitNodeCollector collector, BlockPos pos, float r, float g, float b) {
        // Vanilla world lines apply a view-space depth bias that exposes the back edges at GUI scale.
        Vec3 eye = new Vec3(rotation.transformInverse(new Vector3f(0, 0, 1)));
        var shape = Shapes.create(bounds(pos).inflate(0.015));
        collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (point, out) -> {
        var matrix = point.pose();
        shape.forAllEdges((x0, y0, z0, x1, y1, z1) -> {
            Vec3 side = new Vec3(x1 - x0, y1 - y0, z1 - z0).cross(eye).normalize().scale(0.34 / scale);
            out.addVertex(matrix, (float) (x0 - side.x), (float) (y0 - side.y), (float) (z0 - side.z)).setColor(r, g, b, 1);
            out.addVertex(matrix, (float) (x0 + side.x), (float) (y0 + side.y), (float) (z0 + side.z)).setColor(r, g, b, 1);
            out.addVertex(matrix, (float) (x1 + side.x), (float) (y1 + side.y), (float) (z1 + side.z)).setColor(r, g, b, 1);
            out.addVertex(matrix, (float) (x1 - side.x), (float) (y1 - side.y), (float) (z1 - side.z)).setColor(r, g, b, 1);
        });
        });
    }

    private BlockPos pickMachine(double mx, double my) {
        float x = (float) (mx - screenX()) / scale;
        float y = (float) (screenY() - my) / scale;
        Vec3 start = new Vec3(rotation.transformInverse(new Vector3f(x, y, 80)));
        Vec3 end = new Vec3(rotation.transformInverse(new Vector3f(x, y, -80)));
        double closest = Double.POSITIVE_INFINITY;
        BlockPos hit = null;
        for (BlockPos pos : machines) {
            var point = bounds(pos).clip(start, end);
            if (point.isPresent() && start.distanceToSqr(point.get()) < closest) {
                closest = start.distanceToSqr(point.get());
                hit = pos;
            }
        }
        return hit;
    }

    private boolean overPath(double mx, double my) {
        if (path == null) return false;
        double ax = 0, ay = 0;
        for (int i = 0; i < path.length; i++) {
            Vector3f p = rotation.transform(path[i].add(pathOffset).toVector3f());
            double bx = screenX() + p.x * scale, by = screenY() - p.y * scale;
            if (i > 0) {
                double dx = bx - ax, dy = by - ay;
                double t = Mth.clamp(((mx - ax) * dx + (my - ay) * dy) / Math.max(0.001, dx * dx + dy * dy), 0, 1);
                if (Mth.lengthSquared(mx - ax - dx * t, my - ay - dy * t) <= 12.25) return true;
            }
            ax = bx;
            ay = by;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != 0 || !isMouseOver(mx, my) || displayed == null) return false;
        startX = mx;
        startY = my;
        // Capture before the animated curve moves, but commit only after a stationary release.
        pressed = displayed;
        pressedMachine = pickMachine(mx, my);
        pressedPath = pressedMachine == null && overPath(mx, my);
        dragged = false;
        return true;
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        double mx = event.x(), my = event.y();
        if (pressed == null) return;
        if (!dragged && Mth.lengthSquared(mx - startX, my - startY) < 4) return;
        dragged = true;
        yaw += (float) dx * 0.024F;
        pitch = Mth.clamp(pitch + (float) dy * 0.024F, -1.53F, 1.53F);
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        double mx = event.x(), my = event.y();
        UUID id = pressed;
        pressed = null;
        Link link = current.get();
        if (dragged) {
            dragged = false;
            return;
        }
        if (!isMouseOver(mx, my) || link == null || !link.id.equals(id)
                || Mth.lengthSquared(mx - startX, my - startY) >= 4) return;
        if (pressedMachine != null) {
            int index = port.view.indexOf(link);
            for (int i = 1; i < port.view.size(); i++) {
                int next = (index + i) % port.view.size();
                if (port.view.get(next).other(port.getBlockPos()).machine().equals(pressedMachine)) {
                    select.accept(next);
                    playDownSound(mc.getSoundManager());
                    return;
                }
            }
        } else if (pressedPath) {
            onPress(event);
            playDownSound(mc.getSoundManager());
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (!isMouseOver(mx, my) || vertical == 0) return false;
        if (pressed != null) dragged = true;
        float next = Mth.clamp(zoom * (float) Math.pow(1.17, vertical), 0.55F, 6);
        float ratio = next / zoom;
        float dx = (float) mx - getX() - width / 2F;
        float dy = (float) my - getY() - height / 2F;
        float range = Math.max(0, next - 1) / 2;
        panX = Mth.clamp(dx + (panX - dx) * ratio, -width * range, width * range);
        panY = Mth.clamp(dy + (panY - dy) * ratio, -height * range, height * range);
        zoom = next;
        return true;
    }
}
