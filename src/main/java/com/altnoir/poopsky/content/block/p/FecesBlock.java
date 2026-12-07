package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.block.entity.FecesBlockEntity;
import com.altnoir.poopsky.content.entity.p.DungBeetleEntity;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoEntityType;
import com.altnoir.poopsky.init.PoSoundEvents;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.List;

public class FecesBlock extends BaseEntityBlock {
    private static final MapCodec<FecesBlock> CODEC = simpleCodec(FecesBlock::new);
    private static final VoxelShape COLLISION_SHAPE = box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape OUTLINE_SHAPE = Shapes.or(
            COLLISION_SHAPE,
            box(4, 16, 4, 12, 19, 12)
    );
    private static final int SPAWN_RANGE = 4;
    private static final int SPAWN_ATTEMPTS = 4;
    private static final int NEARBY_HORIZONTAL_RANGE = 8;
    private static final int NEARBY_VERTICAL_RANGE = 4;
    private static final List<BlockPos> SPAWN_OFFSETS = BlockPos.betweenClosedStream(
                    -SPAWN_RANGE, 0, -SPAWN_RANGE, SPAWN_RANGE, 0, SPAWN_RANGE)
            .filter(offset -> !offset.equals(BlockPos.ZERO))
            .map(BlockPos::immutable)
            .toList();

    public FecesBlock(Properties properties) {
        super(properties);
    }

    private static void playFeedback(Level level, BlockPos pos, Player player, FecesBlockEntity feces, boolean inserted) {
        feces.wobble(inserted);
        level.playSound(null, pos, inserted ? PoSoundEvents.BLOCK_FECES_INSERT.get() : PoSoundEvents.BLOCK_FECES_INSERT_FAIL.get(),
                SoundSource.BLOCKS, 1.0F, inserted ? 0.7F + 0.5F * feces.fullness() : 1.0F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    @Override
    protected MapCodec<FecesBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FecesBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof FecesBlockEntity feces)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            boolean inserted = feces.insertOne(stack);
            if (inserted) {
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                stack.consume(1, player);
            }
            playFeedback(level, pos, player, feces, inserted);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FecesBlockEntity feces)) return InteractionResult.PASS;
        if (!level.isClientSide) playFeedback(level, pos, player, feces, false);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean hasNearbyDungBeetle(ServerLevel level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(NEARBY_HORIZONTAL_RANGE, NEARBY_VERTICAL_RANGE, NEARBY_HORIZONTAL_RANGE);
        return !level.getEntities(PoEntityType.DUNG_BEETLE.get(), area, DungBeetleEntity::isAlive).isEmpty();
    }

    private static boolean trySpawnDungBeetle(ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos)) {
            return false;
        }

        var type = PoEntityType.DUNG_BEETLE.get();
        if (!SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, type)) {
            return false;
        }

        Vec3 spawn = Vec3.atBottomCenterOf(pos);
        AABB bounds = type.getSpawnAABB(spawn.x, spawn.y, spawn.z);
        if (!level.noCollision(bounds) || !level.isUnobstructed(null, Shapes.create(bounds)) || hasNearbyDungBeetle(level, pos)) {
            return false;
        }

        DungBeetleEntity beetle = type.create(level);
        if (beetle == null) {
            return false;
        }
        beetle.moveTo(spawn, random.nextFloat() * 360.0F, 0.0F);
        MobSpawnType spawnType = MobSpawnType.TRIGGERED;
        if (!EventHooks.checkSpawnPosition(beetle, level, spawnType)) {
            return false;
        }
        EventHooks.finalizeMobSpawn(beetle, level, level.getCurrentDifficultyAt(pos), spawnType, null);
        return level.addFreshEntity(beetle);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            return;
        }
        BlockState above = level.getBlockState(pos.above());
        if (!(above.is(PoBlocks.SHIT.get()) || above.is(PoBlocks.CHILI_SHIT.get()) || above.is(PoBlocks.GOLDEN_SHIT.get()))
                || hasNearbyDungBeetle(level, pos)) {
            return;
        }

        List<BlockPos> offsets = new ArrayList<>(SPAWN_OFFSETS);
        for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
            BlockPos candidate = pos.offset(offsets.remove(random.nextInt(offsets.size())));
            if (trySpawnDungBeetle(level, candidate, random)
                    || trySpawnDungBeetle(level, candidate.below(), random)
                    || trySpawnDungBeetle(level, candidate.above(), random)) {
                return;
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean movedByPiston) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof FecesBlockEntity feces) {
            feces.dropContents();
        }
        super.onRemove(state, level, pos, replacement, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof FecesBlockEntity feces) {
            float fullness = feces.fullness();
            return fullness > 0.0F ? 1 + Mth.floor(fullness * 14.0F) : 0;
        }
        return 0;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }
}
