package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.client.renderer.VoidBlackHoleRenderer;
import com.altnoir.poopsky.client.renderer.VoidPenroseBlockRenderer;
import com.altnoir.poopsky.compat.PoMods;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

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
                    .setShaderState(new RenderStateShard.ShaderStateShard(BlackHoleRenderer::getShader))
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .createCompositeState(false)
    );

    private static final RenderType VOID_BLACK_HOLE = createVoidBlackHole(
            "poopsky_void_black_hole", VoidBlackHoleRenderer::getShader, !PoMods.IRIS.isLoaded());
    private static final RenderType LEGACY_VOID_BLACK_HOLE = createVoidBlackHole(
            "poopsky_void_black_hole_legacy", VoidBlackHoleRenderer::getLegacyShader, !PoMods.IRIS.isLoaded());
    private static final RenderType PENROSE_SKY = createVoidBlackHole(
            "poopsky_penrose_sky", VoidBlackHoleRenderer::getShader, true);
    private static final RenderType LEGACY_PENROSE_SKY = createVoidBlackHole(
            "poopsky_penrose_sky_legacy", VoidBlackHoleRenderer::getLegacyShader, true);
    private static final RenderType VOID_PENROSE_BLOCK = RenderType.create(
            "poopsky_void_penrose_block",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VoidPenroseBlockRenderer::getShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(PoopSky.loc("textures/models/penrose_block.png"), false, false))
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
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

    public static RenderType voidBlackHole(boolean legacy) {
        return legacy ? LEGACY_VOID_BLACK_HOLE : VOID_BLACK_HOLE;
    }

    public static RenderType penroseSky(boolean legacy) {
        return legacy ? LEGACY_PENROSE_SKY : PENROSE_SKY;
    }

    public static RenderType voidPenroseBlock() {
        return VOID_PENROSE_BLOCK;
    }

    private static RenderType createVoidBlackHole(String name, Supplier<ShaderInstance> shader, boolean testDepth) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION,
                VertexFormat.Mode.TRIANGLE_FAN,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(shader))
                        .setDepthTestState(testDepth ? RenderStateShard.LEQUAL_DEPTH_TEST : RenderStateShard.NO_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .createCompositeState(false)
        );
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
