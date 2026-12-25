package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.util.entry.ItemEntry;
import com.altnoir.abysslib.reginth.util.nullness.NonNullBiConsumer;
import com.altnoir.abysslib.reginth.util.nullness.NonNullFunction;
import com.altnoir.abysslib.reginth.util.nullness.NonNullSupplier;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.ToiletComponent;
import com.altnoir.poopsky.content.item.PArmorMaterials;
import com.altnoir.poopsky.content.item.PFoods;
import com.altnoir.poopsky.content.item.p.*;
import com.altnoir.poopsky.init.PoCreativeItems.Placement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

public class PoItems {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    // 便便与投掷物
    public static final ItemEntry<PoopItem> POOP = registerItem("poop",
            props -> new PoopItem(PFoods.apply(props, PFoods.POOP).stacksTo(88)));
    public static final ItemEntry<ChiliPoopItem> CHILI_POOP = registerItem("chili_poop",
            props -> new ChiliPoopItem(PFoods.apply(props, PFoods.POOP).stacksTo(88)));
    public static final ItemEntry<PoopItem> GOLDEN_POOP = registerItem("golden_poop",
            props -> new PoopItem(PFoods.apply(props, PFoods.GOLDEN_POOP).stacksTo(88)));
    public static final ItemEntry<Item> SEEDBED_CURSE = registerItem("seedbed_curse",
            props -> new Item(props.stacksTo(88)));
    public static final ItemEntry<BlockItem> FOLIUM_SENNAE = registerItem("folium_sennae",
            props -> new BlockItem(PoBlocks.FOLIUM_SENNAE_PLANT.get(), props.useItemDescriptionPrefix()));

    public static final ItemEntry<PoopBallItem> POOP_BALL = registerItem("poop_ball",
            props -> new PoopBallItem(props.stacksTo(88)));
    public static final ItemEntry<SaplingBallItem> SAPLING_POOP_BALL = registerItem("sapling_poop_ball",
            props -> new SaplingBallItem(PFoods.apply(props, PFoods.SAPLING_BALL).stacksTo(88)));
    public static final ItemEntry<SeaPoopBallItem> SEA_POOP_BALL = registerItem("sea_poop_ball",
            props -> new SeaPoopBallItem(props.stacksTo(88)));
    public static final ItemEntry<WitherPoopBallItem> WITHER_POOP_BALL = registerItem("wither_poop_ball",
            props -> new WitherPoopBallItem(props.stacksTo(88)));

    // 食物
    public static final ItemEntry<SimpleFeedableItem> POOP_MOONCAKE = registerFood("poop_mooncake", PFoods.POOP_MOONCAKE);
    public static final ItemEntry<SimpleFeedableItem> CHILI_POOP_MOONCAKE = registerFood("chili_poop_mooncake", PFoods.CHILI_POOP_MOONCAKE);
    public static final ItemEntry<SimpleFeedableItem> GOLDEN_POOP_MOONCAKE = registerFood("golden_poop_mooncake", PFoods.GOLDEN_POOP_MOONCAKE);
    public static final ItemEntry<SimpleFeedableItem> BAKED_MAGGOTS = registerFood("baked_maggots", PFoods.BAKED_MAGGOTS);
    public static final ItemEntry<SimpleFeedableItem> POOP_BREAD = registerFood("poop_bread", PFoods.POOP_BREAD);
    public static final ItemEntry<SimpleFeedableItem> POOP_DUMPLINGS = registerFood("poop_dumplings", PFoods.POOP_DUMPLINGS);
    public static final ItemEntry<SimpleFeedableItem> POOP_SOUP = registerFood("poop_soup", PFoods.POOP_SOUP);
    public static final ItemEntry<SimpleFeedableItem> POOP_VEGETABLE_STICKS = registerFood("poop_vegetable_sticks", PFoods.POOP_VEGETABLE_STICKS);
    public static final ItemEntry<SimpleFeedableItem> POOBURGER_MEAT = registerFood("pooburger_meat", PFoods.POOBURGER_MEAT);
    public static final ItemEntry<SimpleFeedableItem> POOBURGER = registerFood("pooburger", PFoods.POOBURGER);
    public static final ItemEntry<SimpleFeedableItem> CHILI_POOBURGER = registerFood("chili_pooburger", PFoods.CHILI_POOBURGER);
    public static final ItemEntry<SimpleFeedableItem> GOLDEN_POOBURGER = registerFood("golden_pooburger", PFoods.GOLDEN_POOBURGER);
    public static final ItemEntry<SimpleFeedableItem> WITHER_POOBURGER = registerFood("wither_pooburger", PFoods.WITHER_POOBURGER);
    public static final ItemEntry<SimpleFeedableItem> FASTING_PILL = registerFood("fasting_pill", PFoods.FASTING_PILL);
    public static final ItemEntry<SimpleFeedableItem> POOP_PASTA = registerFood("poop_pasta", PFoods.POOP_PASTA);
    public static final ItemEntry<SimpleFeedableItem> POODDING = registerFood("poodding", PFoods.POODDING);

