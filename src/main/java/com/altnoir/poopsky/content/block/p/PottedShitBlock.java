package com.altnoir.poopsky.content.block.p;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

public class PottedShitBlock extends ShitBlock {
    private final Supplier<? extends Block> base;
    private final Block flower;

    public PottedShitBlock(Supplier<? extends Block> base, Block flower, Properties properties) {
        super(properties);
        this.base = base;
        this.flower = flower;
    }

    public Block getBase() {
        return base.get();
    }

    public Block getFlower() {
        return flower;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        return new ItemStack(this.flower);
    }
}
