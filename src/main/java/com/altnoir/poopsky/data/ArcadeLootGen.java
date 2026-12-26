package com.altnoir.poopsky.data;

import com.altnoir.abysslib.AbyssLib;
import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.util.entry.BlockEntry;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.p.ArcadeBlock;
import com.altnoir.poopsky.init.PoBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.BiConsumer;

public final class ArcadeLootGen {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    private ArcadeLootGen() {
    }

    public static void register() {
        REGISTRATE.addDataGenerator(ProviderType.LOOT, provider -> provider.addLootAction(LootContextParamSets.EMPTY, ArcadeLootGen::generate));
    }

    public static ResourceKey<LootTable> lootTableKey(Block block) {
        return ResourceKey.create(Registries.LOOT_TABLE, PoopSky.loc("gameplay/arcade/" + AbyssLib.getBlockPath(block)));
    }

    private static void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> consumer) {
        for (BlockEntry<ArcadeBlock> entry : PoBlocks.getArcadeBlocks()) {
            consumer.accept(lootTableKey(entry.get()), createArcadeLoot());
        }
    }

    private static LootTable.Builder createArcadeLoot() {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.GLOW_INK_SAC).setWeight(64))
                        .add(LootItem.lootTableItem(Items.RABBIT_HIDE).setWeight(64)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                        .add(LootItem.lootTableItem(Items.SMALL_DRIPLEAF).setWeight(32))
                        .add(LootItem.lootTableItem(Items.RABBIT_FOOT).setWeight(28))
                        .add(LootItem.lootTableItem(Items.GHAST_TEAR).setWeight(16))
                        .add(LootItem.lootTableItem(Items.ECHO_SHARD).setWeight(12)
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F))))
                        .add(LootItem.lootTableItem(Items.DISC_FRAGMENT_5).setWeight(6))
                        .add(LootItem.lootTableItem(Items.TURTLE_SCUTE).setWeight(6))
                        .add(LootItem.lootTableItem(Items.ARMADILLO_SCUTE).setWeight(6))
                        .add(LootItem.lootTableItem(Items.NAUTILUS_SHELL).setWeight(6))
                        .add(LootItem.lootTableItem(Items.TURTLE_EGG).setWeight(3))
                        .add(LootItem.lootTableItem(Items.SNIFFER_EGG).setWeight(2))
                        .add(LootItem.lootTableItem(Items.WITHER_SKELETON_SKULL).setWeight(2))
                        .add(TagEntry.expandTag(ItemTags.CREEPER_DROP_MUSIC_DISCS).setWeight(1))
                );
    }
}
