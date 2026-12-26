package com.altnoir.poopsky.impl.event;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.MaggotsChunkLoaderBlockEntity;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.altnoir.poopsky.content.entity.p.*;
import com.altnoir.poopsky.impl.DataGenerators;
import com.altnoir.poopsky.impl.network.PoNetworking;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoEntityType;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

public class PoModEvents {
    public static void registerMod(IEventBus modEventBus) {
        modEventBus.addListener(DataGenerators::gatherClientData);
        modEventBus.addListener(DataGenerators::gatherServerData);
        modEventBus.addListener(PoNetworking::registerNetworking);
        modEventBus.addListener(PoModEvents::modLoad);
        modEventBus.addListener(PoModEvents::registerAttributes);
        modEventBus.addListener(PoModEvents::registerSpawnPlacements);
        modEventBus.addListener(PoModEvents::registerCapabilities);
        modEventBus.addListener(PoModEvents::registerTicketControllers);
        modEventBus.addListener(PoModEvents::packSetup);
        modEventBus.addListener(PoModEvents::addVanillaTabItems);
    }

    private static void addVanillaTabItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FOOD_AND_DRINKS)) {
            event.accept(PoItems.SHRINKING_PELLET.get());
            event.accept(PoItems.GROWING_PELLET.get());
        } else if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            for (var entry : PoopSky.registrate().getAll(Registries.ITEM)) {
                if (entry.get() instanceof SpawnEggItem egg) event.accept(egg);
            }
        }
    }

    public static void modLoad(final ModConfigEvent event) {
        if (event instanceof ModConfigEvent.Loading || event instanceof ModConfigEvent.Reloading) {
            Config.onLoad(event.getConfig());
        }
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(PoEntityType.POOLIME.get(), PoolimeEntity.createAttributes().build());
        event.put(PoEntityType.FLY.get(), FlyEntity.createAttributes().build());
        event.put(PoEntityType.SNAIL.get(), SnailEntity.createAttributes().build());
        event.put(PoEntityType.DUNG_BEETLE.get(), DungBeetleEntity.createAttributes().build());
        event.put(PoEntityType.POP_CHICKEN.get(), ExplosiveChickenEntity.createAttributes().build());
    }

    public static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(PoEntityType.POOLIME.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                PoolimeEntity::checkPoolimeSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(PoEntityType.FLY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                FlyEntity::checkFlySpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, entity, side) -> {
            var lower = state.getValue(RegenerationChamberBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            return level.getBlockEntity(lower) instanceof RegenerationChamberBlockEntity chamber ? chamber : null;
        }, PoBlocks.REGENERATION_CHAMBER.get());
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                PoBlockEntityType.PENROSE_RECEIVER.get(),
                (receiver, side) -> receiver.canOutput(side) ? receiver : null
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.FECES.get(),
                (blockEntity, direction) -> blockEntity.getInventory()
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.OMINOUS_ALTAR.get(),
                (blockEntity, direction) -> blockEntity.getHandler(direction)
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.PEDESTAL.get(),
                (blockEntity, direction) -> blockEntity.getHandler(direction)
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                PoBlockEntityType.GLASS_JAR.get(),
                (blockEntity, direction) -> blockEntity.getTank()
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.PIGSTY.get(),
                (blockEntity, direction) -> blockEntity.getOutputHandler()
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.SIEVE_BLOCK_ENTITY.get(),
                (blockEntity, direction) -> {
                    if (direction == null || direction == Direction.DOWN) {
                        return blockEntity.getBottomHandler();
                    }
                    return blockEntity.getTopSideHandler();
                }
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                PoBlockEntityType.TOILET_BLOCK_ENTITY.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                PoBlockEntityType.FLY_BARREL.get(),
                (blockEntity, side) -> blockEntity.getFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.FLY_BARREL.get(),
                (blockEntity, direction) -> {
                    if (direction == null || direction == Direction.DOWN) {
                        return blockEntity.getBottomHandler();
                    }
                    return blockEntity.getTopSideHandler();
                }
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.BREEDING_CHEST.get(),
                (blockEntity, direction) -> {
                    if (direction == null || direction == Direction.DOWN) {
                        return blockEntity.getBottomHandler();
                    }
                    return blockEntity.getTopSideHandler();
                }
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                PoBlockEntityType.FLUSH_TOILET.get(),
                (blockEntity, direction) -> blockEntity.getBottomHandler()
        );
    }

    public static void registerTicketControllers(RegisterTicketControllersEvent event) {
        event.register(MaggotsChunkLoaderBlockEntity.TICKET_CONTROLLER);
    }

    public static void packSetup(AddPackFindersEvent event) {
        event.addPackFinders(
                PoopSky.loc("resourcepacks/poopsky_official_pack"),
                PackType.CLIENT_RESOURCES,
                Component.translatable("pack.poopsky.official.name"),
                PackSource.BUILT_IN,
                false,
                Pack.Position.TOP
        );
        event.addPackFinders(
                PoopSky.loc("resourcepacks/poopsky_community_pack"),
                PackType.CLIENT_RESOURCES,
                Component.translatable("pack.poopsky.community.name"),
                PackSource.BUILT_IN,
                false,
                Pack.Position.TOP
        );
    }
}
