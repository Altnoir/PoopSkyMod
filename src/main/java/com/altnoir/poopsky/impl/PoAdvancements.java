package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.PoopSky;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public enum PoAdvancements {
    TOILET_PORTAL("toilet_portal"),
    FIRST_GACHA("first_gacha"),
    GAME_DISK("game_disk"),
    BOTTLED_VOID("bottled_void"),
    TOILET_SINK("toilet_sink"),
    SINGLE_MEAL("single_meal"),
    FULL_MEAL("full_meal"),
    REFILL_TOILET("refill_toilet");

    public static final String ACTION = "action";
    private final ResourceLocation id;

    PoAdvancements(String path) {
        id = PoopSky.loc(path);
    }

    public String path() {
        return id.getPath();
    }

    public void award(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        var advancement = serverPlayer.server.getAdvancements().get(id);
        if (advancement != null) serverPlayer.getAdvancements().award(advancement, ACTION);
    }
}
