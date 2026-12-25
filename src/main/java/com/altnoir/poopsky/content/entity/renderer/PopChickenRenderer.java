package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.ExplosiveChickenEntity;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BoneState;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.Map;

public class PopChickenRenderer extends MobRenderer<ExplosiveChickenEntity, PopChickenRenderer.ChickenState, PopChickenRenderer.PopChickenModel> {
    private static final Identifier TEXTURE = PoopSky.loc("textures/entity/pop_chicken.png");

    public PopChickenRenderer(EntityRendererProvider.Context context) {
        super(context, new PopChickenModel(), 0.3F);
        this.addLayer(new BedrockLayer(this));
    }

    @Override
    public ChickenState createRenderState() {
        return new ChickenState();
    }

    @Override
    public void extractRenderState(ExplosiveChickenEntity entity, ChickenState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.swelling = entity.getSwelling(partialTick);
    }

    @Override
    public Identifier getTextureLocation(ChickenState state) {
        return TEXTURE;
    }

    @Override
    protected void scale(ChickenState state, PoseStack poseStack) {
        float swelling = state.swelling;
        float wobble = 1.0F + Mth.sin(swelling * 100.0F) * swelling * 0.01F;
        swelling = Mth.clamp(swelling, 0.0F, 1.0F);
        swelling *= swelling;
        swelling *= swelling;
        float horizontal = (1.0F + swelling * 0.4F) * wobble;
        float vertical = (1.0F + swelling * 0.1F) / wobble;
        poseStack.scale(horizontal, vertical, horizontal);
    }

    @Override
    protected float getWhiteOverlayProgress(ChickenState state) {
        float swelling = state.swelling;
        return (int) (swelling * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(swelling, 0.5F, 1.0F);
    }

    private static class BedrockLayer extends RenderLayer<ChickenState, PopChickenModel> {
        private BakedBedrockModel model;
        private BakedModelInstance instance;

        private final PopChickenRenderer parent;

        private BedrockLayer(PopChickenRenderer parent) {
            super(parent);
            this.parent = parent;
        }

        private void updatePose(ChickenState state) {
            BedrockModelResources resources = BedrockModelResources.getInstance();
            BakedBedrockModel loadedModel = resources == null ? null : resources.getBakedModel(PoBedrockModelResources.POP_CHICKEN_MODEL);
            if (loadedModel != this.model) {
                this.model = loadedModel;
                this.instance = loadedModel == null ? null : loadedModel.createInstance();
            }
            if (this.instance == null) {
                return;
            }
            this.instance.resetPose();
            float swing = Mth.cos(state.walkAnimationPos * 0.6662F) * 1.4F * state.walkAnimationSpeed;
            BoneState left = this.instance.getBone("left");
            BoneState right = this.instance.getBone("right");
            if (left != null) {
                left.rotation.rotateX(-swing);
            }
            if (right != null) {
                right.rotation.rotateX(swing);
            }
        }

        @Override
        public void submit(PoseStack poses, SubmitNodeCollector collector, int light, ChickenState state, float yaw, float pitch) {
            boolean transparent = state.isInvisible && !state.isInvisibleToPlayer;
            var layer = parent.getRenderType(state, !state.isInvisible, transparent, state.appearsGlowing());
            if (layer == null) return;
            int overlay = OverlayTexture.pack(parent.getWhiteOverlayProgress(state), state.hasRedOverlay);
            poses.pushPose();
            poses.translate(0, 1.501F, 0);
            poses.scale(-1, -1, 1);
            if (state.isBaby) poses.scale(0.5F, 0.5F, 0.5F);
            collector.submitCustomGeometry(poses, layer, (pose, out) -> {
                updatePose(state);
                if (instance == null) return;
                var local = new PoseStack();
                local.last().set(pose);
                instance.renderToBuffer(local, out, light, overlay, 1, 1, 1, transparent ? 0.15F : 1F);
            });
            poses.popPose();
        }
    }

    public static class ChickenState extends LivingEntityRenderState {
        float swelling;
    }

    static class PopChickenModel extends EntityModel<ChickenState> {
        private PopChickenModel() {
            super(new ModelPart(List.of(), Map.of()));
        }
    }
}
