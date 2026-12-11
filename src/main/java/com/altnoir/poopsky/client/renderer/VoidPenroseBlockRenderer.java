package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.impl.PenroseProgress;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BoneState;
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
    // The panels start seven model pixels from the center. Leave clearance for the 16.2° rim.
    private static final float SKY_SCALE = 0.66F;
    private static final float TILT_X = 26.0F;
    private static final float TILT_Z = -13.0F;
    private static final int Y_ROTATION_TICKS = 600;
    private static final int X_ROTATION_TICKS = 900;
    private static final int RING_ROTATION_TICKS = 240;
    // The square ring needs clearance when it sweeps past the diagonal corners of the frame.
    private static final float RING_SCALE = 1.08F;
    private static final Vector3f WORLD_LIGHT = new Vector3f(-0.45F, 0.83F, 0.36F).normalize();
    private static final Vector3f SKY_CENTER = new Vector3f(0.0F, -1.0F, 0.0F);
    private static final Vector3f VIEW_LIGHT = new Vector3f();
    private static final Vector3f VIEW_CORE_CENTER = new Vector3f();
    private static final PoseStack POSE = new PoseStack();
    private static final String[] PANEL_NAMES = {
            "panel_bottom", "panel_east", "panel_south", "panel_west", "panel_north", "panel_top"
    };
    private static final BoneState[] panels = new BoneState[PANEL_NAMES.length];
    private static ShaderInstance shader;
    private static TreeBedrockModel model;
    private static TreeModelInstance instance;
    private static BoneState ring;
    private static int renderedStage = -1;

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
            renderedStage = -1;
            for (int i = 0; i < PANEL_NAMES.length; i++) {
                panels[i] = instance == null ? null : instance.getBone(PANEL_NAMES[i]);
            }
            ring = instance == null ? null : instance.getBone("ring");
            if (ring != null) {
                ring.xScale = RING_SCALE;
                ring.yScale = RING_SCALE;
                ring.zScale = RING_SCALE;
            }
        }
        return shader != null && instance != null;
    }

    public static void render(Matrix4f skyRotation, Matrix4f projection, long gameTime, float partialTick,
                              float inverseRadiusScale, int stage) {
        updateStage(stage);
        float yaw = rotationAngle(gameTime, partialTick, Y_ROTATION_TICKS);
        float pitch = rotationAngle(gameTime, partialTick, X_ROTATION_TICKS);
        if (ring != null && ring.visible) {
            ring.rotation.set(ring.definition().bindRotation()).rotateZ(rotationAngle(gameTime, partialTick, RING_ROTATION_TICKS));
        }
        shader.safeGetUniform("SkyProjection").set(projection);
        skyRotation.transformDirection(WORLD_LIGHT, VIEW_LIGHT).normalize();
        shader.safeGetUniform("ViewLight").set(VIEW_LIGHT.x(), VIEW_LIGHT.y(), VIEW_LIGHT.z());
        skyRotation.transformDirection(SKY_CENTER, VIEW_CORE_CENTER);
        shader.safeGetUniform("ViewCoreCenter").set(VIEW_CORE_CENTER.x(), VIEW_CORE_CENTER.y(), VIEW_CORE_CENTER.z());
        shader.safeGetUniform("InverseRadiusScale").set(inverseRadiusScale);

        POSE.pushPose();
        POSE.mulPose(skyRotation);
        POSE.translate(SKY_CENTER.x(), SKY_CENTER.y(), SKY_CENTER.z());
        POSE.mulPose(Axis.YP.rotation(-yaw));
        POSE.mulPose(Axis.XP.rotation(pitch + TILT_X * Mth.DEG_TO_RAD));
        POSE.mulPose(Axis.ZP.rotationDegrees(TILT_Z));
        POSE.scale(SKY_SCALE, SKY_SCALE, SKY_SCALE);
        // The core center and the ring pivot both sit at (0, 8, 0) in Bedrock units.
        POSE.translate(0.0F, -0.5F, 0.0F);
        var type = PoRenderTypes.voidPenroseBlock();
        var buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        instance.renderToBuffer(POSE, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        POSE.popPose();
        var mesh = buffer.build();
        if (mesh != null) {
            type.draw(mesh);
        }
    }

    private static void updateStage(int stage) {
        if (renderedStage == stage) {
            return;
        }
        for (int i = 0; i < panels.length; i++) {
            if (panels[i] != null) {
                panels[i].visible = stage >= i + 2;
            }
        }
        if (ring != null) {
            ring.visible = stage == PenroseProgress.MAX_STAGE;
        }
        renderedStage = stage;
    }

    private static float rotationAngle(long gameTime, float partialTick, int period) {
        return (gameTime % period + partialTick) * Mth.TWO_PI / period;
    }
}
