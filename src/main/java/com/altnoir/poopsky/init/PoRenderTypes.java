package com.altnoir.poopsky.init;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.compat.PoMods;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.Optional;

public final class PoRenderTypes {
    private static final DepthStencilState READ_DEPTH = new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false);
    private static final RenderPipeline CHUNK_LOADER = RenderPipelines.LIGHTNING.toBuilder()
            .withLocation(PoopSky.loc("pipeline/chunk_loader_glow"))
            .withDepthStencilState(Optional.of(READ_DEPTH))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();
    private static final RenderPipeline ALTAR = RenderPipelines.LIGHTNING.toBuilder()
            .withLocation(PoopSky.loc("pipeline/altar_beam"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .build();
    private static final RenderPipeline BODY = body("black_hole", false, false);
    private static final RenderPipeline LENSED_BODY = body("lensed_black_hole", true, false);
    private static final RenderPipeline FILTERED_BODY = body("filtered_black_hole", true, true);
    private static final RenderPipeline LENS = effect("black_hole_lens", "black_hole_lens",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, READ_DEPTH,
            ColorTargetState.DEFAULT, RenderPipelines.MATRICES_FOG_SNIPPET)
            .withSampler("SceneColor").withSampler("SceneDepth").build();
    private static final RenderPipeline VOID = sky("void_black_hole", !PoMods.IRIS.isLoaded());
    private static final RenderPipeline PENROSE_SKY = sky("penrose_sky", true);
    private static final RenderPipeline RECEIVER = effect("penrose_receiver_sky", "penrose_receiver_sky",
            DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, DepthStencilState.DEFAULT,
            ColorTargetState.DEFAULT, RenderPipelines.MATRICES_PROJECTION_SNIPPET)
            .withVertexShader("core/position_tex").build();
    private static final RenderPipeline RING = effect("void_penrose_block", "void_penrose_block",
            DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS, DepthStencilState.DEFAULT,
            new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withSampler("Sampler0").withUniform("RingParameters", UniformType.UNIFORM_BUFFER).build();
    private static final RenderPipeline VORTEX = effect("penrose_vortex", "penrose_vortex",
            DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS, READ_DEPTH,
            new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false).withUniform("VortexParameters", UniformType.UNIFORM_BUFFER).build();

    private static final RenderType CHUNK_LOADER_GLOW = RenderType.create("poopsky_chunk_loader_glow",
            RenderSetup.builder(CHUNK_LOADER).setOutputTarget(OutputTarget.WEATHER_TARGET)
                    .sortOnUpload().createRenderSetup());
    private static final RenderType ALTAR_BEAM = RenderType.create(ALTAR.getLocation().getPath(),
            RenderSetup.builder(ALTAR).sortOnUpload().createRenderSetup());
    private static final RenderType BLACK_HOLE = type(BODY);
    private static final RenderType LENSED_BLACK_HOLE = type(LENSED_BODY);
    private static final RenderType FILTERED_BLACK_HOLE = type(FILTERED_BODY);
    private static final RenderType BLACK_HOLE_LENS = type(LENS);
    private static final RenderType VOID_BLACK_HOLE = type(VOID);
    private static final RenderType PENROSE = type(PENROSE_SKY);
    private static final RenderType RECEIVER_SKY = type(RECEIVER);
    private static final RenderType VOID_PENROSE_BLOCK = type(RING);
    private static final RenderType PENROSE_VORTEX = type(VORTEX);

    private PoRenderTypes() {
    }

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        for (var pipeline : new RenderPipeline[]{CHUNK_LOADER, ALTAR, BODY, LENSED_BODY, FILTERED_BODY, LENS, VOID,
                PENROSE_SKY, RECEIVER, RING, VORTEX}) {
            event.registerPipeline(pipeline);
        }
    }

    private static RenderType type(RenderPipeline pipeline) {
        return RenderType.create(pipeline.getLocation().getPath(), RenderSetup.builder(pipeline).createRenderSetup());
    }

    private static RenderPipeline.Builder effect(String name, String shader, VertexFormat format, VertexFormat.Mode mode,
                                                 DepthStencilState depth, ColorTargetState color,
                                                 RenderPipeline.Snippet... snippets) {
        return RenderPipeline.builder(snippets)
                .withLocation(PoopSky.loc("pipeline/" + name))
                .withVertexShader(PoopSky.loc("core/" + shader))
                .withFragmentShader(PoopSky.loc("core/" + shader))
                .withDepthStencilState(Optional.ofNullable(depth))
                .withColorTargetState(color)
                .withVertexFormat(format, mode);
    }

    private static RenderPipeline body(String name, boolean lens, boolean behindTranslucent) {
        var builder = effect(name, "black_hole", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
                behindTranslucent ? new DepthStencilState(CompareOp.GREATER_THAN, false) : DepthStencilState.DEFAULT,
                new ColorTargetState(BlendFunction.TRANSLUCENT), RenderPipelines.MATRICES_FOG_SNIPPET);
        if (lens) {
            builder.withShaderDefine("SAMPLE_OPAQUE_DEPTH").withSampler("OpaqueDepth");
        }
        if (behindTranslucent) {
            builder.withShaderDefine("BEHIND_TRANSLUCENT");
        }
        return builder.build();
    }

    private static RenderPipeline sky(String name, boolean depth) {
        return effect(name, "void_black_hole", DefaultVertexFormat.POSITION, VertexFormat.Mode.TRIANGLE_FAN,
                depth ? READ_DEPTH : null, new ColorTargetState(BlendFunction.TRANSLUCENT), RenderPipelines.GLOBALS_SNIPPET)
                .withUniform("VoidSkyParameters", UniformType.UNIFORM_BUFFER)
                .build();
    }

    public static RenderType chunkLoaderGlow() { return CHUNK_LOADER_GLOW; }
    public static RenderType altarBeam() { return ALTAR_BEAM; }
    public static RenderType blackHole() { return BLACK_HOLE; }
    public static RenderType lensedBlackHole() { return LENSED_BLACK_HOLE; }
    public static RenderType filteredBlackHole() { return FILTERED_BLACK_HOLE; }
    public static RenderType blackHoleLens() { return BLACK_HOLE_LENS; }
    public static RenderType voidBlackHole() { return VOID_BLACK_HOLE; }
    public static RenderType penroseSky() { return PENROSE; }
    public static RenderType receiverSky() { return RECEIVER_SKY; }
    public static RenderType voidPenroseBlock() { return VOID_PENROSE_BLOCK; }
    public static RenderType penroseVortex() { return PENROSE_VORTEX; }

    public static RenderType arcadeScreen(Identifier texture) {
        return RenderType.create("poopsky_arcade_screen", RenderSetup.builder(RenderPipelines.ENTITY_CUTOUT)
                .withTexture("Sampler0", texture).useLightmap().useOverlay().affectsCrumbling().createRenderSetup());
    }
}
