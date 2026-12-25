package com.altnoir.poopsky.compat.sable;

import com.altnoir.poopsky.impl.PoTags;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;

public final class SableCompat {
    private static final String PACKAGE = "dev.ryanhcode.sable.companion.";
    private static final Bridge BRIDGE = load();

    private SableCompat() {
    }

    @Nullable
    public static Vec3 logThrust(Level level, Vec3 center) {
        var bridge = BRIDGE;
        if (bridge == null) return null;
        BiFunction<Object, BlockPos, Vec3> thrust = (structure, pos) -> {
            if (structure == null || !level.hasChunkAt(pos)) return null;
            var state = level.getBlockState(pos);
            if (!state.is(PoTags.Blocks.EMPTY_LOGS) || !state.hasProperty(DirectionalBlock.FACING)) return null;
            var local = state.getValue(DirectionalBlock.FACING).getUnitVec3();
            return ((Vec3) invoke(bridge.transformNormal, invoke(bridge.logicalPose, structure), local)).normalize();
        };
        return (Vec3) invoke(bridge.runIncludingSubLevels, bridge.api, level, center, false, null, thrust);
    }

    public static void forEachBlastCenter(ServerLevel level, Vec3 center, int radius,
                                          BiConsumer<BlockPos, Predicate<BlockPos>> scan) {
        var bridge = BRIDGE;
        if (bridge == null) return;
        double size = radius + 1;
        Object bounds;
        try {
            bounds = bridge.bounds.newInstance(center.x - size, center.y - size, center.z - size,
                    center.x + size, center.y + size, center.z + size);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unable to create Sable bounds", exception);
        }
        for (var structure : (Iterable<?>) invoke(bridge.getAllIntersecting, bridge.api, level, bounds)) {
            var local = (Vec3) invoke(bridge.transformPositionInverse, invoke(bridge.logicalPose, structure), center);
            scan.accept(BlockPos.containing(local), pos -> level.hasChunkAt(pos)
                    && invoke(bridge.getContaining, bridge.api, level, pos) == structure);
        }
    }

    // Resolve Companion's optional API only when both Sable mods are loaded.
    private static @Nullable Bridge load() {
        try {
            var companion = Class.forName(PACKAGE + "SableCompanion");
            var subLevel = Class.forName(PACKAGE + "SubLevelAccess");
            var pose = Class.forName(PACKAGE + "math.Pose3dc");
            var bounds = Class.forName(PACKAGE + "math.BoundingBox3d");
            var boundsView = Class.forName(PACKAGE + "math.BoundingBox3dc");
            return new Bridge(companion.getField("INSTANCE").get(null),
                    companion.getMethod("runIncludingSubLevels", Level.class, Vec3.class, boolean.class, subLevel, BiFunction.class),
                    companion.getMethod("getAllIntersecting", Level.class, boundsView),
                    companion.getMethod("getContaining", Level.class, Vec3i.class),
                    subLevel.getMethod("logicalPose"),
                    pose.getMethod("transformNormal", Vec3.class),
                    pose.getMethod("transformPositionInverse", Vec3.class),
                    bounds.getConstructor(double.class, double.class, double.class, double.class, double.class, double.class));
        } catch (ReflectiveOperationException | LinkageError exception) {
            LogUtils.getLogger().warn("Could not bind the installed Sable Companion API", exception);
            return null;
        }
    }

    private static Object invoke(Method method, Object receiver, Object... arguments) {
        try {
            return method.invoke(receiver, arguments);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Sable Companion call failed: " + method.getName(), exception);
        }
    }

    private record Bridge(Object api, Method runIncludingSubLevels, Method getAllIntersecting,
                          Method getContaining, Method logicalPose, Method transformNormal,
                          Method transformPositionInverse, Constructor<?> bounds) {
    }
}
