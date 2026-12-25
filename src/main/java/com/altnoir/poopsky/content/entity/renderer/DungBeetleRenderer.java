package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.DungBeetleEntity;
import com.altnoir.poopsky.init.PoBlocks;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class DungBeetleRenderer extends MobRenderer<DungBeetleEntity, DungBeetleRenderer.BeetleState, DungBeetleRenderer.DungBeetleModel> {
    private static final Map<DungBeetleEntity.Variant, Identifier> TEXTURES = new EnumMap<>(DungBeetleEntity.Variant.class);

    static {
        for (DungBeetleEntity.Variant variant : DungBeetleEntity.Variant.values()) {
            TEXTURES.put(variant, PoopSky.loc("textures/entity/dung_beetle/dung_beetle_" + variant.getSerializedName() + ".png"));
        }
    }

    public DungBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new DungBeetleModel(), 0.35F);
        this.addLayer(new DungBallLayer(this, context.getBlockModelResolver()));
        this.addLayer(new BedrockLayer(this));
    }

    @Override
    public BeetleState createRenderState() {
        return new BeetleState();
    }

    @Override
    public void extractRenderState(DungBeetleEntity entity, BeetleState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.variant = entity.getVariant();
        state.stride = entity.getStrideSwing(partialTick);
        state.roll = entity.getBallRoll(partialTick);
    }

    @Override
    public Identifier getTextureLocation(BeetleState state) {
        return TEXTURES.get(state.variant);
    }

    @Override
    protected AABB getBoundingBoxForCulling(DungBeetleEntity entity) {
        return super.getBoundingBoxForCulling(entity).inflate(1.5, 0.5, 1.5);
    }

    private static class DungBallLayer extends RenderLayer<BeetleState, DungBeetleModel> {
        private final BlockModelResolver blocks;

        private DungBallLayer(DungBeetleRenderer parent, BlockModelResolver blocks) {
            super(parent);
            this.blocks = blocks;
        }

        @Override
        public void submit(PoseStack poses, SubmitNodeCollector collector, int light, BeetleState state, float yaw, float pitch) {
            if (state.isInvisible) return;
            float scale = DungBeetleEntity.BALL_RADIUS * 2;
            poses.pushPose();
            poses.translate(0, 1.501F - DungBeetleEntity.getBallCenterHeight(state.roll), -DungBeetleEntity.BALL_DISTANCE);
            poses.mulPose(Axis.XP.rotation(Mth.PI + state.roll));
            poses.scale(scale, scale, scale);
            poses.translate(-0.5F, -0.5F, -0.5F);
            var ball = new BlockModelRenderState();
            blocks.update(ball, PoBlocks.POOP_BLOCK.getDefaultState(), BlockDisplayContext.create());
            ball.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
            poses.popPose();
        }
    }

    private static class BedrockLayer extends RenderLayer<BeetleState, DungBeetleModel> {
        private static final float LEG_SWING = 18.0F * Mth.DEG_TO_RAD;
        private BakedBedrockModel model;
        private BakedModelInstance instance;

        private final DungBeetleRenderer parent;

        private BedrockLayer(DungBeetleRenderer parent) {
            super(parent);
            this.parent = parent;
        }

        private void updatePose(BeetleState state) {
            BedrockModelResources resources = BedrockModelResources.getInstance();
            BakedBedrockModel loadedModel = resources == null ? null : resources.getBakedModel(PoBedrockModelResources.DUNG_BEETLE_MODEL);
            if (loadedModel != this.model) {
                this.model = loadedModel;
                this.instance = loadedModel == null ? null : loadedModel.createInstance();
            }
            if (this.instance == null) {
                return;
            }

            this.instance.resetPose();
            float swing = state.stride * LEG_SWING;
            // Mirrored legs need opposite yaw to travel in the same direction.
            this.swingLeg("left_1", swing);
            this.swingLeg("right_2", -swing);
            this.swingLeg("left_3", swing);
            this.swingLeg("right_1", swing);
            this.swingLeg("left_2", -swing);
            this.swingLeg("right_3", swing);
        }

        private void swingLeg(String name, float swing) {
            var leg = this.instance.getBone(name);
            if (leg != null) {
                leg.rotation.rotateY(swing);
            }
        }

        @Override
        public void submit(PoseStack poses, SubmitNodeCollector collector, int light, BeetleState state, float yaw, float pitch) {
            boolean transparent = state.isInvisible && !state.isInvisibleToPlayer;
            var layer = parent.getRenderType(state, !state.isInvisible, transparent, state.appearsGlowing());
            if (layer == null) return;
            int overlay = OverlayTexture.pack(0.0F, state.hasRedOverlay);
            poses.pushPose();
            poses.translate(0, 1.501F, 0);
            poses.scale(-1, -1, 1);
            poses.mulPose(Axis.YP.rotationDegrees(180));
            collector.submitCustomGeometry(poses, layer, (pose, out) -> {
                updatePose(state);
                if (instance == null) return;
                var local = new PoseStack();
                local.last().set(pose);
                instance.renderToBuffer(local, out, light, overlay, 1, 1, 1, transparent ? 0.15F : 1F);
            });
            poses.popPose();
        }
    }

    public static class BeetleState extends LivingEntityRenderState {
        DungBeetleEntity.Variant variant;
        float stride;
        float roll;
    }

    static class DungBeetleModel extends EntityModel<BeetleState> {
        private DungBeetleModel() {
            super(new ModelPart(List.of(), Map.of()));
        }
    }
}
