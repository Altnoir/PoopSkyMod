package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.data.FishingLootGen;
import com.altnoir.poopsky.init.PoFluids;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.ReloadableServerRegistries;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
public class FishingHookMixin {
    @ModifyReturnValue(method = "calculateOpenWater", at = @At("RETURN"))
    private boolean poopsky$calculateOpenWater(boolean original, BlockPos pos) {
        FishingHook self = (FishingHook) (Object) this;
        return original || poopsky$isUrine(self.level().getFluidState(pos));
    }

    @WrapOperation(
            method = "retrieve",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/ReloadableServerRegistries$Holder;getLootTable(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/level/storage/loot/LootTable;"
            )
    )
    private LootTable poopsky$getLootTable(ReloadableServerRegistries.Holder lookup, ResourceKey<LootTable> key,
                                          Operation<LootTable> original) {
        FishingHook self = (FishingHook) (Object) this;
        FluidState fluid = self.level().getFluidState(self.blockPosition());
        return original.call(lookup, poopsky$isUrine(fluid) ? FishingLootGen.FISHING_URINE : key);
    }

    @Unique
    private static boolean poopsky$isUrine(FluidState fluid) {
        return fluid.is(PoFluids.URINE.get()) || fluid.is(PoFluids.FLOWING_URINE.get());
    }
}
