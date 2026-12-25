package com.altnoir.poopsky.impl;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.painting.PaintingVariant;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public class PoTags {
    public interface Blocks {
        TagKey<Block> DRAGON_FRUIT_WAND_MINEABLE = create("mineable/dragon_fruit_wand");
        TagKey<Block> TOILET_BLOCKS = create("toilet_blocks");
        TagKey<Block> FLUSH_TOILET_BLOCKS = create("flush_toilet_blocks");
        TagKey<Block> POOP_BLOCKS = create("poop_blocks");
        TagKey<Block> POOP_BUILDING_BLOCKS = create("poop_building_blocks");
        TagKey<Block> EMPTY_LOGS = create("empty_logs");
        TagKey<Block> GINKGO_LOGS = create("ginkgo_logs");
        TagKey<Block> PRIMO_STEMS = create("primo_stems");
        TagKey<Block> TILE_BLOCKS = create("tile_blocks");
        TagKey<Block> ARCADES = create("arcades");

        TagKey<Block> POOP_PATCH = create("poop_block");
        TagKey<Block> CHILI_POOP_PATCH = create("chili_poop_block");
        TagKey<Block> GOLDEN_POOP_PATCH = create("golden_poop_block");
        TagKey<Block> POOP_SAND_PATCH = create("poop_sands");
        TagKey<Block> RAW_SAPLING_POOP_BLOCK = create("raw_sapling_poop_block");
        TagKey<Block> RAW_SEA_POOP_BLOCK = create("raw_sea_poop_block");
        TagKey<Block> RAW_WITHER_POOP_BLOCK = create("raw_wither_poop_block");
        TagKey<Block> WATER_BLOCK = create("water_block");

        TagKey<Block> POOP_TNT_DESTROY = create("poop_tnt_destroy");
        TagKey<Block> POOP_TNT_REPLACEABLE = create("poop_tnt_replaceable");
        TagKey<Block> MYCELIUM_REPLACEABLE = create("mycelium_replaceable");
        TagKey<Block> BREEDING_CHEST_ACCELERATOR = create("breeding_chest_accelerator");
        TagKey<Block> BREEDING_CHEST_PARALLELISM = create("breeding_chest_parallelism");
        TagKey<Block> FLY_LOVE = create("fly_love");
        TagKey<Block> POOP_FARMLAND_AUTO = create("poop_farmland_auto");
        TagKey<Block> MAGGOTS_CHUNK_LOADER_BASE_BLOCKS = create("maggots_chunk_loader_base_blocks");
        // Compat
        TagKey<Block> FAN_PROCESSING_CATALYSTS_DIGESTING = create("fan_processing_catalysts/digesting");

        private static TagKey<Block> create(String name) {
            return TagKey.create(Registries.BLOCK, PoopSky.loc(name));
        }
    }

    public interface Items {
        TagKey<Item> DUNG_BEETLE_TRIM_TEMPLATES = create("dung_beetle_trim_templates");
        TagKey<Item> POOPS = create("poops");
        TagKey<Item> SHITS = create("shits");
        TagKey<Item> FECES = create("feces");
        TagKey<Item> MAGGOTS = create("maggots");
        TagKey<Item> POOP_BLOCKS = create("poop_blocks");
        TagKey<Item> TOILET_BLOCKS = create("toilet_blocks");
        TagKey<Item> FLUSH_TOILET_BLOCKS = create("flush_toilet_blocks");
        TagKey<Item> CAN_COMPOSTABLE = create("can_compooper");
        TagKey<Item> GINKGO_LOGS = create("ginkgo_logs");
        TagKey<Item> PRIMO_STEMS = create("primo_stems");
        TagKey<Item> PRIMO_FUNGI = create("primo_fungi");
        TagKey<Item> TILE_BLOCKS = create("tile_blocks");
        TagKey<Item> TILE_STAIRS = create("tile_stairs");
        TagKey<Item> TILE_SLABS = create("tile_slabs");
        TagKey<Item> TILE_VERTICAL_SLABS = create("tile_vertical_slabs");
        TagKey<Item> TILE_WALLS = create("tile_walls");
        TagKey<Item> ARCADES = create("arcades");
        TagKey<Item> GAME_DISKS = create("game_disks");

        TagKey<Item> FLUSH_TOILET_SAVE = create("flush_toilet_save");
        TagKey<Item> BREEDING_CHEST_ACCELERATOR = create("breeding_chest_accelerator");
        TagKey<Item> BREEDING_CHEST_PARALLELISM = create("breeding_chest_parallelism");
        TagKey<Item> FLY_LIKE = create("fly_like");
        TagKey<Item> POP_CHICKEN_LIKE = create("pop_chicken_like");
        TagKey<Item> SNAIL_LIKE = create("snail_like");
        TagKey<Item> SNAIL_SHELLS = create("snail_shells");

        TagKey<Item> VILLAGER_LIKE = create("villager_like");

        TagKey<Item> POOP_MOONCAKES = create("poop_mooncakes");
        TagKey<Item> REPAIRS_OMEN_ARMOR = create("repairs_omen_armor");
        TagKey<Item> EGG = tag("foods/eggs");
        TagKey<Item> PASTA = tag("foods/pasta");
        TagKey<Item> SOUP = tag("foods/soup");

        TagKey<Item> UPRIGHT_ON_BELT = createCreate("upright_on_belt");

        private static TagKey<Item> create(String name) {
            return TagKey.create(Registries.ITEM, PoopSky.loc(name));
        }

        private static TagKey<Item> tag(String name) {
            return ItemTags.create(Identifier.fromNamespaceAndPath("c", name));
        }

        private static TagKey<Item> createCreate(String name) {
            return ItemTags.create(Identifier.fromNamespaceAndPath("create", name));
        }

    }

    public interface EntityTypes {
        TagKey<EntityType<?>> IGNORES_BLEEDING = create("ignore_bleeding");
        TagKey<EntityType<?>> GACHAPON_MOB = create("gachapon_mob");

        TagKey<EntityType<?>> RETAIN_IN_SUB_LEVEL = createSable("retain_in_sub_level");
        TagKey<EntityType<?>> DESTROY_WITH_SUB_LEVEL = createSable("destroy_with_sub_level");

        private static TagKey<EntityType<?>> create(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, PoopSky.loc(name));
        }

        private static TagKey<EntityType<?>> createSable(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, PoMods.SABLE.rl(name));
        }
    }

    public interface Fluids {
        TagKey<Fluid> FAN_PROCESSING_CATALYSTS_DIGESTING = create("fan_processing_catalysts/digesting");

        private static TagKey<Fluid> create(String name) {
            return TagKey.create(Registries.FLUID, PoopSky.loc(name));
        }
    }

    public interface DamageTypes {
        TagKey<DamageType> BYPASSES_BLEEDING = create("bypass_bleeding");

        private static TagKey<DamageType> create(String name) {
            return TagKey.create(Registries.DAMAGE_TYPE, PoopSky.loc(name));
        }
    }

    public class PaintingVariantTags {
        public static final TagKey<PaintingVariant> PLACEABLE = create("placeable");

        private static TagKey<PaintingVariant> create(String name) {
            return TagKey.create(Registries.PAINTING_VARIANT, AbyssLib.mcloc(name));
        }
    }
}
