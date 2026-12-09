package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BlackHoleBlock extends BaseEntityBlock {
    private static final MapCodec<BlackHoleBlock> CODEC = simpleCodec(BlackHoleBlock::new);

    public BlackHoleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<BlackHoleBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlackHoleBlockEntity(pos, state);
    }
}
