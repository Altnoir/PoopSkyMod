package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.content.block.entity.ArcadeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ArcadeAccess {
    private static final double MAX_CONTROL_DISTANCE_SQ = 8.0D * 8.0D;

    private ArcadeAccess() {
    }

    @Nullable
    public static ArcadeBlockEntity findAccessible(ServerPlayer player, BlockPos machinePos) {
        Level level = player.level();
        if (machinePos.distToCenterSqr(player.position()) > MAX_CONTROL_DISTANCE_SQ || !level.isLoaded(machinePos)) {
            return null;
        }
        return level.getBlockEntity(machinePos) instanceof ArcadeBlockEntity arcade ? arcade : null;
    }
}
