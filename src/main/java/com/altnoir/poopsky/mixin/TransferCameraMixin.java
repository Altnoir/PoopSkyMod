package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.client.renderer.TransferCamera;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class TransferCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch, float roll);

    // ComputeCameraAngles only exposes rotation. Apply the world-space path after vanilla camera placement.
    @Inject(method = "update", at = @At("RETURN"))
    private void poopsky$transferView(DeltaTracker deltaTracker, CallbackInfo ci) {
        var frame = TransferCamera.frame((Camera) (Object) this, deltaTracker.getGameTimeDeltaPartialTick(false));
        if (frame != null) {
            detached = true;
            setPosition(frame.position());
            setRotation(frame.yaw(), frame.pitch(), 0);
        }
    }
}
