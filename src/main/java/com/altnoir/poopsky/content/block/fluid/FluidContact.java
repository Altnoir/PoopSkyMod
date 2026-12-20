package com.altnoir.poopsky.content.block.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class FluidContact {
    // Match the inset used by vanilla fluid immersion checks without allocating another box.
    private static final double INSET = 0.001D;

    private FluidContact() {
    }

    static boolean intersects(BlockState state, Level level, BlockPos pos, Entity entity) {
        double surface = pos.getY() + (double) state.getFluidState().getHeight(level, pos);
        return entity.getBoundingBox().intersects(
                pos.getX() + INSET, pos.getY() + INSET, pos.getZ() + INSET,
                pos.getX() + 1.0D - INSET, surface - INSET, pos.getZ() + 1.0D - INSET);
    }
}
