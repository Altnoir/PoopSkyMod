package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.client.model.SnailShellArmorModel;
import com.altnoir.poopsky.content.item.p.SnailShellItem;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin {
    @Unique
    private final SnailShellArmorModel poopsky$shell = new SnailShellArmorModel();

    @ModifyReturnValue(
            method = "shouldRender(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;)Z",
            at = @At("RETURN")
    )
    private static boolean poopsky$keepShellInRenderState(boolean original, ItemStack stack, EquipmentSlot slot) {
        // Shells use a custom model and their equippable component has no vanilla equipment asset.
        return original || (slot == EquipmentSlot.CHEST && stack.getItem() instanceof SnailShellItem);
    }

    @WrapMethod(method = "renderArmorPiece")
    private void poopsky$renderShell(PoseStack poses, SubmitNodeCollector collector, ItemStack stack, EquipmentSlot slot,
                                     int light, HumanoidRenderState state, Operation<Void> original) {
        if (state.chestEquipment.getItem() instanceof SnailShellItem shell) {
            if (slot == EquipmentSlot.CHEST) {
                collector.submitModel(poopsky$shell, state, poses, shell.texture(), light, OverlayTexture.NO_OVERLAY,
                        state.outlineColor, null);
                return;
            }
            if (state instanceof AvatarRenderState && (slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET)) return;
        }
        original.call(poses, collector, stack, slot, light, state);
    }
}
