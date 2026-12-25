package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.client.renderer.TransferCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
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
    @Inject(method = "setup", at = @At("RETURN"))
    private void poopsky$transferView(BlockGetter level, Entity entity, boolean thirdPerson, boolean reverse,
                                       float partial, CallbackInfo ci) {
        var frame = TransferCamera.frame((Camera) (Object) this, partial);
        if (frame != null) {
            detached = true;
            setPosition(frame.position());
            setRotation(frame.yaw(), frame.pitch(), 0);
        }
    }
}
