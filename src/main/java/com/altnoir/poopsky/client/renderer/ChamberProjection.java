package com.altnoir.poopsky.client.renderer;

import net.minecraft.client.model.Model;
import net.minecraft.server.level.progress.LevelLoadListener.Stage;
import net.minecraft.core.UUIDUtil;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.impl.ChamberSelector;
import com.altnoir.poopsky.impl.network.ChamberViewPayload;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.*;

public final class ChamberProjection {
    private static final Map<RegenerationChamberBlockEntity, Occupant> OCCUPANTS = new WeakHashMap<>();
    private static final List<Death> DEATHS = new ArrayList<>();
    private static final Identifier ATLAS = PoopSky.loc("dynamic/chamber_portraits");
    private static final Matrix4f ORTHO = new Matrix4f().setOrtho(-4, 4, -1, 1, 1, 24);
    private static final List<Avatar> cells = new ArrayList<>(4);
    private static List<Preview> visible = List.of();
    private static List<Preview> outgoing = List.of();
    private static BlockPos door;
    private static int step;
    private static long start;
    private static TextureTarget target;
    private static ByteBufferBuilder builder;
    private static MultiBufferSource.BufferSource portraits;
    private static PlayerRenderer normal, slim;
    private ChamberProjection() {}

    public static void setup(EntityRenderersEvent.AddLayers event) {
        normal = new PreviewRenderer(event.getContext(), false);
        slim = new PreviewRenderer(event.getContext(), true);
    }

    private static Avatar avatar(ClientLevel level, CompoundTag tag) {
        return new Avatar(level, tag.read("Owner", UUIDUtil.CODEC).orElseThrow(), tag.getString("Name"), tag.getCompoundOrEmpty("Equipment"));
    }

