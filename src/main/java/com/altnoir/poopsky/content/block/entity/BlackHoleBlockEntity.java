package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

public class BlackHoleBlockEntity extends BlockEntity {
    private static Consumer<BlackHoleBlockEntity> clientLoadListener = blockEntity -> {};

    public BlackHoleBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.BLACK_HOLE.get(), pos, state);
    }

    public static void setClientLoadListener(Consumer<BlackHoleBlockEntity> listener) {
        clientLoadListener = listener;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide()) {
            clientLoadListener.accept(this);
        }
    }
}
