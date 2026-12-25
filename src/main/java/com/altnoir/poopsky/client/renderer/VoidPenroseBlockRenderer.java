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
    // Fit the 25.51-pixel outer corners into the default 70-degree view from above.
    private static final float SKY_SCALE = 0.43F;
    private static final int FRAME_Y_TICKS = 120 * 20;
    private static final int OUTER_X_TICKS = 600 * 20;
    private static final int INNER_Z_TICKS = 60 * 20;
    private static final int VORTEX_SEGMENTS = 24;
    private static final int VORTEX_LAYERS = 9;
    // Install opposite pairs, then fill the four diagonals.
    private static final int[] MEMBRANE_ORDER = {1, 5, 3, 7, 2, 6, 4, 8};
    private static final Vector3f WORLD_LIGHT = new Vector3f(-0.45F, 0.83F, 0.36F).normalize();
    private static final Vector3f VIEW_LIGHT = new Vector3f();
    private static final Vector3f VIEW_CORE_CENTER = new Vector3f();
    private static final PoseStack POSE = new PoseStack();
    private static final BoneState[] membranes = new BoneState[PenroseProgress.MEMBRANES];
    private static final Vector3f[] directions = new Vector3f[membranes.length];
    private static ShaderInstance shader;
    private static ShaderInstance vortexShader;
    private static TreeBedrockModel model;
    private static TreeModelInstance instance;
    private static int renderedStage = -1;

    static int membraneNumber(int index) {
        return MEMBRANE_ORDER[index];
    }

    private VoidPenroseBlockRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_penrose_block"), PoRenderTypes.voidPenroseBlock().format()),
                    instance -> shader = instance
            );
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("penrose_vortex"), PoRenderTypes.penroseVortex().format()),
                    instance -> vortexShader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the Penrose block shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static ShaderInstance getVortexShader() {
        return vortexShader;
    }

    static boolean isReady() {
        var resources = BedrockModelResources.getInstance();
        TreeBedrockModel loaded = resources == null ? null : resources.getTreeModel(PoBedrockModelResources.PENROSE_RING);
        if (loaded != model) {
            model = loaded;
            instance = loaded == null ? null : loaded.createInstance();
            renderedStage = -1;
            for (int i = 0; i < membranes.length; i++) {
                membranes[i] = instance == null ? null : instance.getBone("membrane_" + membraneNumber(i));
                // Use the imported bone rotation so the stream follows Bedrock's handedness.
                directions[i] = membranes[i] == null ? null
                        : membranes[i].definition().bindRotation().transform(new Vector3f(0, 0, -1));
            }
        }
        return shader != null && instance != null;
    }

    static float frameAngle(long gameTime, float partialTick) {
        return rotationAngle(gameTime, partialTick, FRAME_Y_TICKS);
    }

    // Each view owns its model. Derive both poses from level time even if one view was culled.
    static void animateRings(TreeModelInstance ring, int stage, long gameTime, float partialTick) {
        BoneState outerRing = ring.getBone("ring_outer");
        if (outerRing == null) return;
        outerRing.visible = stage == PenroseProgress.MAX_STAGE;
        if (!outerRing.visible) return;

        outerRing.rotation.set(outerRing.definition().bindRotation())
                .rotateX(rotationAngle(gameTime, partialTick, OUTER_X_TICKS));
        // ring_inner inherits the outer ring's X tilt before rotating about its local Z axis.
        BoneState innerRing = ring.getBone("ring_inner");
        if (innerRing != null) {
            innerRing.rotation.set(innerRing.definition().bindRotation())
                    .rotateZ(rotationAngle(gameTime, partialTick, INNER_Z_TICKS));
        }
    }

    static void render(Matrix4f skyRotation, Matrix4f projection, Vector3f coreDirection, long gameTime, float partialTick,
                       float inverseRadiusScale, int stage, float diskEdge) {
        updateStage(stage);
        animateRings(instance, stage, gameTime, partialTick);

        shader.safeGetUniform("SkyProjection").set(projection);
        shader.safeGetUniform("InverseRadiusScale").set(inverseRadiusScale);
        skyRotation.transformDirection(WORLD_LIGHT, VIEW_LIGHT).normalize();
        shader.safeGetUniform("ViewLight").set(VIEW_LIGHT.x(), VIEW_LIGHT.y(), VIEW_LIGHT.z());
        skyRotation.transformDirection(coreDirection, VIEW_CORE_CENTER);
        shader.safeGetUniform("ViewCoreCenter").set(VIEW_CORE_CENTER.x(), VIEW_CORE_CENTER.y(), VIEW_CORE_CENTER.z());

        POSE.pushPose();
        POSE.mulPose(skyRotation);
        POSE.translate(coreDirection.x(), coreDirection.y(), coreDirection.z());
        // The frame stays parallel to world XZ. Only the outer bones tilt.
        POSE.mulPose(Axis.YP.rotation(frameAngle(gameTime, partialTick)));
        float scale = SKY_SCALE / inverseRadiusScale;
        POSE.pushPose();
        POSE.scale(scale, scale, scale);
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
        if (stage > 1 && vortexShader != null) {
            renderVortices(projection, scale, rotationAngle(gameTime, partialTick, 120), diskEdge);
        }
        POSE.popPose();
    }

    private static void renderVortices(Matrix4f projection, float scale, float phase, float diskEdge) {
        vortexShader.safeGetUniform("SkyProjection").set(projection);
        vortexShader.safeGetUniform("RingTransform").set(POSE.last().pose());
        vortexShader.safeGetUniform("RingScale").set(scale, SKY_SCALE / scale);
        vortexShader.safeGetUniform("Phase").set(phase);
        vortexShader.safeGetUniform("DiskEdge").set(diskEdge);
        var type = PoRenderTypes.penroseVortex();
        var buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        // Slice the gas along the ring normal. Each slice tests against the model
        // depth, but never writes depth over a neighbouring wisp or the terrain.
        for (int i = 0; i < membranes.length; i++) {
            if (membranes[i] == null || !membranes[i].visible) {
                continue;
            }
            Vector3f radial = directions[i];
            for (int layer = 0; layer < VORTEX_LAYERS; layer++) {
                float height = (2.0F * layer + 1) / VORTEX_LAYERS - 1;
                for (int j = 0; j < VORTEX_SEGMENTS; j++) {
                    float start = (float) j / VORTEX_SEGMENTS;
                    float end = (float) (j + 1) / VORTEX_SEGMENTS;
                    buffer.addVertex(-1, height, start).setUv(radial.x, radial.z);
                    buffer.addVertex(1, height, start).setUv(radial.x, radial.z);
                    buffer.addVertex(1, height, end).setUv(radial.x, radial.z);
                    buffer.addVertex(-1, height, end).setUv(radial.x, radial.z);
                }
            }
        }
        var mesh = buffer.build();
        if (mesh != null) {
            type.draw(mesh);
        }
    }

    private static void updateStage(int stage) {
        if (renderedStage == stage) {
            return;
        }
        for (int i = 0; i < membranes.length; i++) {
            BoneState membrane = membranes[i];
            if (membrane == null) {
                continue;
            }
            membrane.visible = stage >= i + 2;
        }
        renderedStage = stage;
    }

    private static float rotationAngle(long gameTime, float partialTick, int period) {
        return (gameTime % period + partialTick) * Mth.TWO_PI / period;
    }
}
