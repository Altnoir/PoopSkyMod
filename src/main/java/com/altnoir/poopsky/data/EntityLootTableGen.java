package com.altnoir.poopsky.data;

import com.altnoir.abysslib.reginth.Reginth;
import com.altnoir.abysslib.reginth.providers.ProviderType;
import com.altnoir.abysslib.reginth.providers.loot.ReginthEntityLootTables;
import com.altnoir.abysslib.reginth.providers.loot.ReginthLootTableProvider.LootType;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.entity.p.DungBeetleEntity;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoEntityType;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.advancements.criterion.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.predicates.DataComponentPredicates;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.predicates.*;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.List;

public final class EntityLootTableGen {
    private static final Reginth REGISTRATE = PoopSky.registrate();

    private EntityLootTableGen() {
    }

    private static LootTable oneItemFromTag(TagKey<Item> tag) {
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1)).add(TagEntry.expandTag(tag)))
                .build();
    }

    public static void register() {
        REGISTRATE.addDataGenerator(
                ProviderType.LOOT,
                provider -> provider.addLootAction(LootType.ENTITY, EntityLootTableGen::generate));
    }

    private static void generate(ReginthEntityLootTables loot) {
        HolderLookup.Provider registries = loot.getRegistries();
        loot.add(PoEntityType.DUNG_BEETLE.get(), DungBeetleEntity.LootTier.RARE.lootTable(),
                LootTable.lootTable().withPool(LootPool.lootPool()
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .setRolls(ConstantValue.exactly(1))
                        .add(NestedLootTable.inlineLootTable(oneItemFromTag(ItemTags.DECORATED_POT_SHERDS)).setWeight(70))
                        .add(NestedLootTable.inlineLootTable(oneItemFromTag(PoTags.Items.DUNG_BEETLE_TRIM_TEMPLATES)).setWeight(30))));
        loot.add(PoEntityType.DUNG_BEETLE.get(), DungBeetleEntity.LootTier.EPIC.lootTable(),
                LootTable.lootTable().withPool(LootPool.lootPool()
                        .when(LootItemKilledByPlayerCondition.killedByPlayer())
                        .setRolls(ConstantValue.exactly(1))
                        .add(LootItem.lootTableItem(Items.DRAGON_HEAD))
                        .add(LootItem.lootTableItem(Items.HEAVY_CORE))
                        .add(LootItem.lootTableItem(Items.NETHER_STAR))
                        .add(LootItem.lootTableItem(Items.SCULK_CATALYST))
                        .add(LootItem.lootTableItem(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE))
                        .add(LootItem.lootTableItem(Items.ELYTRA))
                        .add(LootItem.lootTableItem(Items.HEART_OF_THE_SEA))
                        // Include enchantments such as Swift Sneak whose cost can exceed the ordinary loot range.
                        .add(LootItem.lootTableItem(Items.BOOK)
                                .apply(new EnchantWithLevelsFunction.Builder(ConstantValue.exactly(100))))));

        loot.add(
                PoEntityType.POOLIME.get(),
                LootTable.lootTable()
                        .withPool(
                                LootPool.lootPool()
                                        .setRolls(ConstantValue.exactly(1.0F))
                                        .add(
                                                LootItem.lootTableItem(PoItems.POOP_BALL.get())
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                                        .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))
                                                        .when(killedByFrog(registries).invert())
                                        )
                                        .add(
                                                LootItem.lootTableItem(PoItems.POOP_BALL.get())
                                                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1.0F)))
                                                        .when(killedByFrog(registries))
                                        )
                                        .when(
                                                LootItemEntityPropertyCondition.hasProperties(
                                                        LootContext.EntityTarget.THIS,
                                                        EntityPredicate.Builder.entity().subPredicate(SlimePredicate.sized(MinMaxBounds.Ints.exactly(1)))
                                                )
                                        )
                        )
                        .withPool(
                                LootPool.lootPool()
                                        .setRolls(ConstantValue.exactly(1.0F))
                                        .add(TagEntry.expandTag(PoTags.Items.GAME_DISKS).when(killedByPlug(registries)))
                                        .when(
                                                LootItemEntityPropertyCondition.hasProperties(
                                                        LootContext.EntityTarget.THIS,
                                                        EntityPredicate.Builder.entity().subPredicate(SlimePredicate.sized(MinMaxBounds.Ints.exactly(1)))
                                                )
                                        )
                        )
        );
        LootPool.Builder flyDrops = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot(registries)))
                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, ConstantValue.exactly(1.0F)));
        for (DyeColor color : DyeColor.values()) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Color", color.getId());
            flyDrops.add(LootItem.lootTableItem(color == DyeColor.WHITE
                            ? PoItems.MAGGOTS_SEEDS.get()
                            : PoItems.COLORED_MAGGOTS.get(color).get())
                    .when(LootItemEntityPropertyCondition.hasProperties(
                            LootContext.EntityTarget.THIS,
                            EntityPredicate.Builder.entity().nbt(new NbtPredicate(tag)))));
        }
        loot.add(PoEntityType.FLY.get(), LootTable.lootTable().withPool(flyDrops));
        CompoundTag poweredTag = new CompoundTag();
        poweredTag.putBoolean("powered", true);
        CompoundTag normalTag = new CompoundTag();
        normalTag.putBoolean("powered", false);
        loot.add(PoEntityType.SNAIL.get(), LootTable.lootTable()
                .withPool(snailShellPool(registries))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(PoItems.SLUG.get())
                                .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F))))
                        .when(LootItemEntityPropertyCondition.hasProperties(
                                LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity().nbt(new NbtPredicate(normalTag)))))
                .withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(PoItems.POWER_SLUG.get()))
                        .when(LootItemEntityPropertyCondition.hasProperties(
                                LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity().nbt(new NbtPredicate(poweredTag))))));
        loot.add(
                PoEntityType.POP_CHICKEN.get(),
                LootTable.lootTable()
                        .withPool(
                                LootPool.lootPool()
                                        .setRolls(ConstantValue.exactly(1.0F))
                                        .add(
                                                LootItem.lootTableItem(Items.GUNPOWDER)
                                                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F)))
                                                        .apply(SmeltItemFunction.smelted().when(shouldSmeltLoot(registries)))
                                                        .apply(EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F)))
                                        )
                        )
        );
        loot.add(PoEntityType.TOILET_PLUG.get(), LootTable.lootTable());
        loot.add(PoEntityType.STOOL.get(), LootTable.lootTable());
        loot.add(PoEntityType.FLUSH_TOILET.get(), LootTable.lootTable());
        loot.add(PoEntityType.FLUSH_TOILET_CART.get(), LootTable.lootTable());
        loot.add(PoEntityType.GOLDEN_FLUSH_TOILET_CART.get(), LootTable.lootTable());
        loot.add(PoEntityType.POOP_TNT.get(), LootTable.lootTable());
        loot.add(PoEntityType.POP_TNT_MINECART.get(), LootTable.lootTable());
        loot.add(PoEntityType.GINKGO_BOAT.get(), LootTable.lootTable());
        loot.add(PoEntityType.PRIMO_BOAT.get(), LootTable.lootTable());
        loot.add(PoEntityType.GINKGO_CHEST_BOAT.get(), LootTable.lootTable());
        loot.add(PoEntityType.PRIMO_CHEST_BOAT.get(), LootTable.lootTable());
        loot.add(PoEntityType.GACHAPON.get(), LootTable.lootTable());
        loot.add(PoEntityType.BLACK_HOLE.get(), LootTable.lootTable());
        loot.add(PoEntityType.DUNG_BEETLE.get(), LootTable.lootTable());
    }

    private static AnyOfCondition.Builder shouldSmeltLoot(HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        return AnyOfCondition.anyOf(
                LootItemEntityPropertyCondition.hasProperties(
                        LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true))
                ),
                LootItemEntityPropertyCondition.hasProperties(
                        LootContext.EntityTarget.DIRECT_ATTACKER,
                        EntityPredicate.Builder.entity()
                                .equipment(
                                        EntityEquipmentPredicate.Builder.equipment()
                                                .mainhand(
                                                        ItemPredicate.Builder.item()
                                                                .withComponents(DataComponentMatchers.Builder.components().partial(
                                                                        DataComponentPredicates.ENCHANTMENTS,
                                                                        EnchantmentsPredicate.enchantments(
                                                                                List.of(new EnchantmentPredicate(
                                                                                        enchantments.getOrThrow(EnchantmentTags.SMELTS_LOOT),
                                                                                        MinMaxBounds.Ints.ANY))
                                                                        )
                                                                ).build())
                                                )
                                )
                )
        );
    }

    private static LootPool.Builder snailShellPool(HolderLookup.Provider registries) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
        pool.add(snailShell(registries, 0, PoItems.SNAIL_SHELL.get()));
        pool.add(snailShell(registries, 1, PoItems.RED_SNAIL_SHELL.get()));
        pool.add(snailShell(registries, 2, PoItems.BROWN_SNAIL_SHELL.get()));
        pool.add(snailShell(registries, 3, PoItems.BLACK_SNAIL_SHELL.get()));
        return pool;
    }

    private static LootPoolEntryContainer.Builder<?> snailShell(HolderLookup.Provider registries, int color, Item shell) {
        CompoundTag colorTag = new CompoundTag();
        colorTag.putInt("Color", color);
        return LootItem.lootTableItem(shell)
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().nbt(new NbtPredicate(colorTag))))
                .when(LootItemKilledByPlayerCondition.killedByPlayer())
                .when(LootItemRandomChanceWithEnchantedBonusCondition.randomChanceAndLootingBoost(registries, 0.025F, 0.01F));
    }

    private static LootItemCondition.Builder killedByFrog(HolderLookup.Provider registries) {
        return DamageSourceCondition.hasDamageSource(
                DamageSourcePredicate.Builder.damageType().source(EntityPredicate.Builder.entity()
                        .of(registries.lookupOrThrow(Registries.ENTITY_TYPE), EntityType.FROG)));
    }

    private static LootItemCondition.Builder killedByPlug(HolderLookup.Provider registries) {
        return DamageSourceCondition.hasDamageSource(
                DamageSourcePredicate.Builder.damageType().isDirect(true)
                        .source(EntityPredicate.Builder.entity()
                                .of(registries.lookupOrThrow(Registries.ENTITY_TYPE), EntityType.PLAYER)
                                .equipment(EntityEquipmentPredicate.Builder.equipment()
                                        .mainhand(ItemPredicate.Builder.item().of(
                                                registries.lookupOrThrow(Registries.ITEM),
                                                PoItems.TOILET_PLUG.get())))));
    }
}
