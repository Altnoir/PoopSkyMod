package com.altnoir.poopsky.content.block.abs;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.content.block.CompooperType;
import com.altnoir.poopsky.content.block.p.CompooperBlock;
import com.altnoir.poopsky.content.recipe.PCompooperRecipes;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractCompooperBlock extends Block {
    public static final int MIN_LEVEL = 0;
    public static final int MAX_LEVEL = 3;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", MIN_LEVEL, MAX_LEVEL);
    private static final VoxelShape OUTER_SHAPE = Shapes.block();
    private static final VoxelShape[] SHAPES = Util.make(new VoxelShape[4], shapes -> {
        for (int i = 0; i <= MAX_LEVEL; i++) {
            shapes[i] = Shapes.join(OUTER_SHAPE, Block.box(2.0, Math.max(2, i * 5), 2.0, 14.0, 16.0, 14.0), BooleanOp.ONLY_FIRST);
        }
    });

    public AbstractCompooperBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LEVEL)];
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return OUTER_SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[0];
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState blockState, Level level, BlockPos pos, Direction direction) {
        return blockState.getValue(LEVEL);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    protected InteractionResult BucketUse(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound, ItemStack item) {
        return BucketUse(stack, level, pos, player, hand, sound, 1.0F, item);
    }

    protected InteractionResult BucketUse(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound, float pitch, ItemStack item) {
        var newState = defaultBlockState().setValue(LEVEL, MIN_LEVEL);
        setBlock(newState, level, pos, player, sound, pitch);
        ItemStack itemStack = ItemUtils.createFilledResult(stack, player, item);
        player.setItemInHand(hand, itemStack);

        return sidedSuccess(level);
    }

    protected InteractionResult liquidBottleUse(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound) {
        return liquidBottleUse(stack, state, level, pos, player, hand, sound, 1.0F);
    }

    protected InteractionResult liquidBottleUse(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound, float pitch) {
        int currentLevel = state.getValue(LEVEL);
        int newLevel = currentLevel + 1;

        BlockState newState = state.setValue(LEVEL, newLevel);
        setBlock(newState, level, pos, player, sound, pitch);

        ItemStack itemStack = ItemUtils.createFilledResult(stack, player, Items.GLASS_BOTTLE.getDefaultInstance());
        player.setItemInHand(hand, itemStack);

        if (newLevel == MAX_LEVEL) {
            level.scheduleTick(pos, this, 20);
        }

        return sidedSuccess(level);
    }

    protected InteractionResult glassBottleUse(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound, ItemStack item) {
        return glassBottleUse(stack, state, level, pos, player, hand, sound, 1.0F, item);
    }

    protected InteractionResult glassBottleUse(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, SoundEvent sound, float pitch, ItemStack item) {
        int currentLevel = state.getValue(LEVEL);
        int newLevel = currentLevel - 1;

        BlockState newState = state.setValue(LEVEL, newLevel);
        setBlock(newState, level, pos, player, sound, pitch);

        ItemStack itemStack = ItemUtils.createFilledResult(stack, player, item);
        player.setItemInHand(hand, itemStack);

        return sidedSuccess(level);
    }

    protected static InteractionResult sidedSuccess(Level level) {
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    protected void setBlock(BlockState state, Level level, BlockPos pos, Player player, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, pitch);
        var newState = state.getValue(LEVEL) == MIN_LEVEL ? PoBlocks.COMPOOPER.get().defaultBlockState() : state;
        level.setBlockAndUpdate(pos, newState);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
    }

    protected static boolean isHot(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos.below());
        return state.is(Blocks.FIRE)
                || state.is(Blocks.MAGMA_BLOCK)
                || (state.is(Blocks.CAMPFIRE) && state.getValue(CampfireBlock.LIT))
                || (state.is(Blocks.SOUL_CAMPFIRE) && state.getValue(CampfireBlock.LIT));
    }

    protected static boolean isEntityInsideContent(BlockPos pos, BlockState state, Entity entity) {
        double height = getLiquidHeight(state);
        return entity.getY() < (double) pos.getY() + height && entity.getBoundingBox().maxY > (double) pos.getY() + 0.125;
    }

    protected static void lowerFillLevel(BlockState state, Level level, BlockPos pos) {
        int newLevel = state.getValue(LEVEL) - 1;
        BlockState newState = newLevel == MIN_LEVEL
                ? PoBlocks.COMPOOPER.get().defaultBlockState()
                : state.setValue(LEVEL, newLevel);
        level.setBlockAndUpdate(pos, newState);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(newState));
    }

    public static @Nullable ResourceHandler<FluidResource> bucketFluidHandler(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AbstractCompooperBlock) || state.is(PoBlocks.POWDER_SNOW_COMPOOPER.get())) {
            return null;
        }
        return new BucketFluidHandler(level, pos.immutable());
    }

    private static final class BucketFluidHandler extends SnapshotJournal<@Nullable BlockState> implements ResourceHandler<FluidResource> {
        private final Level level;
        private final BlockPos pos;
        private @Nullable BlockState pendingState;

        private BucketFluidHandler(Level level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        private BlockState state() {
            return pendingState != null ? pendingState : level.getBlockState(pos);
        }

        @Override
        public int size() {
            return 1;
        }

        @Override
        public FluidResource getResource(int index) {
            BlockState state = state();
            if (!state.hasProperty(LEVEL) || state.getValue(LEVEL) != MAX_LEVEL) return FluidResource.EMPTY;
            if (state.is(PoBlocks.WATER_COMPOOPER.get())) return FluidResource.of(Fluids.WATER);
            if (state.is(PoBlocks.LAVA_COMPOOPER.get())) return FluidResource.of(Fluids.LAVA);
            if (state.is(PoBlocks.URINE_COMPOOPER.get())) return FluidResource.of(PoFluids.URINE.get());
            return FluidResource.EMPTY;
        }

        @Override
        public long getAmountAsLong(int index) {
            return getResource(index).isEmpty() ? 0 : FluidType.BUCKET_VOLUME;
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return resource.isEmpty() || isValid(index, resource) ? FluidType.BUCKET_VOLUME : 0;
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            var fluid = resource.getFluid();
            return resource.getComponents().isEmpty()
                    && (fluid == Fluids.WATER || fluid == Fluids.LAVA || fluid == PoFluids.URINE.get());
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            BlockState state = state();
            if (amount < FluidType.BUCKET_VOLUME || !isValid(index, resource)
                    || !state.is(PoBlocks.COMPOOPER.get()) || state.getValue(CompooperBlock.POOP_LEVEL) != MIN_LEVEL) {
                return 0;
            }
            var fluid = resource.getFluid();
            Block filled = fluid == Fluids.WATER ? PoBlocks.WATER_COMPOOPER.get()
                    : fluid == Fluids.LAVA ? PoBlocks.LAVA_COMPOOPER.get() : PoBlocks.URINE_COMPOOPER.get();
            updateSnapshots(transaction);
            pendingState = filled.defaultBlockState().setValue(LEVEL, MAX_LEVEL);
            return FluidType.BUCKET_VOLUME;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            if (amount < FluidType.BUCKET_VOLUME || resource.isEmpty() || !resource.equals(getResource(index))) return 0;
            updateSnapshots(transaction);
            pendingState = PoBlocks.COMPOOPER.get().defaultBlockState();
            return FluidType.BUCKET_VOLUME;
        }

        @Override
        protected @Nullable BlockState createSnapshot() {
            return pendingState;
        }

        @Override
        protected void revertToSnapshot(@Nullable BlockState snapshot) {
            pendingState = snapshot;
        }

        @Override
        protected void onRootCommit(@Nullable BlockState originalState) {
            BlockState next = pendingState;
            pendingState = null;
            if (next != null) level.setBlockAndUpdate(pos, next);
        }
    }

    protected void catalyst(ItemEntity itemEntity, BlockState state, Level level, BlockPos pos, int count, ItemStack result, ItemStack input) {
        if (Config.compooperCrafting) {
            itemEntity.setItem(result.copyWithCount(count));
        } else {
            double height = getLiquidHeight(state);

            var vec3 = Vec3.atLowerCornerWithOffset(pos, 0.5, 0.0725 + height, 0.5).offsetRandom(level.getRandom(), 0.7F);
            int newLevel = state.getValue(LEVEL) - 1;
            int newCount = count - 1;

            if (newCount > 0) {
                itemEntity.setItem(input.copyWithCount(newCount));
                ItemEntity newItemEntity = new ItemEntity(level, vec3.x(), vec3.y(), vec3.z(), result.copyWithCount(1));
                newItemEntity.setDefaultPickUpDelay();
                level.addFreshEntity(newItemEntity);
            } else {
                itemEntity.setItem(result.copyWithCount(1));
            }

            if (newLevel > MIN_LEVEL) {
                level.setBlockAndUpdate(pos, state.setValue(LEVEL, newLevel));
            } else {
                BlockState compooperBlock = PoBlocks.COMPOOPER.get().defaultBlockState();
                level.setBlockAndUpdate(pos, compooperBlock);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(itemEntity, compooperBlock));
            }

        }
        for (int i = 0; i < 8; i++) {
            level.addParticle(ParticleTypes.FIREWORK, itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(),
                    level.getRandom().nextDouble() * 0.2 - 0.1, level.getRandom().nextDouble() * 0.2, level.getRandom().nextDouble() * 0.2 - 0.1);
        }
    }

    protected boolean processRecipe(CompooperType fluidType, ItemEntity itemEntity, BlockState state, Level level, BlockPos pos, SoundEvent sound) {
        ItemStack stack = itemEntity.getItem();
        ItemStack result = PCompooperRecipes.getResult(level, fluidType.id(), stack);

        if (!result.isEmpty()) {
            int count = stack.getCount();
            catalyst(itemEntity, state, level, pos, count, result, stack.copyWithCount(1));
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            return true;
        }

        return false;
    }

    private static double getLiquidHeight(BlockState state) {
        int i = state.getValue(LEVEL);
        return switch (i) {
            case 3 -> 0.9375;
            case 2 -> 0.625;
            case 1 -> 0.3125;
            default -> 0;
        };
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }
}
