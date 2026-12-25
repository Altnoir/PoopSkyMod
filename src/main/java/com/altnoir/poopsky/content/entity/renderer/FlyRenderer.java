package com.altnoir.poopsky.content.entity.renderer;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.client.render.FlyRenderState;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.MaggotModelRenderer;
import com.altnoir.poopsky.content.entity.model.FlyModel;
import com.altnoir.poopsky.content.entity.p.FlyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

import java.util.EnumMap;
import java.util.Map;

public class FlyRenderer extends MobRenderer<FlyEntity, FlyRenderState, FlyModel> {
    private static final Identifier SADDLE_TEXTURE = PoopSky.loc("textures/entity/fly/saddle.png");
    private static final Map<DyeColor, Identifier> FLY_TEXTURES = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = color == DyeColor.WHITE ? "fly" : "fly_" + color.getName();
            FLY_TEXTURES.put(color, PoopSky.loc("textures/entity/fly/" + name + ".png"));
        }
    }

    private final MaggotModelRenderer maggot = new MaggotModelRenderer();

    public FlyRenderer(EntityRendererProvider.Context context) {
        super(context, new FlyModel(context.bakeLayer(FlyModel.LAYER_LOCATION)), 0.4F);
        this.addLayer(new SaddleLayer(this, context.bakeLayer(FlyModel.SADDLE_LAYER_LOCATION)));
    }

    @Override
    public FlyRenderState createRenderState() { return new FlyRenderState(); }

    @Override
    public void extractRenderState(FlyEntity entity, FlyRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.color = entity.getColor();
        state.saddled = entity.isSaddled();
        state.isStationaryOnGround = entity.onGround() && entity.getDeltaMovement().lengthSqr() < 1.0E-7;
    }

    @Override
    public void submit(FlyRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.isBaby) {
            super.submit(state, poses, collector, camera);
            return;
        }
        if (state.isInvisible) return;
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        poses.scale(0.75F, 0.75F, 0.75F);
        maggot.submit(poses, collector, state.color, state.ageInTicks, state.lightCoords,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F));
        poses.popPose();
    }

    @Override
    public Identifier getTextureLocation(FlyRenderState state) {
        return FLY_TEXTURES.getOrDefault(state.color, FLY_TEXTURES.get(DyeColor.WHITE));
    }

    private static class SaddleLayer extends RenderLayer<FlyRenderState, FlyModel> {
        private final ModelPart saddle;

        private SaddleLayer(FlyRenderer renderer, ModelPart saddle) {
            super(renderer);
            this.saddle = saddle;
        }

        @Override
        public void submit(PoseStack poses, SubmitNodeCollector collector, int light,
                           FlyRenderState state, float netHeadYaw, float headPitch) {
            if (!state.saddled || state.isInvisible) return;
            poses.pushPose();
            this.getParentModel().setupAnim(state);
            this.getParentModel().translateToSaddle(poses);
            collector.submitModelPart(saddle, poses, RenderTypes.entityCutout(SADDLE_TEXTURE),
                    light, LivingEntityRenderer.getOverlayCoords(state, 0.0F), null);
            poses.popPose();
        }
    }
}
