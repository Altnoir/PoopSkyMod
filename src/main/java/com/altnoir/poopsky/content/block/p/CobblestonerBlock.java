package com.altnoir.poopsky.content.block.p;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.LevelReader;
import com.altnoir.poopsky.content.block.entity.CobblestonerBlockEntity;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class CobblestonerBlock extends BaseEntityBlock {
    private static final MapCodec<CobblestonerBlock> CODEC = simpleCodec(CobblestonerBlock::new);

    public CobblestonerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CobblestonerBlockEntity(pos, state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess shapeTicks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource shapeRandom) {
        if (direction != Direction.UP && !level.isClientSide()
                && level.getBlockEntity(pos) instanceof CobblestonerBlockEntity cobblestoner) {
            cobblestoner.invalidateRecipeInputs();
        }
        return super.updateShape(state, level, shapeTicks, pos, direction, neighborPos, neighborState, shapeRandom);
    }

    

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PoBlockEntityType.COBBLESTONER.get(), (level1, pos, state1, blockEntity) -> CobblestonerBlockEntity.tick(level1, blockEntity));
    }
}
