package com.altnoir.poopsky.game;

import net.minecraft.nbt.CompoundTag;

public abstract class Game {
    public static final int WIDTH = 224;
    public static final int HEIGHT = 160;

    protected GameStage stage = GameStage.START;
    protected int score;
    protected int ticks = 1;

    public GameStage getStage() {
        return stage;
    }

    public int getScore() {
        return score;
    }

    public int getTicks() {
        return ticks;
    }

    protected final boolean isPromptRaised() {
        return ticks % 40 > 20;
    }

    public void prepare() {
        score = 0;
        stage = GameStage.START;
        ticks = 1;
    }

    public void start() {
        stage = GameStage.PLAYING;
        ticks = 1;
    }

    public CompoundTag writeSnapshot() {
        CompoundTag tag = new CompoundTag();
        tag.putString("stage", stage.name());
        tag.putInt("score", score);
        tag.putInt("ticks", ticks);
        return tag;
    }

    public void applySnapshot(CompoundTag tag) {
        if (tag == null) {
            return;
        }
        String stageName = tag.getStringOr("stage", "");
        if (stageName.isEmpty()) {
            return;
        }
        stage = GameStage.valueOf(stageName);
        score = tag.getIntOr("score", 0);
        ticks = tag.getIntOr("ticks", 1);
    }
}
