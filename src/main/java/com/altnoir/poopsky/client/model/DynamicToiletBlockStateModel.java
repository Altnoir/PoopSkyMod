package com.altnoir.poopsky.client.model;

import com.altnoir.poopsky.content.ToiletType;
import com.altnoir.poopsky.content.block.ToiletFluid;
import com.altnoir.poopsky.content.block.entity.ToiletBlockEntity;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DynamicToiletBlockStateModel implements DynamicBlockStateModel {
    private final BlockStateModel fallbackModel;
    private final Map<ToiletType, BlockStateModel> variantModels;
    private final ToiletFluid fluid;
    private final TextureAtlasSprite water;
    private final boolean portal;
    private final Map<Surface, BlockStateModelPart> partsWithFluid = new ConcurrentHashMap<>();

    public DynamicToiletBlockStateModel(BlockStateModel fallbackModel, Map<ToiletType, BlockStateModel> variantModels,
                                        ToiletFluid fluid, boolean portal, TextureAtlasSprite water) {
        this.fallbackModel = fallbackModel;
        this.variantModels = Map.copyOf(variantModels);
        this.fluid = fluid;
        this.portal = portal;
        this.water = water;
    }

    private BlockStateModel selectModel(BlockAndTintGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ToiletBlockEntity blockEntity) {
            BlockStateModel variant = variantModels.get(blockEntity.getToiletType());
            if (variant != null) {
                return variant;
            }
        }
        return fallbackModel;
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
        return selectModel(level, pos);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        BlockStateModel variant = selectModel(level, pos);
        BlockStateModel geometry = portal ? fallbackModel : variant;
        int first = parts.size();
        geometry.collectParts(level, pos, state, random, parts);
        if (portal || fluid == ToiletFluid.WATER || fluid == ToiletFluid.EMPTY) {
            var material = variant.particleMaterial(level, pos, state);
            for (int i = first; i < parts.size(); i++) {
                var key = new Surface(parts.get(i), material);
                parts.set(i, partsWithFluid.computeIfAbsent(key, part -> new ToiletBakedModel(part.source, part.material, fluid, water)));
            }
        }
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return selectModel(level, pos).particleMaterial(level, pos, state);
    }

    @Override
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
        return (portal ? fallbackModel : selectModel(level, pos)).materialFlags(level, pos, state)
                | (fluid == ToiletFluid.WATER ? BakedQuad.FLAG_TRANSLUCENT | BakedQuad.FLAG_ANIMATED : 0);
    }

    @Override
    @Deprecated
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        fallbackModel.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), random, parts);
    }

    @Override
    @Deprecated
    public Material.Baked particleMaterial() {
        return fallbackModel.particleMaterial(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState());
    }

    @Override
    @Deprecated
    public int materialFlags() {
        return fallbackModel.materialFlags(BlockAndTintGetter.EMPTY, BlockPos.ZERO, Blocks.AIR.defaultBlockState());
    }
    private record Surface(BlockStateModelPart source, Material.Baked material) {}
}
