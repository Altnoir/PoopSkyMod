package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class ToiletPortalRenderer implements BlockEntityRenderer<ToiletBlockEntity> {
    public ToiletPortalRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(ToiletBlockEntity toilet) {
        return new AABB(toilet.getBlockPos()).inflate(1, 0, 1);
    }

    @Override
    public void render(ToiletBlockEntity toilet, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        var state = toilet.getBlockState();
        if (!ToiletPortal.isCenter(state)) return;

        var area = ToiletPortal.opening(state.getValue(AbstractToiletBlock.FACING));
        var pose = poseStack.last().pose();
        var vertices = buffers.getBuffer(RenderTypes.endPortal());
        float y = (float) area.maxY;
        vertices.addVertex(pose, (float) area.minX, y, (float) area.maxZ);
        vertices.addVertex(pose, (float) area.maxX, y, (float) area.maxZ);
        vertices.addVertex(pose, (float) area.maxX, y, (float) area.minZ);
        vertices.addVertex(pose, (float) area.minX, y, (float) area.minZ);
    }
}
