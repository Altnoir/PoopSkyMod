package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.client.inventory.PenroseReceiverMenu;
import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.impl.PenroseReceiverCleanup;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PenroseReceiverBlock extends BaseEntityBlock {
    public static final EnumProperty<PenroseReceiverPart> PART = EnumProperty.create("part", PenroseReceiverPart.class);
    private static final MapCodec<PenroseReceiverBlock> CODEC = simpleCodec(PenroseReceiverBlock::new);

    public PenroseReceiverBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, PenroseReceiverPart.C_DOWN));
    }

    @Override
    protected MapCodec<PenroseReceiverBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(PART).outlineShape();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(PART).collisionShape();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PenroseReceiverBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || state.getValue(PART) != PenroseReceiverPart.C_MIDDLE) {
            return null;
        }
        return createTickerHelper(type, PoBlockEntityType.PENROSE_RECEIVER.get(), PenroseReceiverBlockEntity::tick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PenroseReceiverBlockEntity part) {
            PenroseReceiverBlockEntity controller = part.getController();
            if (controller != null && controller.isOperational() && level.mayInteract(player, pos)
                    && level.mayInteract(player, controller.getBlockPos())) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, viewer) -> new PenroseReceiverMenu(id, controller, pos),
                        getName()
                ));
            } else {
                player.displayClientMessage(Component.translatable("message.poopsky.penrose_receiver.incomplete"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
