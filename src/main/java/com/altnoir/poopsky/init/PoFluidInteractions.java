package com.altnoir.poopsky.init;

import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidType;

public final class PoFluidInteractions {
    private static final Direction[] NEIGHBORS = Direction.values();

    private PoFluidInteractions() {
    }

    public static void register() {
        FluidInteractionRegistry.addInteraction(NeoForgeMod.WATER_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> neighborFluidType(level, neighbor) == PFluidTypes.URINE_FLUID_TYPE.get(),
                fluidState -> fluidState.isSource()
                        ? PoBlocks.POOLIME_BLOCK.get().defaultBlockState()
                        : Blocks.CLAY.defaultBlockState()));
        FluidInteractionRegistry.addInteraction(PFluidTypes.URINE_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> neighborFluidType(level, neighbor) == NeoForgeMod.WATER_TYPE.value(),
                fluidState -> fluidState.isSource()
                        ? Blocks.COARSE_DIRT.defaultBlockState()
                        : Blocks.CLAY.defaultBlockState()));

        FluidInteractionRegistry.addInteraction(PFluidTypes.URINE_FLUID_TYPE.get(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> neighborFluidType(level, neighbor) == NeoForgeMod.LAVA_TYPE.value(),
                fluidState -> fluidState.isSource()
                        ? Blocks.MAGMA_BLOCK.defaultBlockState()
                        : Blocks.NETHERRACK.defaultBlockState()));
        FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> neighborFluidType(level, neighbor) == PFluidTypes.URINE_FLUID_TYPE.get(),
                fluidState -> fluidState.isSource()
                        ? Blocks.OBSIDIAN.defaultBlockState()
                        : Blocks.NETHERRACK.defaultBlockState()));

        FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> level.getBlockState(neighbor).getBlock() instanceof AbstractToiletBlock
                        && neighborFluidType(level, neighbor) == NeoForgeMod.WATER_TYPE.value(),
                fluidState -> fluidState.isSource() ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState()));
        FluidInteractionRegistry.addInteraction(NeoForgeMod.WATER_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                (level, pos, neighbor, state) -> level.getBlockState(neighbor).getBlock() instanceof AbstractToiletBlock
                        && neighborFluidType(level, neighbor) == NeoForgeMod.LAVA_TYPE.value(),
                Blocks.STONE.defaultBlockState()));

        registerLavaIceInteraction(PoBlocks.POOP_BLOCK.get(), Blocks.DRIPSTONE_BLOCK);
        registerLavaIceInteraction(PoBlocks.DRIED_POOP_BLOCK.get(), Blocks.DEEPSLATE);
        registerLavaIceInteraction(PoBlocks.DRIED_CHILI_POOP_BLOCK.get(), Blocks.NETHERRACK);
        registerLavaIceInteraction(PoBlocks.DRIED_GOLDEN_POOP_BLOCK.get(), Blocks.END_STONE);
        registerLavaIceInteraction(PoBlocks.RAW_SEA_POOP_BLOCK.get(), Blocks.PRISMARINE);
        registerLavaIceInteraction(PoBlocks.RAW_WITHER_POOP_BLOCK.get(), Blocks.BLACKSTONE);
    }

    public static boolean isEndMatter(Fluid fluid) {
        return fluid.getFluidType() == PoFluids.END_MATTER_FLUID_TYPE.get();
    }

    // React from the stationary side so placement order and vertical contacts behave alike.
    public static void solidifyNeighbors(Level level, BlockPos source) {
        for (Direction direction : NEIGHBORS) {
            solidifyNeighbor(level, source, source.relative(direction));
        }
    }

    public static void solidifyNeighbor(Level level, BlockPos source, BlockPos target) {
        if (level.isClientSide() || source.distManhattan(target) != 1 || !level.hasChunkAt(target)) return;
        var state = level.getBlockState(target);
        // Never replace a waterlogged block, tank or toilet with obsidian.
        if (!(state.getBlock() instanceof LiquidBlock) && !state.liquid()) return;
        var fluid = state.getFluidState();
        if (fluid.isEmpty() || isEndMatter(fluid.getType())) return;
        var result = EventHooks.fireFluidPlaceBlockEvent(level, target, source, Blocks.OBSIDIAN.defaultBlockState());
        if (level.setBlockAndUpdate(target, result)) level.levelEvent(1501, target, 0);
    }

    private static FluidType neighborFluidType(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof AbstractToiletBlock
                ? ToiletBlockEntity.sourceFluid(state).getFluidType()
                : state.getFluidState().getFluidType();
    }

    private static void registerLavaIceInteraction(Block base, Block result) {
        FluidInteractionRegistry.addInteraction(NeoForgeMod.LAVA_TYPE.value(), new FluidInteractionRegistry.InteractionInformation(
                (level, currentPos, relativePos, currentState) -> level.getBlockState(currentPos.below()).is(base)
                        && level.getBlockState(relativePos).is(Blocks.BLUE_ICE),
                result.defaultBlockState()));
    }
}
