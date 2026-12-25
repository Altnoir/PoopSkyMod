package com.altnoir.poopsky.content.block.renderer;

import net.minecraft.client.model.Model;
import com.altnoir.poopsky.client.renderer.ChamberProjection;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

import java.util.Optional;

public final class RegenerationChamberRenderer implements BlockEntityRenderer<RegenerationChamberBlockEntity> {
    private final PlayerModel<Player> regular;
    private final PlayerModel<Player> slim;

    public RegenerationChamberRenderer(BlockEntityRendererProvider.Context context) {
        regular = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public AABB getRenderBoundingBox(RegenerationChamberBlockEntity chamber) {
        return new AABB(chamber.getBlockPos()).expandTowards(0, 1, 0);
    }

    @Override
    public void render(RegenerationChamberBlockEntity chamber, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        var level = chamber.getLevel();
        if (level == null) return;
        float t = (level.getGameTime() % 24000 + partial) * 0.1F;
        float progress = chamber.progress();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-chamber.getBlockState().getValue(RegenerationChamberBlock.FACING).toYRot()));
        Block lamp = chamber.owner() == null ? Blocks.GRAY_CONCRETE
                : chamber.growing() ? Blocks.YELLOW_CONCRETE : Blocks.LIME_CONCRETE;
        int brightness = chamber.growing() ? LightCoordsUtil.pack((int) (10 + 5 * Mth.sin(t * 2)), 0) : LightCoordsUtil.FULL_BRIGHT;
        box(pose, buffers, lamp, -0.16F, 1.9F, 0.503F, 0.32F, 0.07F, 0.02F, brightness, overlay);
        if (progress > 0) {
            box(pose, buffers, Blocks.LIME_STAINED_GLASS, -0.4F, 0.19F, -0.4F, 0.8F,
                    1.62F * Math.min(1, progress * 4), 0.8F, light, overlay);
        }
        if (chamber.owner() == null) {
            ChamberProjection.renderDoor(chamber, pose, buffers, chamber.getBlockState().getValue(RegenerationChamberBlock.FACING), partial);
        } else if (chamber.cloneId() != null) {
            ChamberProjection.occupant(chamber, pose, buffers, partial, light);
        } else if (progress > 0.25F) {
            Minecraft mc = Minecraft.getInstance();
            var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(chamber.owner());
            PlayerSkin skin;
            if (info != null) {
                skin = info.getSkin();
            } else {
                Optional<GameProfile> profile = SkullBlockEntity.fetchGameProfile(chamber.owner()).getNow(Optional.empty());
                skin = mc.getSkinManager().getInsecureSkin(profile.orElseGet(() -> new GameProfile(chamber.owner(), chamber.ownerName())));
            }
            PlayerModel<Player> model = skin.model() == PlayerSkin.Model.SLIM ? slim : regular;
            pose.translate(0, 1.35 + 0.025 * Mth.sin(t), 0);
            pose.scale(0.73F, -0.73F, -0.73F);
            int alpha = (int) (255 * Math.min(1, (progress - 0.25F) / 0.75F));
            VertexConsumer buffer = buffers.getBuffer(RenderTypes.entityTranslucent(skin.texture()));
            float cut = progress < 0.75F ? 1.5F - 3 * (progress - 0.25F) : -2.2F * (progress - 0.75F);
            model.renderToBuffer(new PoseStack(), new GrowingSkin(buffer, pose.last(), cut),
                    light, overlay, alpha << 24 | 0xFFFFFF);
        }
        pose.popPose();
    }

    private void box(PoseStack pose, MultiBufferSource buffers, Block block, float x, float y, float z,
                     float width, float height, float depth, int light, int overlay) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(width, height, depth);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, overlay);
        pose.popPose();
    }

    // The idle model consists of axis-aligned quads. Clip in model space, where Y increases downwards.
    private static final class GrowingSkin extends VertexConsumerWrapper {
        private final PoseStack.Pose transform;
        private final float cut;
        private final float[] quad = new float[20];
        private int cursor;

        GrowingSkin(VertexConsumer parent, PoseStack.Pose transform, float cut) {
            super(parent);
            this.transform = transform;
            this.cut = cut;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light,
                              float nx, float ny, float nz) {
            quad[cursor++] = x;
            quad[cursor++] = y;
            quad[cursor++] = z;
            quad[cursor++] = u;
            quad[cursor++] = v;
            if (cursor < quad.length) return;
            cursor = 0;
            if (Math.max(quad[1], quad[11]) < cut) return;
            for (int i = 0; i < quad.length; i += 5) {
                float height = quad[i + 1];
                float texV = quad[i + 4];
                if (height < cut) {
                    int opposite = (i + 10) % quad.length;
                    texV = Mth.lerp((cut - height) / (quad[opposite + 1] - height), texV, quad[opposite + 4]);
                    height = cut;
                }
                parent.addVertex(transform, quad[i], height, quad[i + 2])
                        .setColor(color).setUv(quad[i + 3], texV).setOverlay(overlay).setLight(light)
                        .setNormal(transform, nx, ny, nz);
            }
        }
    }
}
