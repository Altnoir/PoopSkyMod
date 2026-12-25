package com.altnoir.poopsky.content.item.renderer;

import com.altnoir.poopsky.content.block.renderer.GlassJarBlockEntityRenderer;
import com.altnoir.poopsky.content.item.p.GlassJarBlockItem;
import com.altnoir.poopsky.init.PoBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

public final class GlassJarItemRenderer implements SpecialModelRenderer<FluidStack> {
    @Override
    public void submit(FluidStack fluid, PoseStack poses, SubmitNodeCollector collector,
                       int light, int overlay, boolean foil, int outline) {
        var block = new BlockModelRenderState();
        Minecraft.getInstance().getBlockModelResolver().update(block, PoBlocks.GLASS_JAR.getDefaultState(), BlockDisplayContext.create());
        block.submit(poses, collector, light, overlay, outline);
        if (fluid != null) GlassJarBlockEntityRenderer.submitFluid(fluid, poses, collector, light);
    }

    @Override
    public FluidStack extractArgument(ItemStack stack) {
        var level = Minecraft.getInstance().level;
        var registries = level == null ? RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY) : level.registryAccess();
        return GlassJarBlockItem.getStoredFluid(stack, registries);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0.2F, 0, 0.2F));
        output.accept(new Vector3f(0.8F, 0.9F, 0.8F));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<FluidStack> {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public SpecialModelRenderer<FluidStack> bake(BakingContext context) {
            return new GlassJarItemRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
