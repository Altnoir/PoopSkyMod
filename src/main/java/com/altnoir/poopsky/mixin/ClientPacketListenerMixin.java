package com.altnoir.poopsky.mixin;

import com.altnoir.poopsky.content.entity.p.ToiletPlugEntity;
import com.altnoir.poopsky.init.PoKeyBoardInput;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @WrapMethod(method = "handleSetEntityPassengersPacket")
    private void poopsky$replaceToiletPlugDismountMessage(ClientboundSetPassengersPacket packet, Operation<Void> original) {
        original.call(packet);
        var minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof ToiletPlugEntity) {
            minecraft.gui.setOverlayMessage(Component.translatable(
                    "message.poopsky.toilet_plug.dismount",
                    PoKeyBoardInput.getLocalizedKeyMessage(PoKeyBoardInput.DISMOUNT_PLUG_KEY)
            ), false);
        }
    }
}
