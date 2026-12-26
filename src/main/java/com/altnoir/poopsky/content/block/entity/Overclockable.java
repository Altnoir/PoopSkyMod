package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.init.PoBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public interface Overclockable {
    OverclockState getOverclockState();

    default int updateOverclock(Level level, BlockPos pos) {
        return getOverclockState().tick(level, pos);
    }

    final class OverclockState {
        private static final int MAX_COUNT = 26;

        private int count;
        private int multiplier = 1;
        private boolean initialized;

        public int tick(Level level, BlockPos pos) {
            if (level.isClientSide()) return 1;
            if (!initialized) recount(level, pos);
            return multiplier;
        }

        public void refresh(Level level, BlockPos pos) {
            if (!initialized || level.isClientSide()) return;
            recount(level, pos);
        }

        public void adjust(int delta) {
            if (!initialized) return;
            count = Mth.clamp(count + delta, 0, MAX_COUNT);
            multiplier = 1 << count;
        }

        private void recount(Level level, BlockPos pos) {
            if (!(level instanceof ServerLevel serverLevel)) return;
            int found = 0;
            for (int i = 0; i < 27; i++) {
                BlockPos target = pos.offset(i / 9 - 1, i / 3 % 3 - 1, i % 3 - 1);
                if (target.equals(pos)) continue;
                LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(target.getX() >> 4, target.getZ() >> 4);
                if (chunk != null && chunk.getBlockState(target).is(PoBlocks.OVERCLOCK_UNIT.get())) {
                    found++;
                }
            }
            count = found;
            multiplier = 1 << count;
            initialized = true;
        }
    }
}
