package com.altnoir.poopsky.impl;

public final class PenroseProgress {
    public static final int MEMBRANES = 8;
    public static final int MAX_STAGE = 1 + MEMBRANES + 1;
    private static final int FRAME_COST = 65_536;
    private static final int MEMBRANE_COST = 819_200;
    private static final int DOUBLE_RING_COST = 1_769_472;
    public static final int MAX_MATERIALS = FRAME_COST + MEMBRANES * MEMBRANE_COST + DOUBLE_RING_COST;

    private PenroseProgress() {
    }

    public static int materialsForStage(int stage) {
        if (stage <= 0) {
            return 0;
        }
        return stage >= MAX_STAGE ? MAX_MATERIALS : FRAME_COST + (stage - 1) * MEMBRANE_COST;
    }

    public static int stageForMaterials(int materials) {
        for (int stage = MAX_STAGE; stage > 0; stage--) {
            if (materials >= materialsForStage(stage)) {
                return stage;
            }
        }
        return 0;
    }

    public static int powerForMaterials(int materials) {
        if (materials >= MAX_MATERIALS) {
            return Integer.MAX_VALUE;
        }
        return (int) (Math.max(0, materials) * 256L);
    }
}
