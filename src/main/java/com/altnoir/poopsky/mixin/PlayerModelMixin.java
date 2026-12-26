package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.content.item.p.SnailShellItem;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void poopsky$hideLegsWithShell(AvatarRenderState state, CallbackInfo callback) {
        if (state.chestEquipment.getItem() instanceof SnailShellItem) {
            PlayerModel model = (PlayerModel) (Object) this;
            model.leftLeg.visible = false;
            model.rightLeg.visible = false;
            model.leftPants.visible = false;
            model.rightPants.visible = false;
        }
    }
}
