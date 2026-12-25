package com.altnoir.poopsky.init;

import com.altnoir.abysslib.reginth.util.entry.ItemEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

public final class PoCreativeItems {
    private static final Map<Identifier, Placement> PLACEMENTS = new HashMap<>();

    private PoCreativeItems() {
    }

    static void place(Identifier itemId, Placement placement) {
        PLACEMENTS.put(itemId, placement);
    }

    static <T extends Item> ItemEntry<T> place(ItemEntry<T> entry, Placement placement) {
        place(entry.getId(), placement);
        return entry;
    }

    public static Placement placement(Identifier itemId) {
        return PLACEMENTS.getOrDefault(itemId, Placement.BASIC_ITEMS);
    }

    public enum Placement {
        BASIC_ITEMS,
        FUNCTIONAL_BLOCKS,
        BUILDING_BLOCKS,
        FUNCTIONAL_AND_BUILDING_BLOCKS,
        TILES,
        MOBS,
        GACHAPON_COLORS,
        HIDDEN
    }
}
