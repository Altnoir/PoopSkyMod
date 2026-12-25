package com.altnoir.poopsky.impl.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;


public class ClientUtil {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final FluidState EMPTY = Fluids.EMPTY.defaultFluidState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static final Vector3f L1 = new Vector3f(0.4F, 0.0F, 1.0F).normalize();
    private static final Vector3f L2 = new Vector3f(-0.4F, 1.0F, -0.2F).normalize();

    public static Vector3f getGroundTransformOffset(BakedModel model) {
        PoseStack transform = new PoseStack();
        model.applyTransform(ItemDisplayContext.GROUND, transform, false);
        return transform.last().pose().getTranslation(new Vector3f());
    }

    public static void renderBlock(GuiGraphicsExtractor guiGraphics, BlockState state, float x, float y, float z, float scale) {
        PoseStack poseStack = guiGraphics.pose();

        poseStack.pushPose();

        poseStack.translate(x, y, z);
        poseStack.scale(-scale, -scale, -scale);
        poseStack.translate(-0.5F, -0.5F, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(-30F));
        poseStack.translate(0.5F, 0, -0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(45f));
        poseStack.translate(-0.5F, 0, 0.5F);

        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        poseStack.translate(0, 0, -1);

        FluidState fluidState = state.getFluidState();

        if (fluidState.isEmpty()) {
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            ModelData modelData = model.getModelData(Dummy.INSTANCE, BlockPos.ZERO, state, ModelData.EMPTY);
            RenderSystem.setupGui3DDiffuseLighting(L1, L2);
            Dummy.tempState = state;
            for (RenderType renderType : model.getRenderTypes(state, RandomSource.create(), modelData)) {
                mc.getBlockRenderer().renderBatched(state, BlockPos.ZERO, Dummy.INSTANCE, poseStack, buffers.getBuffer(renderType), false, RandomSource.create());
            }
            Dummy.tempState = AIR;
            buffers.endBatch();
        } else {
            RenderType renderType = ItemBlockRenderTypes.getRenderLayer(fluidState);
            Matrix4fStack modelView = RenderSystem.getModelViewStack();
            Tesselator tesselator = Tesselator.getInstance();
            renderType.setupRenderState();
            modelView.pushMatrix();
            modelView.mul(poseStack.last().pose());
            RenderSystem.applyModelViewMatrix();

            BufferBuilder builder = tesselator.begin(renderType.mode(), renderType.format());

            Dummy.tempState = state;
            Dummy.tempFluid = fluidState;
            mc.getBlockRenderer().renderLiquid(BlockPos.ZERO, Dummy.INSTANCE, builder, state, state.getFluidState());
            Dummy.tempFluid = EMPTY;
            Dummy.tempState = AIR;

            MeshData build = builder.build();
            if (build != null) {
                BufferUploader.drawWithShader(build);
            }

            renderType.clearRenderState();
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }

        poseStack.popPose();
    }

    public static void renderBlock(GuiGraphicsExtractor guiGraphics, BlockState state, float centerX, float centerY, float size) {
        float scale = size / 16.0F;
        var pose = guiGraphics.pose();
        pose.pushMatrix();
        pose.translate(centerX - size / 2.0F, centerY - size / 2.0F);
        pose.scale(scale, scale);
        guiGraphics.item(new ItemStack(state.getBlock()), 0, 0);
        pose.popMatrix();
    }
}
