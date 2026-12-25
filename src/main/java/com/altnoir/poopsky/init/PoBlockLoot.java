package com.altnoir.poopsky.init;

import net.minecraft.core.component.predicates.DataComponentPredicates;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import com.altnoir.abysslib.reginth.providers.loot.ReginthBlockLootTables;
import com.altnoir.poopsky.content.SetToiletTypeFunction;
import com.altnoir.poopsky.content.block.ChiliVines;
import com.altnoir.poopsky.content.block.PigstyPart;
import com.altnoir.poopsky.content.block.p.*;
import net.minecraft.advancements.criterion.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.*;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.*;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.List;
import java.util.stream.IntStream;

final class PoBlockLoot {
    private static final float[] LEAVES_SAPLING_CHANCES = {0.1F, 0.125F, 0.25F, 0.5F};
    private static final float[] LEAVES_STICK_CHANCES = {0.05F, 0.075F, 0.1F, 0.125F, 0.25F};

    private PoBlockLoot() {
    }

    static void createPoopFarmlandDrops(ReginthBlockLootTables loot, Block block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(ExplosionCondition.survivesExplosion())
                        .add(LootItem.lootTableItem(PoBlocks.POOP_BLOCK.get()))));
    }

    static void createCompooperDrops(ReginthBlockLootTables loot, CompooperBlock block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(EntryGroup.list(
                                loot.applyExplosionDecay(block, LootItem.lootTableItem(block)),
                                LootItem.lootTableItem(PoItems.SAPLING_POOP_BALL.get())
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(CompooperBlock.POOP_LEVEL, CompooperBlock.READY)))))));
    }

    static void createUrineCompooperDrops(ReginthBlockLootTables loot, UrineCompooperBlock block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(EntryGroup.list(
                                loot.applyExplosionDecay(block, LootItem.lootTableItem(PoBlocks.COMPOOPER.get())),
                                LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get())
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(UrineCompooperBlock.MAGGOTS, true)))))));
    }

    static void createPigstyDrops(ReginthBlockLootTables loot, PigstyBlock block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .when(ExplosionCondition.survivesExplosion())
                        .add(LootItem.lootTableItem(block)
                                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                                .hasProperty(PigstyBlock.PART, PigstyPart.FRONT))))));
    }

    static void dropPottedContents(ReginthBlockLootTables loot, FlowerPotBlock block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(EntryGroup.list(
                                LootItem.lootTableItem(Items.FLOWER_POT)
                                        .when(ExplosionCondition.survivesExplosion()),
                                LootItem.lootTableItem(block.getPotted())
                                        .when(ExplosionCondition.survivesExplosion())))));
    }

    static void createMaggotsLoot(ReginthBlockLootTables loot, MaggotsBlock block) {
        LootItemCondition.Builder grownCondition = LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, CropBlock.MAX_AGE));
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        loot.add(block, loot.applyExplosionDecay(block,
                LootTable.lootTable()
                        .withPool(LootPool.lootPool()
                                .add(LootItem.lootTableItem(Items.BEETROOT_SEEDS).when(grownCondition).otherwise(LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get())))
                                .add(LootItem.lootTableItem(Items.SWEET_BERRIES).when(grownCondition).otherwise(LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get())))
                                .add(LootItem.lootTableItem(Items.CARROT).when(grownCondition).otherwise(LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get())))
                                .add(LootItem.lootTableItem(Items.POTATO).when(grownCondition).otherwise(LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get()))))
                        .withPool(LootPool.lootPool()
                                .when(grownCondition)
                                .add(LootItem.lootTableItem(PoItems.MAGGOTS_SEEDS.get())
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(registrylookup.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3))
                                ))
        ));
    }

    static void createRoundwormVinesPlantLoot
            (ReginthBlockLootTables loot, RoundwormVinesPlantBlock block) {
        LootItemCondition.Builder seedsCondition = LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(RoundwormVinesPlantBlock.SEEDS, true));
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(Items.PUMPKIN_SEEDS).when(seedsCondition).otherwise(LootItem.lootTableItem(PoItems.ROUNDWORM.get())))
                        .add(LootItem.lootTableItem(Items.MELON_SEEDS).when(seedsCondition).otherwise(LootItem.lootTableItem(PoItems.ROUNDWORM.get())))
                        .add(LootItem.lootTableItem(Items.BEETROOT_SEEDS).when(seedsCondition).otherwise(LootItem.lootTableItem(PoItems.ROUNDWORM.get()))))
                .withPool(LootPool.lootPool()
                        .when(seedsCondition)
                        .add(LootItem.lootTableItem(PoItems.ROUNDWORM.get())
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F)))
                                .apply(ApplyBonusCount.addBonusBinomialDistributionCount(registrylookup.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3))
                        ))
        );
    }

    static LootTable.Builder createChiliVinesDrop(Block block) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(LootItem.lootTableItem(PoItems.DRAGON_BREATH_CHILI.get()))
                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                        .hasProperty(ChiliVines.CHILI, true))));
    }

    static void createToiletDrops(ReginthBlockLootTables loot, Block block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(ExplosionCondition.survivesExplosion())
                        .add(LootItem.lootTableItem(block)
                                .apply(SetToiletTypeFunction.setType()))));
    }

    static LootTable.Builder createPoopPieceDrop(ReginthBlockLootTables loot, Block block, Item item) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        LootItemCondition.Builder hasSilkTouch = hasSilkTouch(loot);

        LootPoolEntryContainer.Builder<?> nonSilkTouch = AlternativesEntry.alternatives(
                IntStream.rangeClosed(1, 8)
                        .mapToObj(i -> LootItem.lootTableItem(item)
                                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(PoopPieceBlock.LAYERS, i)))
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(i)))
                                .apply(ApplyBonusCount.addOreBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE)))
                        ).toArray(LootPoolEntryContainer.Builder[]::new)
        ).when(hasSilkTouch.invert());

        LootPoolEntryContainer.Builder<?> silkTouch = AlternativesEntry.alternatives(
                IntStream.rangeClosed(1, 8)
                        .mapToObj(i -> {
                            if (i == 8) {
                                return LootItem.lootTableItem(PoBlocks.POOP_BLOCK.get());
                            }
                            return LootItem.lootTableItem(block)
                                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(PoopPieceBlock.LAYERS, i)))
                                    .apply(SetItemCountFunction.setCount(ConstantValue.exactly(i)));
                        }).toArray(LootPoolEntryContainer.Builder[]::new)
        ).when(hasSilkTouch);

        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(AlternativesEntry.alternatives(nonSilkTouch, silkTouch))
                );
    }

    static LootTable.Builder createSpallOreDrops(ReginthBlockLootTables loot, Block block) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        return loot.createSilkTouchDispatchTable(block,
                loot.applyExplosionDecay(block,
                        LootItem.lootTableItem(PoItems.SPALL)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 5.0F)))
                                .apply(ApplyBonusCount.addUniformBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE))))
        );
    }

    static LootTable.Builder createIronLeavesDrops(ReginthBlockLootTables loot, Block block) {
        return createNuggetLeavesDrops(loot, block, Items.IRON_NUGGET, 3.0F);
    }

    static LootTable.Builder createGoldLeavesDrops(ReginthBlockLootTables loot, Block block) {
        return createNuggetLeavesDrops(loot, block, Items.GOLD_NUGGET, 2.0F);
    }

    private static LootTable.Builder createNuggetLeavesDrops
            (ReginthBlockLootTables loot, Block block, Item nugget, float maxCount) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        return createShearsOrSilkTouchDispatchTable(loot, block,
                LootItem.lootTableItem(nugget)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, maxCount)))
                        .apply(ApplyBonusCount.addUniformBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE))));
    }

    static LootTable.Builder createLeavesDrops(ReginthBlockLootTables loot, Block block, Item dropItem) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        LootItemCondition.Builder hasShearsOrSilkTouch = hasShearsOrSilkTouch(loot);
        return createShearsOrSilkTouchDispatchTable(loot, block,
                LootItem.lootTableItem(dropItem)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))
                        .apply(ApplyBonusCount.addUniformBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE)))
        ).withPool(
                LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(hasShearsOrSilkTouch.invert())
                        .add(((LootPoolSingletonContainer.Builder<?>)
                                loot.applyExplosionCondition(block, LootItem.lootTableItem(PoItems.ROUNDWORM.get())))
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 1.0F)))
                                .apply(ApplyBonusCount.addUniformBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE))))
        );
    }

    static LootTable.Builder createGinkgoLeavesDrops(ReginthBlockLootTables loot, Block block) {
        return createVanillaLeavesDrops(loot, block, PoBlocks.GINKGO_SAPLING.get());
    }

    private static LootTable.Builder createVanillaLeavesDrops
            (ReginthBlockLootTables loot, Block block, Block sapling) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        LootItemCondition.Builder hasShearsOrSilkTouch = hasShearsOrSilkTouch(loot);
        return createShearsOrSilkTouchDispatchTable(loot, block,
                ((LootPoolSingletonContainer.Builder<?>)
                        loot.applyExplosionCondition(block, LootItem.lootTableItem(sapling)))
                        .when(BonusLevelTableCondition.bonusLevelFlatChance(registrylookup.getOrThrow(Enchantments.FORTUNE), LEAVES_SAPLING_CHANCES))
        ).withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(hasShearsOrSilkTouch.invert())
                .add(
                        ((LootPoolSingletonContainer.Builder<?>)
                                loot.applyExplosionDecay(block, LootItem.lootTableItem(Items.STICK)
                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))))
                                .when(BonusLevelTableCondition.bonusLevelFlatChance(registrylookup.getOrThrow(Enchantments.FORTUNE), LEAVES_STICK_CHANCES)))
                .add(
                        ((LootPoolSingletonContainer.Builder<?>)
                                loot.applyExplosionDecay(block, LootItem.lootTableItem(Items.GOLDEN_APPLE)
                                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))))
                                .when(BonusLevelTableCondition.bonusLevelFlatChance(registrylookup.getOrThrow(Enchantments.FORTUNE), LEAVES_STICK_CHANCES)))
        );
    }

    private static LootTable.Builder createShearsOrSilkTouchDispatchTable
            (ReginthBlockLootTables loot, Block block, LootPoolSingletonContainer.Builder<?> fallback) {
        LootItemCondition.Builder hasShearsOrSilkTouch = hasShearsOrSilkTouch(loot);
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .add(AlternativesEntry.alternatives(
                                loot.applyExplosionCondition(block, LootItem.lootTableItem(block))
                                        .when(hasShearsOrSilkTouch),
                                loot.applyExplosionDecay(block, fallback)
                        )));
    }

    private static LootItemCondition.Builder hasShearsOrSilkTouch(ReginthBlockLootTables loot) {
        return MatchTool.toolMatches(ItemPredicate.Builder.item().of(loot.getRegistries().lookupOrThrow(Registries.ITEM), Items.SHEARS))
                .or(hasSilkTouch(loot));
    }

    private static LootItemCondition.Builder hasSilkTouch(ReginthBlockLootTables loot) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        return MatchTool.toolMatches(
                ItemPredicate.Builder.item()
                        .withComponents(net.minecraft.core.component.DataComponentMatchers.Builder.components().partial(
                                DataComponentPredicates.ENCHANTMENTS,
                                EnchantmentsPredicate.enchantments(
                                        List.of(new EnchantmentPredicate(registrylookup.getOrThrow(Enchantments.SILK_TOUCH), MinMaxBounds.Ints.atLeast(1)))
                                )
                        ).build()));
    }

    static LootTable.Builder createSaltpeterClusterDrop(ReginthBlockLootTables loot, Block block) {
        var registrylookup = loot.getRegistries().lookupOrThrow(Registries.ENCHANTMENT);
        return loot.createSilkTouchDispatchTable(block,
                LootItem.lootTableItem(PoItems.SALTPETER_SHARD.get())
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0F)))
                        .apply(ApplyBonusCount.addOreBonusCount(registrylookup.getOrThrow(Enchantments.FORTUNE)))
                        .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(loot.getRegistries().lookupOrThrow(Registries.ITEM), ItemTags.CLUSTER_MAX_HARVESTABLES)))
                        .otherwise(loot.applyExplosionDecay(block,
                                LootItem.lootTableItem(PoItems.SALTPETER_SHARD.get()).apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))))));
    }

    static void createVerticalSlabDrops(ReginthBlockLootTables loot, VerticalSlabBlock block) {
        loot.add(block, LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(loot.applyExplosionDecay(block, LootItem.lootTableItem(block)
                                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))
                                        .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                                                .setProperties(StatePropertiesPredicate.Builder.properties()
                                                        .hasProperty(VerticalSlabBlock.DOUBLE, true))))))));
    }
}
