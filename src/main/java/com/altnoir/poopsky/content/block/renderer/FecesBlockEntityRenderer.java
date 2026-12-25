package com.altnoir.poopsky.content.block.renderer;

import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.content.block.entity.FecesBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.model.data.ModelData;

public class FecesBlockEntityRenderer implements BlockEntityRenderer<FecesBlockEntity, FecesBlockEntityRenderer.State> {
    private final BlockModelResolver blocks;

    public FecesBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.blockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FecesBlockEntity feces, State state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(feces, state, partialTick, camera, breakProgress);
        blocks.update(state.model, feces.getBlockState(), BlockDisplayContext.create());
        state.progress = feces.getLevel() == null ? -1 : feces.wobbleProgress(feces.getLevel().getGameTime(), partialTick);
        state.success = feces.wasInsertionSuccessful();
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        poses.pushPose();
        if (state.progress >= 0.0F && state.progress < 1.0F) {
            float swing = Mth.sin(state.progress * Mth.TWO_PI * 1.5F) * (1.0F - state.progress);
            poses.translate(0.5D, 0.0D, 0.5D);
            if (state.success) {
                poses.mulPose(Axis.XP.rotationDegrees(swing * 7.0F));
                poses.mulPose(Axis.ZP.rotationDegrees(swing * 3.0F));
            } else {
                poses.mulPose(Axis.YP.rotationDegrees(swing * 5.0F));
            }
            poses.translate(-0.5D, 0.0D, -0.5D);
        }
        state.model.submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poses.popPose();
    }

    public static final class State extends BlockEntityRenderState {
        private final BlockModelRenderState model = new BlockModelRenderState();
        private float progress;
        private boolean success;
    }

    @Override
    public AABB getRenderBoundingBox(FecesBlockEntity feces) {
        return new AABB(feces.getBlockPos()).expandTowards(0, 3.0D / 16.0D, 0).inflate(0.15D);
    }
}
