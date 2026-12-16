package com.altnoir.poopsky.content.block.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

public class EndMatterLiquidBlock extends LiquidBlock {
    public EndMatterLiquidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity living && !living.isSpectator()
                && entity.getY() < pos.getY() + state.getFluidState().getHeight(level, pos)
                && !living.hasEffect(MobEffects.LEVITATION)) {
            living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) == 0 && level.isEmptyBlock(pos.above())) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(),
                    pos.getY() + state.getFluidState().getHeight(level, pos), pos.getZ() + random.nextDouble(),
                    0.0, 0.25, 0.0);
        }
    }
}
