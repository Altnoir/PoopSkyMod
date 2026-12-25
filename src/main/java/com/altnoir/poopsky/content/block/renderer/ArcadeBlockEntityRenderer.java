package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.content.block.entity.ArcadeBlockEntity;
import com.altnoir.poopsky.content.block.p.ArcadeBlock;
import com.altnoir.poopsky.game.client.arcade.ArcadeWorldScreenRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class ArcadeBlockEntityRenderer implements BlockEntityRenderer<ArcadeBlockEntity, ArcadeBlockEntityRenderer.RenderState> {
    private static final float MIN_X = 1.0F / 16.0F, MAX_X = 15.0F / 16.0F;
    private static final float MIN_Y = 0.0F, MAX_Y = 10.0F / 16.0F, Z = 9.0F / 16.0F - 0.002F;

    public ArcadeBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(ArcadeBlockEntity arcade, RenderState state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(arcade, state, partialTick, camera, overlay);
        BlockState block = arcade.getBlockState();
        if (!(block.getBlock() instanceof ArcadeBlock) || !arcade.hasCartridge()) return;
        state.visible = true;
        state.rotation = horizontalRotation(block.getValue(ArcadeBlock.FACING));
        state.screen = ArcadeWorldScreenRenderer.getScreenRenderType(arcade);
        state.rewardCount = arcade.getRewardCount();
    }

    @Override
    public void submit(RenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        if (state.screen != null) {
            poses.pushPose();
            poses.translate(0.5F, 0.5F, 0.5F);
            poses.mulPose(Axis.YP.rotationDegrees(-state.rotation));
            poses.translate(-0.5F, 0.5F, -0.5F);
            collector.submitCustomGeometry(poses, state.screen, (pose, out) -> {
                vertex(out, pose, MIN_X, MAX_Y, 1, 1, state.lightCoords);
                vertex(out, pose, MAX_X, MAX_Y, 0, 1, state.lightCoords);
                vertex(out, pose, MAX_X, MIN_Y, 0, 0, state.lightCoords);
                vertex(out, pose, MIN_X, MIN_Y, 1, 0, state.lightCoords);
            });
            poses.popPose();
        }
        submitRewardText(state, poses, collector);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float u, float v, int light) {
        out.addVertex(pose, x, y, Z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, 0, 0, -1);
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
        private boolean visible;
        private RenderType screen;
        private int rotation;
        private int rewardCount;
    }
}
