package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

public class ToiletPlugItemRenderer implements NoDataSpecialModelRenderer {
    private static final Identifier TEXTURE = PoopSky.loc("textures/entity/toilet_plug.png");
    private static final Identifier MODEL = PoBedrockModelResources.TOILET_PLUG_MODEL;

    @Override
    public void submit(PoseStack poses, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        var resources = BedrockModelResources.getInstance();
        var model = resources == null ? null : resources.getBakedModel(MODEL);
        if (model == null) return;
        poses.pushPose();
        poses.translate(0.5F, 0.75F, -0.5F);
        poses.mulPose(Axis.XP.rotationDegrees(90.0F));
        poses.translate(0, 0.8125F, 0);
        collector.submitCustomGeometry(poses, RenderTypes.entityCutout(TEXTURE), (point, out) -> {
            var local = new PoseStack();
            local.last().set(point);
            model.createInstance().renderToBuffer(local, out, light, overlay);
        });
        poses.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0, 0, 0));
        output.accept(new Vector3f(1, 1, 1));
    }

    public record Unbaked() implements NoDataSpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public ToiletPlugItemRenderer bake(SpecialModelRenderer.BakingContext context) {
            return new ToiletPlugItemRenderer();
        }

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }
    }
}
