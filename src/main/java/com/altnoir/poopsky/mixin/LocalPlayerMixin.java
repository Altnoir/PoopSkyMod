package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.client.renderer.TransferCamera;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Inject(method = "respawn", at = @At("HEAD"), cancellable = true)
    private void poopsky$waitForLift(CallbackInfo ci) {
        if (TransferCamera.deferRespawn()) ci.cancel();
    }
}
