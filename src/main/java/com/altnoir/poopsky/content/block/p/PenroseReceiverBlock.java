package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.impl.PenroseReceiverCleanup;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PenroseReceiverBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<PenroseReceiverPart> PART = EnumProperty.create("part", PenroseReceiverPart.class);
    private static final MapCodec<PenroseReceiverBlock> CODEC = simpleCodec(PenroseReceiverBlock::new);

    public PenroseReceiverBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, PenroseReceiverPart.C_DOWN));
    }

    @Override
    protected MapCodec<PenroseReceiverBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PenroseReceiverBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || state.getValue(PART) != PenroseReceiverPart.C_MIDDLE) {
            return null;
        }
        return createTickerHelper(type, PoBlockEntityType.PENROSE_RECEIVER.get(), PenroseReceiverBlockEntity::tick);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PenroseReceiverBlockEntity part
                && part.isLinked() && !PenroseReceiverCleanup.isPending(params.getLevel(), part)) {
            return super.getDrops(state, params);
        }
        return List.of();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && !server.restoringBlockSnapshots
                && server.getBlockEntity(pos) instanceof PenroseReceiverBlockEntity part && part.isLinked()) {
            PenroseReceiverCleanup.dismantle(server, part);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
