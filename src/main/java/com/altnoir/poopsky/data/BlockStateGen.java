package com.altnoir.poopsky.data;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.abysslib.reginth.providers.ReginthBlockstateProvider;
import com.altnoir.abysslib.reginth.util.entry.BlockEntry;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ChiliVines;
import com.altnoir.poopsky.content.block.PigstyPart;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.ToiletPortal;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.p.*;
import com.altnoir.poopsky.init.PoBlocks;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.BlockModel.GuiLight;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import java.util.function.Consumer;

public class BlockStateGen extends ReginthBlockstateProvider {
    public static final String PARTICLE = "particle";
    private final ExistingFileHelper resources;

    public BlockStateGen(PackOutput packOutput, ExistingFileHelper exFileHelper) {
        super(PoopSky.registrate(), packOutput, exFileHelper);
        this.resources = exFileHelper;
    }

    private static Vector3f portalPoint(Vector3f point, Direction x, Direction z) {
        return new Vector3f(8 + (point.x - 8) * x.getStepX() + (point.z - 8) * z.getStepX(),
                point.y, 8 + (point.x - 8) * x.getStepZ() + (point.z - 8) * z.getStepZ());
    }

    private void poopWoodSet() {
        ResourceLocation log = blockTexture(PoBlocks.POOP_LOG.get());

        logBlock(PoBlocks.POOP_LOG.get());
        axisBlock(PoBlocks.POOP_WOOD.get(), log, log);
        itemModels().withExistingParent(getItemPath(PoBlocks.POOP_LOG.get()), modLoc("block/poop_log_horizontal"));
        itemModels().withExistingParent(getItemPath(PoBlocks.POOP_WOOD.get()), modLoc("block/poop_wood_horizontal"));

        weightedLogBlock(
                PoBlocks.STRIPPED_POOP_LOG.get(),
                modLoc("block/stripped_poop_log"),
                modLoc("block/stripped_poop_log2"),
                modLoc("block/stripped_poop_log_top")
        );
        weightedAxisBlock(
                PoBlocks.STRIPPED_POOP_WOOD.get(),
                modLoc("block/stripped_poop_log"),
                modLoc("block/stripped_poop_log2")
        );
        itemModels().withExistingParent(getItemPath(PoBlocks.STRIPPED_POOP_LOG.get()), modLoc("block/stripped_poop_log_horizontal"));
        itemModels().withExistingParent(getItemPath(PoBlocks.STRIPPED_POOP_WOOD.get()), modLoc("block/stripped_poop_wood_horizontal"));
    }

    private void weightedLogBlock(Block block, ResourceLocation side, ResourceLocation side2, ResourceLocation end) {
        weightedLogBlock(block, side, side2, end, end);
    }

