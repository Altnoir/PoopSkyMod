package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.BlackHoleLens;
import com.altnoir.poopsky.client.renderer.BlackHoleRenderer;
import com.altnoir.poopsky.client.renderer.VoidBlackHoleRenderer;
import com.altnoir.poopsky.client.renderer.VoidPenroseBlockRenderer;
import com.altnoir.poopsky.compat.PoMods;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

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

    private static final RenderType BLACK_HOLE = createBlackHole("poopsky_black_hole", false);
    private static final RenderType FILTERED_BLACK_HOLE = createBlackHole("poopsky_filtered_black_hole", true);

    private static final RenderType BLACK_HOLE_LENS = RenderType.create(
            "poopsky_black_hole_lens",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            1536,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(BlackHoleLens::getShader))
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .createCompositeState(false)
    );

    private static final RenderType VOID_BLACK_HOLE = createVoidBlackHole("poopsky_void_black_hole", !PoMods.IRIS.isLoaded());
    private static final RenderType PENROSE_SKY = createVoidBlackHole("poopsky_penrose_sky", true);
    private static final RenderType RECEIVER_SKY = RenderType.create(
            "poopsky_penrose_receiver_sky",
            DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VoidBlackHoleRenderer::getReceiverSkyShader))
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false)
    );
    private static final RenderType VOID_PENROSE_BLOCK = RenderType.create(
            "poopsky_void_penrose_block",
            DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,
            4096,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VoidPenroseBlockRenderer::getShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(PoopSky.loc("textures/models/penrose_ring.png"), false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                    .createCompositeState(false)
    );

    private static final RenderType PENROSE_VORTEX = RenderType.create(
            "poopsky_penrose_vortex",
            DefaultVertexFormat.POSITION_TEX,
            VertexFormat.Mode.QUADS,
            131072,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(VoidPenroseBlockRenderer::getVortexShader))
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .createCompositeState(false)
    );

    private PoRenderTypes() {
    }

    public static RenderType chunkLoaderGlow() {
        return RenderTypes.lightning();
    }

    public static RenderType altarBeam() {
        return ALTAR_BEAM;
    }

    public static RenderType blackHole() {
        return BLACK_HOLE;
    }

    public static RenderType filteredBlackHole() {
        return FILTERED_BLACK_HOLE;
    }

    private static RenderType createBlackHole(String name, boolean behindTranslucent) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION_COLOR,
                VertexFormat.Mode.QUADS,
                1536,
                false,
                !behindTranslucent,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(BlackHoleRenderer::getShader))
                        .setDepthTestState(behindTranslucent ? RenderStateShard.GREATER_DEPTH_TEST : RenderStateShard.LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(behindTranslucent ? RenderStateShard.COLOR_WRITE : RenderStateShard.COLOR_DEPTH_WRITE)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .createCompositeState(false)
        );
    }

    public static RenderType blackHoleLens() {
        return BLACK_HOLE_LENS;
    }

    public static RenderType voidBlackHole() {
        return VOID_BLACK_HOLE;
    }

    public static RenderType penroseSky() {
        return PENROSE_SKY;
    }

    public static RenderType receiverSky() {
        return RECEIVER_SKY;
    }

    public static RenderType voidPenroseBlock() {
        return VOID_PENROSE_BLOCK;
    }

    public static RenderType penroseVortex() {
        return PENROSE_VORTEX;
    }

    private static RenderType createVoidBlackHole(String name, boolean testDepth) {
        return RenderType.create(
                name,
                DefaultVertexFormat.POSITION,
                VertexFormat.Mode.TRIANGLE_FAN,
                256,
                false,
                false,
                RenderType.CompositeState.builder()
                        .setShaderState(new RenderStateShard.ShaderStateShard(VoidBlackHoleRenderer::getShader))
                        .setDepthTestState(testDepth ? RenderStateShard.LEQUAL_DEPTH_TEST : RenderStateShard.NO_DEPTH_TEST)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .createCompositeState(false)
        );
    }

    public static RenderType arcadeScreen(Identifier texture) {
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
