package com.altnoir.poopsky.client.renderer;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;

final class PoEffectDraw {
    private PoEffectDraw() {
    }

    // These effects sample render targets and bind per-draw uniforms supplied by the caller.
    static void draw(RenderType type, MeshData mesh, Consumer<RenderPass> bind) {
        try (mesh) {
            var target = type.outputTarget().getRenderTarget();
            var color = RenderSystem.outputColorTextureOverride != null
                    ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
            var depth = RenderSystem.outputDepthTextureOverride != null
                    ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
            var vertices = type.format().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            var indices = RenderSystem.getSequentialBuffer(mesh.drawState().mode());
            var indexBuffer = indices.getBuffer(mesh.drawState().indexCount());
            var transforms = RenderSystem.getDynamicUniforms().writeTransform(
                    RenderSystem.getModelViewMatrix(), new Vector4f(1), new Vector3f(), new Matrix4f());
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                    type::toString, color, OptionalInt.empty(), depth, OptionalDouble.empty())) {
                pass.setPipeline(type.pipeline());
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transforms);
                bind.accept(pass);
                pass.setVertexBuffer(0, vertices);
                pass.setIndexBuffer(indexBuffer, indices.type());
                pass.drawIndexed(0, 0, mesh.drawState().indexCount(), 1);
            }
        }
    }
}
