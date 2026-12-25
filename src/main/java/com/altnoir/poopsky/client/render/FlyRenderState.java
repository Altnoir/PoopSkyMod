package com.altnoir.poopsky.client.render;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.DyeColor;

public class FlyRenderState extends LivingEntityRenderState {
    public boolean isStationaryOnGround;
    public boolean saddled;
    public DyeColor color;
}