    // 作物与虫类材料
    public static final ItemEntry<SimpleFeedableItem> BAKED_MAGGOTS = registerFood("baked_maggots", PFoods.BAKED_MAGGOTS);
    public static final ItemEntry<FeedableBlockItem> MAGGOTS_SEEDS = PoCreativeItems.place(
            registerItem("maggots_seeds", props -> new FeedableBlockItem(
                    PoBlocks.MAGGOTS.get(), new Item.Properties().food(PFoods.MAGGOTS_SEEDS).stacksTo(88))),
            Placement.HIDDEN);
    public static final Map<DyeColor, ItemEntry<Item>> COLORED_MAGGOTS = registerColoredMaggots();

    public static final ItemEntry<FeedableBlockItem> ROUNDWORM = registerItem("roundworm",
            props -> new FeedableBlockItem(PoBlocks.ROUNDWORM_VINES.get(), new Item.Properties().food(PFoods.ROUNDWORM).stacksTo(88)));
    public static final ItemEntry<ChiliItem> DRAGON_BREATH_CHILI = registerItem("dragon_breath_chili",
            props -> new ChiliItem(PoBlocks.CHILI_VINES.get(), PFoods.apply(props, PFoods.DRAGON_BREATH_CHILI)));
    public static final ItemEntry<DragonFruitRItem> KING_OF_DRAGON_FRUIT = registerItem("king_of_dragon_fruit",
            props -> new DragonFruitRItem(props.food(PFoods.KING_OF_DRAGON_FRUIT)));
    public static final ItemEntry<ScalePelletItem> SHRINKING_PELLET = REGISTRATE
            .item("shrinking_pellet", props -> new ScalePelletItem(props.food(PFoods.SCALE_PELLET), -0.25))
            .lang("Mini Mushroom")
            .register();
    public static final ItemEntry<ScalePelletItem> GROWING_PELLET = REGISTRATE
            .item("growing_pellet", props -> new ScalePelletItem(props.food(PFoods.SCALE_PELLET), 0.25))
            .lang("Giant Mushroom")
            .register();
    public static final ItemEntry<Item> SLUG = registerItem("slug", Item::new);
    public static final ItemEntry<Item> POWER_SLUG = registerItem("power_slug", Item::new);
    public static final ItemEntry<SnailShellItem> SNAIL_SHELL = registerSnailShell("snail_shell", "yellow");
    public static final ItemEntry<SnailShellItem> RED_SNAIL_SHELL = registerSnailShell("red_snail_shell", "red");
    public static final ItemEntry<SnailShellItem> BROWN_SNAIL_SHELL = registerSnailShell("brown_snail_shell", "brown");
    public static final ItemEntry<SnailShellItem> BLACK_SNAIL_SHELL = registerSnailShell("black_snail_shell", "black");

