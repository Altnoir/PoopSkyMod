package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.entity.MealPlateBlockEntity;
import com.altnoir.poopsky.content.item.p.MealPlateItem;
import com.altnoir.poopsky.init.PoComponents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class MealPlateBlock extends BaseEntityBlock {
    private static final MapCodec<MealPlateBlock> CODEC = simpleCodec(MealPlateBlock::new);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2, 15);

    public MealPlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MealPlateBlock> codec() { return CODEC; }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public MealPlateBlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MealPlateBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof MealPlateItem) return ItemInteractionResult.FAIL;
        if (stack.isEmpty() || stack.getFoodProperties(player) == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof MealPlateBlockEntity plate)
                || !plate.canAdd() || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide && !plate.add(player, stack)) return ItemInteractionResult.FAIL;
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof MealPlateBlockEntity plate)
                || plate.meal().isEmpty()) return InteractionResult.PASS;
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                plate.stop(player);
                plate.takeLast(player);
            } else plate.eat(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MealPlateBlockEntity plate
                && !plate.meal().isEmpty()) {
            for (var drop : drops) if (drop.is(asItem())) drop.set(PoComponents.MEAL.get(), plate.meal());
        }
        return drops;
    }
}
