package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.entity.p.PoolimeEntity;
import com.altnoir.poopsky.init.PoEntityType;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;

public class PoolimeMaggotsBlock extends Block {
    private static final int LOCAL_LIMIT = 40;
    public static final MapCodec<PoolimeMaggotsBlock> CODEC = simpleCodec(PoolimeMaggotsBlock::new);
    protected static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 14.0, 16.0);

    public PoolimeMaggotsBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        if (!random.nextBoolean()) return;
        BlockPos spawnPos = pos.above();
        if (!level.getBlockState(spawnPos).canBeReplaced() || !checkRange(level, pos)) return;

        // A newly created mob is still at the world origin. Count around the spawning block instead.
        var type = PoEntityType.POOLIME.get();
        var nearby = new ArrayList<PoolimeEntity>();
        level.getEntities(type, new AABB(spawnPos).inflate(64.0D), mob -> true, nearby, LOCAL_LIMIT);
        if (nearby.size() >= LOCAL_LIMIT) return;

        PoolimeEntity poolime = type.create(level, EntitySpawnReason.TRIGGERED);
        if (poolime == null) return;
        poolime.setSize(random.nextInt(4) + 1, true);
        poolime.snapTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, 0, 0);
        if (poolime.checkSpawnRules(level, EntitySpawnReason.NATURAL) && level.noCollision(poolime, poolime.getBoundingBox())) {
            level.addFreshEntity(poolime);
        }
    }

    private boolean checkRange(Level level, BlockPos centerPos) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;

                BlockPos checkPos = centerPos.offset(x, 0, z);
                BlockState checkState = level.getBlockState(checkPos);

                if (!checkState.is(this) && !(checkState.getBlock() instanceof PoopBlock)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 0.2F;
    }
}
