package com.altnoir.poopsky;

import com.altnoir.abysslib.creative.BannerStyle;
import com.altnoir.abysslib.creative.CreativeTabSection;
import com.altnoir.abysslib.creative.SectionedCreativeModeTab;
import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.util.entry.RegistryEntry;
import com.altnoir.poopsky.compat.PoMods;
import com.altnoir.poopsky.content.FlyTypeManager;
import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.item.p.FlyItem;
import com.altnoir.poopsky.content.item.p.GachaponItem;
import com.altnoir.poopsky.content.item.p.ToiletBlockItem;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.FlyTypes;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoCreativeItems;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Objects;

public class PoItemGroups {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    public static final String POOPSKY_TAB_KEY = "itemgroup.poopsky";
    public static final String POOPSKY_DECO_TAB_KEY = "itemgroup.poopsky_deco";

    private static final BannerStyle BANNER = BannerStyle.colors(
            0xFF4A3728,  // 背景
            0xFF6B5440,  // 暗边框
            0xFF8B7355,  // 亮边框
            0xFFD4C4A8   // 文字
    );

    public static final CreativeTabSection TS_ITEMS = section("itemGroup.poopsky.section.items");
    public static final CreativeTabSection TS_BLOCKS = section("itemGroup.poopsky.section.blocks");
    public static final CreativeTabSection TS_FLIES = section("itemGroup.poopsky.section.flies");
    public static final CreativeTabSection TS_MOBS = section("itemGroup.poopsky.section.mobs");
    public static final CreativeTabSection TS_POTIONS = section("itemGroup.poopsky.section.potions");

    public static final CreativeTabSection TS_DECO_MATERIALS = section("itemGroup.poopsky_deco.section.materials");
    public static final CreativeTabSection TS_DECO_TILES = section("itemGroup.poopsky_deco.section.tiles");
    public static final CreativeTabSection TS_DECO_TOILETS = section("itemGroup.poopsky_deco.section.toilets");

    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> POOPSKY_TAB = REGISTRATE.generic("poopsky",
            Registries.CREATIVE_MODE_TAB, () ->
                    SectionedCreativeModeTab.configure(
                            CreativeModeTab.builder()
                                    .title(Component.translatable(POOPSKY_TAB_KEY))
                                    .icon(PoBlocks.FLUSH_TOILET::asStack),
                            BANNER,
                            PoItemGroups::populateBasicSections,
                            TS_ITEMS,
                            TS_BLOCKS,
                            TS_FLIES,
                            TS_MOBS,
                            TS_POTIONS
                    ).build()
    ).register();

    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> POOPSKY_DECORATIVE = REGISTRATE.generic("poopsky_deco",
            Registries.CREATIVE_MODE_TAB, () ->
                    SectionedCreativeModeTab.configure(
                            CreativeModeTab.builder()
                                    .title(Component.translatable(POOPSKY_DECO_TAB_KEY))
                                    .icon(PoBlocks.BROWN_TILE_BLOCK::asStack),
                            BANNER,
                            parameters -> populateDecorativeSections(),
                            TS_DECO_MATERIALS,
                            TS_DECO_TILES,
                            TS_DECO_TOILETS
                    ).build()
    ).register();

    private static void populateBasicSections(CreativeModeTab.ItemDisplayParameters parameters) {
        for (var entry : REGISTRATE.getAll(Registries.ITEM)) {
            Item item = entry.get();
            if (item == Items.AIR) {
                continue;
            }
            switch (PoCreativeItems.placement(entry.getId())) {
                case BASIC_ITEMS -> TS_ITEMS.add(item);
                case FUNCTIONAL_BLOCKS, FUNCTIONAL_AND_BUILDING_BLOCKS -> TS_BLOCKS.add(item);
                case MOBS -> TS_MOBS.add(item);
                case GACHAPON_COLORS -> addGachaponColors();
                default -> {
                }
            }
        }

        addMobGachapons(parameters.holders());
        addFliesAndMaggots();
        addPotions(parameters);
    }

    private static void addGachaponColors() {
        for (String color : GachaponItem.COLORS) {
            TS_ITEMS.add(() -> GachaponItem.withColor(color));
        }
    }

