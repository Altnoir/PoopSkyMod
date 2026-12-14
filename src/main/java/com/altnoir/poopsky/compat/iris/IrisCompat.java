package com.altnoir.poopsky.compat.iris;

import com.altnoir.poopsky.PoopSky;

import java.util.function.BooleanSupplier;

public final class IrisCompat {
    private static final BooleanSupplier SHADERS_ACTIVE = findShaderQuery();

    private IrisCompat() {
    }

    public static boolean isShaderPackInUse() {
        return SHADERS_ACTIVE.getAsBoolean();
    }

    // Iris is optional. Its active pack can change without restarting the client.
    private static BooleanSupplier findShaderQuery() {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            var query = api.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) query.invoke(iris);
                } catch (ReflectiveOperationException | LinkageError ignored) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException | LinkageError e) {
            PoopSky.LOGGER.warn("Unable to query Iris, disabling black hole lensing", e);
            return () -> true;
        }
    }
}
