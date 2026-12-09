package com.altnoir.poopsky.content.block.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.io.UncheckedIOException;

public class BlackHoleBlockEntityRenderer implements BlockEntityRenderer<BlackHoleBlockEntity> {
    private static final float VISUAL_SCALE = 2.025F;
    private static final float LENS_RADIUS = 1.35F;
    // Draw the ray's exit faces so the volume is visible from either side of its enclosing box.
    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5},
            {0, 2, 6, 4}, {1, 5, 7, 3},
            {0, 4, 5, 1}, {2, 3, 7, 6}
    };

    private static ShaderInstance shader;

    public BlackHoleBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("black_hole"), DefaultVertexFormat.POSITION_COLOR),
                    instance -> {
                        instance.safeGetUniform("VisualScale").set(VISUAL_SCALE);
                        instance.safeGetUniform("LensRadius").set(LENS_RADIUS);
                        shader = instance;
                    }
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the black hole shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public AABB getRenderBoundingBox(BlackHoleBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(LENS_RADIUS - 0.5F);
    }

    @Override
    public void render(BlackHoleBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        VertexConsumer vertices = buffers.getBuffer(PoRenderTypes.blackHole());
        PoseStack.Pose pose = poseStack.last();

        // Each corner carries its block-local coordinate so the shared buffer can render different holes in one draw.
        for (int[] face : FACES) {
            for (int corner : face) {
                int x = corner & 1;
                int y = (corner >> 1) & 1;
                int z = corner >> 2;
                vertices.addVertex(pose, x, y, z).setColor(x * 255, y * 255, z * 255, 255);
            }
        }
    }
}
