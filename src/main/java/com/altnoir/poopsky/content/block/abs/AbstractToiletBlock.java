package com.altnoir.poopsky.content.block.abs;

import net.minecraft.world.level.gamerules.GameRules;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletContainers;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import com.altnoir.poopsky.content.block.p.HardToiletBlock;
import com.altnoir.poopsky.content.item.p.ToiletBlockItem;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.impl.util.PoFeatureUtil;
import com.altnoir.poopsky.impl.util.ToiletUtil;
import com.altnoir.poopsky.init.PFluidTypes;
import com.altnoir.poopsky.init.PoEntityType;
import com.altnoir.poopsky.init.PoFluidInteractions;
import com.altnoir.poopsky.init.ToiletTypes;
import com.altnoir.poopsky.worldgen.PoConfigureFeatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

public abstract class AbstractToiletBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<ToiletState> CONNECTION = EnumProperty.create("connection", ToiletState.class);

    private static final float EXPLOSION_POWER = 4.0F;
    private static final int EXPLOSION_POOP_COUNT = 88;
    private static final int ANVIL_POOP_COUNT = 8;
    private static final int SNAIL_URINE_RANGE = 4;
    private static final double TOILET_USE_Y = 1.5;
    private static final float MIN_TELEPORT_FALL_DISTANCE = 1.0F;

    private static final VoxelShape NORTH_SOUTH_BASE_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 5.0, 16.0, 16.0),
            Block.box(11.0, 0.0, 0.0, 16.0, 16.0, 16.0),
            Block.box(5.0, 0.0, 0.0, 11.0, 12.0, 16.0)
    );
    private static final VoxelShape NORTH_CAP_SHAPE = Block.box(5.0, 12.0, 0.0, 11.0, 16.0, 1.0);
    private static final VoxelShape SOUTH_CAP_SHAPE = Block.box(5.0, 12.0, 15.0, 11.0, 16.0, 16.0);
    private static final VoxelShape EAST_WEST_BASE_SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 5.0),
            Block.box(0.0, 0.0, 11.0, 16.0, 16.0, 16.0),
            Block.box(0.0, 0.0, 5.0, 16.0, 12.0, 11.0)
    );
    private static final VoxelShape WEST_CAP_SHAPE = Block.box(0.0, 12.0, 5.0, 1.0, 16.0, 11.0);
    private static final VoxelShape EAST_CAP_SHAPE = Block.box(15.0, 12.0, 5.0, 16.0, 16.0, 11.0);
    private static final Map<Direction, Map<ToiletState, VoxelShape>> SHAPES = createShapes();

    public enum ToiletState implements StringRepresentable {
        DEFAULT("default"),
        FRONT("front"),
        BACK("back"),
        BOTH("both");

        private final String name;

        ToiletState(String name) {
            this.name = name;
        }

        public String toString() {
            return this.name;
        }

        public @NotNull String getSerializedName() {
            return this.name;
        }
    }

    protected AbstractToiletBlock(Properties properties) {
        super(properties);
        ToiletTypes.init();
        this.registerDefaultState(
                this.defaultBlockState()
                        .setValue(FACING, Direction.NORTH)
                        .setValue(ToiletFluid.property(defaultBlockState()), ToiletFluid.URINE)
                        .setValue(CONNECTION, ToiletState.DEFAULT)
        );
    }

    public abstract ToiletType getDefaultToiletType();

    protected boolean canReplaceVariant(BlockState state, ToiletType type) {
        return false;
    }

    public BlockState applyToiletType(BlockState state, ToiletType type) {
        return state;
    }

    public boolean isLavaFilled(BlockState state) {
        return false;
    }

    @Nullable
    protected ToiletType getToiletType(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ToiletBlockEntity be) {
            return be.getToiletType();
        }
        return null;
    }

    public ToiletType getToiletTypeOrDefault(BlockGetter level, BlockPos pos) {
        ToiletType type = getToiletType(level, pos);
        return type != null ? type : getDefaultToiletType();
    }

    @Nullable
    protected Block getVariantSourceBlock(BlockGetter level, BlockPos pos) {
        ToiletType type = getToiletType(level, pos);
        return type != null ? type.sourceBlock() : null;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        return ToiletBlockItem.withType(this, getToiletTypeOrDefault(level, pos));
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        Block sourceBlock = getVariantSourceBlock(level, pos);
        return sourceBlock != null ? sourceBlock.defaultBlockState().getSoundType(level, pos, entity) : super.getSoundType(state, level, pos, entity);
    }

    public BlockState getParticleState(BlockState state, BlockGetter level, BlockPos pos) {
        Block sourceBlock = getVariantSourceBlock(level, pos);
        return sourceBlock != null ? sourceBlock.defaultBlockState() : state;
    }

    @Override
    public boolean addLandingEffects(BlockState state, ServerLevel level, BlockPos pos, BlockState state2, LivingEntity entity, int numberOfParticles) {
        BlockState particleState = getParticleState(state, level, pos);
        if (particleState == state) {
            return false;
        }

        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, particleState),
                entity.getX(), entity.getY(), entity.getZ(), numberOfParticles, 0.0, 0.0, 0.0, 0.15F);
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        InteractionResult replacementResult = tryReplaceVariant(stack, state, level, pos, player);
        if (replacementResult != InteractionResult.PASS) {
            return replacementResult;
        }

        InteractionResult blockResult = useToiletItem(stack, state, level, pos, player, hand, hitResult);
        if (blockResult != InteractionResult.PASS) {
            return blockResult;
        }

        if (!stack.canPerformAction(ItemAbilities.FIRESTARTER_LIGHT)) {
            var result = ToiletContainers.interact(level, pos, state, player, hand);
            if (result != InteractionResult.TRY_WITH_EMPTY_HAND) return result;
            return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        }

        Item item = stack.getItem();
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            explodeToilet(serverLevel, pos);
        }

        consumeFireStarter(stack, player, hand);
        player.awardStat(Stats.ITEM_USED.get(item));
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    protected InteractionResult useToiletItem(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    private static void consumeFireStarter(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.is(Items.FIRE_CHARGE)) {
            stack.consume(1, player);
            return;
        }
        stack.hurtAndBreak(1, player, hand);
    }

    private InteractionResult tryReplaceVariant(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return InteractionResult.PASS;
        }

        ToiletType newType = ToiletType.bySourceBlock(blockItem.getBlock());
        if (newType == null || newType == getToiletTypeOrDefault(level, pos) || !canReplaceVariant(state, newType)) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level.getBlockEntity(pos) instanceof ToiletBlockEntity blockEntity)) {
            return InteractionResult.PASS;
        }

        replaceVariant(blockItem, stack, level, pos, player, blockEntity, newType);
        return InteractionResult.SUCCESS_SERVER;
    }

    private void replaceVariant(BlockItem blockItem, ItemStack stack, Level level, BlockPos pos, Player player, ToiletBlockEntity blockEntity, ToiletType newType) {
        ToiletType currentType = blockEntity.getToiletType();
        if (currentType == newType) {
            return;
        }

        blockEntity.setToiletType(newType);
        playVariantReplaceSound(blockItem, level, pos, player);

        stack.consume(1, player);
        if (!player.getAbilities().instabuild) {
            dropVariantSource(level, pos, currentType);
        }
    }

    private void playVariantReplaceSound(BlockItem blockItem, Level level, BlockPos pos, Player player) {
        SoundType sound = blockItem.getBlock().defaultBlockState().getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
    }

    private static void dropVariantSource(Level level, BlockPos pos, ToiletType type) {
        Block oldBlock = type.sourceBlock();
        if (oldBlock == null) {
            return;
        }

        ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.72, pos.getZ() + 0.5, new ItemStack(oldBlock));
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);
    }

    @Override
    public void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!oldState.is(newState.getBlock())) {
            if (!level.isClientSide()) {
                if (level.getBlockEntity(pos) instanceof ToiletBlockEntity be) {
                    be.clearLinkedBlock();
                }
                updateAdjacentConnections(level, pos, oldState);
            }
        }
        super.onRemove(oldState, level, pos, newState, isMoving);
    }

    private static void dropPoop(Level level, Item item, int count, double x, double y, double z, boolean pickupDelay) {
        // 数据包指定的物品可能无法像粪便一样堆叠到 88 个。
        ItemStack stack = new ItemStack(item);
        int limit = Math.max(1, stack.getMaxStackSize());
        while (count > 0) {
            int size = Math.min(count, limit);
            stack.setCount(size);
            ItemEntity drop = new ItemEntity(level, x, y, z, stack);
            if (pickupDelay) drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
            count -= size;
            if (count > 0) stack = new ItemStack(item);
        }
    }

    protected static boolean isAnvil(BlockState state) {
        return state.is(Blocks.ANVIL) || state.is(Blocks.CHIPPED_ANVIL) || state.is(Blocks.DAMAGED_ANVIL);
    }

    @Override
    public void fallOn(Level level, BlockState blockState, BlockPos pos, Entity entity, float fallDistance) {
        if (!level.isClientSide()) {
            if (entity instanceof FallingBlockEntity falling && isAnvil(falling.getBlockState())) {
                dropPoop(level, ToiletUtil.toiletPoopItem(level, pos), ANVIL_POOP_COUNT,
                        entity.getX(), entity.getY() + 0.1, entity.getZ(), true);
            }

            if (ToiletPortal.isEndPortal(blockState)) {
                Direction facing = blockState.getValue(FACING);
                BlockPos center = blockState.getValue(ToiletPortal.PART).center(pos, facing);
                if (ToiletPortal.intersects(center, facing, entity.getBoundingBox())) {
                    entity.resetFallDistance();
                    return;
                }
            } else if (ToiletUtil.tryTeleportFromFall(level, pos, entity, fallDistance)) {
                return;
            }
        }
        super.fallOn(level, blockState, pos, entity, fallDistance);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            if (player.isShiftKeyDown() && ToiletUtil.isEntityCentered(pos, player)) {
                ToiletUtil.playerToiletPoop(level, pos, state, player);
            }
        }
    }

    private static void trySpawnSnail(ServerLevel level, BlockPos toiletPos, RandomSource random) {
        BlockPos spawnPos = toiletPos.above();
        if (!level.getGameRules().get(GameRules.SPAWN_MOBS)
                || !level.isInWorldBounds(spawnPos)
                || !level.getWorldBorder().isWithinBounds(spawnPos)
                || !level.getFluidState(spawnPos).isEmpty()) {
            return;
        }

        var type = PoEntityType.SNAIL.get();
        Vec3 spawn = Vec3.atBottomCenterOf(spawnPos);
        var bounds = type.getSpawnAABB(spawn.x, spawn.y, spawn.z);
        if (!level.noCollision(bounds) || !level.isUnobstructed(null, Shapes.create(bounds)) || !hasNearbyUrine(level, toiletPos)) {
            return;
        }

        var snail = type.create(level, EntitySpawnReason.TRIGGERED);
        if (snail == null) {
            return;
        }
        snail.moveTo(spawn, random.nextFloat() * 360.0F, 0.0F);
        EntitySpawnReason spawnType = EntitySpawnReason.TRIGGERED;
        if (EventHooks.checkSpawnPosition(snail, level, spawnType)) {
            EventHooks.finalizeMobSpawn(snail, level, level.getCurrentDifficultyAt(spawnPos), spawnType, null);
            level.addFreshEntity(snail);
        }
    }

    private static boolean hasNearbyUrine(ServerLevel level, BlockPos toiletPos) {
        var urineType = PFluidTypes.URINE_FLUID_TYPE.get();
        for (BlockPos pos : BlockPos.betweenClosed(
                toiletPos.offset(-SNAIL_URINE_RANGE, -1, -SNAIL_URINE_RANGE),
                toiletPos.offset(SNAIL_URINE_RANGE, 0, SNAIL_URINE_RANGE))) {
            if (level.hasChunkAt(pos) && level.getFluidState(pos).getFluidType() == urineType) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ToiletFluid.of(state) != ToiletFluid.URINE) {
            return;
        }

        if (level.getBlockState(pos.below()).is(PoTags.Blocks.POOP_BLOCKS)) {
            PoFeatureUtil.placePatch(level, pos.above(), random, PoConfigureFeatures.SALTPETER_PATCH, 3, 3, 3);
        }
        trySpawnSnail(level, pos, random);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECTION, this instanceof HardToiletBlock ? ToiletFluid.HARD : ToiletFluid.WOOD);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockState state = this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(CONNECTION, ToiletState.DEFAULT);
        ToiletState connection = calculateConnection(ctx.getLevel(), ctx.getClickedPos(), state);

        return state.setValue(CONNECTION, connection);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter getter, BlockPos pos, CollisionContext context) {
        return getToiletShape(state);
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getToiletShape(state);
    }

    private VoxelShape getToiletShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        if (ToiletPortal.isEndPortal(state)) {
            return state.getValue(ToiletPortal.PART).shape(facing);
        }
        ToiletState connection = state.getValue(CONNECTION);

        return switch (facing) {
            case EAST -> Shapes.or(EAST_WEST_BASE_SHAPE,
                    capUnlessConnected(connection, ToiletState.BACK, WEST_CAP_SHAPE),
                    capUnlessConnected(connection, ToiletState.FRONT, EAST_CAP_SHAPE));
            case WEST -> Shapes.or(EAST_WEST_BASE_SHAPE,
                    capUnlessConnected(connection, ToiletState.FRONT, WEST_CAP_SHAPE),
                    capUnlessConnected(connection, ToiletState.BACK, EAST_CAP_SHAPE));
            case SOUTH -> Shapes.or(NORTH_SOUTH_BASE_SHAPE,
                    capUnlessConnected(connection, ToiletState.BACK, NORTH_CAP_SHAPE),
                    capUnlessConnected(connection, ToiletState.FRONT, SOUTH_CAP_SHAPE));
            default -> Shapes.or(NORTH_SOUTH_BASE_SHAPE,
                    capUnlessConnected(connection, ToiletState.FRONT, NORTH_CAP_SHAPE),
                    capUnlessConnected(connection, ToiletState.BACK, SOUTH_CAP_SHAPE));
        };
    }

    private static Map<Direction, Map<ToiletState, VoxelShape>> createShapes() {
        EnumMap<Direction, Map<ToiletState, VoxelShape>> shapes = new EnumMap<>(Direction.class);
        shapes.put(Direction.NORTH, createShapes(NORTH_SOUTH_BASE_SHAPE, NORTH_CAP_SHAPE, SOUTH_CAP_SHAPE));
        shapes.put(Direction.SOUTH, createShapes(NORTH_SOUTH_BASE_SHAPE, SOUTH_CAP_SHAPE, NORTH_CAP_SHAPE));
        shapes.put(Direction.EAST, createShapes(EAST_WEST_BASE_SHAPE, EAST_CAP_SHAPE, WEST_CAP_SHAPE));
        shapes.put(Direction.WEST, createShapes(EAST_WEST_BASE_SHAPE, WEST_CAP_SHAPE, EAST_CAP_SHAPE));
        return Map.copyOf(shapes);
    }

    private static Map<ToiletState, VoxelShape> createShapes(VoxelShape base, VoxelShape frontCap, VoxelShape backCap) {
        EnumMap<ToiletState, VoxelShape> shapes = new EnumMap<>(ToiletState.class);
        for (ToiletState connection : ToiletState.values()) {
            shapes.put(connection, Shapes.or(
                    base,
                    capUnlessConnected(connection, ToiletState.FRONT, frontCap),
                    capUnlessConnected(connection, ToiletState.BACK, backCap)
            ));
        }
        return Map.copyOf(shapes);
    }

    private static VoxelShape capUnlessConnected(ToiletState connection, ToiletState side, VoxelShape cap) {
        return connection == side || connection == ToiletState.BOTH ? Shapes.empty() : cap;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ToiletBlockEntity(pos, state);
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (hasHot(level, pos)) {
            explodeToilet(level, pos);
        }
    }

    private static void explodeToilet(ServerLevel level, BlockPos pos) {
        BlockPos above = pos.above();
        Item poopItem = ToiletUtil.toiletPoopItem(level, pos);
        level.explode(null, pos.getX() + 0.5, pos.getY() + TOILET_USE_Y, pos.getZ() + 0.5, EXPLOSION_POWER, Level.ExplosionInteraction.BLOCK);
        if (level.getBlockState(above).is(Blocks.FIRE)) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
        }
        dropPoop(level, poopItem, EXPLOSION_POOP_COUNT,
                pos.getX() + 0.5, pos.getY() + TOILET_USE_Y, pos.getZ() + 0.5, false);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (level instanceof ServerLevel serverLevel) {
            updateConnection(serverLevel, pos, state);
            updateAdjacentConnections(serverLevel, pos, state);
            if (hasHot(serverLevel, pos)) {
                level.scheduleTick(pos, this, 1);
            }
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, Orientation orientation, boolean moved) {
        if (level instanceof ServerLevel serverLevel) {
            if (ToiletPortal.isEndPortal(state)) PoFluidInteractions.solidifyNeighbor(level, pos, neighborPos);
            if (neighborPos.equals(pos.above()) && hasHot(serverLevel, pos)) {
                level.scheduleTick(pos, this, 1);
            }

            updateConnection(serverLevel, pos, state);
        }
    }

    private void updateConnection(Level level, BlockPos pos, BlockState state) {
        if (ToiletPortal.isEndPortal(state)) return;
        ToiletState newConnection = calculateConnection(level, pos, state);
        if (newConnection != state.getValue(CONNECTION)) {
            level.setBlockAndUpdate(pos, state.setValue(CONNECTION, newConnection));
        }
    }

    private void updateAdjacentConnections(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        updateNeighborConnection(level, pos.relative(facing));
        updateNeighborConnection(level, pos.relative(facing.getOpposite()));
    }

    private void updateNeighborConnection(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof AbstractToiletBlock toilet) {
            toilet.updateConnection(level, pos, state);
        }
    }

    public boolean changeFluid(Level level, BlockPos pos, BlockState state, ToiletFluid fluid) {
        var property = ToiletFluid.property(state);
        if (ToiletPortal.isEndPortal(state) || !property.getPossibleValues().contains(fluid)) return false;
        BlockState next = state.setValue(property, fluid);
        return level.setBlockAndUpdate(pos, next.setValue(CONNECTION, calculateConnection(level, pos, next)));
    }

    private ToiletState calculateConnection(LevelReader level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        boolean forwardConnected = isValidNeighbor(level, pos.relative(facing), state, facing);
        boolean backwardConnected = isValidNeighbor(level, pos.relative(facing.getOpposite()), state, facing);

        if (forwardConnected && backwardConnected) return ToiletState.BOTH;
        if (forwardConnected) return ToiletState.FRONT;
        if (backwardConnected) return ToiletState.BACK;
        return ToiletState.DEFAULT;
    }

    protected static boolean hasHot(ServerLevel level, BlockPos pos) {
        var above = pos.above();
        return level.isInWorldBounds(above) && level.getBlockState(above).is(Blocks.FIRE);
    }

    protected boolean isValidNeighbor(LevelReader level, BlockPos neighborPos, BlockState state, Direction facing) {
        BlockState neighbor = level.getBlockState(neighborPos);

        if (!(neighbor.getBlock() instanceof AbstractToiletBlock)
                || ToiletPortal.isEndPortal(neighbor) || !isFaceConnected(neighbor, facing)) {
            return false;
        }

        return ToiletFluid.of(state) == ToiletFluid.of(neighbor);
    }

    private boolean isFaceConnected(BlockState state, Direction facing) {
        return state.getValue(FACING) == facing || state.getValue(FACING) == facing.getOpposite();
    }

    @FunctionalInterface
    public interface ToiletExplosionConsumer {
        void accept(AbstractToiletBlock toilet, ServerLevel level, BlockPos pos, ItemStack stack);
    }

    public static void dispenserToiletExplosion(ItemLike item, ToiletExplosionConsumer onToilet) {
        DispenseItemBehavior original = DispenserBlock.DISPENSER_REGISTRY.get(item.asItem());
        DispenserBlock.registerBehavior(item, new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack stack) {
                ServerLevel level = source.level();
                Direction direction = source.state().getValue(DispenserBlock.FACING);
                BlockPos pos = source.pos().relative(direction);

                if (level.getBlockState(pos).getBlock() instanceof AbstractToiletBlock toilet) {
                    this.setSuccess(true);
                    AbstractToiletBlock.explodeToilet(level, pos);
                    onToilet.accept(toilet, level, pos, stack);
                    return stack;
                }

                return original.dispense(source, stack);
            }
        });
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
        return false;
    }
}
