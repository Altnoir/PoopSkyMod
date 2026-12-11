package com.altnoir.poopsky.impl;

public final class PenroseProgress {
    public static final int MAX_STAGE = 8;
    private static final int FIRST_STAGE_MATERIALS = 512;
    private static final int STAGE_SHIFT = 2;
    public static final int MAX_MATERIALS = FIRST_STAGE_MATERIALS << (STAGE_SHIFT * (MAX_STAGE - 1));

    private PenroseProgress() {
    }

    public static int materialsForStage(int stage) {
        return stage <= 0 ? 0 : FIRST_STAGE_MATERIALS << (STAGE_SHIFT * (Math.min(stage, MAX_STAGE) - 1));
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
