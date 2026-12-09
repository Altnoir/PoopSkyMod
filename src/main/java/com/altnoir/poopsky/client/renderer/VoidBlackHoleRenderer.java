package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoRenderTypes;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class VoidBlackHoleRenderer {
    private static final Matrix4f SKY_ROTATION = new Matrix4f();
    private static final Matrix4f INVERSE_SKY_MATRIX = new Matrix4f();

    private static ShaderInstance shader;
    private static boolean active;

    private VoidBlackHoleRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) {
        try {
            event.registerShader(
                    new ShaderInstance(event.getResourceProvider(), PoopSky.loc("void_black_hole"), PoRenderTypes.voidBlackHole().format()),
                    instance -> shader = instance
            );
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to load the void black hole shader", exception);
        }
    }

    public static ShaderInstance getShader() {
        return shader;
    }

    public static void setActive(boolean active) {
        VoidBlackHoleRenderer.active = active;
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        active = false;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (!active || shader == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.level.dimension() != Level.OVERWORLD
                || event.getCamera().getFluidInCamera() != FogType.NONE
                || minecraft.player != null && minecraft.player.hasEffect(MobEffects.BLINDNESS)) {
            return;
        }

        // Reconstruct a world-space sky direction for each screen pixel without camera translation.
        SKY_ROTATION.set(event.getModelViewMatrix()).setTranslation(0.0F, 0.0F, 0.0F);
        INVERSE_SKY_MATRIX.set(event.getProjectionMatrix()).mul(SKY_ROTATION).invert();
        shader.safeGetUniform("InverseSkyMatrix").set(INVERSE_SKY_MATRIX);

        RenderType type = PoRenderTypes.voidBlackHole();
        BufferBuilder buffer = Tesselator.getInstance().begin(type.mode(), type.format());
        buffer.addVertex(-1.0F, -1.0F, 0.0F);
        buffer.addVertex(3.0F, -1.0F, 0.0F);
        buffer.addVertex(-1.0F, 3.0F, 0.0F);
        type.draw(buffer.buildOrThrow());
    }
}
