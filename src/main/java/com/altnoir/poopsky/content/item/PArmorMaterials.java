package com.altnoir.poopsky.content.item;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.init.PoItems;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.util.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.EnumMap;
import java.util.List;

public final class PArmorMaterials {
    public static final ResourceKey<EquipmentAsset> OMEN_ARMOR_ASSET = ResourceKey.create(
            EquipmentAssets.ROOT_ID,
            PoopSky.loc("omen"));
    public static final ArmorMaterial OMEN_ARMOR_MATERIAL = new ArmorMaterial(
            24,
            Util.make(new EnumMap<>(ArmorType.class), map -> {
                map.put(ArmorType.BOOTS, 2);
                map.put(ArmorType.LEGGINGS, 6);
                map.put(ArmorType.CHESTPLATE, 8);
                map.put(ArmorType.HELMET, 3);
                map.put(ArmorType.BODY, 11);
            }),
            30, DeferredHolder.create(Registries.SOUND_EVENT, PoSoundEvents.ITEM_OMEN_ARMOR_EQUIP.getId()),
            1.0F, 0.05F, PoItems.OMINOUS_FILTHY_INGOT.get()
    );

    private static Holder<ArmorMaterial> register(
            String name,
            EnumMap<ArmorItem.Type, Integer> defense,
            int enchantmentValue,
            Holder<SoundEvent> equipSound,
            float toughness,
            float knockbackResistance,
            Item repairIngredient
    ) {
        EnumMap<ArmorItem.Type, Integer> fullDefense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            fullDefense.put(type, defense.getOrDefault(type, 0));
        }
        List<ArmorMaterial.Layer> layers = List.of(new ArmorMaterial.Layer(PoopSky.loc(name)));

        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, PoopSky.loc(name),
                new ArmorMaterial(fullDefense, enchantmentValue, equipSound, () -> Ingredient.of(repairIngredient), layers, toughness, knockbackResistance)
        );
    }
}
