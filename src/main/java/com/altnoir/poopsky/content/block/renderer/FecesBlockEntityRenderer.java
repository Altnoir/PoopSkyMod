package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.content.block.entity.FecesBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

public class FecesBlockEntityRenderer implements BlockEntityRenderer<FecesBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public FecesBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(FecesBlockEntity feces, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        poses.pushPose();
        if (feces.getLevel() != null) {
            float progress = feces.wobbleProgress(feces.getLevel().getGameTime(), partialTick);
            if (progress >= 0.0F && progress < 1.0F) {
                float swing = Mth.sin(progress * Mth.TWO_PI * 1.5F) * (1.0F - progress);
                poses.translate(0.5D, 0.0D, 0.5D);
                if (feces.wasInsertionSuccessful()) {
                    poses.mulPose(Axis.XP.rotationDegrees(swing * 7.0F));
                    poses.mulPose(Axis.ZP.rotationDegrees(swing * 3.0F));
                } else {
                    poses.mulPose(Axis.YP.rotationDegrees(swing * 5.0F));
                }
                poses.translate(-0.5D, 0.0D, -0.5D);
            }
        }
        var state = feces.getBlockState();
        blocks.getModelRenderer().renderModel(poses.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                state, blocks.getBlockModel(state), 1.0F, 1.0F, 1.0F, light, overlay, ModelData.EMPTY, null);
        poses.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(FecesBlockEntity feces) {
        return new AABB(feces.getBlockPos()).expandTowards(0, 3.0D / 16.0D, 0).inflate(0.15D);
    }
}
