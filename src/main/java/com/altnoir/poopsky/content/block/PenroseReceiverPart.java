package com.altnoir.poopsky.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Locale;

public enum PenroseReceiverPart implements StringRepresentable {
    WN_DOWN(-1, 0, -1),
    N_DOWN(0, 0, -1),
    EN_DOWN(1, 0, -1),
    W_DOWN(-1, 0, 0),
    C_DOWN(0, 0, 0),
    E_DOWN(1, 0, 0),
    WS_DOWN(-1, 0, 1),
    S_DOWN(0, 0, 1),
    ES_DOWN(1, 0, 1),
    WN_MIDDLE(-1, 1, -1),
    EN_MIDDLE(1, 1, -1),
    C_MIDDLE(0, 1, 0),
    WS_MIDDLE(-1, 1, 1),
    ES_MIDDLE(1, 1, 1),
    WN_UP(-1, 2, -1),
    N_UP(0, 2, -1),
    EN_UP(1, 2, -1),
    W_UP(-1, 2, 0),
    E_UP(1, 2, 0),
    WS_UP(-1, 2, 1),
    S_UP(0, 2, 1),
    ES_UP(1, 2, 1);

    public static final List<PenroseReceiverPart> PARTS = List.of(values());
    private static final VoxelShape CORE = Block.box(1, 1, 1, 15, 15, 15);
    private static final VoxelShape COLUMN = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape BEAM_X = Block.box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape BEAM_Z = Block.box(2, 2, 0, 14, 14, 16);
    private static final VoxelShape PORT = Block.box(6, 0, 6, 10, 2, 10);

    private final BlockPos offset;
    private final String serializedName;

    PenroseReceiverPart(int x, int y, int z) {
        offset = new BlockPos(x, y, z);
        serializedName = name().toLowerCase(Locale.ROOT);
    }

    public static boolean isOpening(BlockPos offset) {
        int radius = Math.abs(offset.getX()) + Math.abs(offset.getZ());
        return offset.getY() == 1 && radius == 1 || offset.getY() == 2 && radius == 0;
    }

    public BlockPos at(BlockPos base) {
        return base.offset(offset);
    }

    public BlockPos baseFrom(BlockPos pos) {
        return pos.subtract(offset);
    }

    public VoxelShape collisionShape() {
        if (this == C_DOWN) return Shapes.empty();
        if (this == C_MIDDLE) return CORE;
        if (offset.getY() == 1) return COLUMN;
        if (offset.getX() == 0) return BEAM_X;
        if (offset.getZ() == 0) return BEAM_Z;
        return Shapes.block();
    }

    public VoxelShape outlineShape() {
        return this == C_DOWN ? PORT : collisionShape();
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
