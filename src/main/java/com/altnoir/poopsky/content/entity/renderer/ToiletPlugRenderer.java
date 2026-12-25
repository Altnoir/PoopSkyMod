package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.render.ToiletPlugRenderState;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.altnoir.poopsky.content.entity.p.ToiletPlugEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class ToiletPlugRenderer extends EntityRenderer<ToiletPlugEntity, ToiletPlugRenderState> {
    private static final Identifier TEXTURE = PoopSky.loc("textures/entity/toilet_plug.png");

    public ToiletPlugRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ToiletPlugRenderState createRenderState() {
        return new ToiletPlugRenderState();
    }

    @Override
    public void extractRenderState(ToiletPlugEntity entity, ToiletPlugRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.viewYRot = entity.getViewYRot(partialTick);
        state.viewXRot = entity.getViewXRot(partialTick);
        state.floatingValue = entity.getFloatingValue(partialTick);
        state.hurtTicks = entity.getHurtTime() - partialTick;
        state.hurtDamage = Math.max(0.0F, entity.getDamage() - partialTick);
        state.hurtDirection = entity.getHurtDir();
    }

    @Override
    public void submit(ToiletPlugRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.0D, state.floatingValue, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.viewYRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.viewXRot));
        if (state.hurtTicks > 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(
                    Mth.sin(state.hurtTicks) * state.hurtTicks * state.hurtDamage / 10.0F * state.hurtDirection
            ));
        }

        var resources = BedrockModelResources.getInstance();
        var model = resources == null ? null : resources.getBakedModel(PoBedrockModelResources.TOILET_PLUG_MODEL);
        if (model != null) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, vertices) -> {
                var modelPose = new PoseStack();
                modelPose.last().set(pose);
                model.createInstance().renderToBuffer(modelPose, vertices, state.lightCoords, OverlayTexture.NO_OVERLAY);
            });
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