    // 厕所工具
    public static final ItemEntry<ToiletPlugItem> TOILET_PLUG = registerItemNoModel("toilet_plug",
            props -> new ToiletPlugItem(props.attributes(ToiletPlugItem.createWeaponAttributes())
                    .stacksTo(1)));
    public static final ItemEntry<PoopSkyWandItem> POOPSKY_WAND = registerHandheldItem("poopsky_wand",
            props -> new PoopSkyWandItem(props.attributes(ToiletPlugItem.createWeaponAttributes())
                    .stacksTo(1)));
    public static final ItemEntry<ToiletLinkerItem> TOILET_PLUG_WAND = registerItem("toilet_plug_wand",
            props -> new ToiletLinkerItem(props.attributes(ToiletPlugItem.createWeaponAttributes())
                    .component(PoComponents.TOILET_COMPONENT, ToiletComponent.EMPTY)
                    .stacksTo(1)));

    public static final ItemEntry<DragonFruitWandItem> DRAGON_FRUIT_WAND = registerHandheldItem("dragon_fruit_wand",
            props -> new DragonFruitWandItem(props.attributes(PickaxeItem.createAttributes(PToolTiers.MILOS, 1.0F, -2.8F))));

    // 凶兆装备
    public static final ItemEntry<Item> OMINOUS_FILTHY_INGOT = registerItem("ominous_filthy_ingot", Item::new);
    public static final ItemEntry<MilosSwordItem> MILOS_SWORD = registerItemNoModel("milos_sword",
            prop -> new MilosSwordItem(prop
                    .durability(4088)
                    .repairable(OMINOUS_FILTHY_INGOT.get())
                    .attributes(MilosSwordItem.createAttributes(2, 11, -3.2F))));

    public static final ItemEntry<OmenArmorItem> OMEN_HELMET = registerItemNoModel("omen_helmet",
            prop -> new OmenArmorItem(PArmorMaterials.OMEN_ARMOR_MATERIAL, ArmorType.HELMET,
                    prop));
    public static final ItemEntry<Item> OMEN_CHESTPLATE = registerItemNoModel("omen_chestplate",
            prop -> new Item(prop.humanoidArmor(PArmorMaterials.OMEN_ARMOR_MATERIAL, ArmorType.CHESTPLATE)));
    public static final ItemEntry<Item> OMEN_LEGGINGS = registerItemNoModel("omen_leggings",
            prop -> new Item(prop.humanoidArmor(PArmorMaterials.OMEN_ARMOR_MATERIAL, ArmorType.LEGGINGS)));
    public static final ItemEntry<Item> OMEN_BOOTS = registerItemNoModel("omen_boots",
            prop -> new Item(prop.humanoidArmor(PArmorMaterials.OMEN_ARMOR_MATERIAL, ArmorType.BOOTS)));

    public static final ItemEntry<SmithingTemplateItem> OMEN_UPGRADE_SMITHING_TEMPLATE = registerItem("omen_upgrade_smithing_template",
            OmenSmithingTemplateItem::createOmenUpgradeTemplate);

