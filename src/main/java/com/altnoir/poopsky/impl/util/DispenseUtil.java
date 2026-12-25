package com.altnoir.poopsky.impl.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class DispenseUtil {
    public static boolean spawnItem(Level level, ItemStack stack, double speed, Direction facing, BlockPos blockPos,
                                 SoundEvent sound) {
        Vec3 spawnPos = Vec3.atCenterOf(blockPos).add(facing.getStepX() * 0.7, speed - 0.5, facing.getStepZ() * 0.7);
        ItemEntity itementity = new ItemEntity(level, spawnPos.x(), spawnPos.y(), spawnPos.z(), stack);
        itementity.setDeltaMovement(facing.getStepX() * speed, speed, facing.getStepZ() * speed);
        itementity.setDefaultPickUpDelay();
        if (!level.addFreshEntity(itementity)) return false;
        level.playSound(null, blockPos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.levelEvent(2000, blockPos, facing.get3DDataValue());
        return true;
    }
}
