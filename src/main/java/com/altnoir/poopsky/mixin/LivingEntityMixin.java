package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.content.item.p.TimeBellItem;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoEffects;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @WrapMethod(method = "hurtServer")
    private boolean poopsky$ignoreProjectiles(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.hasEffect(PoEffects.SEEDBED_CURSE) && source.is(DamageTypeTags.IS_PROJECTILE)) {
            return false;
        }
        return original.call(level, source, amount);
    }

    @WrapOperation(
            method = "actuallyHurt",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F")
    )
    private float poopsky$applyDamage(LivingEntity entity, DamageSource source, float amount, Operation<Float> original) {
        var bleeding = entity.getEffect(PoEffects.BLEEDING);
        if (bleeding != null && !source.is(PoTags.DamageTypes.BYPASSES_BLEEDING)) {
            float amplifier = (bleeding.getAmplifier() + 1) * 0.1F;
            amount *= 1 + amplifier;
        }
        if (source.getEntity() instanceof LivingEntity attacker && attacker.hasEffect(PoEffects.SEEDBED_CURSE)) {
            amount *= 2.0F;
        }
        return original.call(entity, source, amount);
    }

    @ModifyReturnValue(method = "hurtServer", at = @At("TAIL"))
    private boolean poopsky$removeInvulnerabilityDuringTimeFreeze(boolean original) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (original && !self.level().isClientSide() && TimeBellItem.isTimeBellFreeze()) {
            self.invulnerableTime = 0;
        }
        return original;
    }
}
