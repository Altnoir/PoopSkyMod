package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.TreeModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.tree.TreeBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class VoidPenroseBlockRenderer {
    private static final float SKY_SCALE = 0.56F;
    private static final float TILT_X = 26.0F;
    private static final float TILT_Z = -13.0F;
    private static final int ROTATION_TICKS = 600;
    private static final Vector3f WORLD_LIGHT = new Vector3f(-0.45F, 0.83F, 0.36F).normalize();
    private static final Vector3f VIEW_LIGHT = new Vector3f();
    private static final PoseStack POSE = new PoseStack();
    private static ShaderInstance shader;
    private static TreeBedrockModel model;
    private static TreeModelInstance instance;

    private VoidPenroseBlockRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_penrose_block"), PoRenderTypes.voidPenroseBlock().format()),
                    instance -> shader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the Penrose block shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static boolean isReady() {
        var resources = BedrockModelResources.getInstance();
        TreeBedrockModel loaded = resources == null ? null : resources.getTreeModel(PoBedrockModelResources.PENROSE_BLOCK);
        if (loaded != model) {
            model = loaded;
            instance = loaded == null ? null : loaded.createInstance();
        }
        return shader != null && instance != null;
    }

    public static void render(Matrix4f skyRotation, Matrix4f projection, long gameTime, float partialTick) {
        float angle = (gameTime % ROTATION_TICKS + partialTick) * Mth.TWO_PI / ROTATION_TICKS;
        shader.safeGetUniform("SkyProjection").set(projection);
        skyRotation.transformDirection(WORLD_LIGHT, VIEW_LIGHT).normalize();
        shader.safeGetUniform("ViewLight").set(VIEW_LIGHT.x(), VIEW_LIGHT.y(), VIEW_LIGHT.z());

        POSE.pushPose();
        POSE.mulPose(skyRotation);
        POSE.translate(0.0F, -1.0F, 0.0F);
        POSE.mulPose(Axis.YP.rotation(-angle));
        POSE.mulPose(Axis.XP.rotationDegrees(TILT_X));
        POSE.mulPose(Axis.ZP.rotationDegrees(TILT_Z));
        POSE.scale(SKY_SCALE, SKY_SCALE, SKY_SCALE);
        // The model spans Y=-1..17 in Bedrock units and is centered at (0, 8, 0).
        POSE.translate(0.0F, -0.5F, 0.0F);
        var type = PoRenderTypes.voidPenroseBlock();
        var buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        instance.renderToBuffer(POSE, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        POSE.popPose();
        type.draw(buffer.buildOrThrow());
    }
}