    // 道具
    public static final ItemEntry<FlyCatcherItem> FLY_CATCHER = registerItemNoModel("fly_catcher",
            props -> new FlyCatcherItem(props.stacksTo(1).durability(88)));
    public static final ItemEntry<Item> POOP_ON_A_STICK = registerItemNoModel("poop_on_a_stick",
            props -> new FoodOnAStickItem<>(props.durability(64), PoEntityType.FLY.get(), 7));
    public static final ItemEntry<JinKeLaItem> JINKELA = registerItem("jinkela", JinKeLaItem::new);
    public static final ItemEntry<ReturnTotemItem> RETURN_TOTEM = registerItem("return_totem",
            props -> new ReturnTotemItem(props.stacksTo(8)));
    public static final ItemEntry<Item> TOTEM_OF_UNPOOPING = REGISTRATE.item("totem_of_unpooping",
                    props -> new Item(props.stacksTo(8)))
            .setData(ProviderType.LANG, NonNullBiConsumer.noop())
            .register();
    public static final ItemEntry<TokenItem> TOKEN = registerItem("token",
            props -> new TokenItem(props.stacksTo(88)));
    public static final ItemEntry<GachaponItem> GACHAPON = PoCreativeItems.place(
            registerItem("gachapon", props -> new GachaponItem(props.stacksTo(16))),
            Placement.GACHAPON_COLORS);
    public static final ItemEntry<RoundwormPipeItem> ITEM_ROUNDWORM = REGISTRATE
            .item("item_roundworm", props -> new RoundwormPipeItem(props, 0))
            .lang("Carrier Maggot")
            .register();
    public static final ItemEntry<RoundwormPipeItem> FLUID_ROUNDWORM = REGISTRATE
            .item("fluid_roundworm", props -> new RoundwormPipeItem(props, 1))
            .lang("Roundworm Pipe")
            .model((ctx, prov) -> {})
            .register();
    public static final ItemEntry<RoundwormPipeItem> ENERGY_ROUNDWORM = REGISTRATE
            .item("energy_roundworm", props -> new RoundwormPipeItem(props, 2))
            .lang("Large Intestine Pipe")
            .register();
    public static final ItemEntry<ClayFigureItem> CLAY_FIGURE = registerItemNoModel("clay_figure", ClayFigureItem::new);
    public static final ItemEntry<Item> PENROSE_MATERIAL = REGISTRATE.item("penrose_material", Item::new)
            .lang("Penrose Structure")
            .model((ctx, prov) -> {})
            .register();

    // 矿物与工具
    public static final ItemEntry<Item> SPALL = registerItem("spall", Item::new);
    public static final ItemEntry<Item> SPALL_SWORD = registerHandheldItem("spall_sword",
            prop -> new Item(prop.sword(ToolMaterial.STONE, 3, -2.4F)));

    public static final ItemEntry<Item> SPALL_SHOVEL = registerHandheldItem("spall_shovel",
            prop -> new Item(prop.shovel(ToolMaterial.STONE, 1.5F, -3.0F)));
    public static final ItemEntry<Item> SPALL_PICKAXE = registerHandheldItem("spall_pickaxe",
            prop -> new Item(prop.pickaxe(ToolMaterial.STONE, 1.0F, -2.8F)));
    public static final ItemEntry<Item> SPALL_AXE = registerHandheldItem("spall_axe",
            prop -> new Item(prop.axe(ToolMaterial.STONE, 6.0F, -3.2F)));
    public static final ItemEntry<Item> SPALL_HOE = registerHandheldItem("spall_hoe",
            prop -> new Item(prop.hoe(ToolMaterial.STONE, -1.0F, -2.0F)));

    public static final ItemEntry<Item> SALTPETER_SHARD = REGISTRATE.item("saltpeter_shard", Item::new)
            .lang("Saltpeter")
            .register();
    public static final ItemEntry<Item> UREA = registerItem("urea", Item::new);

    public static final ItemEntry<UrineBottleItem> URINE_BOTTLE = registerItem("urine_bottle",
            prop -> new UrineBottleItem(PFoods.apply(prop
                    .craftRemainder(Items.GLASS_BOTTLE), PFoods.URINE_BOTTLE)
                    .stacksTo(18)
            ));
    public static final ItemEntry<Item> END_MATTER_BOTTLE = registerItem("end_matter_bottle",
            props -> new Item(props.craftRemainder(Items.GLASS_BOTTLE).stacksTo(18)));

    public static final ItemEntry<BucketItem> URINE_BUCKET = PoFluids.URINE_BUCKET;
    public static final ItemEntry<BucketItem> END_MATTER_BUCKET = PoFluids.END_MATTER_BUCKET;

