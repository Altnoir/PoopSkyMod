package com.altnoir.poopsky.client.model;

import com.altnoir.poopsky.content.block.ToiletFluid;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.TriState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

final class ToiletBakedModel implements BlockStateModelPart {
    private final BlockStateModelPart source;
    private final Material.Baked material;
    private final List<List<BakedQuad>> faces;
    private final int flags;

    ToiletBakedModel(BlockStateModelPart source, Material.Baked material, ToiletFluid fluid, TextureAtlasSprite water) {
        this.source = source;
        this.material = material;
        this.faces = new ArrayList<>(Direction.values().length + 1);
        int combinedFlags = 0;
        for (Direction face : Direction.values()) {
            var quads = transform(source.getQuads(face), fluid, water);
            faces.add(quads);
            for (var quad : quads) combinedFlags |= quad.materialInfo().flags();
        }
        var unculled = transform(source.getQuads(null), fluid, water);
        faces.add(unculled);
        for (var quad : unculled) combinedFlags |= quad.materialInfo().flags();
        this.flags = combinedFlags;
    }

    private List<BakedQuad> transform(List<BakedQuad> quads, ToiletFluid fluid, TextureAtlasSprite water) {
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            var info = quad.materialInfo();
            if (info.tintIndex() == 1 && fluid == ToiletFluid.EMPTY) continue;
            if (info.tintIndex() == 1 && fluid == ToiletFluid.WATER) {
                result.add(retexture(quad, water, true));
            } else if (info.sprite() == source.particleMaterial().sprite() && material.sprite() != info.sprite()) {
                result.add(retexture(quad, material.sprite(), false));
            } else {
                result.add(quad);
            }
        }
        return List.copyOf(result);
    }

    private static BakedQuad retexture(BakedQuad quad, TextureAtlasSprite target, boolean translucent) {
        var old = quad.materialInfo();
        var source = old.sprite();
        var info = new BakedQuad.MaterialInfo(target,
                translucent ? ChunkSectionLayer.TRANSLUCENT : old.layer(),
                translucent ? Sheets.translucentBlockItemSheet() : old.itemRenderType(),
                old.tintIndex(), old.shade(), old.lightEmission(), old.ambientOcclusion());
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                uv(quad.packedUV0(), source, target), uv(quad.packedUV1(), source, target),
                uv(quad.packedUV2(), source, target), uv(quad.packedUV3(), source, target),
                quad.direction(), info, quad.bakedNormals(), quad.bakedColors());
    }

    private static long uv(long packed, TextureAtlasSprite source, TextureAtlasSprite target) {
        float u = (UVPair.unpackU(packed) - source.getU0()) / (source.getU1() - source.getU0());
        float v = (UVPair.unpackV(packed) - source.getV0()) / (source.getV1() - source.getV0());
        return UVPair.pack(target.getU(u), target.getV(v));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable Direction direction) {
        return faces.get(direction == null ? Direction.values().length : direction.ordinal());
    }

    @Override
    public TriState ambientOcclusion() { return source.ambientOcclusion(); }

    @Override
    @Deprecated
    public boolean useAmbientOcclusion() { return ambientOcclusion() != TriState.FALSE; }

    @Override
    public Material.Baked particleMaterial() { return material; }

    @Override
    public int materialFlags() { return flags; }
}
