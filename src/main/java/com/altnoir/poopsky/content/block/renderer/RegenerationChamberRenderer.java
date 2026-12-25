package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.client.renderer.ChamberProjection;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Supplier;

public final class RegenerationChamberRenderer implements BlockEntityRenderer<RegenerationChamberBlockEntity, RegenerationChamberRenderer.State> {
    private final PlayerModel regular;
    private final PlayerModel slim;
    private final BlockModelResolver blocks;
    private final Map<UUID, Supplier<PlayerSkin>> skins = new WeakHashMap<>();

    public RegenerationChamberRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.blockModelResolver();
        regular = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public AABB getRenderBoundingBox(RegenerationChamberBlockEntity chamber) {
        return new AABB(chamber.getBlockPos()).expandTowards(0, 1, 0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RegenerationChamberBlockEntity chamber, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(chamber, state, partial, camera, overlay);
        var level = chamber.getLevel();
        if (level == null) return;
        state.chamber = chamber;
        state.partial = partial;
        state.time = (level.getGameTime() % 24000 + partial) * 0.1F;
        state.progress = chamber.progress();
        state.front = chamber.getBlockState().getValue(RegenerationChamberBlock.FACING);
        state.growing = chamber.growing();
        state.hasOwner = chamber.owner() != null;
        state.occupied = chamber.cloneId() != null;
        if (state.growing && state.progress > 0.25F) {
            Minecraft mc = Minecraft.getInstance();
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(chamber.owner());
            state.skin = info == null ? skins.computeIfAbsent(chamber.owner(), id ->
                    mc.getSkinManager().createLookup(new GameProfile(id, chamber.ownerName()), false)).get() : info.getSkin();
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.chamber == null) return;
        float t = state.time;
        float progress = state.progress;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.front.toYRot()));
        Block lamp = !state.hasOwner ? Blocks.GRAY_CONCRETE : state.growing ? Blocks.YELLOW_CONCRETE : Blocks.LIME_CONCRETE;
        int light = state.growing ? LightCoordsUtil.pack((int) (10 + 5 * Mth.sin(t * 2)), 0) : LightCoordsUtil.FULL_BRIGHT;
        box(pose, collector, lamp, -0.16F, 1.9F, 0.503F, 0.32F, 0.07F, 0.02F, light);
        if (progress > 0) {
            box(pose, collector, Blocks.LIME_STAINED_GLASS, -0.4F, 0.19F, -0.4F, 0.8F,
                    1.62F * Math.min(1, progress * 4), 0.8F, state.lightCoords);
        }
        if (!state.hasOwner) {
            ChamberProjection.renderDoor(state.chamber, pose, collector, state.front, state.partial);
        } else if (state.occupied) {
            ChamberProjection.occupant(state.chamber, pose, collector, state.partial, state.lightCoords, camera);
        } else if (state.skin != null) {
            var model = state.skin.model() == PlayerModelType.SLIM ? slim : regular;
            pose.translate(0, 1.35 + 0.025 * Mth.sin(t), 0);
            pose.scale(0.73F, -0.73F, -0.73F);
            int alpha = (int) (255 * Math.min(1, (progress - 0.25F) / 0.75F));
            float cut = progress < 0.75F ? 1.5F - 3 * (progress - 0.25F) : -2.2F * (progress - 0.75F);
            collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(state.skin.body().texturePath()), (point, out) ->
                    model.renderToBuffer(new PoseStack(), new GrowingSkin(out, point, cut),
                            state.lightCoords, OverlayTexture.NO_OVERLAY, alpha << 24 | 0xFFFFFF));
        }
        pose.popPose();
    }

    private void box(PoseStack poses, SubmitNodeCollector collector, Block block, float x, float y, float z,
                     float width, float height, float depth, int light) {
        poses.pushPose();
        poses.translate(x, y, z);
        poses.scale(width, height, depth);
        var render = new BlockModelRenderState();
        blocks.update(render, block.defaultBlockState(), BlockDisplayContext.create());
        render.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
        poses.popPose();
    }

    public static final class State extends BlockEntityRenderState {
        private RegenerationChamberBlockEntity chamber;
        private float time, progress, partial;
        private Direction front;
        private boolean hasOwner, growing, occupied;
        private PlayerSkin skin;
    }

    // The idle model consists of axis-aligned quads. Clip in model space, where Y increases downwards.
    private static final class GrowingSkin extends VertexConsumerWrapper {
        private final PoseStack.Pose transform;
        private final float cut;
        private final float[] quad = new float[20];
        private int cursor;

        GrowingSkin(VertexConsumer parent, PoseStack.Pose transform, float cut) {
            super(parent);
            this.transform = transform;
            this.cut = cut;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            quad[cursor++] = x;
            quad[cursor++] = y;
            quad[cursor++] = z;
            quad[cursor++] = u;
            quad[cursor++] = v;
            if (cursor < quad.length) return;
            cursor = 0;
            if (Math.max(quad[1], quad[11]) < cut) return;
            for (int i = 0; i < quad.length; i += 5) {
                float height = quad[i + 1];
                float texV = quad[i + 4];
                if (height < cut) {
                    int opposite = (i + 10) % quad.length;
                    texV = Mth.lerp((cut - height) / (quad[opposite + 1] - height), texV, quad[opposite + 4]);
                    height = cut;
                }
                parent.addVertex(transform, quad[i], height, quad[i + 2])
                        .setColor(color).setUv(quad[i + 3], texV).setOverlay(overlay).setLight(light)
                        .setNormal(transform, nx, ny, nz);
            }
        }
    }
}
