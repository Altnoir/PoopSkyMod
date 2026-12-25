package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.game.client.arcade.ArcadeWorldScreenRenderer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Redirect(method = "draw", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"))
    private RenderTarget poopsky$arcadeTarget(Minecraft minecraft) {
        var arcade = ArcadeWorldScreenRenderer.currentDrawTarget();
        return arcade == null ? minecraft.getMainRenderTarget() : arcade;
    }
}
