package com.altnoir.poopsky.client;

import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

public class ToiletClientBlockExtensions implements IClientBlockExtensions {
    public static final ToiletClientBlockExtensions INSTANCE = new ToiletClientBlockExtensions();

    private PendingDestroyParticles pendingDestroyParticles;

    private ToiletClientBlockExtensions() {
    }

    @Override
    public boolean playBreakSound(BlockState state, Level level, BlockPos pos) {
        BlockState particleState = getParticleState(state, level, pos);
        // Level event 2001 calls the sound and particle hooks consecutively for the same block.
        pendingDestroyParticles = particleState != state ? new PendingDestroyParticles(pos.immutable(), particleState) : null;
        return false;
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
        PendingDestroyParticles pending = pendingDestroyParticles;
        pendingDestroyParticles = null;
        BlockState particleState = pending != null && pending.pos().equals(pos)
                ? pending.state()
                : getParticleState(state, level, pos);
        if (particleState == state) {
            return false;
        }
        if (level instanceof ClientLevel clientLevel) {
            clientLevel.addDestroyBlockEffect(pos, particleState);
        }
        return true;
    }

    private static BlockState getParticleState(BlockState state, Level level, BlockPos pos) {
        if (state.getBlock() instanceof AbstractToiletBlock toilet) {
            return toilet.getParticleState(state, level, pos);
        }
        return state;
    }

    private record PendingDestroyParticles(BlockPos pos, BlockState state) {
    }
}
