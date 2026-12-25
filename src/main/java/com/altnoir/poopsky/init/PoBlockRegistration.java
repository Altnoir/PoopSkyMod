package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.builders.BlockBuilder;
import com.altnoir.abysslib.reginth.providers.loot.ReginthBlockLootTables;
import com.altnoir.abysslib.reginth.util.entry.BlockEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullBiConsumer;
import com.altnoir.abysslib.reginth.util.nullness.NonNullBiFunction;
import com.altnoir.abysslib.reginth.util.nullness.NonNullFunction;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.p.VerticalSlabBlock;
import com.altnoir.poopsky.init.PoBlocks.BlockFamily;
import com.altnoir.poopsky.init.PoCreativeItems.Placement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

final class PoBlockRegistration {
    static final int DEFAULT_STACK_SIZE = 64;
    static final int POOP_STACK_SIZE = 88;
    private static final Reginth REGISTRATE = PoopSky.registrate();

    private PoBlockRegistration() {
    }

    static <T extends Block> BlockEntry<T> registerBlock(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerBlock(name, DEFAULT_STACK_SIZE, factory);
    }

    static <T extends Block> BlockEntry<T> registerBlock(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return registerBlock(name, DEFAULT_STACK_SIZE, factory, loot);
    }

    static <T extends Block> BlockEntry<T> registerBlock(
            String name, int stackSize, NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerBlock(name, stackSize, factory, ReginthBlockLootTables::dropSelf);
    }

    static <T extends Block> BlockEntry<T> registerBlock(
            String name, int stackSize, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return registerBlockWithItem(name, stackSize, factory, loot, BlockItem::new);
    }

    static <T extends Block> BlockEntry<T> registerDecoMaterialBlock(
            String name, int stackSize, NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerDecoMaterialBlock(name, stackSize, factory, ReginthBlockLootTables::dropSelf);
    }

    static <T extends Block> BlockEntry<T> registerDecoMaterialBlock(
            String name, int stackSize, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return registerBlockWithItem(name, stackSize, factory, loot, Placement.BUILDING_BLOCKS);
    }

    static <T extends Block> BlockEntry<T> registerPoopBlock(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerPoopBlock(name, factory, ReginthBlockLootTables::dropSelf);
    }

    static <T extends Block> BlockEntry<T> registerPoopBlock(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return registerBlockWithItem(name, POOP_STACK_SIZE, factory, loot, Placement.FUNCTIONAL_AND_BUILDING_BLOCKS);
    }

    static <T extends Block> BlockEntry<T> registerTileBlock(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerBlockWithItem(name, DEFAULT_STACK_SIZE, factory, ReginthBlockLootTables::dropSelf, Placement.TILES);
    }

    static <T extends Block> BlockEntry<T> registerBlockWithoutItem(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return block(name, factory, loot).register();
    }

    static <T extends Block> BlockEntry<T> registerBlockWithHiddenItem(
            String name, int stackSize, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return registerBlockWithItem(name, stackSize, factory, loot, Placement.HIDDEN);
    }

    static <T extends Block> BlockEntry<T> registerBlockWithItem(
            String name,
            int stackSize,
            NonNullFunction<BlockBehaviour.Properties, T> factory,
            NonNullBiConsumer<ReginthBlockLootTables, T> loot,
            NonNullBiFunction<Block, Item.Properties, ? extends BlockItem> itemFactory
    ) {
        return registerBlockWithItem(name, stackSize, factory, loot, itemFactory, Placement.FUNCTIONAL_BLOCKS);
    }

    private static <T extends Block> BlockEntry<T> registerBlockWithItem(
            String name,
            int stackSize,
            NonNullFunction<BlockBehaviour.Properties, T> factory,
            NonNullBiConsumer<ReginthBlockLootTables, T> loot,
            Placement placement
    ) {
        return registerBlockWithItem(name, stackSize, factory, loot, BlockItem::new, placement);
    }

    private static <T extends Block> BlockEntry<T> registerBlockWithItem(
            String name,
            int stackSize,
            NonNullFunction<BlockBehaviour.Properties, T> factory,
            NonNullBiConsumer<ReginthBlockLootTables, T> loot,
            NonNullBiFunction<Block, Item.Properties, ? extends BlockItem> itemFactory,
            Placement placement
    ) {
        return registerBlockWithItem(block(name, factory, loot), stackSize, itemFactory, placement);
    }

    static <T extends Block> BlockEntry<T> registerBlockWithItem(
            BlockBuilder<T, Reginth> builder, int stackSize,
            NonNullBiFunction<Block, Item.Properties, ? extends BlockItem> itemFactory, Placement placement
    ) {
        BlockEntry<T> entry = builder
                .item((registeredBlock, properties) -> itemFactory.apply(registeredBlock, properties.stacksTo(stackSize)))
                .model(() -> NonNullBiConsumer.noop())
                .build()
                .register();
        PoCreativeItems.place(entry.getId(), placement);
        return entry;
    }

    static <T extends Block> BlockBuilder<T, Reginth> block(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory, NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        return REGISTRATE.block(name, properties -> PoBlocks.createBlock(name, factory, properties))
                .blockstate(() -> NonNullBiConsumer.noop())
                .loot(loot);
    }

    static BlockFamily registerBlockFamily(
            String name, BlockEntry<? extends Block> base, int stackSize, Placement placement
    ) {
        return new BlockFamily(
                base,
                registerBlockWithItem(name + "_stairs", stackSize,
                        props -> new StairBlock(base.get().defaultBlockState(), familyProperties(base.get())),
                        ReginthBlockLootTables::dropSelf, placement),
                registerBlockWithItem(name + "_slab", stackSize,
                        props -> new SlabBlock(familyProperties(base.get())),
                        (loot, block) -> loot.add(block, loot.createSlabItemTable(block)), placement),
                registerBlockWithItem(name + "_vertical_slab", stackSize,
                        props -> new VerticalSlabBlock(familyProperties(base.get())),
                        PoBlockLoot::createVerticalSlabDrops, placement),
                registerBlockWithItem(name + "_wall", stackSize,
                        props -> new WallBlock(familyProperties(base.get())),
                        ReginthBlockLootTables::dropSelf, placement)
        );
    }

    private static BlockBehaviour.Properties familyProperties(Block base) {
        return PoBlocks.registeredProperties(BlockBehaviour.Properties.ofFullCopy(base))
                .isValidSpawn(PoBlockRegistration::defaultSpawnable);
    }

    private static boolean defaultSpawnable(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> entityType) {
        return state.isFaceSturdy(level, pos, Direction.UP)
                && state.getLightEmission(level, pos) < 14;
    }
}
