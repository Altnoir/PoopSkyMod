package com.altnoir.poopsky.content.entity.renderer;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.PoBedrockModelResources;
import com.altnoir.poopsky.content.entity.p.SnailEntity;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.animation.BedrockAnimation;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.baked.BakedBedrockModel;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BakedModelInstance;
import com.github.mcmodderanchor.simplebedrockmodel.v2.common.model.runtime.BoneState;
import com.github.mcmodderanchor.simplebedrockmodel.v2.resource.BedrockModelResources;
import com.maydaymemory.mae.basic.ArrayPoseBuilder;
import com.maydaymemory.mae.basic.Pose;
import com.maydaymemory.mae.basic.ZYXBoneTransformFactory;
import com.maydaymemory.mae.blend.EulerAdditiveBlender;
import com.maydaymemory.mae.blend.SimpleEulerAdditiveBlender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class SnailRenderer extends EntityRenderer<SnailEntity, SnailRenderer.State> {
    private static final EulerAdditiveBlender BLENDER = new SimpleEulerAdditiveBlender(new ZYXBoneTransformFactory(), ArrayPoseBuilder::new);
    private static final Map<SnailEntity.Color, Identifier> TEXTURES = new EnumMap<>(SnailEntity.Color.class);
    private static final Identifier POWER_TEXTURE = Identifier.withDefaultNamespace("textures/entity/creeper/creeper_armor.png");

    static {
        for (SnailEntity.Color color : SnailEntity.Color.values()) {
            TEXTURES.put(color, PoopSky.loc("textures/entity/snail/" + color.name().toLowerCase() + "_snail.png"));
        }
    }

    private final WeakHashMap<SnailEntity, AnimationState> instances = new WeakHashMap<>();
    private BakedBedrockModel model;
    private BakedModelInstance baseLayer;
    private BakedModelInstance powerLayer;
    private BedrockAnimation walkAnimation;

    public SnailRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.4F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SnailEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = TEXTURES.get(entity.getColor());
        state.powered = entity.isPowered();
        state.ageScale = entity.getAgeScale();
        state.width = entity.getBbWidth();
        state.tick = entity.tickCount;
        state.partial = partialTick;
        state.pitch = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), -22.5F, 22.5F);
        state.yaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
        state.wallYaw = entity.getWallDirection().toYRot();
        state.deathTime = entity.deathTime;
        state.hurt = entity.hurtTime > 0;
        state.climbing = entity.isClimbing();
        double dx = entity.getX() - entity.xo, dy = entity.getY() - entity.yo, dz = entity.getZ() - entity.zo;
        state.moving = dx * dx + dz * dz + (state.climbing ? dy * dy : 0) > 1.0E-6;
        state.animation = instances.computeIfAbsent(entity, ignored -> new AnimationState());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        this.refreshResources();
        if (this.model == null) {
            return;
        }

        AnimationState animationState = state.animation;
        float climb = animationState.updateClimb(state.tick, state.partial, state.climbing);
        float elapsed = walkAnimation == null ? 0
                : animationState.update(state.tick, state.partial, state.moving, walkAnimation.getSpecifiedEndTimeS());
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180F - Mth.rotLerp(climb, state.yaw, state.wallYaw)));
        poseStack.translate(0, state.width * climb, -state.width * 0.5F * climb);
        poseStack.mulPose(Axis.XP.rotationDegrees(90F * climb));
        if (state.deathTime > 0) {
            float fall = Mth.sqrt((state.deathTime + state.partial - 1F) / 20F * 1.6F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(Math.min(fall, 1F) * 90F));
        }
        poseStack.scale(state.ageScale, state.ageScale, state.ageScale);
        if (!state.isInvisible) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.texture),
                    (pose, out) -> renderInstance(baseLayer, pose, out, state, climb, elapsed,
                            OverlayTexture.pack(0F, state.hurt || state.deathTime > 0)));
            if (state.powered && powerLayer != null) {
                float swirl = (state.tick + state.partial) * 0.01F % 1F;
                collector.submitCustomGeometry(poseStack, RenderTypes.energySwirl(POWER_TEXTURE, swirl, swirl),
                        (pose, out) -> renderInstance(powerLayer, pose, out, state, climb, elapsed, OverlayTexture.NO_OVERLAY));
            }
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private void renderInstance(BakedModelInstance instance, PoseStack.Pose pose, VertexConsumer out,
                                State state, float climb, float elapsed, int overlay) {
        instance.resetPose();
        BoneState head = instance.getBone("head");
        Quaternionf resting = head == null ? null : new Quaternionf(head.rotation);
        if (walkAnimation != null) {
            Pose animated = walkAnimation.evaluate(elapsed);
            instance.applyPose(BLENDER.blend(instance.getBindPose(), animated));
        }
        if (head != null) {
            head.rotation.slerp(resting, climb);
            head.rotation.rotateX(-state.pitch * (1F - climb) * Mth.DEG_TO_RAD);
        }
        var local = new PoseStack();
        local.last().set(pose);
        instance.renderToBuffer(local, out, state.lightCoords, overlay);
    }

    private void refreshResources() {
        BedrockModelResources resources = BedrockModelResources.getInstance();
        if (resources == null) {
            return;
        }
        BakedBedrockModel loadedModel = resources.getBakedModel(PoBedrockModelResources.SNAIL_MODEL);
        if (loadedModel == this.model) {
            return;
        }
        this.model = loadedModel;
        this.baseLayer = loadedModel == null ? null : loadedModel.createInstance();
        BakedBedrockModel powerModel = resources.getBakedModel(PoBedrockModelResources.SNAIL_POWER_MODEL);
        this.powerLayer = powerModel == null ? null : powerModel.createInstance();
        List<BedrockAnimation> animations = resources.getAnimations(
                PoBedrockModelResources.SNAIL_MODEL, PoBedrockModelResources.SNAIL_ANIMATION);
        this.walkAnimation = animations == null ? null : animations.stream()
                .filter(animation -> "walk".equals(animation.getName()))
                .findFirst()
                .orElse(null);
    }

    private static class AnimationState {
        private int lastTick = -1;
        private int lastMovingTick = Integer.MIN_VALUE / 2;
        private float previousTime;
        private float time;
        private float lastRenderTick = -1.0F;
        private float climbProgress;


        private float updateClimb(int tick, float partialTick, boolean climbing) {
            float renderTick = tick + partialTick;
            float target = climbing ? 1.0F : 0.0F;
            if (this.lastRenderTick < 0.0F) {
                this.climbProgress = target;
            } else {
                float step = Math.max(0.0F, renderTick - this.lastRenderTick) / 5.0F;
                this.climbProgress = Mth.clamp(target, this.climbProgress - step, this.climbProgress + step);
            }
            this.lastRenderTick = renderTick;
            return this.climbProgress;
        }

        private float update(int tick, float partialTick, boolean moving, float length) {
            if (tick != this.lastTick) {
                this.lastTick = tick;
                this.previousTime = this.time;
                if (moving) {
                    this.lastMovingTick = tick;
                }
                if (length > 0.0F && (tick - this.lastMovingTick <= 5 || this.time > 0.0F)) {
                    this.time += 1.0F / 20.0F;
                    if (this.time >= length) {
                        this.time = tick - this.lastMovingTick <= 5 ? this.time - length : 0.0F;
                    }
                }
            }
            float interpolated = Mth.lerp(partialTick, this.previousTime, this.time < this.previousTime ? this.time + length : this.time);
            return length > 0.0F ? interpolated % length : 0.0F;
        }
    }

    @Override
    protected float getShadowRadius(State state) {
        return super.getShadowRadius(state) * state.ageScale;
    }
    public static class State extends EntityRenderState {
        private Identifier texture;
        private boolean powered, hurt, climbing, moving;
        private int tick, deathTime;
        private float ageScale, width, partial, pitch, yaw, wallYaw;
        private AnimationState animation;
    }
}
