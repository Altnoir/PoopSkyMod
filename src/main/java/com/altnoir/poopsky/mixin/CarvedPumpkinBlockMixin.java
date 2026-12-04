package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.impl.event.PumkinBlockEvents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Predicate;

@Mixin(value = CarvedPumpkinBlock.class)
public class CarvedPumpkinBlockMixin {
    @Shadow
    private static void spawnGolemInWorld(Level level, BlockPattern.BlockPatternMatch patternMatch, Entity golem, BlockPos pos) {
    }

    @Shadow
    @Final
    private static Predicate<BlockState> PUMPKINS_PREDICATE;

    @WrapMethod(method = "trySpawnGolem")
    private void poopsky$trySpawn(Level level, BlockPos pos, Operation<Void> original) {
        original.call(level, pos);
        PumkinBlockEvents.SpawnResult result = PumkinBlockEvents.trySpawn(level, pos, PUMPKINS_PREDICATE);
        if (result == null || result.entity() == null) return;
        switch (result.type()) {
            case VILLAGER, BLAZE, FLY, EXPLOSIVE_CHICKEN -> spawnGolemInWorld(level, result.match(), result.entity(), result.spawnPos());
        }
    }

    @ModifyReturnValue(method = "canSpawnGolem", at = @At("RETURN"))
    private boolean poopsky$canSpawn(boolean original, LevelReader level, BlockPos pos) {
        return original || PumkinBlockEvents.canSpawnCustomGolem(level, pos);
    }
}
