package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.DungBeetleEntity;
import com.altnoir.poopsky.init.PoBlocks;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import java.util.EnumMap;
import java.util.Map;

public class DungBeetleRenderer extends MobRenderer<DungBeetleEntity, DungBeetleRenderer.DungBeetleModel> {
    private static final Map<DungBeetleEntity.Variant, ResourceLocation> TEXTURES = new EnumMap<>(DungBeetleEntity.Variant.class);

    static {
        for (DungBeetleEntity.Variant variant : DungBeetleEntity.Variant.values()) {
            TEXTURES.put(variant, PoopSky.loc("textures/entity/dung_beetle/dung_beetle_" + variant.getSerializedName() + ".png"));
        }
    }

    public DungBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new DungBeetleModel(), 0.35F);
        this.addLayer(new DungBallLayer(this, context.getBlockRenderDispatcher()));
    }

    @Override
    public ResourceLocation getTextureLocation(DungBeetleEntity entity) {
        return TEXTURES.get(entity.getVariant());
    }

    private static class DungBallLayer extends RenderLayer<DungBeetleEntity, DungBeetleModel> {
        private final BlockRenderDispatcher blockRenderer;

        private DungBallLayer(DungBeetleRenderer renderer, BlockRenderDispatcher blockRenderer) {
            super(renderer);
            this.blockRenderer = blockRenderer;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, DungBeetleEntity entity,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            if (entity.isInvisible()) {
                return;
            }

            float diameter = DungBeetleEntity.BALL_RADIUS * 2.0F;
            poseStack.pushPose();
            float roll = entity.getBallRoll(partialTick);
            // Undo the living renderer's origin shift before placing the block above the feet.
            poseStack.translate(0.0F, 1.501F - DungBeetleEntity.getBallCenterHeight(roll), -DungBeetleEntity.BALL_DISTANCE);
            poseStack.mulPose(Axis.XP.rotation(Mth.PI + roll));
            poseStack.scale(diameter, diameter, diameter);
            poseStack.translate(-0.5F, -0.5F, -0.5F);
            this.blockRenderer.renderSingleBlock(PoBlocks.POOP_BLOCK.getDefaultState(), poseStack, buffers,
                    packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
    }

    static class DungBeetleModel extends EntityModel<DungBeetleEntity> {
        private static final float LEG_SWING = 18.0F * Mth.DEG_TO_RAD;
        private BakedBedrockModel model;
        private BakedModelInstance instance;

        @Override
        public void setupAnim(DungBeetleEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                              float netHeadYaw, float headPitch) {
            BedrockModelResources resources = BedrockModelResources.getInstance();
            BakedBedrockModel loadedModel = resources == null ? null : resources.getBakedModel(PoBedrockModelResources.DUNG_BEETLE_MODEL);
            if (loadedModel != this.model) {
                this.model = loadedModel;
                this.instance = loadedModel == null ? null : loadedModel.createInstance();
            }
            if (this.instance == null) {
                return;
            }

            float partialTick = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
            this.instance.resetPose();
            float swing = entity.getStrideSwing(partialTick) * LEG_SWING;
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
        public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, int color) {
            if (this.instance == null) {
                return;
            }
            poseStack.pushPose();
            poseStack.translate(0.0F, 1.501F, 0.0F);
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            // Bedrock model south points along +Z, opposite to the vanilla model's front.
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            this.instance.renderToBuffer(poseStack, consumer, packedLight, packedOverlay,
                    FastColor.ARGB32.red(color) / 255.0F, FastColor.ARGB32.green(color) / 255.0F,
                    FastColor.ARGB32.blue(color) / 255.0F, FastColor.ARGB32.alpha(color) / 255.0F);
            poseStack.popPose();
        }
    }
}
