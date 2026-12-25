package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.GachaponEntity;
import com.altnoir.poopsky.content.item.p.GachaponItem;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class GachaponRenderer extends EntityRenderer<GachaponEntity, GachaponRenderer.RenderState> {
    private static final String[] COLORS = {
            GachaponItem.PINK,
            GachaponItem.RED,
            GachaponItem.YELLOW,
            GachaponItem.BLUE
    };
    private BakedBedrockModel model;
    private BakedModelInstance instance;

    public GachaponRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.35F;
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void render(GachaponEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.refreshResources();
        if (this.instance != null) {
            this.instance.resetPose();
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutout(this.getTextureLocation(entity)));
            this.instance.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    public static Identifier getTexture(String color) {
        String suffix = switch (color) {
            case GachaponItem.BLUE -> "blue";
            case GachaponItem.YELLOW -> "yellow";
            case GachaponItem.RED -> "red";
            default -> "pink";
        };
        return PoopSky.loc("textures/entity/gachapon/gachapon_" + suffix + ".png");
    }

    public static class RenderState extends EntityRenderState {
        private Identifier texture;
        private float yRot;
    }

    private void refreshResources() {
        BedrockModelResources resources = BedrockModelResources.getInstance();
        if (resources == null) {
            return;
        }
        BakedBedrockModel loadedModel = resources.getBakedModel(PoBedrockModelResources.GACHAPON);
        if (loadedModel != this.model) {
            this.model = loadedModel;
            this.instance = loadedModel == null ? null : loadedModel.createInstance();
        }
    }
}
