package com.altnoir.poopsky.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class FloatingItemRenderer {
    private FloatingItemRenderer() {}

    public static void submit(ItemStackRenderState item, PoseStack poses, SubmitNodeCollector collector,
                              int light, Vec3 position, double time, float scale, double spinPeriod) {
        if (item.isEmpty()) return;
        var offset = item.getModelBoundingBox().getCenter();
        poses.pushPose();
        poses.translate(position.x, position.y, position.z);
        poses.mulPose(Axis.YP.rotation((float) (time / spinPeriod % Mth.TWO_PI)));
        poses.scale(scale, scale, scale);
        poses.translate(-offset.x(), -offset.y(), -offset.z());
        item.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, 0);
        poses.popPose();
    }
}
