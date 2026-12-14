package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.client.renderer.BlackHoleLens;
import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class BlackHoleBlockEntityRenderer implements BlockEntityRenderer<BlackHoleBlockEntity> {
    public BlackHoleBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public AABB getRenderBoundingBox(BlackHoleBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(BlackHoleLens.RADIUS - 0.5F);
    }

    @Override
    public void render(BlackHoleBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlackHoleRenderer.render(poseStack, buffers, 0.5F, 0.5F, 0.5F);
    }
}
