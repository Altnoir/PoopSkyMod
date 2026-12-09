package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BlackHoleBlockEntity extends BlockEntity {
    public BlackHoleBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.BLACK_HOLE.get(), pos, state);
    }
}
