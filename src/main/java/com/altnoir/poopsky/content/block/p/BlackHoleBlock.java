package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.DeferredSoundType;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

public class BlackHoleBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final float SOUND_PITCH = 0.5F;
    public static final SoundType SOUND_TYPE = new DeferredSoundType(
            1.0F,
            SOUND_PITCH / 0.8F, // Vanilla multiplies the block sound pitch by 0.8 on placement and break.
            () -> SoundEvents.BEACON_DEACTIVATE,
            () -> SoundEvents.STONE_STEP,
            () -> SoundEvents.BEACON_ACTIVATE,
            () -> SoundEvents.STONE_HIT,
            () -> SoundEvents.STONE_FALL);
    private static final MapCodec<BlackHoleBlock> CODEC = simpleCodec(BlackHoleBlock::new);

    public BlackHoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return defaultBlockState().setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess shapeTicks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource shapeRandom) {
        if (state.getValue(WATERLOGGED)) {
            shapeTicks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, level, shapeTicks, pos, direction, neighborPos, neighbor, shapeRandom);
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
