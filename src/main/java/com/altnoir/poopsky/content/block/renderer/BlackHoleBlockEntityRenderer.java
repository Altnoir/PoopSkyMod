package com.altnoir.poopsky.content.block.renderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.altnoir.poopsky.client.renderer.BlackHoleLens;
import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class BlackHoleBlockEntityRenderer implements BlockEntityRenderer<BlackHoleBlockEntity, BlockEntityRenderState> {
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
    public BlockEntityRenderState createRenderState() {
        return new BlockEntityRenderState();
    }

    @Override
    public void submit(BlockEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        BlackHoleRenderer.render(poseStack, collector, 0.5F, 0.5F, 0.5F);
    }
}
