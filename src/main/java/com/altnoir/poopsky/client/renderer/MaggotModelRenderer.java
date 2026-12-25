package com.altnoir.poopsky.client.renderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.maydaymemory.mae.basic.ArrayPoseBuilder;
import com.maydaymemory.mae.basic.BoneTransform;
import com.maydaymemory.mae.basic.Pose;
import com.maydaymemory.mae.basic.ZYXBoneTransformFactory;
import com.maydaymemory.mae.blend.EulerAdditiveBlender;
import com.maydaymemory.mae.blend.SimpleEulerAdditiveBlender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import org.joml.Vector3f;

import java.util.*;

public final class MaggotModelRenderer {
    private static final ZYXBoneTransformFactory TRANSFORM_FACTORY = new ZYXBoneTransformFactory();
    private static final EulerAdditiveBlender BLENDER = new SimpleEulerAdditiveBlender(TRANSFORM_FACTORY, ArrayPoseBuilder::new);

    private static final Map<DyeColor, Identifier> TEXTURES = new EnumMap<>(DyeColor.class);

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = color == DyeColor.WHITE ? "maggot" : "maggot_" + color.getName();
            TEXTURES.put(color, PoopSky.loc("textures/entity/maggot/" + name + ".png"));
        }
    }

    private BakedBedrockModel model;
    private BakedModelInstance instance;

    public static Identifier texture(DyeColor color) {
        return TEXTURES.get(color);
    }

    public void render(PoseStack pose, MultiBufferSource buffers, DyeColor color, float age, int light, int overlay) {
        BedrockModelResources resources = BedrockModelResources.getInstance();
        if (resources == null) return;
        BakedBedrockModel loaded = resources.getBakedModel(PoBedrockModelResources.MAGGOT_MODEL);
        if (loaded == null) return;
        // The animation is sampled from scratch, so sequential draws can share one instance until reload.
        if (loaded != model) {
            model = loaded;
            instance = model.createInstance();
        }
        instance.resetPose();
        instance.applyPose(BLENDER.blend(instance.getBindPose(), createSilverfishPose(age)));
        instance.renderToBuffer(pose, buffers.getBuffer(RenderTypes.entityCutout(texture(color))), light, overlay);
    }

    public void submit(PoseStack pose, SubmitNodeCollector collector, DyeColor color, float age, int light, int overlay) {
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture(color)), (transform, vertices) -> {
            PoseStack modelPose = new PoseStack();
            modelPose.last().set(transform);
            render(modelPose, ignored -> vertices, color, age, light, overlay);
        });
    }

    private Pose createSilverfishPose(float ageInTicks) {
        List<BoneTransform> transforms = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            float phase = ageInTicks * 0.9F + i * 0.15F * (float) Math.PI;
            float rotation = Mth.cos(phase) * (float) Math.PI * 0.05F * (1 + Math.abs(i - 2));
            float x = Mth.sin(phase) * (float) Math.PI * 0.2F * Math.abs(i - 2);
            int boneIndex = model.getIndex("bodyPart_" + i);
            if (boneIndex >= 0) {
                transforms.add(TRANSFORM_FACTORY.createBoneTransform(
                        boneIndex,
                        new Vector3f(-x, 0.0F, 0.0F),
                        new Vector3f(0.0F, -rotation, 0.0F),
                        new Vector3f(1.0F)
                ));
            }
        }
        Collections.sort(transforms);
        ArrayPoseBuilder builder = new ArrayPoseBuilder(transforms.size());
        transforms.forEach(builder::addBoneTransform);
        return builder.toPose();
    }
}
