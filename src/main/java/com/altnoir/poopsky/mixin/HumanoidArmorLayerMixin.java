package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.content.item.p.SnailShellItem;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorLayerMixin {
    @WrapMethod(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V")
    private void poopsky$hideLegArmorWithShell(PoseStack poseStack, MultiBufferSource bufferSource,
            LivingEntity entity, EquipmentSlot slot, int light, HumanoidModel<?> model,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
            float netHeadYaw, float headPitch, Operation<Void> original) {
        if (entity instanceof Player && (slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET)
                && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SnailShellItem) {
            return;
        }
        original.call(poseStack, bufferSource, entity, slot, light, model,
                limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
    }
}
