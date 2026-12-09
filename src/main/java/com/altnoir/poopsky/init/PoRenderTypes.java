package com.altnoir.poopsky.init;

import com.altnoir.poopsky.client.renderer.VoidBlackHoleRenderer;
import com.altnoir.poopsky.content.block.renderer.BlackHoleBlockEntityRenderer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

public final class PoRenderTypes {
    private static final RenderType CHUNK_LOADER_GLOW = RenderType.create(
            "poopsky_chunk_loader_glow",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(RenderStateShard.TRANSLUCENT_TARGET)
                    .createCompositeState(false)
    );

    private static final RenderType ALTAR_BEAM = RenderType.create(
            "poopsky_altar_beam",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .createCompositeState(false)
    );

    private static final RenderType BLACK_HOLE = RenderType.create(
            "poopsky_black_hole",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(BlackHoleBlockEntityRenderer::getShader))
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .createCompositeState(false)
    );

    private static final RenderType VOID_BLACK_HOLE = RenderType.create(
            "poopsky_void_black_hole",
            DefaultVertexFormat.POSITION,
            VertexFormat.Mode.TRIANGLES,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VoidBlackHoleRenderer::getShader))
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .createCompositeState(false)
    );

    private PoRenderTypes() {
    }

    public static RenderType chunkLoaderGlow() {
        return CHUNK_LOADER_GLOW;
    }

    public static RenderType altarBeam() {
        return ALTAR_BEAM;
    }

    public static RenderType blackHole() {
        return BLACK_HOLE;
    }

    public static RenderType voidBlackHole() {
        return VOID_BLACK_HOLE;
    }

    public static RenderType arcadeScreen(ResourceLocation texture) {
        // The vanilla cutout and outline factories cache every texture ID for the lifetime of the client.
        return RenderType.create(
                "poopsky_arcade_screen",
                DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,
                1536,
                true,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(RenderStateShard.RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                        .setCullState(RenderStateShard.NO_CULL)
                        .setLightmapState(RenderStateShard.LIGHTMAP)
                        .setOverlayState(RenderStateShard.OVERLAY)
                        .createCompositeState(false)
        );
    }
}
