package com.altnoir.poopsky.content.entity.p;

import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidType;

public class BlackHoleEntity extends Projectile {
    private static final int NARROW_PATH_TICKS = 4;
    private static final double TERMINAL_SPEED = 2.5;
    private int narrowTicksRemaining = NARROW_PATH_TICKS;

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected double getDefaultGravity() {
        return 0.03;
    }

    // Vanilla still uses this hook for water and lava currents.
    @Override
    @Deprecated
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }

        double speed = Math.max(-TERMINAL_SPEED, Math.min(0.0, getDeltaMovement().y));
        double nextY = getY() + speed;
        if (level() instanceof ServerLevel level) {
            clearPath(level, nextY, narrowTicksRemaining > 0 ? 0 : 1);
            if (narrowTicksRemaining > 0) {
                narrowTicksRemaining--;
            }

            if (nextY + getBbHeight() * 0.5 <= level.getMinY() - VoidBlackHoleSavedData.VOID_TRIGGER_DEPTH) {
                if (level.dimension() == Level.OVERWORLD) {
                    VoidBlackHoleSavedData.get(level.getServer()).absorbBlackHole(level.getServer());
                }
                discard();
                return;
            }
        }

        setPos(getX(), nextY, getZ());
        setDeltaMovement(0.0, speed * 0.99 - getGravity(), 0.0);
    }

    private void clearPath(ServerLevel level, double nextY, int horizontalReach) {
        // For a centered shot, the nine block centers of the expanded cross-section are within 1.5 blocks.
        int top = Math.min(level.getMaxY() + 1, Mth.ceil(getY() + getBbHeight())) - 1;
        int bottom = Math.max(level.getMinY(), Mth.floor(nextY));
        int x = blockPosition().getX();
        int z = blockPosition().getZ();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = top; y >= bottom; y--) {
            for (int dx = -horizontalReach; dx <= horizontalReach; dx++) {
                for (int dz = -horizontalReach; dz <= horizontalReach; dz++) {
                    pos.set(x + dx, y, z + dz);
                    if (!level.isLoaded(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) {
                        continue;
                    }
                    if (state.hasBlockEntity()) {
                        // Inventory contents would otherwise drop from the block's removal callback.
                        if (level.getBlockEntity(pos) instanceof Clearable clearable) clearable.clearContent();
                    }
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        CompoundTag tag = new CompoundTag();
        tag.putInt("NarrowTicksRemaining", narrowTicksRemaining);
        output.store(tag);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.keySet().contains("NarrowTicksRemaining")) {
            narrowTicksRemaining = Mth.clamp(input.getIntOr("NarrowTicksRemaining", 0), 0, NARROW_PATH_TICKS);
        } else if (input.keySet().contains("GraceTicksRemaining")) {
            // The previous countdown began at ten, so it still records the elapsed flight time.
            int elapsed = 10 - Mth.clamp(input.getIntOr("GraceTicksRemaining", 0), 0, 10);
            narrowTicksRemaining = Math.max(0, NARROW_PATH_TICKS - elapsed);
        }
    }
}