    private static void addMobGachapons(HolderLookup.Provider registries) {
        registries
                .lookup(Registries.ENTITY_TYPE)
                .flatMap(registry -> registry.get(PoTags.EntityTypes.GACHAPON_MOB))
                .ifPresent(holders -> holders.forEach(holder -> TS_MOBS.add(() ->
                        GachaponItem.withColorAndMob(GachaponItem.PINK, Objects.requireNonNull(holder.getKey()).identifier().toString())
                )));
    }

    private static void addFliesAndMaggots() {
        for (String id : FlyTypeManager.INSTANCE.getFlyTypes()) {
            if (isFlyVisible(id)) {
                TS_FLIES.add(() -> FlyItem.withType(id));
            }
        }

        TS_FLIES.add(PoItems.MAGGOTS_SEEDS.get());
        for (var color : DyeColor.values()) {
            if (color != DyeColor.WHITE) {
                TS_FLIES.add(PoItems.COLORED_MAGGOTS.get(color).get());
            }
        }
    }

    private static void populateDecorativeSections() {
        for (var entry : REGISTRATE.getAll(Registries.ITEM)) {
            switch (PoCreativeItems.placement(entry.getId())) {
                case BUILDING_BLOCKS, FUNCTIONAL_AND_BUILDING_BLOCKS -> TS_DECO_MATERIALS.add(entry.get());
                case TILES -> TS_DECO_TILES.add(entry.get());
                default -> {
                }
            }
        }

        addToiletTypes(ToiletType.Category.WOOD, PoBlocks.WOODEN_TOILET.asItem());
        addToiletTypes(ToiletType.Category.HARD, PoBlocks.HARD_TOILET.asItem());
    }

    private static void addToiletTypes(ToiletType.Category category, Item toiletItem) {
        for (var type : ToiletType.getByCategory(category).values()) {
            TS_DECO_TOILETS.add(() -> ToiletBlockItem.withType(Block.byItem(toiletItem), type));
        }
    }

    private static CreativeTabSection section(String translationKey) {
        return new CreativeTabSection(translationKey);
    }

    public static List<String> translationKeys() {
        return List.of(
                POOPSKY_TAB_KEY,
                POOPSKY_DECO_TAB_KEY,
                TS_ITEMS.translationKey(),
                TS_BLOCKS.translationKey(),
                TS_FLIES.translationKey(),
                TS_MOBS.translationKey(),
                TS_POTIONS.translationKey(),
                TS_DECO_MATERIALS.translationKey(),
                TS_DECO_TILES.translationKey(),
                TS_DECO_TOILETS.translationKey()
        );
    }

    private static boolean isFlyVisible(String id) {
        if (FlyTypes.ZINC.id().equals(id)) {
            return PoMods.CREATE.isLoaded();
        }
        if (FlyTypes.CERTUS.id().equals(id) || FlyTypes.SKY_DUST.id().equals(id)) {
            return PoMods.AE2.isLoaded();
        }
        if (FlyTypes.OSMIUM.id().equals(id) || FlyTypes.TIN.id().equals(id) || FlyTypes.LEAD.id().equals(id)
                || FlyTypes.URANIUM.id().equals(id) || FlyTypes.FLUORITE.id().equals(id)) {
            return PoMods.MEKANISM.isLoaded();
        }
        return true;
    }

    private static void addPotions(CreativeModeTab.ItemDisplayParameters parameters) {
        parameters.holders()
                .lookup(Registries.POTION)
                .ifPresent(potions -> List.of(Items.TIPPED_ARROW, Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)
                        .forEach(item -> addPotions(potions, item, parameters.enabledFeatures())));
    }

    private static void addPotions(HolderLookup<Potion> potions, Item item, FeatureFlagSet requiredFeatures) {
        potions.listElements()
                .filter(reference -> reference.value().isEnabled(requiredFeatures))
                .filter(reference -> reference.key().identifier().getNamespace().equals(PoopSky.MOD_ID))
                .map(reference -> PotionContents.createItemStack(item, reference))
                .forEach(TS_POTIONS::add);
    }

    public static void register() {
    }
}