    private void weightedLogBlock(Block block, ResourceLocation side, ResourceLocation side2, ResourceLocation end, ResourceLocation end2) {
        String path = getBlockPath(block);
        ModelFile vertical = models().withExistingParent(path, mcLoc("block/cube_column"))
                .texture("side", side)
                .texture("end", end);
        ModelFile vertical2 = models().withExistingParent(path + "2", mcLoc("block/cube_column"))
                .texture("side", side2)
                .texture("end", end2);
        ModelFile horizontal = models().withExistingParent(path + "_horizontal", mcLoc("block/cube_column_horizontal"))
                .texture("side", side)
                .texture("end", end);
        ModelFile horizontal2 = models().withExistingParent(path + "_horizontal2", mcLoc("block/cube_column_horizontal"))
                .texture("side", side2)
                .texture("end", end2);

        getVariantBuilder(block)
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.Y)
                .addModels(
                        new ConfiguredModel(vertical, 0, 0, false, 4),
                        new ConfiguredModel(vertical2, 0, 0, false, 1)
                )
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.Z)
                .addModels(
                        new ConfiguredModel(horizontal, 90, 0, false, 4),
                        new ConfiguredModel(horizontal2, 90, 0, false, 1)
                )
                .partialState().with(RotatedPillarBlock.AXIS, Direction.Axis.X)
                .addModels(
                        new ConfiguredModel(horizontal, 90, 90, false, 4),
                        new ConfiguredModel(horizontal2, 90, 90, false, 1)
                );
    }

    private void weightedAxisBlock(Block block, ResourceLocation side, ResourceLocation side2) {
        weightedLogBlock(block, side, side2, side, side2);
    }

    private void poopDecoSet() {
        ResourceLocation texture = blockTexture(PoBlocks.POOP_BLOCK.get());

        uniformStairsBlock(PoBlocks.POOP_STAIRS.get(), texture);
        poopSlab(PoBlocks.POOP_SLAB.get(), texture);
        wallBlock(PoBlocks.POOP_WALL.get(), texture);
        buttonBlock(PoBlocks.POOP_BUTTON.get(), texture);
        pressurePlateBlock(PoBlocks.POOP_PRESSURE_PLATE.get(), texture);
        fenceBlock(PoBlocks.POOP_FENCE.get(), texture);
        fenceGateBlock(PoBlocks.POOP_FENCE_GATE.get(), texture);
        doorBlockWithRenderType(
                PoBlocks.POOP_DOOR.get(),
                ResourceLocation.parse(blockTexture(PoBlocks.POOP_DOOR.get()) + "_bottom"),
                ResourceLocation.parse(blockTexture(PoBlocks.POOP_DOOR.get()) + "_top"),
                "cutout"
        );
        trapdoorBlockWithRenderType(PoBlocks.POOP_TRAPDOOR.get(), blockTexture(PoBlocks.POOP_TRAPDOOR.get()), true, "cutout");

        simpleBlockItem(PoBlocks.POOP_STAIRS.get(), blockModel(PoBlocks.POOP_STAIRS.get()));
        simpleBlockItem(PoBlocks.POOP_SLAB.get(), blockModel(PoBlocks.POOP_SLAB.get()));
        wallItemModel(PoBlocks.POOP_WALL.get(), PoBlocks.POOP_BLOCK.get());
        simpleBlockItem(PoBlocks.POOP_PRESSURE_PLATE.get(), blockModel(PoBlocks.POOP_PRESSURE_PLATE.get()));
        simpleBlockItem(PoBlocks.POOP_FENCE_GATE.get(), blockModel(PoBlocks.POOP_FENCE_GATE.get()));
        simpleBlockItem(PoBlocks.POOP_BUTTON.get(), models().withExistingParent("poop_button_inventory", mcLoc("block/button_inventory"))
                .texture("texture", texture));
        simpleBlockItem(PoBlocks.POOP_FENCE.get(), models().withExistingParent("poop_fence_inventory", mcLoc("block/fence_inventory"))
                .texture("texture", texture));
        generatedItem(PoBlocks.POOP_DOOR.get(), "item");
        simpleBlockItem(PoBlocks.POOP_TRAPDOOR.get(), blockModel(PoBlocks.POOP_TRAPDOOR.get(), "_bottom"));
    }

    private void poopSlab(Block slabBlock, ResourceLocation base) {
        ResourceLocation maggots = modLoc("block/poop_block_maggots");
        ResourceLocation liquids = modLoc("block/poop_block_liquids");

        ModelFile bottom = uniformModel("poop_slab", "slab", base);
        ModelFile top = uniformModel("poop_slab_top", "slab_top", base);
        ModelFile doubleModel = models().withExistingParent("poop_slab_double", mcLoc("block/cube_column"))
                .texture("end", base)
                .texture("side", base);
        ModelFile bottomMaggots = uniformModel("poop_slab_maggots", "slab", maggots);
        ModelFile topMaggots = uniformModel("poop_slab_top_maggots", "slab_top", maggots);
        ModelFile doubleMaggots = models().withExistingParent("poop_slab_double_maggots", mcLoc("block/cube_column"))
                .texture("end", maggots)
                .texture("side", maggots);
        ModelFile bottomLiquids = uniformModel("poop_slab_liquids", "slab", base).texture("top", liquids);
        ModelFile topLiquids = uniformModel("poop_slab_top_liquids", "slab_top", base).texture("top", liquids);
        ModelFile doubleLiquids = models().withExistingParent("poop_slab_double_liquids", modLoc("block/poop_block3"));

        getVariantBuilder(slabBlock)
                .partialState().with(SlabBlock.TYPE, SlabType.BOTTOM)
                .addModels(
                        new ConfiguredModel(bottom, 0, 0, false, 9),
                        new ConfiguredModel(bottomMaggots, 0, 0, false, 1),
                        new ConfiguredModel(bottomLiquids, 0, 0, false, 2)
                )
                .partialState().with(SlabBlock.TYPE, SlabType.TOP)
                .addModels(
                        new ConfiguredModel(top, 0, 0, false, 9),
                        new ConfiguredModel(topMaggots, 0, 0, false, 1),
                        new ConfiguredModel(topLiquids, 0, 0, false, 2)
                )
                .partialState().with(SlabBlock.TYPE, SlabType.DOUBLE)
                .addModels(
                        new ConfiguredModel(doubleModel, 0, 0, false, 9),
                        new ConfiguredModel(doubleMaggots, 0, 0, false, 1),
                        new ConfiguredModel(doubleLiquids, 0, 0, false, 2)
                );
    }

    private void roundwormVines() {
        Block head = PoBlocks.ROUNDWORM_VINES.get();
        ModelFile headModel = models().cross("roundworm_vines", blockTexture(head)).renderType("cutout");
        ModelFile headModelM = models().cross("roundworm_vines_m", modLoc("block/roundworm_vines_m")).renderType("cutout");
        simpleBlock(head, new ConfiguredModel(headModel), new ConfiguredModel(headModelM));

        Block plant = PoBlocks.ROUNDWORM_VINES_PLANT.get();
        ModelFile plantModel = models().cross("roundworm_vines_plant", blockTexture(plant)).renderType("cutout");
        ModelFile seedsModel = models().cross("roundworm_vines_plant_seeds", modLoc("block/roundworm_vines_plant_seeds")).renderType("cutout");
        getVariantBuilder(plant)
                .partialState().with(RoundwormVinesPlantBlock.SEEDS, false)
                .modelForState().modelFile(plantModel).addModel()
                .partialState().with(RoundwormVinesPlantBlock.SEEDS, true)
                .modelForState().modelFile(seedsModel).addModel();
    }

    protected void makeCropBlock(CropBlock cropBlock, String model, String texture) {
        getVariantBuilder(cropBlock).forAllStates(state -> new ConfiguredModel[]{
                new ConfiguredModel(models().crop(model + state.getValue(CropBlock.AGE),
                        PoopSky.loc("block/" + texture + state.getValue(CropBlock.AGE))).renderType("cutout"))
        });
    }

    private void maggotsChunkLoader() {
        Block block = PoBlocks.MAGGOTS_CHUNK_LOADER.get();
        ModelFile model = models().getExistingFile(modLoc("block/" + getBlockPath(block)));
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder().modelFile(model).build());
        simpleBlockItem(block, model);
    }

    private void poopBlock() {
        models().cubeAll("poop_block1", modLoc("block/poop_block"));
        models().cubeAll("poop_block2", modLoc("block/poop_block_maggots")).texture(PARTICLE, modLoc("block/poop_block"));
        models().withExistingParent("poop_block3", mcLoc("block/block"))
                .texture("side", modLoc("block/poop_block"))
                .texture("up", modLoc("block/poop_block_liquids"))
                .texture(PARTICLE, modLoc("block/poop_block"))
                .element().from(0, 0, 0).to(16, 16, 16)
                .allFaces((face, faceBuilder) -> faceBuilder
                        .texture("#side")
                        .uvs(0, 0, 16, 16)
                        .cullface(face))
                .face(Direction.UP).texture("#up").end();

        getVariantBuilder(PoBlocks.POOP_BLOCK.get())
                .partialState().addModels(
                        new ConfiguredModel(models().getExistingFile(modLoc("block/poop_block1")), 0, 0, false, 9),
                        new ConfiguredModel(models().getExistingFile(modLoc("block/poop_block2")), 0, 0, false, 1),
                        new ConfiguredModel(models().getExistingFile(modLoc("block/poop_block3")), 0, 0, false, 2)
                );
        verticalSlabBlock(PoBlocks.POOP_VERTICAL_SLAB.get(), blockTexture(PoBlocks.POOP_BLOCK.get()));
        simpleBlockItem(PoBlocks.POOP_BLOCK.get(), models().getExistingFile(modLoc("block/poop_block1")));
    }

    private void poopPiece() {
        for (int layers = 1; layers < 8; layers++) {
            int height = layers * 2;
            String modelName = "poop_height" + height;

            models().withExistingParent(modelName, mcLoc("block/thin_block"))
                    .texture("texture", modLoc("block/poop_block"))
                    .texture(PARTICLE, modLoc("block/poop_block"))
                    .element().from(0, 0, 0).to(16, height, 16)
                    .allFaces((face, faceBuilder) -> {
                        faceBuilder.texture("#texture");
                        if (face != Direction.UP) faceBuilder.cullface(face);
                    });
        }
        getVariantBuilder(PoBlocks.POOP_PIECE.get())
                .forAllStates(state -> {
                    int layers = state.getValue(PoopPieceBlock.LAYERS);
                    if (layers == 8) {
                        return ConfiguredModel.builder()
                                .modelFile(models().getExistingFile(modLoc("block/poop_block1")))
                                .build();
                    }
                    String modelName = "poop_height" + (layers * 2);
                    return ConfiguredModel.builder()
                            .modelFile(models().getExistingFile(modLoc("block/" + modelName)))
                            .build();
                });
        simpleBlockItem(PoBlocks.POOP_PIECE.get(), models().getExistingFile(modLoc("block/poop_height2")));
    }

    private void poolimeMaggotsBlock() {
        ModelFile model = models().withExistingParent(getBlockPath(PoBlocks.POOLIME_MAGGOTS_BLOCK.get()), mcLoc("block/cube"))
                .texture("south", modLoc("block/poop_block"))
                .texture("west", modLoc("block/poop_block"))
                .texture("north", modLoc("block/poop_block"))
                .texture("east", modLoc("block/poop_block"))
                .texture("down", modLoc("block/poop_block"))
                .texture("up", modLoc("block/" + getBlockPath(PoBlocks.POOLIME_MAGGOTS_BLOCK.get())))
                .texture(PARTICLE, modLoc("block/poop_block"));
        simpleBlockWithItem(PoBlocks.POOLIME_MAGGOTS_BLOCK.get(), model);
    }

    private void poopFarmland() {
        String path = getBlockPath(PoBlocks.POOP_FARMLAND.get());
        ModelFile defaultModel = models().withExistingParent(path, mcLoc("block/template_farmland"))
                .texture("dirt", modLoc("block/poop_block"))
                .texture("top", modLoc("block/" + path));
        ModelFile enrichedModel = models().withExistingParent(path + "_enriched", mcLoc("block/template_farmland"))
                .texture("dirt", modLoc("block/poop_block"))
                .texture("top", modLoc("block/" + path + "_enriched"));
        ModelFile leakModel = models().withExistingParent(path + "_leak", mcLoc("block/template_farmland"))
                .texture("dirt", modLoc("block/poop_block"))
                .texture("top", modLoc("block/" + path + "_leak"));
        ModelFile enrichedLeakModel = models().withExistingParent(path + "_enriched_leak", mcLoc("block/template_farmland"))
                .texture("dirt", modLoc("block/poop_block"))
                .texture("top", modLoc("block/" + path + "_enriched_leak"));

        getVariantBuilder(PoBlocks.POOP_FARMLAND.get())
                .partialState().with(PoopFarmlandBlock.MODE, PoopFarmlandBlock.FarmMode.DEFAULT).addModels(new ConfiguredModel(defaultModel))
                .partialState().with(PoopFarmlandBlock.MODE, PoopFarmlandBlock.FarmMode.ENRICHED).addModels(new ConfiguredModel(enrichedModel))
                .partialState().with(PoopFarmlandBlock.MODE, PoopFarmlandBlock.FarmMode.LEAK).addModels(new ConfiguredModel(leakModel))
                .partialState().with(PoopFarmlandBlock.MODE, PoopFarmlandBlock.FarmMode.ENRICHED_LEAK).addModels(new ConfiguredModel(enrichedLeakModel));

        simpleBlockItem(PoBlocks.POOP_FARMLAND.get(), defaultModel);
    }

    private void poopCraftingTable() {
        String path = getBlockPath(PoBlocks.POOP_CRAFTING_TABLE.get());
        ModelFile model = models().slab(path,
                modLoc("block/poop_crafting_table_side"),
                modLoc("block/poop_block"),
                modLoc("block/poop_crafting_table_top")
        );
        simpleBlockWithItem(PoBlocks.POOP_CRAFTING_TABLE.get(), model);
    }

    private void registerPoopCake() {
        ResourceLocation bottom = modLoc("block/poop_cake_bottom");
        ResourceLocation top = modLoc("block/poop_cake_top");
        ResourceLocation side = modLoc("block/poop_cake_side");
        ResourceLocation inside = modLoc("block/poop_cake_inner");

        ModelFile[] cakeModels = new ModelFile[7];
        cakeModels[0] = cakeModel("poop_cake", "cake", bottom, top, side, null);
        for (int bites = 1; bites <= 6; bites++) {
            cakeModels[bites] = cakeModel("poop_cake_slice" + bites, "cake_slice" + bites, bottom, top, side, inside);
        }

        getVariantBuilder(PoBlocks.POOP_CAKE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(cakeModels[state.getValue(CakeBlock.BITES)])
                .build());

        PoBlocks.getPoopCandleCakes().forEach((candle, candleCake) -> {
            String candleCakePath = getBlockPath(candleCake.get());
            String candlePath = getBlockPath(candle);
            var unlitModel = candleCakeModel(candleCakePath, candlePath);
            var litModel = candleCakeModel(candleCakePath + "_lit", candlePath + "_lit");

            getVariantBuilder(candleCake.get())
                    .partialState().with(PoopCandleCakeBlock.LIT, false).addModels(new ConfiguredModel(unlitModel))
                    .partialState().with(PoopCandleCakeBlock.LIT, true).addModels(new ConfiguredModel(litModel));
        });
    }

    private ModelFile cakeModel(String name, String parent, ResourceLocation bottom, ResourceLocation top, ResourceLocation side, ResourceLocation inside) {
        var model = models().withExistingParent(name, mcLoc("block/" + parent))
                .texture(PARTICLE, side)
                .texture("bottom", bottom)
                .texture("top", top)
                .texture("side", side);
        if (inside != null) {
            model.texture("inside", inside);
        }
        return model;
    }

    private ModelFile candleCakeModel(String name, String candleTexture) {
        return models().withExistingParent(name, modLoc("block/poop_candle_cake_template"))
                .texture("candle", mcLoc("block/" + candleTexture));
    }

    private void randomBlockWithItem(Block block, int... weight) {
        var blockPath = getBlockPath(block);
        int layers = weight.length;
        ConfiguredModel[] configuredModels = new ConfiguredModel[layers];

        for (int i = 0; i < layers; i++) {
            String modelName = blockPath + (i);
            String textureName = i == 0 ? blockPath : modelName;
            models().cubeAll(modelName, modLoc("block/" + textureName));
            configuredModels[i] = new ConfiguredModel(
                    models().getExistingFile(modLoc("block/" + modelName)), 0, 0, false, weight[i]);
        }

        simpleBlock(block, configuredModels);
        simpleBlockItem(block, models().getExistingFile(modLoc("block/" + blockPath + "0")));
    }

    private void fluidBlockWithItem(Block block) {
        var blockModel = models()
                .withExistingParent(getBlockPath(block), mcLoc("block/block"))
                .texture("particle", modLoc("block/" + getBlockPath(block)))
                .texture("still", modLoc("block/" + getBlockPath(block)))
                .texture("flow", modLoc("block/" + getBlockPath(block)))
                .renderType("translucent");

        simpleBlock(block, blockModel);

        itemModels().withExistingParent(getBlockPath(block), mcLoc("item/generated"))
                .texture("layer0", modLoc("block/" + getBlockPath(block)));
    }

    private void blockWithTranslucentRenderType(Block block) {
        var model = models().cubeAll(
                getBlockPath(block), modLoc("block/" + getBlockPath(block))
        ).renderType("translucent");

        simpleBlockWithItem(block, model);
    }

    private void ginkgoWoodSet() {
        registerWoodSet(new WoodSetData(
                PoBlocks.GINKGO_LOG.get(),
                PoBlocks.STRIPPED_GINKGO_LOG.get(),
                PoBlocks.GINKGO_WOOD.get(),
                PoBlocks.STRIPPED_GINKGO_WOOD.get(),
                PoBlocks.GINKGO_PLANKS.get(),
                PoBlocks.GINKGO_STAIRS.get(),
                PoBlocks.GINKGO_SLAB.get(),
                PoBlocks.GINKGO_VERTICAL_SLAB.get(),
                PoBlocks.GINKGO_BUTTON.get(),
                PoBlocks.GINKGO_PRESSURE_PLATE.get(),
                PoBlocks.GINKGO_FENCE.get(),
                PoBlocks.GINKGO_FENCE_GATE.get(),
                PoBlocks.GINKGO_DOOR.get(),
                PoBlocks.GINKGO_TRAPDOOR.get(),
                PoBlocks.GINKGO_LEAVES.get(),
                PoBlocks.GINKGO_SAPLING.get(),
                PoBlocks.POTTED_GINKGO_SAPLING.get()
        ), this::saplingBlock);
    }

    private void primoFunguset() {
        registerWoodSet(new WoodSetData(
                PoBlocks.PRIMO_STEM.get(),
                PoBlocks.STRIPPED_PRIMO_STEM.get(),
                PoBlocks.PRIMO_HYPHAE.get(),
                PoBlocks.STRIPPED_PRIMO_HYPHAE.get(),
                PoBlocks.PRIMO_PLANKS.get(),
                PoBlocks.PRIMO_STAIRS.get(),
                PoBlocks.PRIMO_SLAB.get(),
                PoBlocks.PRIMO_VERTICAL_SLAB.get(),
                PoBlocks.PRIMO_BUTTON.get(),
                PoBlocks.PRIMO_PRESSURE_PLATE.get(),
                PoBlocks.PRIMO_FENCE.get(),
                PoBlocks.PRIMO_FENCE_GATE.get(),
                PoBlocks.PRIMO_DOOR.get(),
                PoBlocks.PRIMO_TRAPDOOR.get(),
                PoBlocks.PRIMO_CAP.get(),
                PoBlocks.PRIMO_FUNGUS.get(),
                null
        ), this::primoFungusModel);

        blockWithTranslucentRenderType(PoBlocks.GLOW_PRIMO_CAP.get());
        glowPrimoFungusModel(PoBlocks.GLOW_PRIMO_FUNGUS.get(), PoBlocks.GLOW_PRIMO_CAP.get());
    }

    private void registerWoodSet(WoodSetData set, Consumer<SaplingBlock> plantGenerator) {
        logBlock(set.log());
        logBlock(set.strippedLog());
        axisBlock(set.wood(), blockTexture(set.log()), blockTexture(set.log()));
        axisBlock(set.strippedWood(), blockTexture(set.strippedLog()), blockTexture(set.strippedLog()));
        simpleBlockItems(set.log(), set.strippedLog(), set.wood(), set.strippedWood());

        ResourceLocation planks = blockTexture(set.planks());
        blockWithItem(set.planks());
        uniformStairsBlock(set.stairs(), planks);
        uniformSlabBlock(set.slab(), planks, planks);
        verticalSlabBlock(set.verticalSlab(), planks);
        buttonBlock(set.button(), planks);
        pressurePlateBlock(set.pressurePlate(), planks);
        fenceBlock(set.fence(), planks);
        fenceGateBlock(set.fenceGate(), planks);
        doorBlockWithRenderType(set.door(), ResourceLocation.parse(blockTexture(set.door()) + "_bottom"), ResourceLocation.parse(blockTexture(set.door()) + "_top"), "cutout");
        trapdoorBlockWithRenderType(set.trapdoor(), blockTexture(set.trapdoor()), true, "cutout");
        blockWithItem(set.extraBlock());
        plantGenerator.accept(set.plant());
        if (set.pottedPlant() != null) {
            pottedPlantBlock(set.pottedPlant(), set.plant());
        }

        simpleBlockItems(set.stairs(), set.slab(), set.pressurePlate(), set.fenceGate());
        ModelFile buttonInventory = models().withExistingParent(getBlockPath(set.button()) + "_inventory", mcLoc("block/button_inventory"))
                .texture("texture", planks);
        simpleBlockItem(set.button(), buttonInventory);
        simpleBlockItem(set.fence(), models().withExistingParent(getBlockPath(set.fence()) + "_inventory", mcLoc("block/fence_inventory"))
                .texture("texture", planks));
        generatedItem(set.door(), "item");
        simpleBlockItem(set.trapdoor(), blockModel(set.trapdoor(), "_bottom"));
    }

    private void primoFungusModel(SaplingBlock fungus) {
        ModelFile model = models()
                .withExistingParent(getBlockPath(fungus), modLoc("block/mushroom"))
                .texture("all", modLoc("block/mushroom/" + getBlockPath(fungus)))
                .texture(PARTICLE, modLoc("block/" + getBlockPath(PoBlocks.PRIMO_PLANKS.get())));
        simpleBlock(fungus, model);
        generatedItem(fungus, "item");
    }

    private void glowPrimoFungusModel(SaplingBlock fungus, Block block) {
        String path = getBlockPath(fungus);
        ResourceLocation texture = modLoc("block/mushroom/" + path);
        ResourceLocation particle = modLoc("block/" + getBlockPath(block));

        ModelFile bottom = models().withExistingParent(path + "_bottom", mcLoc("block/block"))
                .texture("all", texture)
                .texture(PARTICLE, particle)
                .element()
                .from(5, 0, 5).to(11, 8, 11)
                .face(Direction.NORTH).uvs(6, 9, 9, 13).texture("#all").end()
                .face(Direction.EAST).uvs(6, 9, 9, 13).texture("#all").end()
                .face(Direction.SOUTH).uvs(6, 9, 9, 13).texture("#all").end()
                .face(Direction.WEST).uvs(6, 9, 9, 13).texture("#all").end()
                .face(Direction.UP).uvs(6, 6, 9, 9).texture("#all").end()
                .face(Direction.DOWN).uvs(9, 6, 6, 9).texture("#all").end()
                .end();

        ModelFile top = models().withExistingParent(path + "_top", mcLoc("block/block"))
                .texture("all", texture)
                .texture(PARTICLE, particle)
                .renderType("translucent")
                .element()
                .from(2, 8, 2).to(14, 14, 14)
                .face(Direction.NORTH).uvs(6, 0, 12, 3).texture("#all").end()
                .face(Direction.EAST).uvs(6, 3, 12, 6).texture("#all").end()
                .face(Direction.SOUTH).uvs(6, 0, 12, 3).texture("#all").end()
                .face(Direction.WEST).uvs(6, 3, 12, 6).texture("#all").end()
                .face(Direction.UP).uvs(6, 6, 0, 0).texture("#all").end()
                .face(Direction.DOWN).uvs(6, 6, 0, 12).texture("#all").end()
                .end();

        getMultipartBuilder(fungus)
                .part().modelFile(bottom).addModel().end()
                .part().modelFile(top).addModel().end();
        generatedItem(fungus, "item");
    }

    private static void platePart(BlockModelBuilder plate, int x, int y, int z, int x2, int z2) {
        // The 32px atlas uses 14px for the base, 14px for the rim and rows 14-15 for the sides.
        // Model UVs use 16 units, so each texture pixel spans half a unit.
        var part = plate.element().from(x, y, z).to(x2, y + 1, z2);
        float u = (x - 1) * 0.5F;
        float v = (z - 1) * 0.5F;
        float width = (x2 - x) * 0.5F;
        float depth = (z2 - z) * 0.5F;
        float top = y == 0 ? u : 7 + u;
        part.face(Direction.UP).texture("#plate").uvs(top, v, top + width, v + depth).end();
        if (y == 0) part.face(Direction.DOWN).texture("#plate").uvs(0, 0, 7, 7).end();

        float side = 7.5F - y * 0.5F;
        part.face(Direction.NORTH).texture("#plate").uvs(7 - u - width, side, 7 - u, side + 0.5F).end();
        part.face(Direction.SOUTH).texture("#plate").uvs(u, side, u + width, side + 0.5F).end();
        part.face(Direction.WEST).texture("#plate").uvs(v, side, v + depth, side + 0.5F).end();
        part.face(Direction.EAST).texture("#plate").uvs(7 - v - depth, side, 7 - v, side + 0.5F).end();
        part.end();
    }

    private BlockModelBuilder uniformModel(String name, String shape, ResourceLocation texture) {
        return models().withExistingParent(name, modLoc("block/" + shape + "_template"))
                .texture("texture", texture);
    }

    private void uniformStairsBlock(StairBlock block, ResourceLocation texture) {
        String path = getBlockPath(block);
        stairsBlock(block,
                uniformModel(path, "stairs", texture),
                uniformModel(path + "_inner", "inner_stairs", texture),
                uniformModel(path + "_outer", "outer_stairs", texture));
    }

    private void uniformSlabBlock(SlabBlock block, ResourceLocation doubleSlab, ResourceLocation texture) {
        String path = getBlockPath(block);
        slabBlock(block,
                uniformModel(path, "slab", texture),
                uniformModel(path + "_top", "slab_top", texture),
                new ModelFile.UncheckedModelFile(doubleSlab));
    }

    private void verticalSlabBlock(VerticalSlabBlock block, ResourceLocation texture) {
        String path = getBlockPath(block);
        ModelFile model = models().withExistingParent(path, modLoc("block/vertical_slab_template"))
                .texture("texture", texture);
        ModelFile doubleModel = models().cubeAll(path + "_double", texture);

        getVariantBuilder(block).forAllStates(state -> {
            boolean isDouble = state.getValue(VerticalSlabBlock.DOUBLE);
            return ConfiguredModel.builder()
                    .modelFile(isDouble ? doubleModel : model)
                    .rotationY(isDouble ? 0 : horizontalRotation(state.getValue(VerticalSlabBlock.FACING)))
                    .uvLock(true)
                    .build();
        });

        itemModels().getBuilder(getItemPath(block))
                .parent(new ModelFile.UncheckedModelFile(modLoc("block/vertical_slab_item_template")))
                .texture("texture", texture);
    }

    private void saplingBlock(SaplingBlock block) {
        String path = getBlockPath(block);
        ModelFile model = models().cross(path, blockTexture(block)).renderType("cutout");
        simpleBlock(block, model);
        generatedItem(block);
    }

    private void pottedPlantBlock(FlowerPotBlock pottedPlant, Block plant) {
        simpleBlock(pottedPlant, models()
                .withExistingParent(getBlockPath(pottedPlant), mcLoc("block/flower_pot_cross"))
                .texture("plant", blockTexture(plant))
                .renderType("cutout"));
    }

    private void clusterBlock(Block block) {
        ModelFile model = models().withExistingParent(getBlockPath(block), mcLoc("block/cross")).renderType("cutout")
                .texture("cross", modLoc("block/" + getBlockPath(block)));
        getVariantBuilder(block)
                .partialState().with(BlockStateProperties.FACING, Direction.DOWN)
                .modelForState().modelFile(model).rotationX(180).addModel()
                .partialState().with(BlockStateProperties.FACING, Direction.UP)
                .modelForState().modelFile(model).addModel()
                .partialState().with(BlockStateProperties.FACING, Direction.NORTH)
                .modelForState().modelFile(model).rotationX(90).addModel()
                .partialState().with(BlockStateProperties.FACING, Direction.SOUTH)
                .modelForState().modelFile(model).rotationX(90).rotationY(180).addModel()
                .partialState().with(BlockStateProperties.FACING, Direction.WEST)
                .modelForState().modelFile(model).rotationX(90).rotationY(270).addModel()
                .partialState().with(BlockStateProperties.FACING, Direction.EAST)
                .modelForState().modelFile(model).rotationX(90).rotationY(90).addModel();
        generatedItem(block);
    }

    private void cubeBottomTop(Block block) {
        cubeBottomTop(block, getBlockPath(block) + "_top", getBlockPath(block) + "_side", getBlockPath(block) + "_bottom");
    }

    private void cubeBottomTop(Block block, Block topBottom) {
        cubeBottomTop(block, getBlockPath(topBottom), getBlockPath(block) + "_side", getBlockPath(topBottom));
    }

    private void cubeBottomTop(Block block, String top, String side, String bottom) {
        var model = models().withExistingParent(getBlockPath(block), mcLoc("block/cube_bottom_top"))
                .texture("top", modLoc("block/" + top))
                .texture("side", modLoc("block/" + side))
                .texture("bottom", modLoc("block/" + bottom));

        simpleBlockWithItem(block, model);
    }

    private void cubeBottomTopFace(Block block) {
        var model = models().withExistingParent(getBlockPath(block), mcLoc("block/cube_bottom_top"))
                .texture("top", modLoc("block/" + getBlockPath(block) + "_top"))
                .texture("side", modLoc("block/" + getBlockPath(block) + "_side"))
                .texture("bottom", modLoc("block/" + getBlockPath(block) + "_bottom"));

        getVariantBuilder(block).forAllStates(state -> {
            var facing = state.getValue(BlockStateProperties.FACING);
            int xRot = switch (facing) {
                case DOWN -> 180;
                case UP -> 0;
                default -> 90;
            };
            int yRot = horizontalRotation(facing);
            return ConfiguredModel.builder().modelFile(model).rotationX(xRot).rotationY(yRot).build();
        });

        simpleBlockItem(block, model);
    }

    private void orientable(Block block) {
        String path = getBlockPath(block);
        String texture = "block/" + path;

        var horizontal = models()
                .withExistingParent(path, mcLoc("block/orientable"))
                .texture("top", modLoc(texture + "_top"))
                .texture("side", modLoc(texture + "_side"))
                .texture("front", modLoc(texture + "_front"))
                .texture(PARTICLE, modLoc(texture + "_side"));

        var vertical = models()
                .withExistingParent(path + "_vertical", mcLoc("block/orientable_vertical"))
                .texture("side", modLoc(texture + "_top"))
                .texture("front", modLoc(texture + "_front_vertical"))
                .texture(PARTICLE, modLoc(texture + "_side"));

        getVariantBuilder(block).forAllStates(state -> {
            Direction facing = state.getValue(BlockStateProperties.FACING);

            return ConfiguredModel.builder()
                    .modelFile(facing.getAxis().isVertical() ? vertical : horizontal)
                    .rotationX(facing == Direction.DOWN ? 180 : 0)
                    .rotationY(horizontalRotation(facing))
                    .build();
        });

        simpleBlockItem(block, horizontal);
    }

    private void rotationYblockWithItem(Block block) {
        var model = createBlockModel(block);

        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(model).rotationY(0).nextModel()
                .modelFile(model).rotationY(90).nextModel()
                .modelFile(model).rotationY(180).nextModel()
                .modelFile(model).rotationY(270).build());
        simpleBlockItem(block, model);
    }

    private void multifaceBlock(Block block) {
        String path = getBlockPath(block);
        ResourceLocation texture = modLoc("block/" + path);
        ModelFile model = models().getBuilder(path).renderType("cutout")
                .ao(false)
                .texture(PARTICLE, texture)
                .texture("multiface", texture)
                .element()
                .from(0, 0, 0.1F).to(16, 16, 0.1F)
                .face(Direction.NORTH).uvs(16, 0, 0, 16).texture("#multiface").end()
                .face(Direction.SOUTH).uvs(0, 0, 16, 16).texture("#multiface").end()
                .end();

        var builder = getMultipartBuilder(block);
        for (MultifaceFace face : MULTIFACE_FACES) {
            builder.part()
                    .modelFile(model)
                    .rotationX(face.rotationX())
                    .rotationY(face.rotationY())
                    .uvLock(face.rotationX() != 0 || face.rotationY() != 0)
                    .addModel()
                    .condition(face.property(), true)
                    .end();

            var noFacePart = builder.part()
                    .modelFile(model)
                    .rotationX(face.rotationX())
                    .rotationY(face.rotationY())
                    .uvLock(face.rotationX() != 0 || face.rotationY() != 0)
                    .addModel();
            MULTIFACE_FACES.forEach(entry -> noFacePart.condition(entry.property(), false));
            noFacePart.end();
        }

        generatedItem(block);
    }

    private void flowerbedModels(Block block) {
        String blockPath = getBlockPath(block);
        ModelFile[] flowerbedModels = new ModelFile[4];
        for (int i = 1; i <= 4; i++) {
            flowerbedModels[i - 1] = models().withExistingParent(blockPath + "_" + i, mcLoc("block/flowerbed_" + i))
                    .renderType("cutout")
                    .texture("flowerbed", modLoc("block/" + blockPath))
                    .texture("stem", modLoc("block/" + blockPath + "_stem"));
        }

        var builder = getMultipartBuilder(block);
        for (int amount = 1; amount <= 4; amount++) {
            List<Integer> amounts = new ArrayList<>();
            for (int i = amount; i <= 4; i++) {
                amounts.add(i);
            }

            for (Direction facing : Direction.Plane.HORIZONTAL) {
                builder.part()
                        .modelFile(flowerbedModels[amount - 1])
                        .rotationY(horizontalRotation(facing))
                        .addModel()
                        .condition(BlockStateProperties.FLOWER_AMOUNT, amounts.toArray(Integer[]::new))
                        .condition(BlockStateProperties.HORIZONTAL_FACING, facing)
                        .end();
            }
        }

        generatedItem(block, "item");
    }

    private void gachaMachine(Block block) {
        String path = getBlockPath(block);
        ModelFile base = models().getExistingFile(modLoc("block/" + path));
        ModelFile left = models().getExistingFile(modLoc("block/" + path + "_l"));
        ModelFile center = models().getExistingFile(modLoc("block/" + path + "_c"));
        ModelFile right = models().getExistingFile(modLoc("block/" + path + "_r"));

        getVariantBuilder(block).forAllStates(state -> {
            ModelFile model = switch (state.getValue(GachaBlock.STEP)) {
                case 1, 5 -> left;
                case 2, 6 -> center;
                case 3, 7 -> right;
                default -> base;
            };
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(horizontalRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)))
                    .build();
        });

        simpleBlockItem(block, base);
    }

    private void chiliVines(Block block) {
        ModelFile chiliVinesPlantModel = models().withExistingParent(getBlockPath(block), mcLoc("block/cross"))
                .texture("cross", modLoc("block/" + getBlockPath(block))).renderType("cutout");
        ModelFile chiliVinesPlantChiliModel = models().withExistingParent(getBlockPath(block) + "_chili", mcLoc("block/cross"))
                .texture("cross", modLoc("block/" + getBlockPath(block) + "_chili")).renderType("cutout");

        getVariantBuilder(block)
                .partialState().with(ChiliVines.CHILI, false)
                .modelForState().modelFile(chiliVinesPlantModel).addModel()
                .partialState().with(ChiliVines.CHILI, true)
                .modelForState().modelFile(chiliVinesPlantChiliModel).addModel();
    }

    private void foliumSennae(Block block) {
        ModelFile model = models().withExistingParent(getBlockPath(block), mcLoc("block/cross"))
                .texture("cross", modLoc("block/" + getBlockPath(block))).renderType("cutout");

        simpleBlock(block, model);
    }

    private void registerToilet(BlockEntry<? extends Block> block, ToiletType.Category category, boolean hasLava) {
        Map<ToiletType, ResourceLocation> textures = new LinkedHashMap<>();
        for (ToiletType type : ToiletType.getByCategory(category).values()) {
            textures.put(type, toiletTexture(type));
        }
        registerVariantToilet(block.get(), textures, hasLava);
    }

    @Override
    protected void registerStatesAndModels() {
        var port = models().withExistingParent("anus", mcLoc("block/block"))
                .texture("skin", modLoc("block/anus"))
                .texture(PARTICLE, "#skin")
                .element().from(4, 0, 4).to(12, AnusBlock.DEPTH, 12)
                .allFaces((direction, face) -> face.texture("#skin"))
                .end();
        directionalBlock(PoBlocks.ANUS.get(), port);
        itemModels().withExistingParent(getItemPath(PoBlocks.ANUS.get()), port.getLocation())
                .transforms()
                .transform(ItemDisplayContext.GUI)
                .rotation(50, 225, 0)
                .translation(0, 5, 0)
                .scale(1.25F)
                .end()
                .end();
        regenerationChamber();
        simpleBlock(PoBlocks.BLACK_HOLE.get(), models().getBuilder("black_hole").texture("particle", modLoc("item/black_hole")));
        poopBlock();
        poopWoodSet();
        poopDecoSet();
        poopPiece();
        poopFarmland();
        poopCraftingTable();
        poolimeMaggotsBlock();
        registerPoopCake();
        blockWithTranslucentRenderType(PoBlocks.POOLIME_BLOCK.get());
        cubeBottomTop(PoBlocks.FILTHY_SEEDBED.get());
        PoBlocks.SIMPLE_MODEL_FAMILIES.forEach(this::blockFamily);
        blockWithItem(PoBlocks.CRACKED_POOP_BRICKS.get());
        blockWithItem(PoBlocks.POOP_SAND.get());
        blockWithItem(PoBlocks.DRIED_CHILI_POOP_BLOCK.get());
        blockWithItem(PoBlocks.DRIED_GOLDEN_POOP_BLOCK.get());

        randomBlockWithItem(PoBlocks.RAW_POOP_BLOCK.get(), 3, 1);
        blockWithItem(PoBlocks.RAW_SAPLING_POOP_BLOCK.get());
        blockWithItem(PoBlocks.RAW_SEA_POOP_BLOCK.get());
        blockWithItem(PoBlocks.RAW_WITHER_POOP_BLOCK.get());
        rotationYblockWithItem(PoBlocks.MYCELIUM_BLOCK.get());
        multifaceBlock(PoBlocks.MYCELIUM_MAT.get());
        flowerbedModels(PoBlocks.MUSHROOM_BED.get());

        blockWithItem(PoBlocks.SHADOW_BLOCK.get());
        blockWithTranslucentRenderType(PoBlocks.POOPSKY_BLOCK.get());
        blockWithItem(PoBlocks.POOP_LEAVES.get());
        blockWithItem(PoBlocks.POOP_LEAVES_GOLD.get());
        blockWithItem(PoBlocks.POOP_LEAVES_IRON.get());
        ginkgoWoodSet();
        primoFunguset();
        blockWithItem(PoBlocks.SALTPETER_BLOCK.get());
        clusterBlock(PoBlocks.SALTPETER_CLUSTER.get());
        clusterBlock(PoBlocks.LARGE_SALTPETER_BUD.get());
        clusterBlock(PoBlocks.MEDIUM_SALTPETER_BUD.get());
        clusterBlock(PoBlocks.SMALL_SALTPETER_BUD.get());
        cubeBottomTop(PoBlocks.POP.get());
        cubeBottomTopFace(PoBlocks.FLY_BARREL.get());
        pigsty();
        overclockUnit();
        simpleBlockWithItem(PoBlocks.COBBLESTONER.get(), models().getExistingFile(modLoc("block/cobblestoner")));
        simpleBlockWithItem(PoBlocks.OMINOUS_ALTAR.get(), models().getExistingFile(modLoc("block/ominous_altar")));
        simpleBlockWithItem(PoBlocks.PEDESTAL.get(), models().getExistingFile(modLoc("block/pedestal")));
        var plate = models().withExistingParent("meal_plate", mcLoc("block/block"))
                .texture("particle", modLoc("block/meal_plate_particle"))
                .texture("plate", modLoc("block/meal_plate"));
        platePart(plate, 1, 0, 1, 15, 15);
        platePart(plate, 1, 1, 1, 15, 2);
        platePart(plate, 1, 1, 14, 15, 15);
        platePart(plate, 1, 1, 2, 2, 14);
        platePart(plate, 14, 1, 2, 15, 14);
        simpleBlock(PoBlocks.MEAL_PLATE.get(), plate);
        simpleBlockWithItem(PoBlocks.GLASS_JAR.get(), models().getExistingFile(modLoc("block/glass_jar")));
        cubeBottomTop(PoBlocks.BREEDING_CHEST.get(), PoBlocks.CUT_POOP_BLOCK.get());
        orientable(PoBlocks.PLACER.get());
        maggotsChunkLoader();
        cubeBottomTop(PoBlocks.MAGGOTS_BLOCK.get());
        blockWithItem(PoBlocks.ROUNDWORM_BLOCK.get());
        foliumSennae(PoBlocks.FOLIUM_SENNAE_PLANT.get());
        pottedPlantBlock(PoBlocks.POTTED_FOLIUM_SENNAE_PLANT.get(), PoBlocks.FOLIUM_SENNAE_PLANT.get());
        chiliVines(PoBlocks.CHILI_VINES.get());
        chiliVines(PoBlocks.CHILI_VINES_PLANT.get());

        registerToilet(PoBlocks.WOODEN_TOILET, ToiletType.Category.WOOD, false);
        registerToilet(PoBlocks.HARD_TOILET, ToiletType.Category.HARD, true);
        flushToilet(PoBlocks.FLUSH_TOILET.get());
        flushToilet(PoBlocks.GOLDEN_FLUSH_TOILET.get());
        portableToilet(PoBlocks.GINKGO_TOILET.get());
        portableToilet(PoBlocks.PORTABLE_TOILET.get());
        PoBlocks.getArcadeBlocks().forEach(entry -> arcade(entry.get()));
        gachaMachine(PoBlocks.GACHA_MACHINE.get());
        shitBlock(PoBlocks.SHIT.get(), PoBlocks.POOP_BLOCK.get());
        shitBlock(PoBlocks.CHILI_SHIT.get(), PoBlocks.CHILI_POOP_BLOCK.get());
        shitBlock(PoBlocks.GOLDEN_SHIT.get(), PoBlocks.GOLDEN_POOP_BLOCK.get());
        simpleBlockWithItem(PoBlocks.FECES.get(), models().getExistingFile(modLoc("block/feces")));
        simpleBlockWithItem(PoBlocks.CHILI_FECES.get(), models().getExistingFile(modLoc("block/chili_feces")));
        simpleBlockWithItem(PoBlocks.GOLDEN_FECES.get(), models().getExistingFile(modLoc("block/golden_feces")));
        PoBlocks.getPottedShits().forEach(entry -> pottedShitBlock(entry.get()));

        fluidBlockWithItem(PoBlocks.URINE_LIQUID.get());
        fluidBlockWithItem(PoBlocks.END_MATTER.get());
        makeCropBlock(PoBlocks.MAGGOTS.get(), "maggots_stage", "maggots_stage");
        roundwormVines();
    }

    private void registerVariantToilet(Block toilet, Map<ToiletType, ResourceLocation> textures, boolean hasLava) {
        ToiletType firstType = textures.keySet().iterator().next();
        ResourceLocation firstTex = textures.get(firstType);
        String blockPath = getBlockPath(toilet);

        List<ModelFile> templateModelList = new ArrayList<>();
        templateModelList.add(models().withExistingParent(blockPath, modLoc("block/toilet")).texture("toilet", firstTex));
        templateModelList.add(models().withExistingParent(blockPath + "_n", modLoc("block/toilet_n")).texture("toilet", firstTex));
        templateModelList.add(models().withExistingParent(blockPath + "_ns", modLoc("block/toilet_ns")).texture("toilet", firstTex));
        if (hasLava) {
            templateModelList.add(models().withExistingParent(blockPath + "_lava", modLoc("block/toilet_lava")).texture("toilet", firstTex));
            templateModelList.add(models().withExistingParent(blockPath + "_lava_n", modLoc("block/toilet_lava_n")).texture("toilet", firstTex));
            templateModelList.add(models().withExistingParent(blockPath + "_lava_ns", modLoc("block/toilet_lava_ns")).texture("toilet", firstTex));
        }
        ModelFile[] templateModels = templateModelList.toArray(new ModelFile[0]);

        Map<ToiletType, ModelFile> itemModels = new LinkedHashMap<>();
        for (var entry : textures.entrySet()) {
            ToiletType type = entry.getKey();
            ResourceLocation tex = entry.getValue();
            String suffix = "_" + type.id();
            itemModels.put(type, models().withExistingParent(blockPath + suffix, modLoc("block/toilet")).texture("toilet", tex));
            // 生成 _n (FRONT/BACK) 和 _ns (BOTH) 变体模型，供 ToiletBakedModel 直接加载
            models().withExistingParent(blockPath + suffix + "_n", modLoc("block/toilet_n")).texture("toilet", tex);
            models().withExistingParent(blockPath + suffix + "_ns", modLoc("block/toilet_ns")).texture("toilet", tex);
            if (hasLava) {
                models().withExistingParent(blockPath + suffix + "_lava", modLoc("block/toilet_lava")).texture("toilet", tex);
                models().withExistingParent(blockPath + suffix + "_lava_n", modLoc("block/toilet_lava_n")).texture("toilet", tex);
                models().withExistingParent(blockPath + suffix + "_lava_ns", modLoc("block/toilet_lava_ns")).texture("toilet", tex);
            }
        }

        var variants = getVariantBuilder(toilet);
        if (hasLava) {
            registerPortalModels(toilet, blockPath);
        }
        for (var state : toilet.getStateDefinition().getPossibleStates()) {
            if (ToiletPortal.isEndPortal(state) || hasLava && state.getValue(HardToiletBlock.TOILET_MODE) != HardToiletBlock.ToiletMode.DEFAULT) continue;
            var facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            var connection = state.getValue(AbstractToiletBlock.CONNECTION);

            var yRot = horizontalRotation(facing);

            int offset = ToiletFluid.of(state) == ToiletFluid.LAVA ? 3 : 0;
            int extraYRot = connection == AbstractToiletBlock.ToiletState.BACK ? 180 : 0;
            ModelFile chosenModel = switch (connection) {
                case DEFAULT -> templateModels[offset];
                case FRONT, BACK -> templateModels[offset + 1];
                case BOTH -> templateModels[offset + 2];
            };

            var variant = variants.partialState()
                    .with(AbstractToiletBlock.FACING, facing)
                    .with(AbstractToiletBlock.CONNECTION, connection)
                    .with(ToiletFluid.property(state), ToiletFluid.of(state));
            if (hasLava) {
                variant = variant.with(ToiletPortal.PART, ToiletPortal.Part.NONE);
            }
            variant.modelForState()
                    .modelFile(chosenModel)
                    .rotationY((yRot + extraYRot) % 360)
                    .uvLock(true)
                    .addModel();
        }

        var itemBuilder = itemModels().getBuilder(getBlockPath(toilet)).parent(templateModels[0]);
        var sortedEntries = new ArrayList<>(textures.entrySet());
        sortedEntries.sort(Comparator.comparingInt(entry -> ToiletType.getIndex(entry.getKey())));
        for (int i = 0; i < sortedEntries.size(); i++) {
            var entry = sortedEntries.get(i);
            String suffix = "_" + entry.getKey().id();
            var overrideModel = new ModelFile.UncheckedModelFile(modLoc("block/" + blockPath + suffix));
            itemBuilder.override()
                    .predicate(PoopSky.loc("toilet_type"), (float) i)
                    .model(overrideModel)
                    .end();
        }
    }

    private void registerPortalModels(Block toilet, String blockPath) {
        Map<String, ModelFile> variants = new HashMap<>();
        for (var part : ToiletPortal.Part.values()) {
            if (part == ToiletPortal.Part.NONE) continue;
            String suffix = switch (part) {
                case LEFT, RIGHT -> "_t";
                case FRONT, BACK -> "_h";
                case CENTER -> "_c";
                default -> "_l";
            };
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                Direction x = switch (part) {
                    case RIGHT, FRONT_RIGHT, BACK_RIGHT -> facing.getCounterClockWise();
                    default -> facing.getClockWise();
                };
                Direction z = switch (part) {
                    case FRONT, FRONT_LEFT, FRONT_RIGHT -> facing;
                    default -> facing.getOpposite();
                };
                String name = blockPath + suffix + switch (suffix) {
                    case "_t" -> "_" + x.getOpposite();
                    case "_h" -> "_" + z;
                    case "_l" -> "_" + x.getOpposite() + "_" + z;
                    default -> "";
                };
                var model = variants.computeIfAbsent(name, key -> portalModel(key, suffix, x, z));
                getVariantBuilder(toilet).partialState()
                        .with(ToiletPortal.PART, part)
                        .with(AbstractToiletBlock.FACING, facing)
                        .modelForState()
                        .modelFile(model)
                        .addModel();
            }
        }
    }

    // 只变换模板的几何和面朝向。由原版按最终坐标投影 UV，角块镜像时纹理仍与相邻方块同向。
    private ModelFile portalModel(String name, String suffix, Direction x, Direction z) {
        var path = modLoc("models/block/toilet" + suffix + ".json");
        try (var reader = resources.getResource(path, PackType.CLIENT_RESOURCES).openAsReader()) {
            var model = models().withExistingParent(name, mcLoc("block/block"))
                    .texture(PARTICLE, "#toilet")
                    .texture("toilet", blockTexture(Blocks.END_STONE));
            for (var element : BlockModel.fromStream(reader).getElements()) {
                var a = portalPoint(element.from, x, z);
                var b = portalPoint(element.to, x, z);
                var box = model.element()
                        .from(Math.min(a.x, b.x), a.y, Math.min(a.z, b.z))
                        .to(Math.max(a.x, b.x), b.y, Math.max(a.z, b.z));
                for (var face : element.faces.keySet()) {
                    Direction side = switch (face) {
                        case EAST -> x;
                        case WEST -> x.getOpposite();
                        case SOUTH -> z;
                        case NORTH -> z.getOpposite();
                        default -> face;
                    };
                    box.face(side).texture("#toilet").end();
                }
                box.end();
            }
            return model;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load " + path, e);
        }
    }

    private void portableToilet(Block block) {
        String path = getBlockPath(block);
        ModelFile bottom = models().getExistingFile(modLoc("block/" + path + "_bottom"));
        ModelFile top = models().getExistingFile(modLoc("block/" + path + "_top"));
        ModelFile bottomOpen = models().getExistingFile(modLoc("block/" + path + "_bottom_open"));
        ModelFile topOpen = models().getExistingFile(modLoc("block/" + path + "_top_open"));

        getVariantBuilder(block).forAllStates(state -> {
            boolean open = state.getValue(PortableToiletBlock.OPEN);
            boolean upper = state.getValue(PortableToiletBlock.HALF) == DoubleBlockHalf.UPPER;
            ModelFile model = upper
                    ? (open ? topOpen : top)
                    : (open ? bottomOpen : bottom);
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(horizontalRotation(state.getValue(PortableToiletBlock.FACING)))
                    .build();
        });

        generatedItem(block, "item");
    }

    private ModelFile arcadeModel(Block block, boolean upper) {
        String path = getBlockPath(block);
        String suffix = upper ? "_top" : "_bottom";
        var model = models().withExistingParent(path + suffix, modLoc("block/arcade" + suffix))
                .texture("arcade", modLoc("block/arcade/" + path + suffix))
                .texture(PARTICLE, modLoc("block/arcade/" + path + "_particle"));
        if (upper) {
            model.texture("screen", modLoc("block/arcade/screen"));
        }
        return model;
    }

    private void pigsty() {
        ModelFile front = models().getExistingFile(modLoc("block/pigsty_front"));
        ModelFile back = models().getExistingFile(modLoc("block/pigsty_back"));
        getVariantBuilder(PoBlocks.PIGSTY.get()).forAllStates(state -> {
            int yRot = ((int) state.getValue(PigstyBlock.FACING).getOpposite().toYRot() + 360) % 360;
            return ConfiguredModel.builder()
                    .modelFile(state.getValue(PigstyBlock.PART) == PigstyPart.FRONT ? front : back)
                    .rotationY(yRot)
                    .uvLock(yRot != 0)
                    .build();
        });
        itemModels().withExistingParent("pigsty", modLoc("item/pigsty_item"));
    }

    private void overclockUnit() {
        getVariantBuilder(PoBlocks.OVERCLOCK_UNIT.get()).forAllStates(state -> {
            Direction.Axis axis = state.getValue(OverclockUnitBlock.AXIS);
            return ConfiguredModel.builder()
                    .modelFile(models().getExistingFile(modLoc("block/overclock_unit")))
                    .rotationX(axis == Direction.Axis.Y ? 0 : 90)
                    .rotationY(axis == Direction.Axis.X ? 90 : 0)
                    .build();
        });
        simpleBlockItem(PoBlocks.OVERCLOCK_UNIT.get(), models().getExistingFile(modLoc("block/overclock_unit")));
    }

    private void arcade(Block block) {
        String path = getBlockPath(block);
        ModelFile bottom = arcadeModel(block, false);
        ModelFile top = arcadeModel(block, true);

        getVariantBuilder(block).forAllStates(state -> {
            boolean upper = state.getValue(ArcadeBlock.HALF) == DoubleBlockHalf.UPPER;
            return ConfiguredModel.builder()
                    .modelFile(upper ? top : bottom)
                    .rotationY(horizontalRotation(state.getValue(ArcadeBlock.FACING)))
                    .build();
        });

        itemModels().withExistingParent(getItemPath(block), mcLoc("item/generated"))
                .texture("layer0", modLoc("item/" + path));
    }

    private void flushToilet(Block block) {
        String path = getBlockPath(block);
        ModelFile openModel;
        ModelFile closeModel;

        if (path.equals("flush_toilet")) {
            openModel = models().getExistingFile(modLoc("block/" + path));
            closeModel = models().getExistingFile(modLoc("block/" + path + "_close"));
        } else {
            var texture = modLoc("block/toilet/" + path);
            openModel = models().withExistingParent(path, modLoc("block/flush_toilet"))
                    .texture("toilet", texture + "_cart")
                    .texture("particle", texture + "_particle");
            closeModel = models().withExistingParent(path + "_close", modLoc("block/flush_toilet_close"))
                    .texture("toilet", texture + "_cart")
                    .texture("particle", texture + "_particle");
        }

        getVariantBuilder(block).forAllStates(state -> {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            boolean isClosed = state.getValue(FlushToiletBlock.CLOSED);
            ModelFile model = isClosed ? closeModel : openModel;
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(horizontalRotation(facing))
                    .build();
        });

        generatedItem(block, "item");
    }

    private void shitBlock(Block block, Block particleBlock) {
        String path = getBlockPath(block);
        ModelFile model;

        if (path.equals("shit")) {
            model = models().getExistingFile(modLoc("block/" + path));
        } else {
            var texture = modLoc("block/shit/" + path);
            var particleTexture = modLoc("block/" + getBlockPath(particleBlock));
            model = models().withExistingParent(path, modLoc("block/shit"))
                    .texture(PARTICLE, particleTexture)
                    .texture("shit", texture);
        }

        getVariantBuilder(block).forAllStatesExcept(state -> {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(horizontalRotation(facing))
                    .build();
        }, ShitBlock.STAGE);

        String itemPath = getItemPath(block);
        var baseModel = itemModels().nested()
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", modLoc("item/" + itemPath));
        var blockModel = itemModels().nested()
                .parent(new ModelFile.UncheckedModelFile(modLoc("block/" + path)));

        itemModels().getBuilder(itemPath)
                .customLoader(SeparateTransformsModelBuilder::begin)
                .base(baseModel)
                .perspective(ItemDisplayContext.HEAD, blockModel)
                .perspective(ItemDisplayContext.GROUND, blockModel)
                .end()
                .guiLight(GuiLight.FRONT);
    }

    private void pottedShitBlock(PottedShitBlock block) {
        String path = getBlockPath(block);
        String basePath = getBlockPath(block.getBase());
        ResourceLocation flowerTexture = ResourceLocation.withDefaultNamespace("block/"
                + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getFlower()).getPath());
        ModelFile model = models().withExistingParent(path, modLoc("block/potted_" + basePath))
                .texture("plant", flowerTexture);

        getVariantBuilder(block).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(model)
                .rotationY(horizontalRotation(state.getValue(ShitBlock.FACING)))
                .build(), ShitBlock.STAGE);
    }

    private void blockWithItem(Block block) {
        simpleBlockWithItem(block, cubeAll(block));
    }

    private void simpleBlockItems(Block... blocks) {
        Arrays.stream(blocks).forEach(block -> simpleBlockItem(block, blockModel(block)));
    }

    private void regenerationChamber() {
        Block block = PoBlocks.REGENERATION_CHAMBER.get();
        BlockModelBuilder lower = chamberFrame("regeneration_chamber_lower", true, false);
        BlockModelBuilder upper = chamberFrame("regeneration_chamber_upper", false, true);
        getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(RegenerationChamberBlock.HALF) == DoubleBlockHalf.UPPER ? upper : lower)
                .rotationY(horizontalRotation(state.getValue(RegenerationChamberBlock.FACING)))
                .build());
        itemModels().withExistingParent(getItemPath(block), chamberFrame("regeneration_chamber", true, true).getLocation())
                .transforms()
                .transform(ItemDisplayContext.GUI)
                .rotation(20, 210, 0)
                .translation(0, -3, 0)
                .scale(0.39F)
                .end()
                .end();
    }

    private BlockModelBuilder chamberFrame(String name, boolean bottom, boolean top) {
        BlockModelBuilder model = models().withExistingParent(name, mcLoc("block/block"))
                .renderType("cutout")
                .texture("particle", mcLoc("block/polished_deepslate"))
                .texture("frame", mcLoc("block/netherite_block"))
                .texture("rim", mcLoc("block/iron_block"))
                .texture("pipe", mcLoc("block/oxidized_copper"))
                .texture("glass", mcLoc("block/glass"));
        int h = bottom && top ? 32 : 16;
        int min = bottom ? 3 : 0;
        int max = top ? h - 3 : h;
        if (bottom) {
            chamberBox(model, "frame", 0, 0, 0, 16, 2, 16);
            chamberBox(model, "rim", 1, 2, 1, 15, 3, 15);
        }
        if (top) {
            chamberBox(model, "frame", 0, h - 2, 0, 16, h, 16);
            chamberBox(model, "rim", 1, h - 3, 1, 15, h - 2, 15);
        }
        for (int x : new int[]{0, 14}) {
            chamberBox(model, "frame", x, min, 1, x + 2, max, 3);
            chamberBox(model, "frame", x, min, 13, x + 2, max, 15);
            chamberBox(model, "pipe", x, min, 7, x + 2, max, 9);
        }
        chamberBox(model, "glass", 1, min, 1.1F, 15, max, 14.9F);
        chamberBox(model, "pipe", 6, min, 15, 10, max, 16);
        return model;
    }

    private void chamberBox(BlockModelBuilder model, String texture, float x, float y, float z, float u, float v, float w) {
        model.element().from(x, y, z).to(u, v, w)
                .allFaces((direction, face) -> face.texture("#" + texture).uvs(0, 0, 16, 16))
                .end();
    }

    private int horizontalRotation(Direction direction) {
        return switch (direction) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    private record WoodSetData(
            RotatedPillarBlock log,
            RotatedPillarBlock strippedLog,
            RotatedPillarBlock wood,
            RotatedPillarBlock strippedWood,
            Block planks,
            StairBlock stairs,
            SlabBlock slab,
            VerticalSlabBlock verticalSlab,
            ButtonBlock button,
            PressurePlateBlock pressurePlate,
            FenceBlock fence,
            FenceGateBlock fenceGate,
            DoorBlock door,
            TrapDoorBlock trapdoor,
            Block extraBlock,
            SaplingBlock plant,
            FlowerPotBlock pottedPlant
    ) {
    }

    private record MultifaceFace(BooleanProperty property, int rotationX, int rotationY) {
    }

    private static final List<MultifaceFace> MULTIFACE_FACES = List.of(
            new MultifaceFace(BlockStateProperties.NORTH, 0, 0),
            new MultifaceFace(BlockStateProperties.EAST, 0, 90),
            new MultifaceFace(BlockStateProperties.SOUTH, 0, 180),
            new MultifaceFace(BlockStateProperties.WEST, 0, 270),
            new MultifaceFace(BlockStateProperties.UP, 270, 0),
            new MultifaceFace(BlockStateProperties.DOWN, 90, 0)
    );

    private void blockFamily(PoBlocks.BlockFamily family) {
        blockFamily(family.block().get(), family.stairs().get(), family.slab().get(), family.verticalSlab().get(), family.wall().get());
    }

    private void blockFamily(Block block, Block stairs, Block slab, Block verticalSlab, Block wall) {
        var texture = blockTexture(block);
        blockWithItem(block);
        uniformStairsBlock((StairBlock) stairs, texture);
        uniformSlabBlock((SlabBlock) slab, texture, texture);
        verticalSlabBlock((VerticalSlabBlock) verticalSlab, texture);
        wallBlock((WallBlock) wall, texture);

        simpleBlockItem(stairs, blockModel(stairs));
        simpleBlockItem(slab, blockModel(slab));
        wallItemModel(wall, block);
    }

    private void wallItemModel(Block wall, Block baseBlock) {
        itemModels().withExistingParent(getItemPath(wall), mcLoc("block/wall_inventory")).texture("wall", modLoc("block/" + getBlockPath(baseBlock)));
    }

    protected void generatedItem(Block block) {
        generatedItem(block, "block");
    }

    protected ItemModelBuilder generatedItem(Block block, String name) {
        return itemModels().withExistingParent(getItemPath(block), mcLoc("item/generated"))
                .texture("layer0", modLoc(name + "/" + getBlockPath(block)));
    }

    private ModelFile createBlockModel(Block block) {
        return models().withExistingParent(getBlockPath(block), mcLoc("block/cube_all"))
                .texture("all", modLoc("block/" + getBlockPath(block)));
    }

    private ModelFile blockModel(Block block) {
        return new ModelFile.UncheckedModelFile(modLoc("block/" + getBlockPath(block)));
    }

    private ModelFile blockModel(Block block, String suffix) {
        return new ModelFile.UncheckedModelFile(modLoc("block/" + getBlockPath(block) + suffix));
    }

    private String getItemPath(Block block) {
        return AbyssLib.getItemPath(block.asItem());
    }

    private String getBlockPath(Block block) {
        return AbyssLib.getBlockKey(block).getPath();
    }

    private String getBlockNameSpace(Block block) {
        return AbyssLib.getBlockKey(block).getNamespace();
    }

    private ResourceLocation toiletTexture(ToiletType toiletType) {
        String tex = toiletType.texture();
        if (tex != null) {
            String namespace = toiletType.sourceBlock() != null
                    ? getBlockNameSpace(Objects.requireNonNull(toiletType.sourceBlock()))
                    : PoopSky.MOD_ID;
            return AbyssLib.modloc(namespace, "block/" + tex);
        }
        Block sourceBlock = toiletType.sourceBlock();
        String key = getBlockNameSpace(sourceBlock);
        String path = getBlockPath(sourceBlock);
        return AbyssLib.modloc(key, "block/" + path);
    }
}