    // 唱片与游戏盘
    public static final ItemEntry<Item> LAWRENCE_MUSIC_DISC = registerMusicDisc("music_disc_lawrence", PoSoundEvents.LAWRENCE_KEY);
    public static final ItemEntry<Item> LIGHT_DANCE_MUSIC_DISC = registerMusicDisc("music_disc_light_dance", PoSoundEvents.LIGHT_DANCE_KEY);
    public static final ItemEntry<Item> MOON_BOWL_MUSIC_DISC = registerMusicDisc("music_disc_moon_bowl", PoSoundEvents.MOON_BOWL_KEY);
    public static final ItemEntry<Item> THEME_MUSIC_DISC = registerMusicDisc("music_disc_theme", PoSoundEvents.THEME_KEY);

    public static final ItemEntry<GameDiskItem> GAME_DISK_ROUNDWORM =
            registerGameDisk("game_disk_roundworm", "gamedisks.roundworm", ChatFormatting.YELLOW);
    public static final ItemEntry<GameDiskItem> GAME_DISK_BLOCKTRIS =
            registerGameDisk("game_disk_blocktris", "gamedisks.blocktris", ChatFormatting.YELLOW);
    public static final ItemEntry<GameDiskItem> GAME_DISK_TOUHOU =
            registerGameDisk("game_disk_touhou", "gamedisks.touhou", ChatFormatting.RED);
    public static final ItemEntry<GameDiskItem> GAME_DISK_PONG =
            registerGameDisk("game_disk_pong", "gamedisks.pong", ChatFormatting.YELLOW);
    public static final ItemEntry<GameDiskItem> GAME_DISK_800 =
            registerGameDisk("game_disk_800", "gamedisks.800", ChatFormatting.AQUA);
    public static final ItemEntry<GameDiskItem> GAME_DISK_POP_SWEEP =
            registerGameDisk("game_disk_pop_sweep", "gamedisks.pop_sweep", ChatFormatting.GOLD);

    // 载具
    public static final ItemEntry<FlushToiletCartItem> FLUSH_TOILET_CART = registerItem("flush_toilet_cart",
            props -> new FlushToiletCartItem(PoEntityType.FLUSH_TOILET_CART, props.stacksTo(1)));
    public static final ItemEntry<FlushToiletCartItem> GOLDEN_FLUSH_TOILET_CART = registerItem("golden_flush_toilet_cart",
            props -> new FlushToiletCartItem(PoEntityType.GOLDEN_FLUSH_TOILET_CART, props.stacksTo(1)));
    public static final ItemEntry<PopMinecartItem> POP_TNT_MINECART = REGISTRATE.item("pop_tnt_minecart",
            props -> new PopMinecartItem(PoEntityType.POP_TNT_MINECART, props.stacksTo(1)))
            .model(() -> (ctx, prov) -> prov.generateFlatItem(ctx.get(), prov.modItemTexture("poop_minecart")))
            .lang("Minecart with POP")
            .register();
    public static final ItemEntry<PoBoatItem> GINKGO_BOAT = registerItem("ginkgo_boat",
            props -> new PoBoatItem(PoEntityType.GINKGO_BOAT.get(), props.stacksTo(1)));
    public static final ItemEntry<PoBoatItem> PRIMO_BOAT = registerItem("primo_boat",
            props -> new PoBoatItem(PoEntityType.PRIMO_BOAT.get(), props.stacksTo(1)));
    public static final ItemEntry<PoBoatItem> GINKGO_CHEST_BOAT = REGISTRATE.item("ginkgo_chest_boat",
                    props -> new PoBoatItem(PoEntityType.GINKGO_CHEST_BOAT.get(), props.stacksTo(1)))
            .lang("Ginkgo Boat with Chest")
            .register();
    public static final ItemEntry<PoBoatItem> PRIMO_CHEST_BOAT = REGISTRATE.item("primo_chest_boat",
                    props -> new PoBoatItem(PoEntityType.PRIMO_CHEST_BOAT.get(), props.stacksTo(1)))
            .lang("Primo Boat with Chest")
            .register();
    public static final ItemEntry<SpawnEggItem> POOLIME_SPAWN_EGG = registerItemNoModel("poolime_spawn_egg",
            prop -> new SpawnEggItem(prop.spawnEgg(PoEntityType.POOLIME.get())));
    public static final ItemEntry<SpawnEggItem> FLY_SPAWN_EGG = registerItemNoModel("fly_spawn_egg",
            prop -> new SpawnEggItem(prop.spawnEgg(PoEntityType.FLY.get())));

