package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.MaggotModelRenderer;
import com.altnoir.poopsky.content.entity.model.FlyModel;
import com.altnoir.poopsky.content.entity.p.FlyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

import java.util.EnumMap;
import java.util.Map;

public class FlyRenderer extends MobRenderer<FlyEntity, FlyModel<FlyEntity>> {
    private static final ResourceLocation SADDLE_TEXTURE = PoopSky.loc("textures/entity/fly/saddle.png");
    private static final Map<DyeColor, ResourceLocation> FLY_TEXTURES = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = color == DyeColor.WHITE ? "fly" : "fly_" + color.getName();
            FLY_TEXTURES.put(color, PoopSky.loc("textures/entity/fly/" + name + ".png"));
        }
    }

    private final MaggotModelRenderer maggot = new MaggotModelRenderer();

    public FlyRenderer(EntityRendererProvider.Context context) {
        super(context, new FlyModel<>(context.bakeLayer(FlyModel.LAYER_LOCATION)), 0.4F);
        this.addLayer(new SaddleLayer(this, context.bakeLayer(FlyModel.SADDLE_LAYER_LOCATION)));
    }

    @Override
    public void render(FlyEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (!entity.isBaby()) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            return;
        }

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
        poseStack.scale(0.75F, 0.75F, 0.75F);
        maggot.render(poseStack, bufferSource, entity.getColor(), entity.tickCount + partialTick, packedLight,
                OverlayTexture.pack(0.0F, entity.hurtTime > 0 || entity.deathTime > 0));
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FlyEntity entity) {
        return entity.isBaby()
                ? MaggotModelRenderer.texture(entity.getColor())
                : FLY_TEXTURES.get(entity.getColor());
    }

    private static class SaddleLayer extends RenderLayer<FlyEntity, FlyModel<FlyEntity>> {
        private final ModelPart saddle;

        private SaddleLayer(FlyRenderer renderer, ModelPart saddle) {
            super(renderer);
            this.saddle = saddle;
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, FlyEntity fly,
                           float limbSwing, float limbSwingAmount, float partialTick,
                           float ageInTicks, float netHeadYaw, float headPitch) {
            if (!fly.isSaddled() || fly.isInvisible()) return;

            poseStack.pushPose();
            this.getParentModel().translateToSaddle(poseStack);
            this.saddle.render(poseStack, bufferSource.getBuffer(RenderType.entityCutoutNoCull(SADDLE_TEXTURE)),
                    packedLight, LivingEntityRenderer.getOverlayCoords(fly, 0.0F));
            poseStack.popPose();
        }
    }
}
