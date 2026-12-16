package com.altnoir.poopsky.game.operation;

import com.altnoir.poopsky.game.Button;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.ServerGame;
import com.altnoir.poopsky.game.model.PopSweepGameState;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.nbt.CompoundTag;

public final class ServerPopSweepGame extends ServerGame {
    private static final int WIN_REWARD = 10;
    private static final int REPEAT_DELAY = 6;
    private static final int REPEAT_INTERVAL = 2;
    private final PopSweepGameState state = new PopSweepGameState();
    private Button direction;
    private int repeatDelay;

    @Override
    protected void prepareState() {
        state.reset();
        direction = null;
    }

    @Override
    protected int gameTickDuration() {
        return 0;
    }

    @Override
    protected void buttonDown(Button button) {
        if (stage != GameStage.PLAYING) {
            super.buttonDown(button);
            return;
        }
        switch (button) {
            case UP, DOWN, LEFT, RIGHT -> {
                direction = button;
                repeatDelay = REPEAT_DELAY;
                if (state.move(button)) markSnapshotDirty();
            }
            case BUTTON1 -> reveal();
            case BUTTON2 -> {
                if (state.toggleFlag()) {
                    markSnapshotDirty();
                    playSound(PoSoundEvents.BLOCK_ARCADE_CLICK.get(), 1.5F, 0.45F);
                }
            }
        }
    }

    private void reveal() {
        switch (state.reveal(random)) {
            case UNCHANGED -> { return; }
            case OPENED -> playSound(PoSoundEvents.BLOCK_ARCADE_CLICK.get(), 0.9F, 0.4F);
            case LOST -> {
                stage = GameStage.DIED;
                playSound(PoSoundEvents.EXPLOSION.get(), 1.1F, 0.65F);
            }
            case WON -> {
                stage = GameStage.WON;
                score = WIN_REWARD;
                playSound(PoSoundEvents.NEW_BEST.get(), 1.3F, 1.0F);
            }
        }
        markSnapshotDirty();
    }

    @Override
    protected void extraTick() {
        if (stage != GameStage.PLAYING || direction == null || !isDown(direction)) return;
        if (--repeatDelay > 0) return;
        repeatDelay = REPEAT_INTERVAL;
        if (state.move(direction)) markSnapshotDirty();
    }

    @Override
    public CompoundTag writeSnapshot() {
        CompoundTag tag = super.writeSnapshot();
        state.writeSnapshot(tag);
        return tag;
    }
}
