package com.altnoir.poopsky.content.block.fluid;

import com.altnoir.poopsky.init.PoFluidInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.redstone.Orientation;

public class EndMatterLiquidBlock extends LiquidBlock {
    public EndMatterLiquidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        super.onPlace(state, level, pos, previous, moving);
        if (!level.isClientSide()) PoFluidInteractions.solidifyNeighbors(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean moving) {
        PoFluidInteractions.solidifyNeighbors(level, pos);
        super.neighborChanged(state, level, pos, block, orientation, moving);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise) {
        if (!level.isClientSide() && entity instanceof LivingEntity living && !living.isSpectator()
                && !living.hasEffect(MobEffects.LEVITATION)
                && FluidContact.intersects(state, level, pos, living)) {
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
