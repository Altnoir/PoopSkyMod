package com.altnoir.poopsky.impl.util;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockEntityUtil {
    private BlockEntityUtil() {
    }

    public static void syncToClient(BlockEntity blockEntity, int flags) {
        Level level = blockEntity.getLevel();
        if (level != null && !level.isClientSide()) {
            BlockState state = blockEntity.getBlockState();
            level.sendBlockUpdated(blockEntity.getBlockPos(), state, state, flags);
        }
    }
}
