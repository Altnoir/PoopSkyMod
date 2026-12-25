package com.altnoir.poopsky.content.block;

import com.altnoir.poopsky.content.block.p.HardToiletBlock;
import com.altnoir.poopsky.init.PoFluidInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

import static com.altnoir.poopsky.content.block.abs.AbstractToiletBlock.FACING;

public final class ToiletPortal {
    public static final EnumProperty<Part> PART = EnumProperty.create("portal_part", Part.class);
    private static final EnumSet<Part> PARTS = EnumSet.complementOf(EnumSet.of(Part.NONE));
    private static final int SIDE = 5;
    private static final int CAP = 1;
    private static final int FLOOR = 12;
    private static final AABB NORTH_SOUTH_OPENING = createOpening(SIDE, CAP);
    private static final AABB EAST_WEST_OPENING = createOpening(CAP, SIDE);

    private ToiletPortal() {
    }

    // 激活状态属于放置后的方块，不能存到同材质厕所共享的 ToiletType 中。
    public static boolean isEndPortal(BlockState state) {
        return state.getOptionalValue(PART).orElse(Part.NONE) != Part.NONE;
    }

    public static boolean isCenter(BlockState state) {
        return state.getOptionalValue(PART).orElse(Part.NONE) == Part.CENTER;
    }

    // 渲染和传送判定共享内口尺寸，坐标以中心方块的西北下角为原点。
    public static AABB opening(Direction facing) {
        return facing.getAxis() == Direction.Axis.Z ? NORTH_SOUTH_OPENING : EAST_WEST_OPENING;
    }

    private static AABB createOpening(int x, int z) {
        return new AABB(x / 16.0 - 1, FLOOR / 16.0, z / 16.0 - 1, 2 - x / 16.0, 14 / 16.0, 2 - z / 16.0);
    }

    public static boolean intersects(BlockPos center, Direction facing, AABB bounds) {
        AABB area = opening(facing);
        return bounds.intersects(center.getX() + area.minX, center.getY() + area.minY, center.getZ() + area.minZ,
                center.getX() + area.maxX, center.getY() + area.maxY, center.getZ() + area.maxZ);
    }

    public static boolean matches(ServerLevel level, BlockPos center, Direction facing, boolean active) {
        for (Part part : PARTS) {
            BlockPos pos = part.position(center, facing);
            if (!level.hasChunkAt(pos)) return false;
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof HardToiletBlock)
                    || state.getValue(FACING) != facing
                    || state.getValue(PART) != (active ? part : Part.NONE)
                    || state.getValue(ToiletFluid.HARD) == ToiletFluid.LAVA) {
                return false;
            }
        }
        return true;
    }

    public static boolean activate(ServerLevel level, BlockPos center, Predicate<BlockPos> canReplace) {
        if (!level.hasChunkAt(center)) return false;
        BlockState state = level.getBlockState(center);
        if (!(state.getBlock() instanceof HardToiletBlock)) return false;
        Direction facing = state.getValue(FACING);
        if (!matches(level, center, facing, false)) return false;
        // 结构必须整体激活，先检查九格权限再写入任何部件。
        for (Part part : PARTS) {
            if (!canReplace.test(part.position(center, facing))) return false;
        }
        for (Part part : PARTS) {
            BlockPos pos = part.position(center, facing);
            level.setBlock(pos, level.getBlockState(pos).setValue(PART, part), Block.UPDATE_CLIENTS);
        }
        updateNeighbors(level, center, facing);
        level.playSound(null, center, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }

    public static void deactivate(ServerLevel level, BlockPos pos, BlockState oldState) {
        Direction facing = oldState.getValue(FACING);
        BlockPos center = oldState.getValue(PART).center(pos, facing);
        for (Part part : PARTS) {
            BlockPos target = part.position(center, facing);
            BlockState state = level.getBlockState(target);
            if (state.getOptionalValue(PART).orElse(Part.NONE) == part && state.getValue(FACING) == facing) {
                level.setBlock(target, state.setValue(PART, Part.NONE), Block.UPDATE_CLIENTS);
            }
        }
        updateNeighbors(level, center, facing);
    }

    // 九格都切换完成后再重算相邻厕所的前后连接，避免读到半座结构。
    private static void updateNeighbors(ServerLevel level, BlockPos center, Direction facing) {
        for (Part part : PARTS) {
            BlockPos pos = part.position(center, facing);
            BlockState state = level.getBlockState(pos);
            if (isEndPortal(state)) PoFluidInteractions.solidifyNeighbors(level, pos);
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }

    public enum Part implements StringRepresentable {
        NONE(0, 0),
        FRONT_LEFT(-1, -1), FRONT(0, -1), FRONT_RIGHT(1, -1),
        LEFT(-1, 0), CENTER(0, 0), RIGHT(1, 0),
        BACK_LEFT(-1, 1), BACK(0, 1), BACK_RIGHT(1, 1);

        // 以朝北为基准，局部 +X 向右，+Z 向后。
        private final int x;
        private final int z;
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        Part(int x, int z) {
            this.x = x;
            this.z = z;
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                VoxelShape shape = Block.box(0, 0, 0, 16, FLOOR, 16);
                if (x != 0) shape = Shapes.or(shape, wall(x < 0 ? facing.getCounterClockWise() : facing.getClockWise(), SIDE));
                if (z != 0) shape = Shapes.or(shape, wall(z < 0 ? facing : facing.getOpposite(), CAP));
                shapes.put(facing, shape);
            }
        }

        private static VoxelShape wall(Direction side, int width) {
            return Block.box(side == Direction.EAST ? 16 - width : 0, FLOOR, side == Direction.SOUTH ? 16 - width : 0,
                    side == Direction.WEST ? width : 16, 16, side == Direction.NORTH ? width : 16);
        }

        public VoxelShape shape(Direction facing) {
            return shapes.get(facing);
        }

        public BlockPos center(BlockPos pos, Direction facing) {
            return pos.relative(facing.getClockWise(), -x).relative(facing, z);
        }

        private BlockPos position(BlockPos center, Direction facing) {
            return center.relative(facing.getClockWise(), x).relative(facing, -z);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
