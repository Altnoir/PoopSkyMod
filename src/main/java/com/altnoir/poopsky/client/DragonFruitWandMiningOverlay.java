package com.altnoir.poopsky.client;

import com.altnoir.poopsky.content.item.p.DragonFruitWandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;

public final class DragonFruitWandMiningOverlay {
    // One synthetic breaker ID per surrounding block, separate from the player's ID.
    private static final int FIRST_CRACK_ID = Integer.MIN_VALUE;
    private static ClientLevel previousLevel;
    private static int activeCracks;

    private DragonFruitWandMiningOverlay() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (previousLevel != level) {
            previousLevel = level;
            activeCracks = 0;
        }
        if (level == null) return;

        var player = minecraft.player;
        var gameMode = minecraft.gameMode;
        int stage = gameMode != null && gameMode.isDestroying() ? gameMode.getDestroyStage() : -1;
        List<BlockPos> targets = List.of();
        if (stage >= 0 && stage < 10 && player != null
                && player.getMainHandItem().getItem() instanceof DragonFruitWandItem
                && minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            targets = DragonFruitWandItem.adjacentMiningTargets(level, player, player.getMainHandItem(), hit);
        }

        for (int i = 0; i < targets.size(); i++) {
            level.destroyBlockProgress(FIRST_CRACK_ID + i, targets.get(i), stage);
        }
        for (int i = targets.size(); i < activeCracks; i++) {
            level.destroyBlockProgress(FIRST_CRACK_ID + i, BlockPos.ZERO, -1);
        }
        activeCracks = targets.size();
    }
}
