package com.altnoir.poopsky.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientInput.class)
public interface ClientInputMixin {
    @Accessor("moveVector")
    void poopsky$setMoveVector(Vec2 value);
}
