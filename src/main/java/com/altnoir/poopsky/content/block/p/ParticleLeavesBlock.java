package com.altnoir.poopsky.content.block.p;

import com.altnoir.poopsky.client.particle.LeavesParticleOptions;
import com.altnoir.poopsky.impl.util.FireSafetyUtil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ParticleLeavesBlock extends LeavesBlock {
    public static final MapCodec<ParticleLeavesBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("particle_color", 0x5E4228).forGetter(block -> block.particleOption.color()),
            propertiesCodec()
    ).apply(instance, ParticleLeavesBlock::new));
    private final LeavesParticleOptions particleOption;

    public ParticleLeavesBlock(int particleColor, Properties properties) {
        super(0.1F, properties);
        this.particleOption = new LeavesParticleOptions(particleColor);
    }

    @Override
    public MapCodec<? extends ParticleLeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
        ParticleUtils.spawnParticleBelow(level, pos, random, this.particleOption);
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return FireSafetyUtil.isFlammable(state);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return FireSafetyUtil.getFlammability(state, 60);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return FireSafetyUtil.getFireSpreadSpeed(state, 30);
    }
}
