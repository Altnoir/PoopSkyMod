package com.altnoir.poopsky.content.entity.renderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.altnoir.poopsky.client.renderer.BlackHoleLens;
import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.content.entity.p.BlackHoleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public class BlackHoleEntityRenderer extends EntityRenderer<BlackHoleEntity, EntityRenderState> {
    public BlackHoleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(BlackHoleEntity entity, Frustum camera, double x, double y, double z) {
        return entity.shouldRender(x, y, z) && (camera.isVisible(getBoundingBoxForCulling(entity).inflate(BlackHoleLens.RADIUS)));
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        BlackHoleRenderer.render(poseStack, collector, 0.0F, state.boundingBoxHeight * 0.5F, 0.0F);
        super.submit(state, poseStack, collector, camera);
    }
}