    // 刷怪蛋与苍蝇
    public static final ItemEntry<DeferredSpawnEggItem> POOLIME_SPAWN_EGG =
            registerSpawnEgg("poolime_spawn_egg", PoEntityType.POOLIME, 0x7D5F36, 0x5E4228);
    public static final ItemEntry<DeferredSpawnEggItem> FLY_SPAWN_EGG =
            registerSpawnEgg("fly_spawn_egg", PoEntityType.FLY, 0x3B4346, 0x900D2D);
    public static final ItemEntry<DeferredSpawnEggItem> POP_CHICKEN_SPAWN_EGG =
            registerSpawnEgg("pop_chicken_spawn_egg", PoEntityType.POP_CHICKEN, 0xA1A1A1, 0x8B5A2B);
    public static final ItemEntry<DeferredSpawnEggItem> SNAIL_SPAWN_EGG =
            registerSpawnEgg("snail_spawn_egg", PoEntityType.SNAIL, 0xF2E9D3, 0xA09D90);
    public static final ItemEntry<DeferredSpawnEggItem> DUNG_BEETLE_SPAWN_EGG =
            registerSpawnEgg("dung_beetle_spawn_egg", PoEntityType.DUNG_BEETLE, 0x1E1D1B, 0x6F5138);

    public static final ItemEntry<FlyItem> FLY = PoCreativeItems.place(
            registerItemNoModel("fly", props -> new FlyItem(props.stacksTo(88))),
            Placement.HIDDEN);

    public static final ItemEntry<TimeBellItem> TIME_BELL = registerItem("time_bell",
            props -> new TimeBellItem(props.stacksTo(1)));

    public static List<Item> getAllItems() {
        var registrateItems = REGISTRATE.getAll(Registries.ITEM).stream()
                .map(DeferredHolder::get)
                .toList();
        ArrayList<Item> ordered = new ArrayList<>(registrateItems);
        List<String> migratedOrder = List.of(
                "maggots_block", "roundworm_block", "poop_log", "poop_wood", "poop_empty_log",
                "stripped_poop_log", "stripped_poop_wood", "stripped_poop_empty_log", "ginkgo_log",
                "ginkgo_wood", "stripped_ginkgo_log", "stripped_ginkgo_wood", "ginkgo_planks",
                "ginkgo_stairs", "ginkgo_slab", "ginkgo_vertical_slab", "ginkgo_button",
                "ginkgo_pressure_plate", "ginkgo_fence", "ginkgo_fence_gate", "ginkgo_door",
                "ginkgo_trapdoor", "primo_stem", "primo_hyphae", "stripped_primo_stem",
                "stripped_primo_hyphae", "primo_planks", "primo_stairs", "primo_slab",
                "primo_vertical_slab", "primo_button", "primo_pressure_plate", "primo_fence",
                "primo_fence_gate", "primo_door", "primo_trapdoor", "poop_leaves", "poop_leaves_iron",
                "poop_leaves_gold", "ginkgo_leaves", "primo_cap", "glow_primo_cap", "poop_sapling",
                "ginkgo_sapling", "primo_fungus", "glow_primo_fungus", "saltpeter_block",
                "saltpeter_cluster", "large_saltpeter_bud", "medium_saltpeter_bud", "small_saltpeter_bud",
                "red_arcade", "blue_arcade", "gacha_machine", "wooden_toilet", "hard_toilet",
                "flush_toilet", "golden_flush_toilet", "ginkgo_toilet", "portable_toilet", "urine_liquid"
        );
        Map<String, Integer> ranks = IntStream.range(0, migratedOrder.size()).boxed()
                .collect(java.util.stream.Collectors.toMap(migratedOrder::get, index -> index));
        List<Item> migrated = ordered.stream()
                .filter(item -> ranks.containsKey(BuiltInRegistries.ITEM.getKey(item).getPath()))
                .sorted(java.util.Comparator.comparingInt(item -> ranks.get(BuiltInRegistries.ITEM.getKey(item).getPath())))
                .toList();
        int migratedIndex = 0;
        for (int index = 0; index < ordered.size(); index++) {
            if (ranks.containsKey(BuiltInRegistries.ITEM.getKey(ordered.get(index)).getPath())) {
                ordered.set(index, migrated.get(migratedIndex++));
            }
        }
        return ordered;
    }

