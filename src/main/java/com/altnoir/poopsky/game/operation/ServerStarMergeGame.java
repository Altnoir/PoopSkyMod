package com.altnoir.poopsky.game.operation;

import com.altnoir.poopsky.game.Button;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.ServerGame;
import com.altnoir.poopsky.game.model.StarMergeGameState;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.nbt.CompoundTag;

public final class ServerStarMergeGame extends ServerGame {
    private final StarMergeGameState state = new StarMergeGameState();

    @Override
    protected void prepareState() {
        state.reset(random);
    }

    @Override
    public int getRewardScore() {
        return score / StarMergeGameState.POINTS_PER_TOKEN;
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

        int gained = state.move(button, random);
        if (gained < 0) return;
        score += gained;
        markSnapshotDirty();
        if (state.hasGoal()) {
            stage = GameStage.WON;
            playSound(PoSoundEvents.NEW_BEST.get(), 1.3F, 1.0F);
        } else if (!state.canMove()) {
            stage = GameStage.DIED;
            playSound(PoSoundEvents.GAME_OVER.get(), 0.9F, 1.0F);
        } else if (gained > 0) {
            int octave = 31 - Integer.numberOfLeadingZeros(gained);
            float pitch = 0.9F + 0.1F * octave;
            playSound(PoSoundEvents.POINT.get(), pitch, 0.55F);
        } else {
            playSound(PoSoundEvents.BLOCK_ARCADE_CLICK.get(), 1.4F, 0.3F);
        }
    }

    @Override
    public CompoundTag writeSnapshot() {
        CompoundTag tag = super.writeSnapshot();
        state.writeSnapshot(tag);
        return tag;
    }
}
