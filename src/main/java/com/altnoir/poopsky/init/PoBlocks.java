package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.util.nullness.NonNullBiConsumer;
import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.builders.BlockBuilder;
import com.altnoir.abysslib.reginth.util.nullness.NonNullFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import com.altnoir.abysslib.reginth.providers.loot.ReginthBlockLootTables;
import com.altnoir.abysslib.reginth.util.entry.BlockEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullSupplier;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.ChiliVines;
import com.altnoir.poopsky.content.block.PoTreeGrower;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.p.*;
import com.altnoir.poopsky.content.block.p.MyceliumBlock;
import com.altnoir.poopsky.content.item.p.*;
import com.altnoir.poopsky.impl.type.PoBlockSetType;
import com.altnoir.poopsky.impl.type.PoWoodType;
import com.altnoir.poopsky.init.PoCreativeItems.Placement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EntryGroup;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

import static com.altnoir.poopsky.init.PoBlockRegistration.*;

public class PoBlocks {
    private static final Reginth REGISTRATE = PoopSky.registrate();
    private static final ThreadLocal<BlockBehaviour.Properties> REGISTRATION_PROPERTIES = new ThreadLocal<>();
    private static final ThreadLocal<ResourceKey<Block>> REGISTRATION_BLOCK_KEY = new ThreadLocal<>();
    private static final float POOP = 0.5F;
    private static final float HARDEN = 1.5F;
    private static final float LOG = 2.0F;
    private static final float WOODEN_STRENGTH = 4.0F;
    private static final float HARD_STRENGTH = 10.0F;
    private static final float TOILET_RESISTANCE = 1200.0F;

    private static final List<BlockEntry<ArcadeBlock>> ARCADE_BLOCKS = new ArrayList<>();

    private static final BlockBehaviour.StateArgumentPredicate<EntityType<?>> ALWAYS_SPAWNABLE = Blocks::always;

    public static final BlockEntry<ShitBlock> SHIT = registerShitBlock("shit", () -> PoBlocks.FECES.get());
    public static final BlockEntry<ShitBlock> CHILI_SHIT = registerShitBlock("chili_shit", () -> PoBlocks.CHILI_FECES.get());
    public static final BlockEntry<ShitBlock> GOLDEN_SHIT = registerShitBlock("golden_shit", () -> PoBlocks.GOLDEN_FECES.get());
    public static final BlockEntry<FecesBlock> FECES = registerFecesBlock("feces", () -> PoItems.POOP.get());
    public static final BlockEntry<FecesBlock> CHILI_FECES = registerFecesBlock("chili_feces", () -> PoItems.CHILI_POOP.get());
    public static final BlockEntry<FecesBlock> GOLDEN_FECES = registerFecesBlock("golden_feces", () -> PoItems.GOLDEN_POOP.get());
    private static final Map<BlockEntry<ShitBlock>, Map<Block, BlockEntry<PottedShitBlock>>> POTTED_SHITS = registerPottedShits();

    public static final BlockEntry<PoopCakeBlock> POOP_CAKE = registerBlock("poop_cake", 88,
            props -> new PoopCakeBlock(poopCakeProperties(props)),
            (loot, block) -> loot.add(block, BlockLootSubProvider.noDrop()));

    private static final Map<Block, BlockEntry<PoopCandleCakeBlock>> POOP_CANDLE_CAKES = registerPoopCandleCakes();

