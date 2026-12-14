package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class BlackHoleRenderer {
    public static final ResourceLocation ICON = PoopSky.loc("textures/item/black_hole.png");

    // Matches the local coordinates decoded in black_hole.vsh and leaves space for rim antialiasing.
    public static final float PROXY_HALF_EXTENT = 0.5625F;

    // Inward winding renders the exit faces even when the camera is inside the proxy.
    private static final int[][] FACES = {
            {0, 1, 3, 2}, {4, 6, 7, 5},
            {0, 2, 6, 4}, {1, 5, 7, 3},
            {0, 4, 5, 1}, {2, 3, 7, 6}
    };
    private static ShaderInstance shader;

    private BlackHoleRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("black_hole"), DefaultVertexFormat.POSITION_COLOR),
                    instance -> shader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the black hole shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffers, float centerX, float centerY, float centerZ) {
        if (BlackHoleLens.queue(poseStack, centerX, centerY, centerZ)) return;
        emitProxy(buffers.getBuffer(PoRenderTypes.blackHole()), poseStack.last(), centerX, centerY, centerZ, PROXY_HALF_EXTENT);
    }

    static void emitProxy(VertexConsumer vertices, PoseStack.Pose pose, float centerX, float centerY, float centerZ, float extent) {
        // Per-vertex local coordinates let differently positioned holes share one draw.
        for (int[] face : FACES) {
            for (int corner : face) {
                int x = corner & 1;
                int y = (corner >> 1) & 1;
                int z = (corner >> 2) & 1;
                vertices.addVertex(pose, centerX + (2 * x - 1) * extent,
                                centerY + (2 * y - 1) * extent,
                                centerZ + (2 * z - 1) * extent)
                        .setColor(x * 255, y * 255, z * 255, 255);
            }
        }
    }
}
