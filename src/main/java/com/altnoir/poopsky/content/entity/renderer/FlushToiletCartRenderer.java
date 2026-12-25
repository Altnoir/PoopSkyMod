package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.FlushToiletCartEntity;
import com.altnoir.poopsky.init.PoEntityType;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BoneState;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.TreeModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.tree.TreeBedrockModel;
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

import java.util.WeakHashMap;

public class FlushToiletCartRenderer extends EntityRenderer<FlushToiletCartEntity> {
    private static final Identifier TEXTURE = PoopSky.loc("textures/block/toilet/flush_toilet_cart.png");
    private static final Identifier GOLDEN_TEXTURE = PoopSky.loc("textures/block/toilet/golden_flush_toilet_cart.png");
    private final WeakHashMap<FlushToiletCartEntity, TreeModelInstance> instances = new WeakHashMap<>();
    private TreeBedrockModel model;

    public FlushToiletCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.5F;
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void render(FlushToiletCartEntity entity, float entityYaw, float partialTick, @NotNull PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.refreshResources();
        if (this.model != null) {
            TreeModelInstance instance = this.instances.computeIfAbsent(entity, ignored -> this.model.createInstance());
            instance.resetPose();
            BoneState wheelLeft = instance.getBone("wheel_l");
            BoneState wheelRight = instance.getBone("wheel_r");
            if (wheelLeft != null) {
                wheelLeft.rotation.rotationX((float) -Math.toRadians(entity.getWheelLeftRotation(partialTick)));
            }
            if (wheelRight != null) {
                wheelRight.rotation.rotationX((float) -Math.toRadians(entity.getWheelRightRotation(partialTick)));
            }

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
            float hurtTicks = (float) entity.getHurtTime() - partialTick;
            float hurtDamage = entity.getDamage() - partialTick;
            if (hurtDamage < 0.0F) {
                hurtDamage = 0.0F;
            }
            if (hurtTicks > 0.0F) {
                poseStack.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurtTicks) * hurtTicks * hurtDamage / 10.0F * (float) entity.getHurtDir()));
            }

            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutout(this.getTextureLocation(entity)));
            instance.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    public static class RenderState extends EntityRenderState {
        private boolean golden;
        private float yRot;
        private float wheelLeftRotation;
        private float wheelRightRotation;
        private float hurtTicks;
        private float hurtDamage;
        private int hurtDirection;
    }

    private void refreshResources() {
        BedrockModelResources resources = BedrockModelResources.getInstance();
        if (resources == null) {
            return;
        }
        TreeBedrockModel loadedModel = resources.getTreeModel(PoBedrockModelResources.FLUSH_TOILET_CART);
        if (loadedModel != this.model) {
            this.model = loadedModel;
            this.instances.clear();
        }
    }
}
