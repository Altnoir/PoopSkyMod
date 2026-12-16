package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.impl.util.ToiletUtil;
import com.altnoir.poopsky.init.ToiletTypes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.NotNull;

public class HardToiletBlock extends BaseToiletLavaBlock {
    public static final MapCodec<HardToiletBlock> CODEC = simpleCodec(HardToiletBlock::new);

    public enum ToiletMode implements StringRepresentable {
        DEFAULT("default"),
        REDSTONE("redstone");

        private final String name;

        ToiletMode(String name) {
            this.name = name;
        }

        @Override
        public @NotNull String getSerializedName() {
            return name;
        }
    }

    public static final EnumProperty<ToiletMode> TOILET_MODE = EnumProperty.create("toilet_mode", ToiletMode.class);

    public HardToiletBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CONNECTION, AbstractToiletBlock.ToiletState.DEFAULT)
                .setValue(LAVA, false)
                .setValue(ToiletPortal.PART, ToiletPortal.Part.NONE)
                .setValue(TOILET_MODE, ToiletMode.DEFAULT));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public ToiletType getDefaultToiletType() {
        return ToiletTypes.WHITE_TILE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TOILET_MODE, ToiletPortal.PART);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (level instanceof ServerLevel server && ToiletPortal.isEndPortal(state) && !next.is(this)) {
            ToiletPortal.deactivate(server, pos, state);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!ToiletPortal.isEndPortal(state)) return;

        Direction facing = state.getValue(FACING);
        BlockPos center = state.getValue(ToiletPortal.PART).center(pos, facing);
        var area = ToiletPortal.opening(facing);
        double x = pos.getX() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        if (x < center.getX() + area.minX || x >= center.getX() + area.maxX
                || z < center.getZ() + area.minZ || z >= center.getZ() + area.maxZ) return;

        // 原版末地门的烟雾高出门面 0.05 格，厕所门面比原版高 2 像素。
        level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + area.maxY + 0.05, z, 0.0, 0.0, 0.0);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel server && ToiletPortal.isEndPortal(state)) {
            BlockPos center = state.getValue(ToiletPortal.PART).center(pos, state.getValue(FACING));
            ToiletUtil.enterEndToilet(server, center, entity);
        }
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (ToiletPortal.isEndPortal(state)) return;
        boolean isGolden = ToiletUtil.isGoldenToilet(level, pos);
        ToiletUtil.lavaToiletStepOn(level, pos, state, entity, isGolden);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (ToiletPortal.isEndPortal(state)) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if (!state.getValue(LAVA)) {
            ItemInteractionResult result = handleVariantReplacement(stack, level, pos, player, ToiletType.Category.HARD);
            if (result != null) return result;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    public BlockState applyVariant(BlockState state, ToiletType toiletType) {
        if (toiletType.category() == ToiletType.Category.HARD) {
            ToiletMode mode = toiletType.isRedstone() ? ToiletMode.REDSTONE : ToiletMode.DEFAULT;
            return state.setValue(TOILET_MODE, mode);
        }
        return state;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return state.getValue(TOILET_MODE) == ToiletMode.REDSTONE;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(TOILET_MODE) == ToiletMode.REDSTONE ? 15 : 0;
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        ToiletType type = getToiletType(level, pos);
        if (type != null) {
            float hardness = type.hardness();
            int i = EventHooks.doPlayerHarvestCheck(player, state, level, pos) ? 30 : 100;
            return player.getDigSpeed(state, pos) / hardness / (float) i;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public MapColor getMapColor(BlockState state, BlockGetter level, BlockPos pos, MapColor defaultColor) {
        return MapColor.STONE;
    }
}
