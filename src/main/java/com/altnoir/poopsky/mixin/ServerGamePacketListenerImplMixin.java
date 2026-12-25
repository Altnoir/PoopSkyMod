package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.impl.CloneManager;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;
    @Unique private CloneManager.Target poopsky$target;

    // Only the second call handles death. The first returns from the End credits.
    @Inject(method = "handleClientCommand", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;"))
    private void poopsky$claimClone(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        poopsky$target = CloneManager.claim(player);
        if (poopsky$target != null) {
            ((CloneManager.Destination) player).poopsky$setDestination(poopsky$target.transition());
        }
    }

    @Redirect(method = "handleClientCommand", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;isHardcore()Z"))
    private boolean poopsky$checkHardcore(MinecraftServer server) {
        boolean restored = CloneManager.complete(player, poopsky$target);
        poopsky$target = null;
        if (restored && server.isHardcore()) player.setGameMode(GameType.SURVIVAL);
        return server.isHardcore() && !restored;
    }
}
