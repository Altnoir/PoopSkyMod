package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.client.WormScreen;
import com.altnoir.poopsky.content.block.entity.AnusBlockEntity;
import com.altnoir.poopsky.impl.WormNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class AnusBlock extends Block implements EntityBlock {
    public static final int DEPTH = 2;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public AnusBlock(Properties props) {
        super(props);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos support = pos.relative(state.getValue(FACING).getOpposite());
        if (level.getChunk(SectionPos.blockToSectionCoord(support.getX()), SectionPos.blockToSectionCoord(support.getZ()), ChunkStatus.FULL, false) == null) return true;
        BlockState base = level.getBlockState(support);
        return !base.isAir() && !(base.getBlock() instanceof LiquidBlock) && !base.is(this);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> box(4, 0, 4, 12, DEPTH, 12);
            case DOWN -> box(4, 16 - DEPTH, 4, 12, 16, 12);
            case EAST -> box(0, 4, 4, DEPTH, 12, 12);
            case WEST -> box(16 - DEPTH, 4, 4, 16, 12, 12);
            case SOUTH -> box(4, 4, 0, 12, 12, DEPTH);
            case NORTH -> box(4, 4, 16 - DEPTH, 12, 12, 16);
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnusBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel server ? (world, pos, block, be) -> {
            if (be instanceof AnusBlockEntity connector) connector.tick(server);
        } : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide() && level.getBlockEntity(pos) instanceof AnusBlockEntity connector) {
            if (connector.view.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("gui.poopsky.worm.hint"));
            } else {
                WormScreen.open(connector);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        var network = WormNetwork.get(level);
        for (var link : List.copyOf(network.links(pos))) network.remove(level, link, pos);
    }
}
