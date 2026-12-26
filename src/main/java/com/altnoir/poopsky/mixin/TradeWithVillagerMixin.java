package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.init.PoItems;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.ai.behavior.TradeWithVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mixin(TradeWithVillager.class)
public class TradeWithVillagerMixin {
    @WrapOperation(
            method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;J)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;", remap = false, ordinal = 0)
    )
    private Set<Item> poopsky$foodPointsKeySet(Map<Item, Integer> map, Operation<Set<Item>> original) {
        Set<Item> keys = original.call(map);
        if (map != Villager.FOOD_POINTS) {
            return keys;
        }
        Set<Item> foodItems = new HashSet<>(keys);
        foodItems.add(PoItems.POOP.get());
        return foodItems;
    }
}
