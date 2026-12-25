package com.altnoir.poopsky.compat.curios;

import com.altnoir.poopsky.compat.PoMods;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class CloneAccessories {
    private CloneAccessories() {}

    // Curios is optional and isn't on the project's compile classpath. Only use its public inventory API.
    public static Map<String, IItemHandlerModifiable> slots(ServerPlayer player) {
        if (!PoMods.CURIOS.isLoaded()) return Map.of();
        try {
            Class<?> api = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Optional<?> inventory = (Optional<?>) api.getMethod("getCuriosInventory", LivingEntity.class).invoke(null, player);
            if (inventory.isEmpty()) return Map.of();
            Class<?> handler = Class.forName("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
            Class<?> group = Class.forName("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
            Map<?, ?> groups = (Map<?, ?>) handler.getMethod("getCurios").invoke(inventory.get());
            Map<String, IItemHandlerModifiable> slots = new HashMap<>();
            for (var entry : groups.entrySet()) {
                slots.put("slot/" + entry.getKey(), (IItemHandlerModifiable) group.getMethod("getStacks").invoke(entry.getValue()));
                slots.put("cosmetic/" + entry.getKey(), (IItemHandlerModifiable) group.getMethod("getCosmeticStacks").invoke(entry.getValue()));
            }
            return slots;
        } catch (ReflectiveOperationException | ClassCastException exception) {
            com.mojang.logging.LogUtils.getLogger().warn("Unable to access Curios slots", exception);
            return Map.of();
        }
    }
}
