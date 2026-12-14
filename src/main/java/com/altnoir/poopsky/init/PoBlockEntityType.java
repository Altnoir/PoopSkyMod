package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.util.entry.BlockEntityEntry;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.*;
import com.altnoir.poopsky.content.block.renderer.ArcadeBlockEntityRenderer;
import com.altnoir.poopsky.content.block.renderer.FecesBlockEntityRenderer;
import com.altnoir.poopsky.content.block.renderer.MaggotsChunkLoaderBlockEntityRenderer;
import com.altnoir.poopsky.content.block.renderer.SieveBlockEntityRenderer;

public class PoBlockEntityType {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final BlockEntityEntry<ToiletBlockEntity> TOILET_BLOCK_ENTITY = REGISTRATE
            .<ToiletBlockEntity>blockEntity("toilet_block_entity", (type, pos, state) -> new ToiletBlockEntity(pos, state))
            .validBlocks(PoBlocks.WOODEN_TOILET, PoBlocks.HARD_TOILET)
            .register();

    public static final BlockEntityEntry<SieveBlockEntity> SIEVE_BLOCK_ENTITY = REGISTRATE
            .<SieveBlockEntity>blockEntity("sieve_block_entity", (type, pos, state) -> new SieveBlockEntity(pos, state))
            .validBlock(PoBlocks.SIEVE)
            .renderer(() -> SieveBlockEntityRenderer::new)
            .register();

    public static final BlockEntityEntry<PlacerBlockEntity> PLACER_BLOCK_ENTITY = REGISTRATE
            .<PlacerBlockEntity>blockEntity("placer_entity", (type, pos, state) -> new PlacerBlockEntity(pos, state))
            .validBlock(PoBlocks.PLACER)
            .register();

    public static final BlockEntityEntry<IgneousExtruderBlockEntity> IGNEOUS_EXTRUDER = REGISTRATE
            .<IgneousExtruderBlockEntity>blockEntity("igneous_extruder", (type, pos, state) -> new IgneousExtruderBlockEntity(pos, state))
            .validBlock(PoBlocks.IGNEOUS_EXTRUDER)
            .register();

    public static final BlockEntityEntry<GlassJarBlockEntity> GLASS_JAR = REGISTRATE
            .<GlassJarBlockEntity>blockEntity("glass_jar", (type, pos, state) -> new GlassJarBlockEntity(pos, state))
            .validBlock(PoBlocks.GLASS_JAR)
            .register();

    public static final BlockEntityEntry<PedestalBlockEntity> PEDESTAL = REGISTRATE
            .<PedestalBlockEntity>blockEntity("pedestal", (type, pos, state) -> new PedestalBlockEntity(pos, state))
            .validBlock(PoBlocks.PEDESTAL)
            .register();

    public static final BlockEntityEntry<OminousAltarBlockEntity> OMINOUS_ALTAR = REGISTRATE
            .<OminousAltarBlockEntity>blockEntity("ominous_altar", (type, pos, state) -> new OminousAltarBlockEntity(pos, state))
            .validBlock(PoBlocks.OMINOUS_ALTAR)
            .register();

    public static final BlockEntityEntry<RoundwormConnectorEntity> ROUNDWORM_CONNECTOR = REGISTRATE
            .<RoundwormConnectorEntity>blockEntity("roundworm_connector", (type, pos, state) -> new RoundwormConnectorEntity(pos, state))
            .validBlock(PoBlocks.ROUNDWORM_CONNECTOR)
            .register();

    public static final BlockEntityEntry<RegenerationChamberBlockEntity> REGENERATION_CHAMBER = REGISTRATE
            .<RegenerationChamberBlockEntity>blockEntity("regeneration_chamber", (type, pos, state) -> new RegenerationChamberBlockEntity(pos, state))
            .validBlock(PoBlocks.REGENERATION_CHAMBER)
            .register();

