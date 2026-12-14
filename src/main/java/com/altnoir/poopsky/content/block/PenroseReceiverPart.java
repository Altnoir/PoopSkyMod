package com.altnoir.poopsky.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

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
    ES_UP(1, 2, 1),
    N_MIDDLE(0, 1, -1),
    S_MIDDLE(0, 1, 1),
    W_MIDDLE(-1, 1, 0),
    E_MIDDLE(1, 1, 0),
    C_UP(0, 2, 0);

    public static final List<PenroseReceiverPart> PARTS = List.of(values());

    private final BlockPos offset;
    private final String serializedName;

    PenroseReceiverPart(int x, int y, int z) {
        offset = new BlockPos(x, y, z);
        serializedName = name().toLowerCase(Locale.ROOT);
    }

    public boolean wasOpening() {
        int radius = Math.abs(offset.getX()) + Math.abs(offset.getZ());
        return offset.getY() == 1 && radius == 1 || offset.getY() == 2 && radius == 0;
    }

    public BlockPos at(BlockPos base) {
        return base.offset(offset);
    }

    public BlockPos baseFrom(BlockPos pos) {
        return pos.subtract(offset);
    }

    public boolean isOutsideFace(Direction side) {
        return offset.getX() * side.getStepX() + (offset.getY() - 1) * side.getStepY()
                + offset.getZ() * side.getStepZ() == 1;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