    private static Map<DyeColor, ItemEntry<Item>> registerColoredMaggots() {
        Map<DyeColor, ItemEntry<Item>> items = new EnumMap<>(DyeColor.class);
        for (DyeColor color : DyeColor.values()) {
            if (color != DyeColor.WHITE) {
                String colorName = Arrays.stream(color.getName().split("_"))
                        .map(StringUtils::capitalize)
                        .collect(Collectors.joining(" "));
                ItemEntry<Item> entry = REGISTRATE.item("maggots_seeds_" + color.getName(), Item::new)
                        .lang(colorName + " Maggots")
                        .register();
                items.put(color, PoCreativeItems.place(entry, Placement.HIDDEN));
            }
        }
        return Map.copyOf(items);
    }

    private static ItemEntry<DeferredSpawnEggItem> registerSpawnEgg(
            String name, NonNullSupplier<? extends EntityType<? extends Mob>> entityType, int backgroundColor, int highlightColor
    ) {
        return PoCreativeItems.place(
                registerItemNoModel(name, props -> new DeferredSpawnEggItem(entityType, backgroundColor, highlightColor, props)),
                Placement.MOBS);
    }

    private static ItemEntry<GameDiskItem> registerGameDisk(String name, String titleKey, ChatFormatting color) {
        return REGISTRATE.item(name,
                        props -> new GameDiskItem(props.rarity(Rarity.RARE), Component.translatable(titleKey).withStyle(color)))
                .lang("Game Disk")
                .register();
    }

    private static ItemEntry<SnailShellItem> registerSnailShell(String name, String color) {
        return REGISTRATE.item(name, props -> new SnailShellItem(color,
                        props.attributes(ItemAttributeModifiers.builder()
                                .add(Attributes.ARMOR,
                                        new AttributeModifier(PoopSky.loc("snail_shell"), 4, AttributeModifier.Operation.ADD_VALUE),
                                        EquipmentSlotGroup.CHEST)
                                .build()).rarity(Rarity.RARE)))
                .model((ctx, prov) -> {
                })
                .lang("Snail Shell")
                .register();
    }

    private static <T extends Item> ItemEntry<T> registerItem(String name, NonNullFunction<Item.Properties, T> factory) {
        return REGISTRATE.item(name, factory).register();
    }

    private static ItemEntry<SimpleFeedableItem> registerFood(String name, FoodProperties food) {
        return registerItem(name, props -> new SimpleFeedableItem(PFoods.apply(props, food).stacksTo(88)));
    }

    private static ItemEntry<Item> registerMusicDisc(String name, ResourceKey<JukeboxSong> song) {
        return registerItem(name,
                props -> new Item(props.jukeboxPlayable(song)
                        .rarity(Rarity.RARE)
                        .stacksTo(1)));
    }

    private static <T extends Item> ItemEntry<T> registerHandheldItem(String name, NonNullFunction<Item.Properties, T> factory) {
        return REGISTRATE.item(name, factory)
                .model(() -> (ctx, prov) -> prov.generateFlatItem(ctx.get(), ModelTemplates.FLAT_HANDHELD_ITEM, prov.modItemTexture(ctx.getName())))
                .register();
    }

    private static <T extends Item> ItemEntry<T> registerItemNoModel(String name, NonNullFunction<Item.Properties, T> factory) {
        return REGISTRATE.item(name, factory).model(() -> (ctx, prov) -> {
        }).register();
    }

    public static void register() {
    }
}