    public static void receive(ChamberViewPayload packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        CompoundTag view = packet.view();
        if (view.getBooleanOr("Death", false)) {
            DEATHS.add(new Death(packet.pos(), avatar(level, view),
                    Direction.from2DDataValue(view.getIntOr("Facing", 0)).toYRot(), level.getGameTime()));
            return;
        }
        step = view.getIntOr("Step", 0);
        start = level.getGameTime();
        door = view.contains("0") ? packet.pos() : null;
        List<Preview> next = new ArrayList<>();
        for (int slot = -1; slot <= 1; slot++) {
            var tag = view.getCompound(Integer.toString(slot));
            if (tag.read("Clone", UUIDUtil.CODEC).isPresent()) next.add(new Preview(tag.read("Clone", UUIDUtil.CODEC).orElseThrow(), avatar(level, tag), slot));
        }
        outgoing = step == 0 || next.size() < 3 ? List.of() : visible.stream()
                .filter(old -> old.slot == -step).toList();
        visible = next;
    }

    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (door == null || mc.player == null || mc.level == null || !ChamberSelector.inside(mc.player, door)
                || visible.isEmpty() || visible.getFirst().avatar.level() != mc.level
                || !(mc.level.getBlockEntity(door) instanceof RegenerationChamberBlockEntity chamber) || chamber.owner() != null) {
            visible = outgoing = List.of();
            door = null;
        }
        DEATHS.removeIf(death -> {
            if (mc.level != death.avatar.level()) return true;
            if (mc.level.getGameTime() - death.start < 20) return false;
            for (int i = 0; i < 16; i++) {
                Vec3 pos = Vec3.atCenterOf(death.pos).offsetRandom(mc.level.getRandom(), 1);
                mc.level.addParticle(ParticleTypes.POOF, pos.x, pos.y, pos.z, 0, 0.02, 0);
            }
            return true;
        });
        if (mc.level == null) OCCUPANTS.clear();
    }

    public static void renderDeath(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || DEATHS.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (Death death : DEATHS) {
            if (mc.level != death.avatar.level()) continue;
            Vec3 relative = Vec3.atBottomCenterOf(death.pos).subtract(event.getCamera().getPosition());
            pose.pushPose();
            pose.translate(relative.x, relative.y, relative.z);
            pose.mulPose(Axis.YP.rotationDegrees(-death.yaw));
            death.avatar.deathTime = (int) (mc.level.getGameTime() - death.start) + 1;
            renderAvatar(death.avatar, pose, buffers, partial, LightCoordsUtil.FULL_BRIGHT);
            pose.popPose();
        }
        buffers.endBatch();
    }

    public static void occupant(RegenerationChamberBlockEntity chamber, PoseStack pose, MultiBufferSource buffers,
                                float partial, int light) {
        Occupant cached = OCCUPANTS.get(chamber);
        if (cached == null || cached.equipment != chamber.appearance() || !cached.avatar.getUUID().equals(chamber.owner())) {
            cached = new Occupant(chamber.appearance(), new Avatar((ClientLevel) chamber.getLevel(),
                    chamber.owner(), chamber.ownerName(), chamber.appearance()));
            OCCUPANTS.put(chamber, cached);
        }
        pose.translate(0, 0.24, 0);
        pose.scale(0.8F, 0.8F, 0.8F);
        renderAvatar(cached.avatar, pose, buffers, partial, light);
    }

    // One depth-tested portrait per cell. A fourth cell holds the outgoing body during a slide.
    public static void renderPortraits(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        cells.clear();
        if (door == null || visible.isEmpty() || mc.level == null || TransferCamera.active()) {
            if (target != null) {
                mc.getTextureManager().release(ATLAS);
                target.destroyBuffers();
                builder.close();
                target = null;
                builder = null;
                portraits = null;
            }
            return;
        }
        if (target == null) {
            target = new TextureTarget(1536, 384, true, false);
            target.setClearColor(0, 0, 0, 0);
            mc.getTextureManager().register(ATLAS, new AbstractTexture() {
                @Override public int getId() { return target.getColorTextureId(); }
                @Override public void load(ResourceManager manager) {}
                @Override public void releaseId() {} // The framebuffer owns this texture.
            });
            builder = new ByteBufferBuilder(786432);
            portraits = MultiBufferSource.immediate(builder);
        }
        for (Preview preview : visible) cells.add(preview.avatar);
        if (mc.level.getGameTime() - start < ChamberSelector.SLIDE_TICKS) {
            for (Preview preview : outgoing) cells.add(preview.avatar);
        }
        RenderSystem.backupProjectionMatrix();
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        try {
            view.translation(0, 0, -12);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(ORTHO, VertexSorting.ORTHOGRAPHIC_Z);
            target.clear(false);
            target.bindWrite(true);
            RenderSystem.enableDepthTest();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            for (int i = 0; i < cells.size(); i++) {
                PoseStack pose = new PoseStack();
                // Rotate around the body center so the overhead view stays inside its atlas cell.
                pose.translate(2 * i - 3, 0, 0);
                pose.scale(0.84F, 0.84F, 0.84F);
                pose.mulPose(Axis.XP.rotationDegrees(25));
                pose.mulPose(Axis.YP.rotationDegrees(-45));
                pose.translate(0, -0.94, 0);
                renderAvatar(cells.get(i), pose, portraits, partial, LightCoordsUtil.FULL_BRIGHT);
            }
            portraits.endBatch();
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    public static void renderDoor(RegenerationChamberBlockEntity chamber, PoseStack pose, MultiBufferSource buffers,
                                  Direction front, float partial) {
        if (TransferCamera.active() || !chamber.getBlockPos().equals(door) || visible.isEmpty()) return;
        float t = Mth.clamp((chamber.getLevel().getGameTime() - start + partial) / ChamberSelector.SLIDE_TICKS, 0, 1);
        float eased = t * t * (3 - 2 * t);
        pose.translate(0, ChamberSelector.HEIGHT, 0.403);
        // Face the player inside. Local positive X now points to the viewer's right.
        pose.mulPose(Axis.YP.rotationDegrees(180));
        double hoverX = Double.NaN;
        if (Minecraft.getInstance().hitResult instanceof BlockHitResult hit) {
            Vec3 relative = hit.getLocation().subtract(Vec3.atBottomCenterOf(door));
            if (Math.abs(relative.y - ChamberSelector.HEIGHT) < 0.064) {
                hoverX = relative.dot(front.getClockWise().getUnitVec3());
            }
        }
        for (Preview preview : visible) {
            float from = preview.slot + step;
            if (visible.size() == 2 && step != 0) from = 1 - preview.slot;
            float offset = Mth.lerp(eased, from, preview.slot);
            project(preview.avatar, offset, pose, buffers, Math.abs(from) > 1 ? eased : 1);
        }
        if (t < 1) {
            for (Preview old : outgoing) project(old.avatar, old.slot - step * eased, pose, buffers, 1 - eased);
        }
        if (visible.size() > 1) {
            var vertices = buffers.getBuffer(RenderTypes.debugQuads());
            for (int side : new int[]{-1, 1}) {
                double x = side * ChamberSelector.ARROW;
                float unit = Math.abs(hoverX - x) < 0.052 ? 0.014F : 0.010F;
                for (int i = -3; i <= 3; i++) {
                    float u = (float) x + (1.5F - Math.abs(i)) * side * unit;
                    float v = i * unit;
                    pixel(vertices, pose, u, v, unit);
                }
            }
        }
    }

    private static void pixel(VertexConsumer buffer, PoseStack pose, float x, float y, float unit) {
        var matrix = pose.last().pose();
        float half = unit * 0.55F;
        buffer.addVertex(matrix, x - unit, y - half, 0).setColor(0xFFB5FFFF);
        buffer.addVertex(matrix, x + unit, y - half, 0).setColor(0xFFB5FFFF);
        buffer.addVertex(matrix, x + unit, y + half, 0).setColor(0xFFB5FFFF);
        buffer.addVertex(matrix, x - unit, y + half, 0).setColor(0xFFB5FFFF);
    }

    private static void project(Avatar avatar, float offset, PoseStack pose, MultiBufferSource buffers, float fade) {
        int cell = cells.indexOf(avatar);
        if (cell < 0 || fade <= 0) return;
        float side = Math.min(1, Math.abs(offset));
        float r = 0.20F * (1 - 0.25F * side);
        float x = offset * 0.26F;
        float u = cell * 0.25F;
        int color = ((int) (255 * fade * (1 - 0.65F * side)) << 24) | 0xFFFFFF;
        var buffer = buffers.getBuffer(RenderTypes.entityTranslucentEmissive(ATLAS));
        portraitVertex(buffer, pose, x - r, -r, u, 0, color);
        portraitVertex(buffer, pose, x + r, -r, u + 0.25F, 0, color);
        portraitVertex(buffer, pose, x + r, r, u + 0.25F, 1, color);
        portraitVertex(buffer, pose, x - r, r, u, 1, color);
    }

    private static void portraitVertex(VertexConsumer buffer, PoseStack pose, float x, float y, float u, float v, int color) {
        buffer.addVertex(pose.last(), x, y, 0).setColor(color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose.last(), 0, 0, 1);
    }

    private static void renderAvatar(Avatar avatar, PoseStack pose, MultiBufferSource buffers, float partial,
                                     int light) {
        PlayerRenderer renderer = avatar.getSkin().model() == PlayerSkin.Model.SLIM ? slim : normal;
        if (renderer == null) return;
        avatar.tickCount = (int) (avatar.level().getGameTime() % 24000);
        renderer.render(avatar, 0, partial, pose, buffers, light);
    }

    private record Preview(UUID id, Avatar avatar, int slot) {}

    private record Death(BlockPos pos, Avatar avatar, float yaw, long start) {}

    private record Occupant(CompoundTag equipment, Avatar avatar) {}

    private static final class PreviewRenderer extends PlayerRenderer {
        PreviewRenderer(EntityRendererProvider.Context context, boolean thin) {
            super(context, thin);
        }

        @Override
        protected boolean shouldShowName(AbstractClientPlayer player) {
            return false;
        }

        @Override
        protected RenderType getRenderType(AbstractClientPlayer player, boolean visible, boolean translucent, boolean glow) {
            return RenderTypes.entityTranslucent(player.getSkin().texture());
        }
    }

    // Never add the preview to the world or the tab list. Only its render layers use the profile and equipment.
    private static final class Avatar extends RemotePlayer {
        Avatar(ClientLevel level, UUID id, String name, CompoundTag equipment) {
            super(level, new GameProfile(id, name));
            var items = NonNullList.withSize(6, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(equipment, items, level.registryAccess());
            EquipmentSlot[] slots = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET,
                    EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
            for (int i = 0; i < slots.length; i++) setItemSlot(slots[i], items.get(i));
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) { return true; }

        @Override
        public boolean isSpectator() { return false; }

        @Override
        public PlayerSkin getSkin() {
            if (getPlayerInfo() != null) return super.getSkin();
            var profile = SkullBlockEntity.fetchGameProfile(getUUID()).getNow(Optional.empty());
            return Minecraft.getInstance().getSkinManager().getInsecureSkin(profile.orElse(getGameProfile()));
        }
    }
}
