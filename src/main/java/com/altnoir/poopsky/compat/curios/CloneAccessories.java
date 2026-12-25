package com.altnoir.poopsky.compat.curios;

import com.altnoir.poopsky.compat.PoMods;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class CloneAccessories {
    private CloneAccessories() {}

    // Curios is optional and isn't on the project's compile classpath. Only use its public inventory API.
    public static Map<String, ItemStacksResourceHandler> slots(ServerPlayer player) {
        if (!PoMods.CURIOS.isLoaded()) return Map.of();
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Optional<?> inventory = (Optional<?>) api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, player);
            if (inventory.isEmpty()) return Map.of();
            Class<?> handler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Class<?> group = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Class<?> stacks = Class.forName("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
            var adapter = Class.forName("top.theillusivec4.curios.api.common.inventory.CuriosResourceHandler")
                    .asSubclass(ItemStacksResourceHandler.class).getConstructor(stacks);
            var normal = group.getMethod("getStacks");
            var cosmetic = group.getMethod("getCosmeticStacks");
            Map<?, ?> groups = (Map<?, ?>) handler.getMethod("getCurios").invoke(inventory.get());
            Map<String, ItemStacksResourceHandler> slots = new HashMap<>();
            for (var entry : groups.entrySet()) {
                slots.put("slot/" + entry.getKey(), adapter.newInstance(normal.invoke(entry.getValue())));
                slots.put("cosmetic/" + entry.getKey(), adapter.newInstance(cosmetic.invoke(entry.getValue())));
            }
            return slots;
        } catch (ReflectiveOperationException | ClassCastException exception) {
            LogUtils.getLogger().warn("Unable to access Curios slots", exception);
            return Map.of();
        }
    }
}
