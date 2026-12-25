package com.altnoir.poopsky.content.block.renderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import com.altnoir.poopsky.content.block.entity.ArcadeBlockEntity;
import com.altnoir.poopsky.content.block.p.ArcadeBlock;
import com.altnoir.poopsky.game.client.arcade.ArcadeWorldScreenRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

public class ArcadeBlockEntityRenderer implements BlockEntityRenderer<ArcadeBlockEntity, ArcadeBlockEntityRenderer.RenderState> {
    private static final float MIN_X = 1.0F / 16.0F, MAX_X = 15.0F / 16.0F;
    private static final float MIN_Y = 0.0F, MAX_Y = 10.0F / 16.0F, Z = 9.0F / 16.0F - 0.002F;

    public ArcadeBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void render(ArcadeBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();
        if (!(state.getBlock() instanceof ArcadeBlock) || !blockEntity.hasCartridge()) {
            return;
        }

        RenderType screenRenderType = ArcadeWorldScreenRenderer.getScreenRenderType(blockEntity);
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.rotation));
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        PoseStack.Pose pose = poseStack.last();
        if (screenRenderType != null) {
            renderScreenQuad(bufferSource.getBuffer(screenRenderType), pose, packedLight);
        }
        renderRewardText(blockEntity, bufferSource, pose, packedLight);

        poseStack.popPose();
    }

    private static void submitRewardText(RenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        Component text = Component.translatable("text.poopsky.arcade.total_reward", state.rewardCount)
                .withStyle(ChatFormatting.ITALIC, ChatFormatting.WHITE);
        Font font = Minecraft.getInstance().font;
        float scale = -0.01475F;

        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.rotation));
        poseStack.translate(0.0F, 0.4375F, Z - 0.75F);
        poseStack.scale(scale, scale, scale);
        collector.submitText(poseStack, -font.width(text) / 2.0F, 0.0F, text.getVisualOrderText(), true,
                Font.DisplayMode.NORMAL, state.lightCoords, 0xFFFFFFFF, 0, 0);
        poseStack.popPose();
    }

    private static int horizontalRotation(Direction direction) {
        return switch (direction) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    public static class RenderState extends BlockEntityRenderState {
        private Identifier texture;
        private int rotation;
        private int rewardCount;
    }
}
