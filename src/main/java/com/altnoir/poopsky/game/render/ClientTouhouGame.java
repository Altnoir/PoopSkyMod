package com.altnoir.poopsky.game.render;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.client.ClientGame;
import com.altnoir.poopsky.game.client.graphics.Sprite;
import com.altnoir.poopsky.game.model.TouhouGameState;
import com.altnoir.poopsky.init.PoKeyBoardInput;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;

public class ClientTouhouGame extends ClientGame {
    private static final ResourceLocation BOARD = PoopSky.loc("textures/games/background/touhou_background.png");
    private static final int GAME_OFFSET_X = 8;
    private static final float TICK_NANOS = 50_000_000.0F;
    private static final ResourceLocation PLAYER_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_player.png");
    private static final ResourceLocation PLAYER_BULLET_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_player_bullet.png");
    private static final ResourceLocation SPEED_POWERUP_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_player_speed.png");
    private static final ResourceLocation DOUBLE_POWERUP_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_player_double.png");
    private static final ResourceLocation DING_POWERUP_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_player_ding.png");
    private static final ResourceLocation BOSS_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_boss.png");
    private static final ResourceLocation BOSS_BULLET_TEXTURE = PoopSky.loc("textures/games/sprite/touhou_boss_bullet.png");

    private final TouhouGameState state = new TouhouGameState();
    private final Sprite player = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.PLAYER_SIZE, TouhouGameState.PLAYER_SIZE), PLAYER_TEXTURE);
    private final Sprite boss = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.BOSS_SIZE, TouhouGameState.BOSS_SIZE), BOSS_TEXTURE);
    private final Sprite bossBullet = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.BOSS_BULLET_SIZE, TouhouGameState.BOSS_BULLET_SIZE), BOSS_BULLET_TEXTURE);
    private final Sprite playerBullet = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.PLAYER_BULLET_SIZE, TouhouGameState.PLAYER_BULLET_SIZE), PLAYER_BULLET_TEXTURE);
    private final Sprite speedPowerUp = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.POWERUP_SIZE, TouhouGameState.POWERUP_SIZE), SPEED_POWERUP_TEXTURE);
    private final Sprite doublePowerUp = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.POWERUP_SIZE, TouhouGameState.POWERUP_SIZE), DOUBLE_POWERUP_TEXTURE);
    private final Sprite dingPowerUp = new Sprite(Vec2.ZERO, new Vec2(TouhouGameState.POWERUP_SIZE, TouhouGameState.POWERUP_SIZE), DING_POWERUP_TEXTURE);
    private long snapshotNanos;

    @Override
    public ResourceLocation getBackground() {
        return BOARD;
    }

    @Override
    public boolean showScore() {
        return false;
    }

    @Override
    public void applySnapshot(CompoundTag tag) {
        super.applySnapshot(tag);
        state.applySnapshot(tag);
        snapshotNanos = System.nanoTime();
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int posX, int posY) {
        float tickDelta = getStage() == GameStage.PLAYING
                ? Math.min((System.nanoTime() - snapshotNanos) / TICK_NANOS, 1.0F)
                : 0.0F;
        for (TouhouGameState.Bullet bullet : state.getEnemyBullets()) {
            bossBullet.setPos(GAME_OFFSET_X + bullet.x + bullet.vx * tickDelta, bullet.y + bullet.vy * tickDelta);
            bossBullet.render(graphics, posX, posY);
        }

        for (TouhouGameState.Bullet bullet : state.getPlayerBullets()) {
            playerBullet.setPos(GAME_OFFSET_X + bullet.x + bullet.vx * tickDelta, bullet.y + bullet.vy * tickDelta);
            playerBullet.render(graphics, posX, posY);
        }

        for (TouhouGameState.PowerUp powerUp : state.getPowerUps()) {
            Sprite powerUpSprite = switch (powerUp.type()) {
                case SPEED -> speedPowerUp;
                case DOUBLE -> doublePowerUp;
                case DING -> dingPowerUp;
            };
            powerUpSprite.setPos(GAME_OFFSET_X + powerUp.x() + powerUp.vx() * tickDelta,
                    powerUp.y() + powerUp.vy() * tickDelta);
            powerUpSprite.render(graphics, posX, posY);
        }

        player.setPos(GAME_OFFSET_X + state.getPlayerX(), state.getPlayerY());
        player.render(graphics, posX, posY);

        if (getStage() == GameStage.PLAYING && state.getBossSpawnTimer() == 0) {
            for (TouhouGameState.ActiveBoss activeBoss : state.getBosses()) {
                float scale = state.getBossScale() * state.getBossHitScale(activeBoss);
                float scaledSize = TouhouGameState.BOSS_SIZE * scale;
                float offset = (TouhouGameState.BOSS_SIZE - scaledSize) / 2.0F;

                boss.setPos(GAME_OFFSET_X + activeBoss.x + offset, activeBoss.y + offset);
                boss.renderScaled(graphics, posX, posY, scale);
            }
        }

        renderInfo(graphics, posX, posY);
    }

    private void renderInfo(GuiGraphics graphics, int posX, int posY) {
        int center = posX + 188;
        int scoreCenter = posX + 179;
        label(graphics, Component.translatable("gui.gamingconsole.score"), scoreCenter, posY + 8, 36, 0x61412B);
        label(graphics, Component.literal(String.valueOf(state.getScore())), scoreCenter, posY + 19, 36, 0x964315);
        label(graphics, Component.translatable("gui.gamingconsole.touhou.wave"), center, posY + 37, 54, 0x61412B);
        label(graphics, Component.literal(String.valueOf(state.getWave() + 1)), center, posY + 48, 54, 0x274B43);

        if (state.getBossSpawnTimer() > 0) {
            label(graphics, Component.translatable("gui.gamingconsole.touhou.next_boss"), center, posY + 66, 54, 0x61412B);
        } else {
            label(graphics, Component.translatable("gui.gamingconsole.touhou.boss_hp"), center, posY + 66, 54, 0x61412B);
            int maxHp = Math.max(1, state.getBossMaxHp());
            int hp = Math.clamp(state.getBossHp(), 0, maxHp);
            int left = center - 26;
            int right = left + Math.round(52.0F * hp / maxHp);
            graphics.fill(left, posY + 78, right, posY + 83, 0xFFC4432C);
            graphics.fill(left, posY + 78, right, posY + 79, 0xFFFF9752);
        }

        Component keyName1 = PoKeyBoardInput.ARCADE_BUTTON1.getTranslatedKeyMessage();
        Component keyName2 = PoKeyBoardInput.ARCADE_BUTTON2.getTranslatedKeyMessage();
        label(graphics, Component.translatable("gui.gamingconsole.touhou.shoot", keyName1), center, posY + 94, 56, 0x61412B);
        label(graphics, Component.translatable("gui.gamingconsole.touhou.slow", keyName2), center, posY + 105, 56, 0x61412B);

        if (state.hasDing()) {
            label(graphics, Component.translatable("gui.gamingconsole.touhou.ding"), center, posY + 118, 58, 0x964315);
        } else if (state.hasSpeedBoost()) {
            label(graphics, Component.translatable("gui.gamingconsole.touhou.speed_up"), center, posY + 118, 58, 0x265526);
        }
        if (state.hasDoubleShot()) {
            label(graphics, Component.translatable("gui.gamingconsole.touhou.double_shot"), center, posY + 128, 58, 0x22516F);
        }
    }

    @Override
    public boolean requiresPerFrameRender() {
        return getStage() == GameStage.PLAYING;
    }
}