    public static final BlockEntry<PoopBlock> POOP_BLOCK = registerPoopBlock("poop_block",
            props -> new PoopBlock(poopProperties()
                    .randomTicks()
                    .speedFactor(0.4F)
                    .isValidSpawn(ALWAYS_SPAWNABLE)
                    .isRedstoneConductor(PoBlocks::always)
                    .isSuffocating(PoBlocks::always)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockEntry<PoopFarmlandBlock> POOP_FARMLAND = registerBlock("poop_farmland", 88,
            props -> new PoopFarmlandBlock(BlockBehaviour.Properties.ofFullCopy(POOP_BLOCK.get())
                    .randomTicks()),
            PoBlockLoot::createPoopFarmlandDrops);
    public static final BlockEntry<PoolimeMaggotsBlock> POOLIME_MAGGOTS_BLOCK = registerBlock("poolime_maggots_block", 88,
            props -> new PoolimeMaggotsBlock(poopProperties(1.0F)
                    .randomTicks()
                    .speedFactor(0.4F)
                    .isValidSpawn(ALWAYS_SPAWNABLE)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockEntry<PoolimeBlock> POOLIME_BLOCK = registerBlock("poolime_block", 88,
            props -> new PoolimeBlock(props.mapColor(MapColor.COLOR_BROWN)
                    .friction(0.8F)
                    .sound(SoundType.SLIME_BLOCK)
                    .noOcclusion()));
    public static final BlockEntry<StairBlock> POOP_STAIRS = registerDecoMaterialBlock("poop_stairs", 88,
            props -> new StairBlock(POOP_BLOCK.get().defaultBlockState(), poopProperties()));

    public static final BlockEntry<SlabBlock> POOP_SLAB = registerDecoMaterialBlock("poop_slab", 88,
            props -> new SlabBlock(poopProperties()));
    public static final BlockEntry<VerticalSlabBlock> POOP_VERTICAL_SLAB = registerDecoMaterialBlock("poop_vertical_slab", 88,
            props -> new VerticalSlabBlock(poopProperties()),
            PoBlockLoot::createVerticalSlabDrops);
    public static final BlockEntry<WallBlock> POOP_WALL = registerDecoMaterialBlock("poop_wall", 88,
            props -> new WallBlock(poopProperties()));
    public static final BlockEntry<PoopPieceBlock> POOP_PIECE = registerDecoMaterialBlock("poop_piece", 88,
            props -> new PoopPieceBlock(poopProperties(0.1F)
                    .replaceable()
                    .requiresCorrectToolForDrops()
                    .isViewBlocking((state, getter, pos) -> state.getValue(PoopPieceBlock.LAYERS) >= 8)
                    .pushReaction(PushReaction.DESTROY)),
            (loot, block) -> loot.add(block, PoBlockLoot.createPoopPieceDrop(loot, block, PoItems.POOP_BALL.get())));
    public static final BlockEntry<FenceBlock> POOP_FENCE = registerDecoMaterialBlock("poop_fence", 88,
            props -> new FenceBlock(poopProperties()));
    public static final BlockEntry<FenceGateBlock> POOP_FENCE_GATE = registerDecoMaterialBlock("poop_fence_gate", 88,
            props -> new FenceGateBlock(PoWoodType.POOP, poopProperties()));
    public static final BlockFamily POOP_FAMILY = new BlockFamily(POOP_BLOCK, POOP_STAIRS, POOP_SLAB, POOP_VERTICAL_SLAB, POOP_WALL);

    public static final BlockEntry<DoorBlock> POOP_DOOR = registerDecoMaterialBlock("poop_door", 88,
            props -> new DoorBlock(PoBlockSetType.POOP, poopProperties()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));
    public static final BlockEntry<TrapDoorBlock> POOP_TRAPDOOR = registerDecoMaterialBlock("poop_trapdoor", 88,
            props -> new TrapDoorBlock(PoBlockSetType.POOP, poopProperties()
                    .noOcclusion()
                    .isValidSpawn(Blocks::never)));
    public static final BlockEntry<PressurePlateBlock> POOP_PRESSURE_PLATE = registerDecoMaterialBlock("poop_pressure_plate", 88,
            props -> new PressurePlateBlock(PoBlockSetType.POOP, poopProperties().forceSolidOn().noCollision().pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<ButtonBlock> POOP_BUTTON = registerDecoMaterialBlock("poop_button", 88,
            props -> new ButtonBlock(PoBlockSetType.POOP, 200, poopProperties().noCollision().pushReaction(PushReaction.DESTROY)));

    public static final BlockEntry<Block> POOP_BRICKS = registerDecoMaterialBlock("poop_bricks", 88,
            props -> new Block(hardenedProperties(MapColor.COLOR_BROWN, SoundType.FROGLIGHT)));
    public static final BlockEntry<Block> CRACKED_POOP_BRICKS = registerDecoMaterialBlock("cracked_poop_bricks", 88,
            props -> new Block(BlockBehaviour.Properties.ofFullCopy(POOP_BRICKS.get())));
    public static final BlockFamily POOP_BRICK_FAMILY = registerBlockFamily("poop_brick", POOP_BRICKS, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);
    public static final BlockEntry<StairBlock> POOP_BRICK_STAIRS = POOP_BRICK_FAMILY.stairs();
    public static final BlockEntry<SlabBlock> POOP_BRICK_SLAB = POOP_BRICK_FAMILY.slab();
    public static final BlockEntry<VerticalSlabBlock> POOP_BRICK_VERTICAL_SLAB = POOP_BRICK_FAMILY.verticalSlab();
    public static final BlockEntry<WallBlock> POOP_BRICK_WALL = POOP_BRICK_FAMILY.wall();

    public static final BlockEntry<Block> MOSSY_POOP_BRICKS = registerDecoMaterialBlock("mossy_poop_bricks", 88,
            props -> new Block(hardenedProperties(MapColor.COLOR_GREEN, SoundType.FROGLIGHT)));
    public static final BlockFamily MOSSY_POOP_BRICK_FAMILY = registerBlockFamily("mossy_poop_brick", MOSSY_POOP_BRICKS, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);

    public static final BlockEntry<Block> DRIED_POOP_BLOCK = registerPoopBlock("dried_poop_block",
            props -> new Block(hardenedProperties(MapColor.COLOR_ORANGE, SoundType.TUFF).instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockEntry<PoopSandBlock> POOP_SAND = registerBlock("poop_sand", 88,
            props -> new PoopSandBlock(new ColorRGBA(9131563), BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.SNARE).strength(0.5F).sound(SoundType.SAND)));
    public static final BlockEntry<FilthySeedbedBlock> FILTHY_SEEDBED = registerBlock("filthy_seedbed", 1,
            props -> new FilthySeedbedBlock(BlockBehaviour.Properties.ofFullCopy(DRIED_POOP_BLOCK.get())
                    .strength(2.0F)));

    public static final BlockFamily DRIED_POOP_BLOCK_FAMILY = registerBlockFamily("dried_poop_block", DRIED_POOP_BLOCK, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);
    public static final BlockEntry<Block> SMOOTH_POOP_BLOCK = registerDecoMaterialBlock("smooth_poop_block", 88,
            props -> new Block(hardenedProperties(MapColor.COLOR_ORANGE, SoundType.CALCITE)));
    public static final BlockFamily SMOOTH_POOP_BLOCK_FAMILY = registerBlockFamily("smooth_poop_block", SMOOTH_POOP_BLOCK, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);

    public static final BlockEntry<Block> CUT_POOP_BLOCK = registerDecoMaterialBlock("cut_poop_block", 88,
            props -> new Block(hardenedProperties(MapColor.COLOR_ORANGE, SoundType.POLISHED_TUFF)));
    public static final BlockFamily CUT_POOP_BLOCK_FAMILY = registerBlockFamily("cut_poop_block", CUT_POOP_BLOCK, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);
    public static final BlockEntry<StairBlock> CUT_POOP_BLOCK_STAIRS = CUT_POOP_BLOCK_FAMILY.stairs();
    public static final BlockEntry<SlabBlock> CUT_POOP_BLOCK_SLAB = CUT_POOP_BLOCK_FAMILY.slab();
    public static final BlockEntry<VerticalSlabBlock> CUT_POOP_BLOCK_VERTICAL_SLAB = CUT_POOP_BLOCK_FAMILY.verticalSlab();
    public static final BlockEntry<WallBlock> CUT_POOP_BLOCK_WALL = CUT_POOP_BLOCK_FAMILY.wall();

    public static final BlockEntry<ChiliPoopBlock> CHILI_POOP_BLOCK = registerPoopBlock("chili_poop_block",
            props -> new ChiliPoopBlock(poopProperties()
                    .requiresCorrectToolForDrops()
                    .speedFactor(0.4F)
                    .isValidSpawn(ALWAYS_SPAWNABLE)
                    .isRedstoneConductor(PoBlocks::always)
                    .isSuffocating(PoBlocks::always)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockEntry<Block> DRIED_CHILI_POOP_BLOCK = registerBlock("dried_chili_poop_block",
            props -> new Block(hardenedProperties(MapColor.COLOR_RED, SoundType.TUFF)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockFamily CHILI_POOP_FAMILY = registerBlockFamily("chili_poop", CHILI_POOP_BLOCK, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);

    public static final BlockEntry<GoldenPoopBlock> GOLDEN_POOP_BLOCK = registerPoopBlock("golden_poop_block",
            props -> new GoldenPoopBlock(simpleProperties(MapColor.GOLD, 0.65F, SoundType.MUD)
                    .requiresCorrectToolForDrops()
                    .speedFactor(0.4F)
                    .isValidSpawn(ALWAYS_SPAWNABLE)
                    .isRedstoneConductor(PoBlocks::always)
                    .isSuffocating(PoBlocks::always)
                    .instrument(NoteBlockInstrument.BELL)));
    public static final BlockEntry<Block> DRIED_GOLDEN_POOP_BLOCK = registerBlock("dried_golden_poop_block",
            props -> new Block(hardenedProperties(MapColor.GOLD, SoundType.TUFF)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    public static final BlockFamily GOLDEN_POOP_FAMILY = registerBlockFamily("golden_poop", GOLDEN_POOP_BLOCK, POOP_STACK_SIZE, Placement.BUILDING_BLOCKS);
    public static final BlockEntry<Block> RAW_POOP_BLOCK = registerBlock("raw_poop_block", 88,
            props -> new Block(simpleProperties(MapColor.COLOR_BROWN, 0.65F, SoundType.MUD)
                    .randomTicks()
                    .isValidSpawn(ALWAYS_SPAWNABLE)
                    .instrument(NoteBlockInstrument.COW_BELL)));
    // 功能方块
    public static final BlockEntry<PoopSkyBlock> POOPSKY_BLOCK = registerBlockWithItem("poopsky_block", 88,
            props -> new PoopSkyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .sound(SoundType.CORAL_BLOCK)
                    .strength(0.5F)
                    .noOcclusion()
                    .lightLevel(GlowLichenBlock.emission(2))
            ),
            ReginthBlockLootTables::dropSelf, PoopSkyBlockItem::new);
    public static final BlockEntry<RawSaplingBlock> RAW_SAPLING_POOP_BLOCK = registerBlock("raw_sapling_poop_block", 88,
            props -> new RawSaplingBlock(registeredProperties(BlockBehaviour.Properties.ofFullCopy(RAW_POOP_BLOCK.get()).sound(SoundType.ROOTED_DIRT))));
    public static final BlockEntry<RawSeaBlock> RAW_SEA_POOP_BLOCK = registerBlock("raw_sea_poop_block", 88,
            props -> new RawSeaBlock(registeredProperties(BlockBehaviour.Properties.ofFullCopy(RAW_POOP_BLOCK.get()).sound(SoundType.ROOTED_DIRT))));
    public static final BlockEntry<RawWitherBlock> RAW_WITHER_POOP_BLOCK = registerBlock("raw_wither_poop_block", 88,
            props -> new RawWitherBlock(BlockBehaviour.Properties.ofFullCopy(RAW_POOP_BLOCK.get()).sound(SoundType.ROOTED_DIRT)));

    public static final BlockEntry<MyceliumBlock> MYCELIUM_BLOCK = registerBlock("mycelium_block",
            props -> new MyceliumBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.1F)
                    .sound(SoundType.MOSS)
                    .pushReaction(PushReaction.DESTROY))
    );
    public static final BlockEntry<MyceliumMatBlock> MYCELIUM_MAT = registerBlock("mycelium_mat",
            props -> new MyceliumMatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .replaceable()
                    .noCollision()
                    .strength(0.2F)
                    .sound(SoundType.GLOW_LICHEN)
                    .lightLevel(GlowLichenBlock.emission(3))
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)
            )
    );
    public static final BlockEntry<FlowerBedBlock> MUSHROOM_BED = registerBlock("mushroom_bed",
            props -> new FlowerBedBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_RED).noCollision().sound(SoundType.PINK_PETALS).pushReaction(PushReaction.DESTROY)),
            (loot, block) -> loot.add(block, loot.createSegmentedBlockDrops(block))
    );
    public static final BlockEntry<Block> SHADOW_BLOCK = registerBlock("shadow_block",
            props -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.SCULK)));

    public static final BlockEntry<ChairBlock> STOOL = registerBlock("stool", 88,
            props -> new ChairBlock(poopProperties().pushReaction(PushReaction.DESTROY).noOcclusion()));
    public static final BlockEntry<PoopCraftingTableBlock> POOP_CRAFTING_TABLE = registerBlock("poop_crafting_table", 88,
            props -> new PoopCraftingTableBlock(poopProperties().noOcclusion()));
    public static final BlockEntry<MealPlateBlock> MEAL_PLATE = registerBlockWithItem("meal_plate", 1,
            props -> new MealPlateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.4F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()),
            ReginthBlockLootTables::dropSelf, MealPlateItem::new);

    public static final BlockEntry<GlassJarBlock> GLASS_JAR = registerBlockWithItem("glass_jar", DEFAULT_STACK_SIZE,
            props -> new GlassJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS).noOcclusion()),
            ReginthBlockLootTables::dropSelf, GlassJarBlockItem::new);

    public static final BlockEntry<CompooperBlock> COMPOOPER = registerBlockWithItem("compooper", DEFAULT_STACK_SIZE,
            props -> new CompooperBlock(simpleProperties(MapColor.COLOR_BROWN, 0.6F, SoundType.METAL)
                    .noOcclusion()
                    .instrument(NoteBlockInstrument.BASS)
                    .requiresCorrectToolForDrops()),
            PoBlockLoot::createCompooperDrops,
            BlockItem::new);
    public static final BlockEntry<WaterCompooperBlock> WATER_COMPOOPER = registerBlockWithHiddenItem("water_compooper", 64,
            props -> new WaterCompooperBlock(BlockBehaviour.Properties.ofFullCopy(COMPOOPER.get())),
            (loot, block) -> loot.dropOther(block, COMPOOPER.get()));
    public static final BlockEntry<LavaCompooperBlock> LAVA_COMPOOPER = registerBlockWithHiddenItem("lava_compooper", 64,
            props -> new LavaCompooperBlock(BlockBehaviour.Properties.ofFullCopy(COMPOOPER.get()).lightLevel(state -> LightEngine.MAX_LEVEL)),
            (loot, block) -> loot.dropOther(block, COMPOOPER.get()));
    public static final BlockEntry<PowderSnowCompooperBlock> POWDER_SNOW_COMPOOPER = registerBlockWithHiddenItem("powder_snow_compooper", 64,
            props -> new PowderSnowCompooperBlock(BlockBehaviour.Properties.ofFullCopy(COMPOOPER.get())),
            (loot, block) -> loot.dropOther(block, COMPOOPER.get()));
    public static final BlockEntry<UrineCompooperBlock> URINE_COMPOOPER = registerBlockWithHiddenItem("urine_compooper", 64,
            props -> new UrineCompooperBlock(BlockBehaviour.Properties.ofFullCopy(COMPOOPER.get()).randomTicks()),
            PoBlockLoot::createUrineCompooperDrops);

    public static final BlockEntry<SieveBlock> SIEVE = registerBlock("sieve_stable",
            props -> new SieveBlock(props
                    .mapColor(MapColor.STONE)
                    .strength(1.5f, 3.0f)
                    .requiresCorrectToolForDrops()
                    .isValidSpawn(Blocks::never)
                    .noOcclusion()));
    public static final BlockEntry<PlacerBlock> PLACER = registerBlock("placer",
            props -> new PlacerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(3.5F)));
    public static final BlockEntry<CobblestonerBlock> COBBLESTONER = registerBlock("cobblestoner",
            props -> new CobblestonerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(3.5F)));
    public static final BlockEntry<PigstyBlock> PIGSTY = registerBlockWithItem("pigsty", 64,
            props -> new PigstyBlock(hardenedProperties(MapColor.COLOR_BROWN, SoundType.STONE)
                    .noOcclusion().pushReaction(PushReaction.DESTROY)),
            PoBlockLoot::createPigstyDrops,
            PigstyBlockItem::new);
    public static final BlockEntry<PoopTntBlock> POP = registerBlock("poop_tnt", 88,
            props -> new PoopTntBlock(simpleProperties(MapColor.FIRE, 0.0F, SoundType.GRASS)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<FlyBarrelBlock> FLY_BARREL = registerBlock("fly_barrel",
            props -> new FlyBarrelBlock(simpleProperties(MapColor.COLOR_BROWN, 0.5F, SoundType.WOOD)
                    .noOcclusion()));
    public static final BlockEntry<BreedingChestBlock> BREEDING_CHEST = registerBlock("breeding_chest",
            props -> new BreedingChestBlock(simpleProperties(MapColor.COLOR_BROWN, 1.0F, SoundType.POLISHED_TUFF)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));
    public static final BlockEntry<OverclockUnitBlock> OVERCLOCK_UNIT = registerBlock("overclock_unit",
            props -> new OverclockUnitBlock(BlockBehaviour.Properties.of()
                    .forceSolidOn()
                    .strength(HARDEN)
                    .sound(SoundType.LANTERN)
                    .lightLevel(state -> 14)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final BlockEntry<OminousAltarBlock> OMINOUS_ALTAR = registerBlock("ominous_altar",
            props -> new OminousAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .lightLevel(state -> 1)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final BlockEntry<AnusBlock> ANUS = registerBlockWithItem(
            block("anus", props -> new AnusBlock(BlockBehaviour.Properties.of()
                    .strength(0.4F)
                    .sound(SoundType.SLIME_BLOCK)
                    .noCollision()
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)), ReginthBlockLootTables::dropSelf)
                    .lang("anus"),
            DEFAULT_STACK_SIZE, BlockItem::new, Placement.FUNCTIONAL_BLOCKS);

    public static final BlockEntry<RegenerationChamberBlock> REGENERATION_CHAMBER = registerBlock("regeneration_chamber",
            props -> new RegenerationChamberBlock(BlockBehaviour.Properties.of()
                    .dynamicShape()
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));

    public static final BlockEntry<BlackHoleBlock> BLACK_HOLE = registerBlock("black_hole",
            props -> new BlackHoleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F)
                    .sound(BlackHoleBlock.SOUND_TYPE)
                    .noCollision()
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .pushReaction(PushReaction.BLOCK)));
    public static final BlockEntry<PenroseReceiverBlock> PENROSE_RECEIVER = registerBlockWithItem("penrose_receiver", DEFAULT_STACK_SIZE,
            props -> new PenroseReceiverBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .isRedstoneConductor((state, level, pos) -> false)
                    .isValidSpawn((state, level, pos, type) -> false)
                    .pushReaction(PushReaction.BLOCK)),
            ReginthBlockLootTables::dropSelf, PenroseReceiverItem::new);
    public static final BlockEntry<PedestalBlock> PEDESTAL = registerBlock("pedestal",
            props -> new PedestalBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_GREEN)
                    .strength(0.5F)
                    .requiresCorrectToolForDrops()
                    .forceSolidOn().noOcclusion()));
    public static final BlockEntry<MaggotsChunkLoaderBlock> MAGGOTS_CHUNK_LOADER = registerBlock("maggots_chunk_loader", 88,
            props -> new MaggotsChunkLoaderBlock(props
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(3.0F)
                    .sound(SoundType.BASALT)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(MaggotsChunkLoaderBlock.POWERED) ? 7 : 0)));

    public static final BlockEntry<Block> MAGGOTS_BLOCK = registerBlock("maggots_block", 88,
            props -> new Block(simpleProperties(MapColor.TERRACOTTA_WHITE, POOP, SoundType.WEEPING_VINES)));
    public static final BlockEntry<Block> ROUNDWORM_BLOCK = registerBlock("roundworm_block", 88,
            props -> new Block(simpleProperties(MapColor.TERRACOTTA_WHITE, POOP, SoundType.TWISTING_VINES)));

    public static final BlockEntry<SaltpeterBlock> SALTPETER_BLOCK = registerBlock("saltpeter_block",
            props -> new SaltpeterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(1.5F)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()));
    public static final BlockEntry<SaltpeterClusterBlock> SALTPETER_CLUSTER = registerBlock("saltpeter_cluster",
            props -> new SaltpeterClusterBlock(7.0F, 3.0F, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .forceSolidOn()
                    .noOcclusion()
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .strength(1.5F)
                    .lightLevel(state -> 5)
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)),
            (loot, block) -> loot.add(block, PoBlockLoot.createSaltpeterClusterDrop(loot, block)));
    public static final BlockEntry<SaltpeterClusterBlock> LARGE_SALTPETER_BUD = registerBlock("large_saltpeter_bud",
            props -> new SaltpeterClusterBlock(5.0F, 3.0F, BlockBehaviour.Properties.ofFullCopy(SALTPETER_CLUSTER.get())
                    .sound(SoundType.MEDIUM_AMETHYST_BUD)
                    .lightLevel(state -> 4)),
            ReginthBlockLootTables::dropWhenSilkTouch);
    public static final BlockEntry<SaltpeterClusterBlock> MEDIUM_SALTPETER_BUD = registerBlock("medium_saltpeter_bud",
            props -> new SaltpeterClusterBlock(4.0F, 3.0F, BlockBehaviour.Properties.ofFullCopy(SALTPETER_CLUSTER.get())
                    .sound(SoundType.LARGE_AMETHYST_BUD)
                    .lightLevel(state -> 2)),
            ReginthBlockLootTables::dropWhenSilkTouch);
    public static final BlockEntry<SaltpeterClusterBlock> SMALL_SALTPETER_BUD = registerBlock("small_saltpeter_bud",
            props -> new SaltpeterClusterBlock(3.0F, 4.0F, BlockBehaviour.Properties.ofFullCopy(SALTPETER_CLUSTER.get())
                    .sound(SoundType.SMALL_AMETHYST_BUD)
                    .lightLevel(state -> 1)),
            ReginthBlockLootTables::dropWhenSilkTouch);
    // 木材
    public static final BlockEntry<PoopLogBlock> POOP_LOG = registerPoopBlock("poop_log",
            props -> new PoopLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.STEM).randomTicks()),
            (loot, block) -> loot.add(block, PoBlockLoot.createSpallOreDrops(loot, block)));
    public static final BlockEntry<PoopLogBlock> POOP_WOOD = registerDecoMaterialBlock("poop_wood", 88,
            props -> new PoopLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.STEM).randomTicks()),
            (loot, block) -> loot.add(block, PoBlockLoot.createSpallOreDrops(loot, block)));
    public static final BlockEntry<PoopLogBlock> STRIPPED_POOP_LOG = registerPoopBlock("stripped_poop_log",
            props -> new PoopLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.STEM).randomTicks()),
            (loot, block) -> loot.add(block, PoBlockLoot.createSpallOreDrops(loot, block)));
    public static final BlockEntry<PoopEmptyLogBlock> POOP_EMPTY_LOG = registerPoopBlock("poop_empty_log",
            props -> new PoopEmptyLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.BAMBOO_WOOD).noOcclusion()));
    public static final BlockEntry<PoopLogBlock> STRIPPED_POOP_WOOD = registerDecoMaterialBlock("stripped_poop_wood", 88,
            props -> new PoopLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.STEM).randomTicks()),
            (loot, block) -> loot.add(block, PoBlockLoot.createSpallOreDrops(loot, block)));
    public static final BlockEntry<PoopEmptyLogBlock> STRIPPED_POOP_EMPTY_LOG = registerPoopBlock("stripped_poop_empty_log",
            props -> new PoopEmptyLogBlock(logProperties(MapColor.COLOR_BROWN, SoundType.BAMBOO_WOOD).noOcclusion()));
    public static final BlockEntry<LogBlock> GINKGO_LOG = registerDecoMaterialBlock("ginkgo_log", 64,
            props -> new LogBlock(logProperties(MapColor.COLOR_YELLOW, SoundType.WOOD).ignitedByLava()));
    public static final BlockEntry<LogBlock> GINKGO_WOOD = registerDecoMaterialBlock("ginkgo_wood", 64,
            props -> new LogBlock(logProperties(MapColor.COLOR_YELLOW, SoundType.WOOD).ignitedByLava()));
    public static final BlockEntry<LogBlock> STRIPPED_GINKGO_LOG = registerDecoMaterialBlock("stripped_ginkgo_log", 64,
            props -> new LogBlock(logProperties(MapColor.COLOR_YELLOW, SoundType.WOOD).ignitedByLava()));
    public static final BlockEntry<LogBlock> STRIPPED_GINKGO_WOOD = registerDecoMaterialBlock("stripped_ginkgo_wood", 64,
            props -> new LogBlock(logProperties(MapColor.COLOR_YELLOW, SoundType.WOOD).ignitedByLava()));
    public static final BlockEntry<FlamPlanksBlock> GINKGO_PLANKS = registerDecoMaterialBlock("ginkgo_planks", 64,
            props -> new FlamPlanksBlock(logProperties(MapColor.COLOR_YELLOW, SoundType.WOOD).ignitedByLava()));
    public static final BlockEntry<FlamStairBlock> GINKGO_STAIRS = registerDecoMaterialBlock("ginkgo_stairs", 64,
            props -> new FlamStairBlock(GINKGO_PLANKS.get().defaultBlockState(), registeredProperties(BlockBehaviour.Properties.ofFullCopy(GINKGO_PLANKS.get()))));
    public static final BlockEntry<FlamSlabBlock> GINKGO_SLAB = registerDecoMaterialBlock("ginkgo_slab", 64,
            props -> new FlamSlabBlock(registeredProperties(BlockBehaviour.Properties.ofFullCopy(GINKGO_PLANKS.get()))),
            (loot, block) -> loot.add(block, loot.createSlabItemTable(block)));
    public static final BlockEntry<FlamVerticalSlabBlock> GINKGO_VERTICAL_SLAB = registerDecoMaterialBlock("ginkgo_vertical_slab", 64,
            props -> new FlamVerticalSlabBlock(BlockBehaviour.Properties.ofFullCopy(GINKGO_PLANKS.get())),
            PoBlockLoot::createVerticalSlabDrops);

    public static final BlockEntry<FlamFenceBlock> GINKGO_FENCE = registerDecoMaterialBlock("ginkgo_fence", 64,
            props -> new FlamFenceBlock(registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).mapColor(MapColor.COLOR_YELLOW))));
    public static final BlockEntry<FlamFenceGateBlock> GINKGO_FENCE_GATE = registerDecoMaterialBlock("ginkgo_fence_gate", 64,
            props -> new FlamFenceGateBlock(WoodType.OAK, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE).mapColor(MapColor.COLOR_YELLOW))));
    public static final BlockEntry<DoorBlock> GINKGO_DOOR = registerDecoMaterialBlock("ginkgo_door", 64,
            props -> new DoorBlock(BlockSetType.OAK, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).mapColor(MapColor.COLOR_YELLOW))),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));
    public static final BlockEntry<TrapDoorBlock> GINKGO_TRAPDOOR = registerDecoMaterialBlock("ginkgo_trapdoor", 64,
            props -> new TrapDoorBlock(BlockSetType.OAK, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR).mapColor(MapColor.COLOR_YELLOW))));
    public static final BlockEntry<RotatedPillarBlock> PRIMO_STEM = registerDecoMaterialBlock("primo_stem", 64,
            props -> new RotatedPillarBlock(logProperties(MapColor.COLOR_ORANGE, SoundType.STEM)));
    public static final BlockEntry<RotatedPillarBlock> PRIMO_HYPHAE = registerDecoMaterialBlock("primo_hyphae", 64,
            props -> new RotatedPillarBlock(logProperties(MapColor.COLOR_ORANGE, SoundType.STEM)));
    public static final BlockEntry<RotatedPillarBlock> STRIPPED_PRIMO_STEM = registerDecoMaterialBlock("stripped_primo_stem", 64,
            props -> new RotatedPillarBlock(logProperties(MapColor.COLOR_ORANGE, SoundType.STEM)));
    public static final BlockEntry<RotatedPillarBlock> STRIPPED_PRIMO_HYPHAE = registerDecoMaterialBlock("stripped_primo_hyphae", 64,
            props -> new RotatedPillarBlock(logProperties(MapColor.COLOR_ORANGE, SoundType.STEM)));
    public static final BlockEntry<Block> PRIMO_PLANKS = registerDecoMaterialBlock("primo_planks", 64,
            props -> new Block(props.mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F, 3.0F).sound(SoundType.NETHER_WOOD)));
    public static final BlockEntry<StairBlock> PRIMO_STAIRS = registerDecoMaterialBlock("primo_stairs", 64,
            props -> new StairBlock(Blocks.CRIMSON_PLANKS.defaultBlockState(), primoPlankProperties()));
    public static final BlockEntry<SlabBlock> PRIMO_SLAB = registerDecoMaterialBlock("primo_slab", 64,
            props -> new SlabBlock(primoPlankProperties()),
            (loot, block) -> loot.add(block, loot.createSlabItemTable(block)));
    public static final BlockEntry<VerticalSlabBlock> PRIMO_VERTICAL_SLAB = registerDecoMaterialBlock("primo_vertical_slab", 64,
            props -> new VerticalSlabBlock(BlockBehaviour.Properties.ofFullCopy(PRIMO_PLANKS.get())), PoBlockLoot::createVerticalSlabDrops);

    public static final BlockEntry<FenceBlock> PRIMO_FENCE = registerDecoMaterialBlock("primo_fence", 64,
            props -> new FenceBlock(registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_FENCE)
                    .mapColor(MapColor.COLOR_ORANGE))));
    public static final BlockEntry<FenceGateBlock> PRIMO_FENCE_GATE = registerDecoMaterialBlock("primo_fence_gate", 64,
            props -> new FenceGateBlock(WoodType.CRIMSON,
                    registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_FENCE_GATE)
                            .mapColor(MapColor.COLOR_ORANGE))));
    public static final BlockEntry<DoorBlock> PRIMO_DOOR = registerDecoMaterialBlock("primo_door", 64,
            props -> new DoorBlock(BlockSetType.CRIMSON,
                    registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_DOOR)
                            .mapColor(MapColor.COLOR_YELLOW))),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));
    public static final BlockEntry<TrapDoorBlock> PRIMO_TRAPDOOR = registerDecoMaterialBlock("primo_trapdoor", 64,
            props -> new TrapDoorBlock(BlockSetType.CRIMSON, BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_TRAPDOOR).mapColor(MapColor.COLOR_YELLOW)));
    public static final BlockEntry<PressurePlateBlock> PRIMO_PRESSURE_PLATE = registerDecoMaterialBlock("primo_pressure_plate", 64,
            props -> new PressurePlateBlock(BlockSetType.CRIMSON, BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_PRESSURE_PLATE)));
    public static final BlockEntry<ButtonBlock> PRIMO_BUTTON = registerDecoMaterialBlock("primo_button", 64,
            props -> new ButtonBlock(BlockSetType.CRIMSON, 30, BlockBehaviour.Properties.ofFullCopy(Blocks.CRIMSON_BUTTON)));

    // 树叶与植物
    public static final BlockEntry<ParticleLeavesBlock> POOP_LEAVES = registerBlock("poop_leaves", 88,
            props -> new ParticleLeavesBlock(0x5E4228, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_BROWN)
                    .sound(SoundType.SCULK_SENSOR))),
            (loot, block) -> loot.add(block, PoBlockLoot.createLeavesDrops(loot, block, PoItems.POOP.get())));
    public static final BlockEntry<ParticleLeavesBlock> POOP_LEAVES_IRON = registerBlock("poop_leaves_iron", 88,
            props -> new ParticleLeavesBlock(0xFFFFFF, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .sound(SoundType.SCULK_SENSOR))),
            (loot, block) -> loot.add(block, PoBlockLoot.createIronLeavesDrops(loot, block)));
    public static final BlockEntry<ParticleLeavesBlock> POOP_LEAVES_GOLD = registerBlock("poop_leaves_gold", 88,
            props -> new ParticleLeavesBlock(0xFFD700, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_YELLOW)
                    .sound(SoundType.SCULK_SENSOR))),
            (loot, block) -> loot.add(block, PoBlockLoot.createGoldLeavesDrops(loot, block)));
    public static final BlockEntry<LeavesBlock> GINKGO_LEAVES = registerBlock("ginkgo_leaves", 64,
            props -> new ParticleLeavesBlock(0xF0DB3E, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
                    .mapColor(MapColor.COLOR_YELLOW)),
            (loot, block) -> loot.add(block, PoBlockLoot.createGinkgoLeavesDrops(loot, block)));
    public static final BlockEntry<FoliumSennaePlantBlock> FOLIUM_SENNAE_PLANT = registerBlockWithoutItem("folium_sennae_plant",
            props -> new FoliumSennaePlantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .replaceable()
                    .noCollision()
                    .instabreak()
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XYZ)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)),
            (loot, block) -> loot.dropOther(block, PoItems.FOLIUM_SENNAE.get()));
    public static final BlockEntry<PrimoCapBlock> PRIMO_CAP = registerBlock("primo_cap", 64,
            props -> new PrimoCapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(1.0F).sound(SoundType.WART_BLOCK)));
    public static final BlockEntry<GlowPrimoCapBlock> GLOW_PRIMO_CAP = registerBlock("glow_primo_cap", 64,
            props -> new GlowPrimoCapBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(1.0F).sound(SoundType.WART_BLOCK)
                    .noOcclusion().lightLevel(state -> 12)));

    public static final BlockEntry<PoopTreeBlock> POOP_SAPLING = registerBlock("poop_sapling", 88,
            props -> new PoopTreeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .noCollision()
                    .noOcclusion()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.MUD)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<SaplingBlock> GINKGO_SAPLING = registerFlatBlockItem("ginkgo_sapling", 64,
            props -> new SaplingBlock(PoTreeGrower.GINKGO, props
                    .mapColor(MapColor.COLOR_YELLOW)
                    .noCollision()
                    .instabreak()
                    .randomTicks()
                    .sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<PrimoFungusBlock> PRIMO_FUNGUS = registerFlatBlockItem("primo_fungus", 64,
            props -> new PrimoFungusBlock(PoTreeGrower.PRIMO, props.mapColor(MapColor.COLOR_ORANGE)
                    .noCollision().instabreak().sound(SoundType.FUNGUS).pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<PrimoFungusBlock> GLOW_PRIMO_FUNGUS = registerFlatBlockItem("glow_primo_fungus", 64,
            props -> new PrimoFungusBlock(PoTreeGrower.GLOW_PRIMO, props.mapColor(MapColor.COLOR_ORANGE)
                    .noCollision().instabreak().lightLevel(state -> 7).sound(SoundType.FUNGUS)
                    .pushReaction(PushReaction.DESTROY)));
    public static final BlockEntry<FlowerPotBlock> POTTED_FOLIUM_SENNAE_PLANT = registerBlockWithoutItem("potted_folium_sennae_plant",
            props -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, FOLIUM_SENNAE_PLANT,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_OAK_SAPLING)),
            PoBlockLoot::dropPottedContents);
    public static final BlockEntry<FlowerPotBlock> POTTED_GINKGO_SAPLING = registerBlockWithoutItem("potted_ginkgo_sapling",
            props -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, GINKGO_SAPLING,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_OAK_SAPLING)),
            PoBlockLoot::dropPottedContents);
    // 街机与扭蛋机
    public static final BlockEntry<ArcadeBlock> RED_ARCADE = registerArcadeBlock("red_arcade", DyeColor.RED);
    public static final BlockEntry<ArcadeBlock> BROWN_ARCADE = registerArcadeBlock("brown_arcade", DyeColor.BROWN);
    public static final BlockEntry<ArcadeBlock> BLUE_ARCADE = registerArcadeBlock("blue_arcade", DyeColor.BLUE);
    public static final BlockEntry<GachaBlock> GACHA_MACHINE = registerBlock("gacha_machine", 64,
            props -> new GachaBlock(BlockBehaviour.Properties.of()
                    .mapColor(DyeColor.WHITE)
                    .strength(HARDEN, HARD_STRENGTH)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));
    private static final Map<DyeColor, ColoredTile> COLORED_TILES = registerColoredTiles();
    public static final BlockEntry<Block> WHITE_TILE_BLOCK = coloredTile(DyeColor.WHITE).block();
    public static final BlockEntry<Block> LIGHT_GRAY_TILE_BLOCK = coloredTile(DyeColor.LIGHT_GRAY).block();
    public static final BlockEntry<Block> GRAY_TILE_BLOCK = coloredTile(DyeColor.GRAY).block();
    public static final BlockEntry<Block> BLACK_TILE_BLOCK = coloredTile(DyeColor.BLACK).block();
    public static final BlockEntry<Block> BROWN_TILE_BLOCK = coloredTile(DyeColor.BROWN).block();
    public static final BlockEntry<Block> RED_TILE_BLOCK = coloredTile(DyeColor.RED).block();
    public static final BlockEntry<Block> ORANGE_TILE_BLOCK = coloredTile(DyeColor.ORANGE).block();
    public static final BlockEntry<Block> YELLOW_TILE_BLOCK = coloredTile(DyeColor.YELLOW).block();
    public static final BlockEntry<Block> LIME_TILE_BLOCK = coloredTile(DyeColor.LIME).block();
    public static final BlockEntry<Block> GREEN_TILE_BLOCK = coloredTile(DyeColor.GREEN).block();
    public static final BlockEntry<Block> CYAN_TILE_BLOCK = coloredTile(DyeColor.CYAN).block();
    public static final BlockEntry<Block> LIGHT_BLUE_TILE_BLOCK = coloredTile(DyeColor.LIGHT_BLUE).block();
    public static final BlockEntry<Block> BLUE_TILE_BLOCK = coloredTile(DyeColor.BLUE).block();
    public static final BlockEntry<Block> PURPLE_TILE_BLOCK = coloredTile(DyeColor.PURPLE).block();
    public static final BlockEntry<Block> MAGENTA_TILE_BLOCK = coloredTile(DyeColor.MAGENTA).block();
    public static final BlockEntry<Block> PINK_TILE_BLOCK = coloredTile(DyeColor.PINK).block();
    public static final BlockFamily WHITE_TILE_BLOCK_FAMILY = coloredTile(DyeColor.WHITE).family();
    public static final BlockFamily LIGHT_GRAY_TILE_BLOCK_FAMILY = coloredTile(DyeColor.LIGHT_GRAY).family();
    public static final BlockFamily GRAY_TILE_BLOCK_FAMILY = coloredTile(DyeColor.GRAY).family();
    public static final BlockFamily BLACK_TILE_BLOCK_FAMILY = coloredTile(DyeColor.BLACK).family();
    public static final BlockFamily BROWN_TILE_BLOCK_FAMILY = coloredTile(DyeColor.BROWN).family();
    public static final BlockFamily RED_TILE_BLOCK_FAMILY = coloredTile(DyeColor.RED).family();
    public static final BlockFamily ORANGE_TILE_BLOCK_FAMILY = coloredTile(DyeColor.ORANGE).family();
    public static final BlockFamily YELLOW_TILE_BLOCK_FAMILY = coloredTile(DyeColor.YELLOW).family();
    public static final BlockFamily LIME_TILE_BLOCK_FAMILY = coloredTile(DyeColor.LIME).family();
    public static final BlockFamily GREEN_TILE_BLOCK_FAMILY = coloredTile(DyeColor.GREEN).family();
    public static final BlockFamily CYAN_TILE_BLOCK_FAMILY = coloredTile(DyeColor.CYAN).family();
    public static final BlockFamily LIGHT_BLUE_TILE_BLOCK_FAMILY = coloredTile(DyeColor.LIGHT_BLUE).family();
    public static final BlockFamily BLUE_TILE_BLOCK_FAMILY = coloredTile(DyeColor.BLUE).family();
    public static final BlockFamily PURPLE_TILE_BLOCK_FAMILY = coloredTile(DyeColor.PURPLE).family();
    public static final BlockFamily MAGENTA_TILE_BLOCK_FAMILY = coloredTile(DyeColor.MAGENTA).family();
    public static final BlockFamily PINK_TILE_BLOCK_FAMILY = coloredTile(DyeColor.PINK).family();
    // 厕所
    public static final BlockEntry<WoodToiletBlock> WOODEN_TOILET = registerBlockWithItem("wooden_toilet", POOP_STACK_SIZE,
            props -> new WoodToiletBlock(toiletProperties(MapColor.WOOD, WOODEN_STRENGTH, SoundType.WOOD, NoteBlockInstrument.BASS)
                    .randomTicks()
                    .ignitedByLava()),
            PoBlockLoot::createToiletDrops, ToiletBlockItem::new);
    public static final BlockEntry<HardToiletBlock> HARD_TOILET = registerBlockWithItem("hard_toilet", POOP_STACK_SIZE,
            props -> new HardToiletBlock(toiletProperties(MapColor.STONE, HARD_STRENGTH, SoundType.STONE, NoteBlockInstrument.BASEDRUM)
                    .lightLevel(state -> state.getValue(ToiletFluid.HARD) == ToiletFluid.LAVA || ToiletPortal.isEndPortal(state)
                            ? LightEngine.MAX_LEVEL : 0)
                    .requiresCorrectToolForDrops()
                    .randomTicks()
                    .ignitedByLava()),
            PoBlockLoot::createToiletDrops, ToiletBlockItem::new);
    // 流体与作物
    public static final BlockEntry<? extends LiquidBlock> URINE_LIQUID = PoFluids.URINE_LIQUID;
    public static final BlockEntry<? extends LiquidBlock> END_MATTER = PoFluids.END_MATTER_BLOCK;
    public static final BlockEntry<PortableToiletBlock> GINKGO_TOILET = registerBlock("ginkgo_toilet", 1,
            props -> new PortableToiletBlock(props
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(LOG, HARD_STRENGTH)
                    .sound(SoundType.WOOD)
                    .noOcclusion()),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));
    public static final BlockEntry<PortableToiletBlock> PORTABLE_TOILET = registerBlock("portable_toilet", 1,
            props -> new PortableToiletBlock(props
                    .mapColor(DyeColor.WHITE)
                    .strength(HARDEN, HARD_STRENGTH)
                    .sound(SoundType.NETHERITE_BLOCK)
                    .noOcclusion()),
            (loot, block) -> loot.add(block, loot.createDoorTable(block)));
    public static final BlockEntry<FlushToiletBlock> FLUSH_TOILET = registerFlushToilet("flush_toilet", DyeColor.WHITE);
    public static final BlockEntry<FlushToiletBlock> GOLDEN_FLUSH_TOILET = registerFlushToilet("golden_flush_toilet", DyeColor.YELLOW);
    public static final BlockEntry<MaggotsBlock> MAGGOTS = registerBlockWithoutItem("maggots",
            props -> new MaggotsBlock(plantProperties(MapColor.COLOR_YELLOW, SoundType.CROP)
                    .noCollision()
                    .randomTicks()),
            PoBlockLoot::createMaggotsLoot);
    public static final BlockEntry<RoundwormVinesBlock> ROUNDWORM_VINES = registerBlockWithoutItem("roundworm_vines",
            props -> new RoundwormVinesBlock(
                    plantProperties(MapColor.TERRACOTTA_WHITE, SoundType.TWISTING_VINES)
                            .randomTicks()
                            .noCollision()),
            (loot, block) -> loot.dropOther(block, PoItems.ROUNDWORM.get()));
    public static final BlockEntry<RoundwormVinesPlantBlock> ROUNDWORM_VINES_PLANT = registerBlockWithoutItem("roundworm_vines_plant",
            props -> new RoundwormVinesPlantBlock(
                    plantProperties(MapColor.TERRACOTTA_WHITE, SoundType.TWISTING_VINES)
                            .noCollision()),
            PoBlockLoot::createRoundwormVinesPlantLoot);
    public static final BlockEntry<ChiliVinesBlock> CHILI_VINES = registerBlockWithoutItem("chili_vines",
            props -> new ChiliVinesBlock(
                    plantProperties(MapColor.PLANT, SoundType.CAVE_VINES)
                            .lightLevel(ChiliVines.emission(1))
                            .noCollision()),
            (loot, block) -> loot.add(block, PoBlockLoot.createChiliVinesDrop(block)));
    public static final BlockEntry<ChiliVinesPlantBlock> CHILI_VINES_PLANT = registerBlockWithoutItem("chili_vines_plant",
            props -> new ChiliVinesPlantBlock(
                    plantProperties(MapColor.PLANT, SoundType.CAVE_VINES)
                            .lightLevel(ChiliVines.emission(1))
                            .noCollision()),
            (loot, block) -> loot.add(block, PoBlockLoot.createChiliVinesDrop(block)));


    public record BlockFamily(
            BlockEntry<? extends Block> block,
            BlockEntry<StairBlock> stairs,
            BlockEntry<SlabBlock> slab,
            BlockEntry<VerticalSlabBlock> verticalSlab,
            BlockEntry<WallBlock> wall
    ) {
        public List<BlockEntry<? extends Block>> blocks() {
            return List.of(block, stairs, slab, verticalSlab, wall);
        }
    }

    private record ColoredTile(BlockEntry<Block> block, BlockFamily family) {
    }

    public static final List<BlockFamily> HARDENED_POOP_FAMILIES = List.of(MOSSY_POOP_BRICK_FAMILY, DRIED_POOP_BLOCK_FAMILY, SMOOTH_POOP_BLOCK_FAMILY, CUT_POOP_BLOCK_FAMILY);
    public static final List<BlockFamily> COLORED_TILE_BLOCK_FAMILIES = List.of(
            WHITE_TILE_BLOCK_FAMILY, LIGHT_GRAY_TILE_BLOCK_FAMILY, GRAY_TILE_BLOCK_FAMILY, BLACK_TILE_BLOCK_FAMILY,
            BROWN_TILE_BLOCK_FAMILY, RED_TILE_BLOCK_FAMILY, ORANGE_TILE_BLOCK_FAMILY, YELLOW_TILE_BLOCK_FAMILY,
            LIME_TILE_BLOCK_FAMILY, GREEN_TILE_BLOCK_FAMILY, CYAN_TILE_BLOCK_FAMILY, LIGHT_BLUE_TILE_BLOCK_FAMILY,
            BLUE_TILE_BLOCK_FAMILY, PURPLE_TILE_BLOCK_FAMILY, MAGENTA_TILE_BLOCK_FAMILY, PINK_TILE_BLOCK_FAMILY);
    public static final List<BlockFamily> SIMPLE_MODEL_FAMILIES = Stream.of(
            List.of(CHILI_POOP_FAMILY, GOLDEN_POOP_FAMILY, POOP_BRICK_FAMILY, MOSSY_POOP_BRICK_FAMILY, DRIED_POOP_BLOCK_FAMILY, SMOOTH_POOP_BLOCK_FAMILY, CUT_POOP_BLOCK_FAMILY),
            COLORED_TILE_BLOCK_FAMILIES
    ).flatMap(List::stream).toList();
    public static final List<BlockFamily> WALL_TAG_FAMILIES = withPoopFamily(SIMPLE_MODEL_FAMILIES);

    public static Block getPottedShit(Block base, Block flower) {
        for (var variant : POTTED_SHITS.entrySet()) {
            if (variant.getKey().get() == base) {
                BlockEntry<PottedShitBlock> entry = variant.getValue().get(flower);
                return entry == null ? null : entry.get();
            }
        }
        return null;
    }

    public static Collection<BlockEntry<PottedShitBlock>> getPottedShits() {
        return POTTED_SHITS.values().stream().flatMap(map -> map.values().stream()).toList();
    }

    private static List<BlockFamily> withPoopFamily(List<BlockFamily> input) {
        return Stream.concat(input.stream(), Stream.of(POOP_FAMILY)).toList();
    }

    private static BlockEntry<ShitBlock> registerShitBlock(String name, NonNullSupplier<? extends FecesBlock> growthTarget) {
        return registerBlock(name, 88,
                props -> new ShitBlock(poopProperties(0.1F)
                        .pushReaction(PushReaction.DESTROY), growthTarget));
    }

    private static BlockEntry<FecesBlock> registerFecesBlock(String name, NonNullSupplier<? extends Item> poop) {
        return registerBlock(name, 88, props -> new FecesBlock(poopProperties(0.1F)
                        .noOcclusion()
                        .randomTicks()
                        .pushReaction(PushReaction.DESTROY)),
                (loot, block) -> loot.add(block, loot.createSilkTouchDispatchTable(block,
                        loot.applyExplosionDecay(block, LootItem.lootTableItem(poop.get())
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(9)))))));
    }

    private static Map<BlockEntry<ShitBlock>, Map<Block, BlockEntry<PottedShitBlock>>> registerPottedShits() {
        List<Block> flowers = List.of(Blocks.DANDELION, Blocks.POPPY, Blocks.BLUE_ORCHID,
                Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP, Blocks.ORANGE_TULIP,
                Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER,
                Blocks.LILY_OF_THE_VALLEY, Blocks.WITHER_ROSE, Blocks.TORCHFLOWER);
        Map<BlockEntry<ShitBlock>, Map<Block, BlockEntry<PottedShitBlock>>> result = new LinkedHashMap<>();
        for (BlockEntry<ShitBlock> baseEntry : List.of(SHIT, CHILI_SHIT, GOLDEN_SHIT)) {
            Map<Block, BlockEntry<PottedShitBlock>> variants = new IdentityHashMap<>();
            for (Block flower : flowers) {
                String name = "potted_" + baseEntry.getId().getPath() + "_"
                        + BuiltInRegistries.BLOCK.getKey(flower).getPath();
                variants.put(flower, registerBlockWithoutItem(name,
                        props -> new PottedShitBlock(baseEntry::get, flower, poopProperties(0.1F)
                                .pushReaction(PushReaction.DESTROY)),
                        (loot, block) -> loot.add(block, LootTable.lootTable()
                                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                                        .add(EntryGroup.list(
                                                LootItem.lootTableItem(baseEntry.get())
                                                        .when(ExplosionCondition.survivesExplosion()),
                                                LootItem.lootTableItem(flower)
                                                        .when(ExplosionCondition.survivesExplosion())))))));
            }
            result.put(baseEntry, variants);
        }
        return result;
    }

    private static BlockEntry<FlushToiletBlock> registerFlushToilet(String name, DyeColor color) {
        return registerBlock(name, 88,
                props -> new FlushToiletBlock(props
                        .mapColor(color)
                        .strength(HARDEN, HARD_STRENGTH)
                        .requiresCorrectToolForDrops()
                        .noOcclusion()));
    }

    private static BlockBehaviour.Properties poopCakeProperties(BlockBehaviour.Properties properties) {
        return properties
                .forceSolidOn()
                .strength(0.5F)
                .sound(SoundType.WOOL)
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties poopProperties() {
        return poopProperties(POOP);
    }

    private static BlockBehaviour.Properties poopProperties(float strength) {
        return simpleProperties(MapColor.COLOR_BROWN, strength, SoundType.MUD);
    }

    private static BlockBehaviour.Properties hardenedProperties(MapColor color, SoundType sound) {
        return simpleProperties(color, HARDEN, sound)
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties logProperties(MapColor color, SoundType sound) {
        return simpleProperties(color, LOG, sound).instrument(NoteBlockInstrument.BASS);
    }

    private static BlockBehaviour.Properties primoPlankProperties() {
        return registeredProperties(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_ORANGE)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F, 3.0F)
                .sound(SoundType.NETHER_WOOD));
    }

    private static BlockBehaviour.Properties plantProperties(MapColor color, SoundType sound) {
        return registrationProperties()
                .mapColor(color)
                .instabreak()
                .sound(sound)
                .pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties toiletProperties(MapColor color, float strength, SoundType
            sound, NoteBlockInstrument instrument) {
        return registrationProperties()
                .mapColor(color)
                .instrument(instrument)
                .strength(strength, TOILET_RESISTANCE)
                .isRedstoneConductor(PoBlocks::always)
                .isSuffocating(PoBlocks::always)
                .sound(sound);
    }

    private static BlockBehaviour.Properties simpleProperties(MapColor color, float strength, SoundType sound) {
        return registrationProperties()
                .mapColor(color)
                .strength(strength)
                .sound(sound);
    }

    private static Map<Block, BlockEntry<PoopCandleCakeBlock>> registerPoopCandleCakes() {
        Map<Block, BlockEntry<PoopCandleCakeBlock>> candleCakes = new LinkedHashMap<>();
        Block[] POOP_CAKE_CANDLES = {
                Blocks.CANDLE,
                Blocks.WHITE_CANDLE,
                Blocks.ORANGE_CANDLE,
                Blocks.MAGENTA_CANDLE,
                Blocks.LIGHT_BLUE_CANDLE,
                Blocks.YELLOW_CANDLE,
                Blocks.LIME_CANDLE,
                Blocks.PINK_CANDLE,
                Blocks.GRAY_CANDLE,
                Blocks.LIGHT_GRAY_CANDLE,
                Blocks.CYAN_CANDLE,
                Blocks.PURPLE_CANDLE,
                Blocks.BLUE_CANDLE,
                Blocks.BROWN_CANDLE,
                Blocks.GREEN_CANDLE,
                Blocks.RED_CANDLE,
                Blocks.BLACK_CANDLE
        };
        for (Block candle : POOP_CAKE_CANDLES) {
            candleCakes.put(candle, registerPoopCandleCake(candle));
        }
        return Collections.unmodifiableMap(candleCakes);
    }

    private static Map<DyeColor, ColoredTile> registerColoredTiles() {
        List<DyeColor> colors = List.of(
                DyeColor.WHITE, DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK,
                DyeColor.BROWN, DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW,
                DyeColor.LIME, DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE,
                DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK);
        Map<DyeColor, ColoredTile> tiles = new EnumMap<>(DyeColor.class);
        for (DyeColor color : colors) {
            String name = color.getName() + "_tile_block";
            BlockEntry<Block> block = registerTileBlock(name, props -> new Block(hardenedProperties(color.getMapColor(), SoundType.STONE)));
            tiles.put(color, new ColoredTile(block, registerBlockFamily(name, block, DEFAULT_STACK_SIZE, Placement.TILES)));
        }
        return Collections.unmodifiableMap(tiles);
    }

    private static ColoredTile coloredTile(DyeColor color) {
        return Objects.requireNonNull(COLORED_TILES.get(color), "Missing colored tile for " + color.getName());
    }

    private static BlockEntry<PoopCandleCakeBlock> registerPoopCandleCake(Block candle) {
        if (!(candle instanceof CandleBlock)) {
            throw new IllegalArgumentException("Expected candle block: " + candle);
        }

        String candleName = BuiltInRegistries.BLOCK.getKey(candle).getPath();
        String name = candle == Blocks.CANDLE ? "poop_candle_cake" : candleName.replace("_candle", "_poop_candle_cake");

        return registerBlockWithoutItem(name,
                props -> new PoopCandleCakeBlock(candle, poopCakeProperties(props)
                        .lightLevel(state -> state.getValue(PoopCandleCakeBlock.LIT) ? 3 : 0)),
                (loot, block) -> loot.add(block, ReginthBlockLootTables.createCandleCakeDrops(candle)));
    }

    public static Map<Block, BlockEntry<PoopCandleCakeBlock>> getPoopCandleCakes() {
        return POOP_CANDLE_CAKES;
    }

    public static @Nullable BlockState getPoopCandleCake(CandleBlock candle) {
        BlockEntry<PoopCandleCakeBlock> candleCake = POOP_CANDLE_CAKES.get(candle);
        return candleCake == null ? null : candleCake.get().defaultBlockState();
    }

    private static boolean always(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    public static BlockEntry<ArcadeBlock> registerArcadeBlock(String name, DyeColor color) {
        BlockEntry<ArcadeBlock> entry = registerBlock(name, 64,
                props -> new ArcadeBlock(props.mapColor(color).strength(HARDEN, HARD_STRENGTH)
                        .sound(SoundType.NETHERITE_BLOCK)
                        .requiresCorrectToolForDrops()
                        .noOcclusion()),
                (loot, block) -> loot.add(block, loot.createDoorTable(block)));
        ARCADE_BLOCKS.add(entry);
        return entry;
    }

    public static List<BlockEntry<ArcadeBlock>> getArcadeBlocks() {
        return List.copyOf(ARCADE_BLOCKS);
    }

    public static void register() {
        var oldPort = PoopSky.loc("roundworm_connector");
        BuiltInRegistries.BLOCK.addAlias(oldPort, ANUS.getId());
        BuiltInRegistries.ITEM.addAlias(oldPort, ANUS.getId());
        BuiltInRegistries.BLOCK_ENTITY_TYPE.addAlias(oldPort, ANUS.getId());

        BuiltInRegistries.BLOCK.addAlias(
                PoopSky.loc("tile_block"),
                PoopSky.loc("cyan_tile_block")
        );
        BuiltInRegistries.BLOCK.addAlias(
                PoopSky.loc("tile_block_stairs"),
                PoopSky.loc("cyan_tile_block_stairs")
        );
        BuiltInRegistries.BLOCK.addAlias(
                PoopSky.loc("tile_block_slab"),
                PoopSky.loc("cyan_tile_block_slab")
        );
        BuiltInRegistries.BLOCK.addAlias(
                PoopSky.loc("tile_block_vertical_slab"),
                PoopSky.loc("cyan_tile_block_vertical_slab")
        );
        BuiltInRegistries.BLOCK.addAlias(
                PoopSky.loc("tile_block_wall"),
                PoopSky.loc("cyan_tile_block_wall")
        );
    }

    private static BlockBehaviour.Properties registeredProperties(BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = REGISTRATION_BLOCK_KEY.get();
        return key == null ? properties : properties.setId(key);
    }

    private static <T extends Block> T createBlock(
            String name,
            NonNullFunction<BlockBehaviour.Properties, T> factory,
            BlockBehaviour.Properties properties
    ) {
        REGISTRATION_PROPERTIES.set(properties);
        REGISTRATION_BLOCK_KEY.set(ResourceKey.create(Registries.BLOCK, PoopSky.loc(name)));
        try {
            return factory.apply(properties);
        } finally {
            REGISTRATION_PROPERTIES.remove();
            REGISTRATION_BLOCK_KEY.remove();
        }
    }

    public static final BlockEntry<ButtonBlock> GINKGO_BUTTON = registerDecoMaterialBlock("ginkgo_button", 64,
            props -> new ButtonBlock(BlockSetType.OAK, 30, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON))));

    public static final BlockEntry<PressurePlateBlock> GINKGO_PRESSURE_PLATE = registerDecoMaterialBlock("ginkgo_pressure_plate", 64,
            props -> new PressurePlateBlock(BlockSetType.OAK, registeredProperties(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE))));


    private static BlockBehaviour.Properties registrationProperties() {
        BlockBehaviour.Properties properties = REGISTRATION_PROPERTIES.get();
        return properties != null ? properties : BlockBehaviour.Properties.of();
    }


    private static <T extends Block> BlockEntry<T> registerFlatBlockItem(
            String name,
            int stackSize,
            NonNullFunction<BlockBehaviour.Properties, T> factory
    ) {
        return registerFlatBlockItem(name, stackSize, factory, ReginthBlockLootTables::dropSelf);
    }

    private static <T extends Block> BlockEntry<T> registerFlatBlockItem(
            String name,
            int stackSize,
            NonNullFunction<BlockBehaviour.Properties, T> factory,
            NonNullBiConsumer<ReginthBlockLootTables, T> loot
    ) {
        BlockEntry<T> entry = blockBuilder(name, properties -> createBlock(name, factory, properties))
                .loot(loot)
                .item((block, properties) -> new BlockItem(block, properties.stacksTo(stackSize)))
                .model(() -> (context, provider) -> provider.createWithExistingModel(
                        context.get(),
                        provider.modLoc("item/" + name)))
                .build()
                .register();
        PoCreativeItems.place(entry.getId(), PoCreativeItems.Placement.BUILDING_BLOCKS);
        return entry;
    }


    private static <T extends Block> BlockBuilder<T, Reginth> blockBuilder(
            String name, NonNullFunction<BlockBehaviour.Properties, T> factory) {
        // BlockStateGen generates the blockstates and models for these blocks together.
        return REGISTRATE.block(name, factory).blockstate(() -> (context, generator) -> {});
    }

}
