package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class BlackHoleBlock extends BaseEntityBlock {
    public static final float SOUND_PITCH = 0.5F;
    public static final SoundType SOUND_TYPE = new SoundType(
            1.0F,
            SOUND_PITCH / 0.8F, // Vanilla multiplies the block sound pitch by 0.8 on placement and break.
            SoundEvents.BEACON_DEACTIVATE,
            SoundEvents.STONE_STEP,
            SoundEvents.BEACON_ACTIVATE,
            SoundEvents.STONE_HIT,
            SoundEvents.STONE_FALL);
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
