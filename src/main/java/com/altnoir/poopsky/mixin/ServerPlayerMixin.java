package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.impl.CloneManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements CloneManager.Destination {
    @Unique private DimensionTransition poopsky$destination;

    @Override
    public void poopsky$setDestination(DimensionTransition transition) {
        poopsky$destination = transition;
    }

    // This read follows the cancellable death hook and precedes the combat kill packet.
    @Inject(method = "die", at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/GameRules;RULE_SHOWDEATHMESSAGES:Lnet/minecraft/world/level/GameRules$Key;"))
    private void poopsky$prepareClone(DamageSource cause, CallbackInfo ci) {
        CloneManager.prepare((ServerPlayer) (Object) this);
    }

    // The NeoForge position event runs after vanilla has already spent the respawn anchor charge.
    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true)
    private void poopsky$useClone(boolean keep, DimensionTransition.PostDimensionTransition post,
                                  CallbackInfoReturnable<DimensionTransition> cir) {
        if (!keep && poopsky$destination != null) {
            cir.setReturnValue(poopsky$destination);
            poopsky$destination = null;
        }
    }
}
