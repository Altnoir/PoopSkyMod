package com.altnoir.poopsky.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.content.block.entity.MealPlateBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;

public class MealPlateRenderer implements BlockEntityRenderer<MealPlateBlockEntity, MealPlateRenderer.State> {
    private static final Placement[] PLACEMENTS = createPlacements();

    private final ItemModelResolver items;

    public MealPlateRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    // Precompute stable offsets so removing a serving never shifts the remaining food.
    private static Placement[] createPlacements() {
        var placements = new Placement[Meal.CAPACITY];
        var random = RandomSource.create(137L);
        for (int i = 0; i < placements.length; i++) {
            int layer = i / 4;
            int slot = i % 4;
            // Alternate a center serving and three neighbors with four offset servings.
            boolean hasCenter = layer % 2 == 0;
            double angle = Math.toRadians(layer * 137.5 + slot * (hasCenter ? 120 : 90)
                    + random.nextDouble() * 20 - 10);
            double radius = hasCenter && slot == 3
                    ? random.nextDouble() * 0.75
                    : (hasCenter ? 3.65 : 3.1) - layer * 0.08 + random.nextDouble() * 0.7;
            double height = 1.5 + layer * 0.25 + random.nextDouble() * 0.06;
            placements[i] = new Placement(
                    (8 + radius * Math.cos(angle)) / 16, height / 16,
                    (8 + radius * Math.sin(angle)) / 16,
                    random.nextFloat() * 360, 2 + random.nextFloat() * 4);
        }
        return placements;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MealPlateBlockEntity plate, State state, float partialTick,
                                   Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(plate, state, partialTick, camera, breakProgress);
        state.servings.clear();
        var meal = plate.meal();
        double distance = plate.getBlockPos().distToCenterSqr(camera);
        if (meal.isEmpty() || distance > 32 * 32) return;
        int limit = distance <= 8 * 8 ? Meal.CAPACITY : distance <= 16 * 16 ? 24 : 8;
        int top = (meal.size() - 1) / 4 * 4;
        int count = Math.min(limit, meal.size());
        int lower = count - (meal.size() - top);
        for (int n = 0; n < count; n++) {
            int i = n < lower ? (2 * n + 1) * top / (2 * lower) : top + n - lower;
            int seed = i / 4 * 4 + meal.position(i);
            var model = new ItemStackRenderState();
            items.updateForTopItem(model, meal.foodAt(i), ItemDisplayContext.FIXED, plate.getLevel(), null, seed);
            state.servings.add(new Serving(model, PLACEMENTS[seed]));
        }
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        for (Serving serving : state.servings) {
            var placement = serving.placement;
            poses.pushPose();
            poses.translate(placement.x(), placement.y(), placement.z());
            poses.mulPose(Axis.YP.rotationDegrees(placement.yaw()));
            poses.mulPose(Axis.XP.rotationDegrees(-90 + placement.tilt()));
            poses.scale(0.32F, 0.32F, 0.32F);
            serving.model.submit(poses, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poses.popPose();
        }
    }

    private record Serving(ItemStackRenderState model, Placement placement) {}
    private record Placement(double x, double y, double z, float yaw, float tilt) {}

    public static final class State extends BlockEntityRenderState {
        private final java.util.List<Serving> servings = new java.util.ArrayList<>();
    }
}