    public static final BlockEntityEntry<BlackHoleBlockEntity> BLACK_HOLE = REGISTRATE
            .<BlackHoleBlockEntity>blockEntity("black_hole", (type, pos, state) -> new BlackHoleBlockEntity(pos, state))
            .validBlock(PoBlocks.BLACK_HOLE)
            .register();

    public static final BlockEntityEntry<PenroseReceiverBlockEntity> PENROSE_RECEIVER = REGISTRATE
            .<PenroseReceiverBlockEntity>blockEntity("penrose_receiver", (type, pos, state) -> new PenroseReceiverBlockEntity(pos, state))
            .validBlock(PoBlocks.PENROSE_RECEIVER)
            .register();

    public static final BlockEntityEntry<MaggotsChunkLoaderBlockEntity> MAGGOTS_CHUNK_LOADER = REGISTRATE
            .<MaggotsChunkLoaderBlockEntity>blockEntity("maggots_chunk_loader", (type, pos, state) -> new MaggotsChunkLoaderBlockEntity(pos, state))
            .validBlock(PoBlocks.MAGGOTS_CHUNK_LOADER)
            .renderer(() -> MaggotsChunkLoaderBlockEntityRenderer::new)
            .register();

    public static final BlockEntityEntry<FlyBarrelBlockEntity> FLY_BARREL = REGISTRATE
            .<FlyBarrelBlockEntity>blockEntity("fly_barrel", (type, pos, state) -> new FlyBarrelBlockEntity(pos, state))
            .validBlock(PoBlocks.FLY_BARREL)
            .register();

    public static final BlockEntityEntry<PigstyBlockEntity> PIGSTY = REGISTRATE
            .<PigstyBlockEntity>blockEntity("pigsty", (type, pos, state) -> new PigstyBlockEntity(pos, state))
            .validBlock(PoBlocks.PIGSTY)
            .register();

    public static final BlockEntityEntry<BreedingChestBlockEntity> BREEDING_CHEST = REGISTRATE
            .<BreedingChestBlockEntity>blockEntity("breeding_chest", (type, pos, state) -> new BreedingChestBlockEntity(pos, state))
            .validBlock(PoBlocks.BREEDING_CHEST)
            .register();

    public static final BlockEntityEntry<FilthySeedbedBlockEntity> FILTHY_SEEDBED = REGISTRATE
            .<FilthySeedbedBlockEntity>blockEntity("filthy_seedbed", (type, pos, state) -> new FilthySeedbedBlockEntity(pos, state))
            .validBlock(PoBlocks.FILTHY_SEEDBED)
            .register();

    public static final BlockEntityEntry<FlushToiletBlockEntity> FLUSH_TOILET = REGISTRATE
            .<FlushToiletBlockEntity>blockEntity("flush_toilet", (type, pos, state) -> new FlushToiletBlockEntity(pos, state))
            .validBlocks(PoBlocks.FLUSH_TOILET, PoBlocks.GOLDEN_FLUSH_TOILET)
            .register();

    public static final BlockEntityEntry<ArcadeBlockEntity> ARCADE_BLOCK_ENTITY = REGISTRATE
            .<ArcadeBlockEntity>blockEntity("arcade_block_entity", (type, pos, state) -> new ArcadeBlockEntity(pos, state))
            .validBlocks(PoBlocks.BROWN_ARCADE, PoBlocks.RED_ARCADE, PoBlocks.BLUE_ARCADE)
            .renderer(() -> ArcadeBlockEntityRenderer::new)
            .register();

    public static final BlockEntityEntry<FecesBlockEntity> FECES = REGISTRATE
            .<FecesBlockEntity>blockEntity("feces", (type, pos, state) -> new FecesBlockEntity(pos, state))
            .validBlocks(PoBlocks.FECES, PoBlocks.CHILI_FECES, PoBlocks.GOLDEN_FECES)
            .renderer(() -> FecesBlockEntityRenderer::new)
            .register();

    public static void register() {
    }
}
