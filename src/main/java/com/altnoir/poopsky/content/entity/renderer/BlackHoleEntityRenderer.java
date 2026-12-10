package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.content.entity.p.BlackHoleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class BlackHoleEntityRenderer extends EntityRenderer<BlackHoleEntity> {
    public BlackHoleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BlackHoleEntity entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        BlackHoleRenderer.render(poseStack, buffers, 0.0F, entity.getBbHeight() * 0.5F, 0.0F);
        super.render(entity, yaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(BlackHoleEntity entity) {
        return BlackHoleRenderer.ICON;
    }
}
