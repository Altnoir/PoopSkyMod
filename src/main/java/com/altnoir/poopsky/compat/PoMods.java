package com.altnoir.poopsky.compat;

import com.altnoir.abysslib.AbyssLib;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.LoadingModList;

import java.util.Locale;

public enum PoMods {
    SABLE,
    SABLECOMPANION,
    JEI,
    IRIS,
    CURIOS,
    CREATE,
    FARMERSDELIGHT,
    SKYBLOCKBUILDER,
    MODERNUI,
    TOUHOU_LITTLE_MAID,
    AE2,
    MEKANISM;

    private final String id;
    private final boolean isLoaded;

    PoMods() {
        id = name().toLowerCase(Locale.ROOT);
        isLoaded = LoadingModList.get().getModFileById(id) != null;
    }

    public String id() {
        return id;
    }

    public ResourceLocation rl(String path) {
        return AbyssLib.modloc(id, path);
    }

    public boolean isLoaded() {
        return isLoaded;
    }
}
