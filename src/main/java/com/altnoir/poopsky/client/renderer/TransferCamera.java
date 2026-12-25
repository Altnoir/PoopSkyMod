package com.altnoir.poopsky.client.renderer;

import com.altnoir.poopsky.impl.network.TransferViewPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;

import static com.altnoir.poopsky.impl.network.TransferViewPayload.*;

public final class TransferCamera {
    private static final ResourceLocation CLOUDS = ResourceLocation.withDefaultNamespace("textures/environment/clouds.png");
    private static TransferCamera flight;
    private final Vec3 origin;
    private final float yaw;
    private final float pitch;
    private final boolean distant;
    private final boolean death;
    private Vec3 target;
    private int ticks;
    private boolean landing;
    private float drift;
    private float haze;
    private TransferCamera(Camera camera, TransferViewPayload packet) {
        death = packet.phase() == Phase.DEATH;
        origin = camera.getPosition();
        yaw = camera.getYRot();
        pitch = camera.getXRot();
        target = Vec3.atBottomCenterOf(packet.destination());
        double range = Minecraft.getInstance().options.getEffectiveRenderDistance() * 12.0;
        distant = packet.crossDimension() || origin.distanceToSqr(target) > range * range;
    }

    public static void receive(TransferViewPayload packet) {
        Minecraft mc = Minecraft.getInstance();
        if (packet.phase() == Phase.CANCEL || mc.level == null || mc.player == null) {
            flight = null;
        } else if (packet.phase() == Phase.LIFT || packet.phase() == Phase.DEATH) {
            flight = new TransferCamera(mc.gameRenderer.getMainCamera(), packet);
        } else if (flight != null) {
            flight.landing = true;
            flight.ticks = 0;
            flight.target = Vec3.atBottomCenterOf(packet.destination());
        }
    }

    public static boolean active() {
        return flight != null;
    }

    public static boolean deferRespawn() {
        return flight != null && flight.death && !flight.landing && flight.ticks < TRANSFER_TICK;
    }

    public static void tick(ClientTickEvent.Post event) {
        if (flight == null) return;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        boolean returning = flight.death && !flight.landing;
        if (player == null || (!returning && !player.isAlive())) {
            flight = null;
            return;
        }
        if (flight.landing && mc.screen instanceof ReceivingLevelScreen) return;
        flight.ticks++;
        // Vanilla requests immediate respawn before the camera can leave the death location.
        if (returning && flight.ticks == TRANSFER_TICK) player.respawn();
        if (flight.ticks >= (flight.landing ? TRANSFER_TICK : 160)) flight = null;
    }

    public static Frame frame(Camera camera, float partial) {
        if (flight == null || camera != Minecraft.getInstance().gameRenderer.getMainCamera()) return null;
        return flight.sample(camera, partial);
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static void hud(RenderGuiEvent.Pre event) {
        if (!active()) return;
        event.setCanceled(true);
        if (flight.haze > 0) {
            var gui = event.getGuiGraphics();
            int width = gui.guiWidth(), height = gui.guiHeight();
            gui.fill(0, 0, width, height, ((int) (255 * flight.haze) << 24) | 0xB1C7DD);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            gui.setColor(1, 1, 1, 0.38F * flight.haze);
            gui.blit(CLOUDS, 0, 0, width, height, flight.drift, 32, 84, 84 * height / width, 256, 256);
            gui.blit(CLOUDS, 0, 0, width, height, 92 + flight.drift * 0.7F, 109, 46, 46 * height / width, 256, 256);
            gui.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
    }

    public static void hand(RenderHandEvent event) {
        if (active()) event.setCanceled(true);
    }

    public static void move(MovementInputUpdateEvent event) {
        if (!active()) return;
        var input = event.getInput();
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = input.shiftKeyDown = false;
    }

    public static void interact(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active()) return;
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    private Frame sample(Camera camera, float partial) {
        float time = ticks + partial;
        float lift = landing ? 1 - smooth((time - HALF_PAN_TICKS) / LIFT_TICKS) : smooth(time / LIFT_TICKS);
        float pan = landing ? 0.5F + 0.5F * Mth.clamp(time / HALF_PAN_TICKS, 0, 1)
                : 0.5F * Mth.clamp((time - LIFT_TICKS) / HALF_PAN_TICKS, 0, 1);
        float tilt = landing ? 1 - smooth((time - TRANSFER_TICK + 11) / 11) : smooth(time / 10);
        Vec3 end = landing ? camera.getPosition() : target;
        Vec3 ground = origin.lerp(end, smooth(pan));
        // Across dimensions or unloaded terrain, cover the midpoint without requesting remote chunks.
        if (distant) {
            Vec3 direction = new Vec3(end.x - origin.x, 0, end.z - origin.z).normalize();
            ground = landing ? end.subtract(direction.scale(48 * (1 - pan))) : origin.add(direction.scale(48 * pan));
            haze = smooth((0.5F - Math.abs(pan - 0.5F)) * 2.6F);
        } else {
            haze = 0;
        }
        double ceiling = Minecraft.getInstance().level.getMaxBuildHeight();
        double height = Mth.lerp(lift * lift, ground.y, ceiling);
        // Vanilla culls sections beyond the vertical view distance, even directly below the camera.
        double view = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
        haze = Math.max(haze, smooth((float) ((height - ground.y - view + 48) / 48)));
        drift = 64 * smooth(pan);
        float heading = landing ? Mth.rotLerp(smooth(time / HALF_PAN_TICKS), yaw, camera.getYRot()) : yaw;
        float angle = Mth.lerp(tilt, landing ? camera.getXRot() : pitch, 90);
        return new Frame(new Vec3(ground.x, height, ground.z), heading, angle);
    }

    public record Frame(Vec3 position, float yaw, float pitch) {}
}
