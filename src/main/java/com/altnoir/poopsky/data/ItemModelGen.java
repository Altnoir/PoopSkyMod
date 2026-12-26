package com.altnoir.poopsky.data;

import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.providers.generators.ReginthItemModelGenerator;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.PoopSkyClient;
import com.altnoir.poopsky.client.model.FlyTypeItemModelProperty;
import com.altnoir.poopsky.client.model.GachaponColorItemModelProperty;
import com.altnoir.poopsky.client.model.ToiletTypeItemModelProperty;
import com.altnoir.poopsky.client.renderer.GachaponItemRenderer;
import com.altnoir.poopsky.client.renderer.ToiletPlugItemRenderer;
import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.item.p.GachaponItem;
import com.altnoir.poopsky.content.item.renderer.GlassJarItemRenderer;
import com.altnoir.poopsky.init.FlyTypes;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.neoforged.neoforge.client.model.item.TrimmedArmorModel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ItemModelGen {
    private static final LinkedHashMap<ResourceKey<TrimMaterial>, Float> TRIM_MATERIALS = new LinkedHashMap<>();

    static {
        TRIM_MATERIALS.put(TrimMaterials.QUARTZ, 0.1F);
        TRIM_MATERIALS.put(TrimMaterials.IRON, 0.2F);
        TRIM_MATERIALS.put(TrimMaterials.NETHERITE, 0.3F);
        TRIM_MATERIALS.put(TrimMaterials.REDSTONE, 0.4F);
        TRIM_MATERIALS.put(TrimMaterials.COPPER, 0.5F);
        TRIM_MATERIALS.put(TrimMaterials.GOLD, 0.6F);
        TRIM_MATERIALS.put(TrimMaterials.EMERALD, 0.7F);
        TRIM_MATERIALS.put(TrimMaterials.DIAMOND, 0.8F);
        TRIM_MATERIALS.put(TrimMaterials.LAPIS, 0.9F);
        TRIM_MATERIALS.put(TrimMaterials.AMETHYST, 1.0F);
    }

    private ItemModelGen() {
    }

    public static void register() {
        PoopSky.registrate().addDataGenerator(ProviderType.ITEM_MODEL, ItemModelGen::generate);
    }

    private static void generate(ReginthItemModelGenerator prov) {
        flyItem(prov);
        gachaponItem(prov);
        toiletPlugItem(prov);
        prov.itemModelOutput.accept(PoBlocks.GLASS_JAR.asItem(), ItemModelUtils.specialModel(
                PoopSky.loc("block/glass_jar"), new GlassJarItemRenderer.Unbaked()));
        parentedItem(prov, PoItems.MILOS_SWORD.get(), PoopSky.loc("item/big_sword"));
        parentedItem(prov, PoItems.FLY_CATCHER.get(), prov.mcLoc("item/handheld_rod"));
        trimmedArmorItem(prov, PoItems.OMEN_HELMET.get(), ArmorType.HELMET);
        trimmedArmorItem(prov, PoItems.OMEN_CHESTPLATE.get(), ArmorType.CHESTPLATE);
        trimmedArmorItem(prov, PoItems.OMEN_LEGGINGS.get(), ArmorType.LEGGINGS);
        trimmedArmorItem(prov, PoItems.OMEN_BOOTS.get(), ArmorType.BOOTS);
        spawnEgg(prov, PoItems.POOLIME_SPAWN_EGG.get(), prov.mcLoc("item/slime_spawn_egg"));
        spawnEgg(prov, PoItems.FLY_SPAWN_EGG.get(), prov.mcLoc("item/bee_spawn_egg"));
        spawnEgg(prov, PoItems.POP_CHICKEN_SPAWN_EGG.get(), prov.mcLoc("item/chicken_spawn_egg"));
        spawnEgg(prov, PoItems.SNAIL_SPAWN_EGG.get(), prov.mcLoc("item/turtle_spawn_egg"));
        spawnEgg(prov, PoItems.DUNG_BEETLE_SPAWN_EGG.get(), prov.mcLoc("item/spider_spawn_egg"));
        parentedItem(prov, PoItems.POOP_ON_A_STICK.get(), prov.mcLoc("item/handheld_rod"));
        existingItemModel(prov, PoItems.CLAY_FIGURE.get());
        existingItemModel(prov, PoItems.PENROSE_MATERIAL.get());
        Identifier fluidRoundworm = prov.modLoc("item/fluid_roundworm");
        emit(prov, fluidRoundworm, () -> texturedModel(prov.mcLoc("item/generated"), Map.of(
                "layer0", prov.mcLoc("item/glass_bottle"),
                "layer1", prov.modLoc("item/roundworm"))));
        prov.createWithExistingModel(PoItems.FLUID_ROUNDWORM.get(), fluidRoundworm);
        prov.generateFlatItem(PoItems.END_MATTER_BUCKET.get(), prov.modItemTexture("end_matter_bucket"));
        snailShell(prov, PoItems.SNAIL_SHELL.get(), "yellow");
        snailShell(prov, PoItems.RED_SNAIL_SHELL.get(), "red");
        snailShell(prov, PoItems.BROWN_SNAIL_SHELL.get(), "brown");
        snailShell(prov, PoItems.BLACK_SNAIL_SHELL.get(), "black");
        migratedBlockItems(prov);
        prov.generateFlatItem(PoItems.URINE_BUCKET.get(), prov.modItemTexture("urine_bucket"));
    }

    private static void snailShell(ReginthItemModelGenerator prov, Item item, String color) {
        String name = prov.name(() -> item);
        Identifier base = prov.modLoc("item/" + name);
        emit(prov, base, () -> texturedModel(prov.modLoc("item/snail_shell_template"),
                Map.of("shell", prov.modLoc("entity/snail/" + color + "_snail"))));
        Identifier flat = flatModel(prov, name + "_gui", prov.modLoc("item/" + color + "_snail"));
        prov.itemModelOutput.accept(item, ItemModelUtils.select(new DisplayContext(), ItemModelUtils.plainModel(base),
                ItemModelUtils.when(List.of(ItemDisplayContext.GUI, ItemDisplayContext.FIXED), ItemModelUtils.plainModel(flat))));
    }

    private static void mealPlateItem(ReginthItemModelGenerator prov) {
        Identifier empty = prov.modLoc("item/meal_plate");
        Identifier filled = prov.modLoc("item/meal_plate_filled");
        emit(prov, empty, () -> texturedModel(prov.mcLoc("item/generated"), Map.of("layer0", empty)));
        emit(prov, filled, () -> texturedModel(prov.mcLoc("item/generated"), Map.of("layer0", filled)));
        prov.itemModelOutput.accept(PoBlocks.MEAL_PLATE.asItem(), ItemModelUtils.rangeSelect(
                PoopSkyClient.MealPlateProperty.INSTANCE,
                ItemModelUtils.plainModel(empty),
                ItemModelUtils.override(ItemModelUtils.plainModel(filled), 1F)));
    }

    private static void migratedBlockItems(ReginthItemModelGenerator prov) {
        existingItemModel(prov, PoBlocks.ANUS.asItem());
        existingItemModel(prov, PoBlocks.REGENERATION_CHAMBER.asItem());
        prov.createWithExistingModel(PoBlocks.PIGSTY.asItem(), prov.modLoc("item/pigsty_item"));
        prov.generateFlatItem(PoBlocks.BLACK_HOLE.asItem(), prov.modItemTexture("black_hole"));
        mealPlateItem(prov);
        existingItemModel(prov, PoBlocks.POOP_SAPLING.asItem());
        existingItemModel(prov, PoBlocks.MYCELIUM_MAT.asItem());
        existingItemModel(prov, PoBlocks.SALTPETER_CLUSTER.asItem());
        existingItemModel(prov, PoBlocks.LARGE_SALTPETER_BUD.asItem());
        existingItemModel(prov, PoBlocks.MEDIUM_SALTPETER_BUD.asItem());
        existingItemModel(prov, PoBlocks.SMALL_SALTPETER_BUD.asItem());
        existingItemModel(prov, PoBlocks.COMPOOPER.get().asItem());
        compooperItem(prov, PoBlocks.WATER_COMPOOPER.get().asItem(), true);
        compooperItem(prov, PoBlocks.LAVA_COMPOOPER.get().asItem(), false);
        compooperItem(prov, PoBlocks.POWDER_SNOW_COMPOOPER.get().asItem(), false);
        compooperItem(prov, PoBlocks.URINE_COMPOOPER.get().asItem(), false);
        existingItemModel(prov, PoBlocks.POOP_DOOR.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_DOOR.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_TRAPDOOR.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_TRAPDOOR.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_BUTTON.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_BUTTON.get().asItem());
        existingItemModel(prov, PoBlocks.PRIMO_BUTTON.asItem());
        existingItemModel(prov, PoBlocks.POOP_FENCE.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_FENCE.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_FENCE_GATE.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_FENCE_GATE.get().asItem());
        existingItemModel(prov, PoBlocks.GINKGO_TOILET.get().asItem());
        existingItemModel(prov, PoBlocks.PORTABLE_TOILET.get().asItem());
        existingItemModel(prov, PoBlocks.FLUSH_TOILET.asItem());
        existingItemModel(prov, PoBlocks.GOLDEN_FLUSH_TOILET.asItem());
        toiletItem(prov, PoBlocks.WOODEN_TOILET.asItem(), ToiletType.Category.WOOD);
        toiletItem(prov, PoBlocks.HARD_TOILET.asItem(), ToiletType.Category.HARD);
        existingItemModel(prov, PoBlocks.PRIMO_DOOR.get().asItem());
        existingItemModel(prov, PoBlocks.PRIMO_TRAPDOOR.get().asItem());
        existingItemModel(prov, PoBlocks.PRIMO_FENCE.get().asItem());
        existingItemModel(prov, PoBlocks.MUSHROOM_BED.get().asItem());
        existingItemModel(prov, PoBlocks.BROWN_ARCADE.get().asItem());
        existingItemModel(prov, PoBlocks.RED_ARCADE.get().asItem());
        existingItemModel(prov, PoBlocks.BLUE_ARCADE.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_BLOCK.get().asItem());
        existingItemModel(prov, PoBlocks.RAW_POOP_BLOCK.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_PIECE.get().asItem());
        existingItemModel(prov, PoBlocks.STOOL.get().asItem());
        existingItemModel(prov, PoBlocks.POOP_LOG.asItem());
        existingItemModel(prov, PoBlocks.POOP_WOOD.asItem());
        existingItemModel(prov, PoBlocks.STRIPPED_POOP_LOG.asItem());
        existingItemModel(prov, PoBlocks.STRIPPED_POOP_WOOD.asItem());
        existingItemModel(prov, PoBlocks.POOP_EMPTY_LOG.asItem());
        existingItemModel(prov, PoBlocks.STRIPPED_POOP_EMPTY_LOG.asItem());
        shitItem(prov, PoBlocks.SHIT.asItem());
        shitItem(prov, PoBlocks.CHILI_SHIT.asItem());
        shitItem(prov, PoBlocks.GOLDEN_SHIT.asItem());
        Identifier cakeModel = prov.modLoc("item/poop_cake");
        emit(prov, cakeModel, () -> parentModel(prov.modLoc("block/poop_cake")));
        prov.createWithExistingModel(PoBlocks.POOP_CAKE.get().asItem(), cakeModel);
    }

    private static void existingItemModel(ReginthItemModelGenerator prov, Item item) {
        prov.createWithExistingModel(item, prov.modLoc("item/" + prov.name(() -> item)));
    }

    private static void compooperItem(ReginthItemModelGenerator prov, Item item, boolean waterTint) {
        Identifier model = prov.modLoc("block/" + prov.name(() -> item) + "_item");
        if (waterTint) {
            prov.itemModelOutput.accept(item, ItemModelUtils.tintedModel(
                    model,
                    ItemModelUtils.constantTint(-1),
                    PoopSkyClient.WaterCompooperTintSource.INSTANCE));
        } else {
            prov.createWithExistingModel(item, model);
        }
    }

    private static void flyItem(ReginthItemModelGenerator prov) {
        Identifier normalModel = flatModel(prov, "fly", PoopSky.loc("item/fly"));
        List<SelectItemModel.SwitchCase<String>> cases = FlyType.FLY_TYPES.stream()
                .filter(id -> !id.equals(FlyTypes.NORMAL.id()))
                .map(id -> {
                    String flyId = "fly_" + id;
                    Identifier model = flatModel(prov, flyId, PoopSky.loc("item/" + flyId));
                    return ItemModelUtils.when(id, ItemModelUtils.plainModel(model));
                })
                .toList();
        prov.itemModelOutput.accept(PoItems.FLY.get(), ItemModelUtils.select(
                FlyTypeItemModelProperty.INSTANCE,
                ItemModelUtils.plainModel(normalModel),
                cases));
    }

    private static void gachaponItem(ReginthItemModelGenerator prov) {
        Identifier pinkModel = flatModel(prov, "gachapon", PoopSky.loc("item/gachapon"));
        List<SelectItemModel.SwitchCase<String>> cases = List.of(
                ItemModelUtils.when(GachaponItem.YELLOW,
                        ItemModelUtils.plainModel(flatModel(prov, "gachapon_yellow", PoopSky.loc("item/gachapon_yellow")))),
                ItemModelUtils.when(GachaponItem.RED,
                        ItemModelUtils.plainModel(flatModel(prov, "gachapon_red", PoopSky.loc("item/gachapon_red")))),
                ItemModelUtils.when(GachaponItem.BLUE,
                        ItemModelUtils.plainModel(flatModel(prov, "gachapon_blue", PoopSky.loc("item/gachapon_blue"))))
        );
        ItemModel.Unbaked coloredModel = ItemModelUtils.select(
                GachaponColorItemModelProperty.INSTANCE,
                ItemModelUtils.plainModel(pinkModel),
                cases);
        Identifier specialBase = prov.modLoc("item/gachapon_special");
        emit(prov, specialBase, () -> parentModel(prov.mcLoc("builtin/entity")));
        ItemModel.Unbaked groundModel = ItemModelUtils.specialModel(specialBase, new GachaponItemRenderer.Unbaked());
        prov.itemModelOutput.accept(PoItems.GACHAPON.get(), ItemModelUtils.select(
                new DisplayContext(),
                coloredModel,
                ItemModelUtils.when(List.of(ItemDisplayContext.GROUND), groundModel)));
    }

    private static void toiletItem(ReginthItemModelGenerator prov, Item item, ToiletType.Category category) {
        String blockPath = prov.name(() -> item);
        Identifier fallbackModel = prov.modLoc("block/" + blockPath);
        List<SelectItemModel.SwitchCase<String>> cases = ToiletType.getByCategory(category)
                .values()
                .stream()
                .map(type -> ItemModelUtils.when(
                        type.id(),
                        ItemModelUtils.plainModel(prov.modLoc("block/" + blockPath + "_" + type.id()))))
                .toList();
        prov.itemModelOutput.accept(item, ItemModelUtils.select(
                ToiletTypeItemModelProperty.INSTANCE,
                ItemModelUtils.plainModel(fallbackModel),
                cases));
    }

    private static void shitItem(ReginthItemModelGenerator prov, Item item) {
        String name = prov.name(() -> item);
        Identifier flatModel = flatModel(prov, name, PoopSky.loc("item/" + name));
        ItemModel.Unbaked blockModel = ItemModelUtils.plainModel(prov.modLoc("block/" + name));
        prov.itemModelOutput.accept(item, ItemModelUtils.select(
                new DisplayContext(),
                ItemModelUtils.plainModel(flatModel),
                ItemModelUtils.when(List.of(ItemDisplayContext.GROUND, ItemDisplayContext.HEAD), blockModel)));
    }

    private static void toiletPlugItem(ReginthItemModelGenerator prov) {
        Identifier specialBase = prov.modLoc("item/toilet_plug_special");
        emit(prov, specialBase, () -> parentModel(prov.mcLoc("builtin/entity")));
        Identifier guiModel = flatModel(prov, "toilet_plug_gui", PoopSky.loc("item/toilet_plug"));

        ItemModel.Unbaked special = ItemModelUtils.specialModel(specialBase, new ToiletPlugItemRenderer.Unbaked());
        ItemModel.Unbaked flat = ItemModelUtils.plainModel(guiModel);
        prov.itemModelOutput.accept(PoItems.TOILET_PLUG.get(), ItemModelUtils.select(
                new DisplayContext(),
                special,
                ItemModelUtils.when(List.of(ItemDisplayContext.GUI, ItemDisplayContext.GROUND,
                        ItemDisplayContext.FIXED, ItemDisplayContext.ON_SHELF), flat)));
    }

    private static void parentedItem(ReginthItemModelGenerator prov, Item item, Identifier parent) {
        String name = prov.name(() -> item);
        Identifier model = prov.modLoc("item/" + name);
        emit(prov, model, () -> texturedModel(parent, Map.of("layer0", prov.modLoc("item/" + name))));
        prov.createWithExistingModel(item, model);
    }

    private static void spawnEgg(ReginthItemModelGenerator prov, Item item, Identifier vanillaModel) {
        prov.createWithExistingModel(item, vanillaModel);
    }

    private static void trimmedArmorItem(ReginthItemModelGenerator prov, Item item, ArmorType type) {
        String name = prov.name(() -> item);
        String armorType = switch (type) {
            case HELMET -> "helmet";
            case CHESTPLATE -> "chestplate";
            case LEGGINGS -> "leggings";
            case BOOTS -> "boots";
            default -> throw new IllegalArgumentException("Unsupported humanoid armor type: " + type);
        };
        Identifier baseTexture = prov.modLoc("item/" + name);
        Identifier baseModel = prov.modLoc("item/" + name);
        JsonObject legacyBase = texturedModel(prov.mcLoc("item/generated"), Map.of("layer0", baseTexture));
        JsonArray overrides = new JsonArray();

        for (Map.Entry<ResourceKey<TrimMaterial>, Float> entry : TRIM_MATERIALS.entrySet()) {
            String material = entry.getKey().identifier().getPath();
            Identifier trimModel = prov.modLoc("item/" + name + "_" + material + "_trim");
            Identifier trimTexture = prov.mcLoc("trims/items/" + armorType + "_trim_" + material);
            emit(prov, trimModel, () -> texturedModel(prov.mcLoc("item/generated"), Map.of(
                    "layer0", baseTexture,
                    "layer1", trimTexture)));

            JsonObject predicate = new JsonObject();
            predicate.addProperty("minecraft:trim_type", entry.getValue());
            JsonObject override = new JsonObject();
            override.addProperty("model", trimModel.toString());
            override.add("predicate", predicate);
            overrides.add(override);
        }
        legacyBase.add("overrides", overrides);
        emit(prov, baseModel, () -> legacyBase);

        ItemModel.Unbaked plain = ItemModelUtils.plainModel(baseModel);
        prov.itemModelOutput.accept(item, new TrimmedArmorModel.Unbaked(
                plain,
                prov.mcLoc("trims/items/" + armorType + "_trim")));
    }

    private static Identifier flatModel(ReginthItemModelGenerator prov, String name, Identifier texture) {
        Identifier model = prov.modLoc("item/" + name);
        ModelTemplates.FLAT_ITEM.create(model, TextureMapping.layer0(new Material(texture)), prov.modelOutput);
        return model;
    }

    private static JsonObject parentModel(Identifier parent) {
        JsonObject result = new JsonObject();
        result.addProperty("parent", parent.toString());
        return result;
    }

    private static JsonObject texturedModel(Identifier parent, Map<String, Identifier> textures) {
        JsonObject result = parentModel(parent);
        JsonObject textureJson = new JsonObject();
        textures.forEach((slot, texture) -> textureJson.addProperty(slot, texture.toString()));
        result.add("textures", textureJson);
        return result;
    }

    private static void emit(ReginthItemModelGenerator prov, Identifier id, ModelInstance model) {
        prov.modelOutput.accept(id, model);
    }
}
