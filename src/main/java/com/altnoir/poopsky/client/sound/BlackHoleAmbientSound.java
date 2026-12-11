package com.altnoir.poopsky.client.sound;

import com.altnoir.poopsky.content.block.entity.BlackHoleBlockEntity;
import com.altnoir.poopsky.content.block.p.BlackHoleBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

public final class BlackHoleAmbientSound extends AbstractTickableSoundInstance {
    private static final int CHECK_INTERVAL = 10;
    private static final double AUDIBLE_RANGE_SQUARED = 16.0 * 16.0;
    private static final Map<BlackHoleBlockEntity, BlackHoleAmbientSound> SOUNDS = new HashMap<>();
    private static int ticksUntilCheck;

    private final BlackHoleBlockEntity blackHole;

    private BlackHoleAmbientSound(BlackHoleBlockEntity blackHole) {
        super(SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, RandomSource.create());
        this.blackHole = blackHole;
        var pos = blackHole.getBlockPos();
        x = pos.getX() + 0.5;
        y = pos.getY() + 0.5;
        z = pos.getZ() + 0.5;
        looping = true;
        volume = 1.0F;
        pitch = BlackHoleBlock.SOUND_PITCH;
    }

    public static void track(BlackHoleBlockEntity blackHole) {
        SOUNDS.putIfAbsent(blackHole, null);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        if (SOUNDS.isEmpty()) {
            return;
        }
        var game = Minecraft.getInstance();
        var level = game.level;
        if (level == null) {
            SOUNDS.clear();
            return;
        }
        if (game.isPaused() || --ticksUntilCheck > 0) {
            return;
        }
        ticksUntilCheck = CHECK_INTERVAL;

        var manager = game.getSoundManager();
        var tracked = SOUNDS.entrySet().iterator();
        while (tracked.hasNext()) {
            var entry = tracked.next();
            var blackHole = entry.getKey();
            if (blackHole.isRemoved() || blackHole.getLevel() != level) {
                tracked.remove();
                continue;
            }
            var sound = entry.getValue();
            if ((sound == null || sound.isStopped() || !manager.isActive(sound)) && isInRange(game, blackHole)) {
                sound = new BlackHoleAmbientSound(blackHole);
                entry.setValue(sound);
                manager.play(sound);
            }
        }
    }

    private static boolean isInRange(Minecraft game, BlackHoleBlockEntity blackHole) {
        var pos = blackHole.getBlockPos();
        return game.gameRenderer.getMainCamera().getPosition()
                .distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < AUDIBLE_RANGE_SQUARED;
    }

    @Override
    public void tick() {
        var game = Minecraft.getInstance();
        if (blackHole.isRemoved() || blackHole.getLevel() != game.level || !isInRange(game, blackHole)) {
            stop();
        }
    }
}
