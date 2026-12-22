package com.altnoir.poopsky.client;

import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.content.block.entity.MealPlateBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;

public class MealPlateRenderer implements BlockEntityRenderer<MealPlateBlockEntity> {
    private static final Placement[] PLACEMENTS = createPlacements();

    public MealPlateRenderer(BlockEntityRendererProvider.Context context) {}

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

    private static void draw(Meal meal, int count, PoseStack poses, MultiBufferSource buffers,
                             int light, int overlay) {
        var mc = Minecraft.getInstance();
        // Always retain the top layer. Sample lower layers without changing their heights.
        int top = (meal.size() - 1) / 4 * 4;
        int lower = count - (meal.size() - top);
        for (int n = 0; n < count; n++) {
            int i = n < lower ? (2 * n + 1) * top / (2 * lower) : top + n - lower;
            var food = meal.foodAt(i);
            int seed = i / 4 * 4 + meal.position(i);
            var placement = PLACEMENTS[seed];
            poses.pushPose();
            poses.translate(placement.x(), placement.y(), placement.z());
            poses.mulPose(Axis.YP.rotationDegrees(placement.yaw()));
            poses.mulPose(Axis.XP.rotationDegrees(-90 + placement.tilt()));
            poses.scale(0.32F, 0.32F, 0.32F);
            mc.getItemRenderer().renderStatic(food, ItemDisplayContext.FIXED, light, overlay, poses, buffers, mc.level, seed);
            poses.popPose();
        }
    }

    @Override
    public void render(MealPlateBlockEntity plate, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        var meal = plate.meal();
        if (meal.isEmpty()) return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = plate.getBlockPos().distToCenterSqr(camera);
        if (distance > 32 * 32) return;
        int limit = distance <= 8 * 8 ? Meal.CAPACITY : distance <= 16 * 16 ? 24 : 8;
        draw(meal, Math.min(limit, meal.size()), poses, buffers, light, overlay);
    }

    private record Placement(double x, double y, double z, float yaw, float tilt) {}
}
