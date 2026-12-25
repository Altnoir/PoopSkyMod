package com.altnoir.poopsky.content.block.renderer;

import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.client.renderer.FloatingItemRenderer;
import com.altnoir.poopsky.content.block.AltarRitualAnimation;
import com.altnoir.poopsky.content.block.entity.OminousAltarBlockEntity;
import com.altnoir.poopsky.content.block.entity.PedestalBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PedestalBlockEntityRenderer implements BlockEntityRenderer<PedestalBlockEntity, PedestalBlockEntityRenderer.State> {
    private final ItemModelResolver items;

    public PedestalBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        items = context.itemModelResolver();
    }

    @Override
    public AABB getRenderBoundingBox(PedestalBlockEntity pedestal) {
        return new AABB(pedestal.getBlockPos()).inflate(5.5D, 0.0D, 5.5D).expandTowards(0, 1, 0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PedestalBlockEntity pedestal, State state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(pedestal, state, partialTick, camera, breakProgress);
        Level level = pedestal.getLevel();
        ItemStack stack = pedestal.getItem();
        items.updateForTopItem(state.item, level == null ? ItemStack.EMPTY : stack, ItemDisplayContext.GROUND, level, null, 0);
        if (level == null || stack.isEmpty()) return;
        double time = level.getGameTime() + (double) partialTick;
        Vec3 position = new Vec3(0.5D, AltarRitualAnimation.pedestalItemY(time), 0.5D);
        for (BlockPos offset : OminousAltarBlockEntity.PEDESTAL_OFFSETS) {
            BlockPos pos = pedestal.getBlockPos().offset(offset);
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof OminousAltarBlockEntity altar
                    && altar.getClientProgress() > 0 && altar.isClientPedestal(pedestal.getBlockPos())) {
                position = AltarRitualAnimation.orbitPosition(pedestal.getBlockPos().subtract(pos), time,
                        altar.getClientProgress(partialTick)).add(offset.getX(), 0, offset.getZ());
                break;
            }
        }
        state.time = time;
        state.position = position;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        FloatingItemRenderer.submit(state.item, poses, collector, state.lightCoords, state.position, state.time, 1.0F, 20);
    }

    public static final class State extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private Vec3 position = Vec3.ZERO;
        private double time;
    }
}
