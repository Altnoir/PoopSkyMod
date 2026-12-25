package com.altnoir.poopsky.client.renderer;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.content.block.entity.CobblestonerBlockEntity;
import com.altnoir.poopsky.client.renderer.FloatingItemRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CobblestonerBlockEntityRenderer implements BlockEntityRenderer<CobblestonerBlockEntity, CobblestonerBlockEntityRenderer.State> {
    private final ItemModelResolver items;

    public CobblestonerBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    private static int getOpeningLight(Level level, BlockPos pos, int packedLight) {
        // Light reaches the display through the side openings in the model.
        int blockLight = LightCoordsUtil.block(packedLight);
        int skyLight = LightCoordsUtil.sky(packedLight);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int sideLight = LevelRenderer.getLightCoords(level, pos.relative(direction));
            blockLight = Math.max(blockLight, LightCoordsUtil.block(sideLight));
            skyLight = Math.max(skyLight, LightCoordsUtil.sky(sideLight));
        }
        return LightCoordsUtil.pack(blockLight, skyLight);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CobblestonerBlockEntity machine, State state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partialTick, camera, breakProgress);
        Level level = machine.getLevel();
        items.updateForTopItem(state.item, level == null ? ItemStack.EMPTY : machine.getDisplayStack(),
                ItemDisplayContext.GROUND, level, null, 0);
        if (level == null) return;
        state.time = level.getGameTime() + (double) partialTick;
        state.lightCoords = getOpeningLight(level, machine.getBlockPos(), state.lightCoords);
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        FloatingItemRenderer.submit(state.item, poses, collector, state.lightCoords, new Vec3(0.5, 0.5, 0.5), state.time, 2.0F, 40);
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private double time;
    }
}
