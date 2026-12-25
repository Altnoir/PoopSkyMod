package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ToiletPortalRenderer implements BlockEntityRenderer<ToiletBlockEntity, ToiletPortalRenderer.State> {
    public ToiletPortalRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(ToiletBlockEntity toilet) {
        return new AABB(toilet.getBlockPos()).inflate(1, 0, 1);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ToiletBlockEntity toilet, State state, float partialTick, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(toilet, state, partialTick, camera, overlay);
        var block = toilet.getBlockState();
        state.opening = ToiletPortal.isCenter(block) ? ToiletPortal.opening(block.getValue(AbstractToiletBlock.FACING)) : null;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        var area = state.opening;
        if (area == null) return;
        collector.submitCustomGeometry(poseStack, RenderTypes.endPortal(), (pose, vertices) -> {
            float y = (float) area.maxY;
            vertices.addVertex(pose, (float) area.minX, y, (float) area.maxZ);
            vertices.addVertex(pose, (float) area.maxX, y, (float) area.maxZ);
            vertices.addVertex(pose, (float) area.maxX, y, (float) area.minZ);
            vertices.addVertex(pose, (float) area.minX, y, (float) area.minZ);
        });
    }

    public static class State extends BlockEntityRenderState {
        private AABB opening;
    }
}
