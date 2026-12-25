package com.altnoir.poopsky.compat.sable;

import com.altnoir.poopsky.impl.PoTags;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

public final class SableCompat {
    private static final SableCompanion API = SableCompanion.INSTANCE;

    private SableCompat() {}

    @Nullable
    public static Vec3 logThrust(Level level, Vec3 center) {
        return API.runIncludingSubLevels(level, center, false, null, (structure, pos) -> {
            if (structure == null || !level.hasChunkAt(pos)) return null;
            var state = level.getBlockState(pos);
            if (!state.is(PoTags.Blocks.EMPTY_LOGS) || !state.hasProperty(DirectionalBlock.FACING)) return null;

            // Sable already transfers the carrier's velocity when spawning an entity.
            var local = Vec3.atLowerCornerOf(state.getValue(DirectionalBlock.FACING).getNormal());
            return structure.logicalPose().transformNormal(local).normalize();
        });
    }

    public static void forEachBlastCenter(ServerLevel level, Vec3 center, int radius,
                                          BiConsumer<BlockPos, Predicate<BlockPos>> scan) {
        var bounds = new BoundingBox3d(center, center).expand(radius + 1);
        for (var structure : API.getAllIntersecting(level, bounds)) {
            var local = structure.logicalPose().transformPositionInverse(center);
            // A scan near a plot boundary must not spill into an unrelated structure.
            scan.accept(BlockPos.containing(local), pos -> level.hasChunkAt(pos)
                    && API.getContaining(level, pos) == structure);
        }
    }
}
