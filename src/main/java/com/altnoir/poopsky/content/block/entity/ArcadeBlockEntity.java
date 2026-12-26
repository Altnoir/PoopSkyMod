package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.block.p.ArcadeBlock;
import com.altnoir.poopsky.content.item.p.GameDiskItem;
import com.altnoir.poopsky.data.ArcadeLootGen;
import com.altnoir.poopsky.game.Button;
import com.altnoir.poopsky.game.GameStage;
import com.altnoir.poopsky.game.ServerGame;
import com.altnoir.poopsky.game.operation.ServerTouhouGame;
import com.altnoir.poopsky.impl.network.ArcadeGameSnapshotPacket;
import com.altnoir.poopsky.impl.util.DispenseUtil;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoItems;
import com.altnoir.poopsky.init.PoSoundEvents;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

public class ArcadeBlockEntity extends BlockEntity {
    private static final Gson GSON = new Gson();
    public static final int MAX_REWARD_COUNT = 99;
    private static final int DEBUG_CHECK_INTERVAL = 20;
    private static final AtomicLong CARTRIDGE_SESSIONS = new AtomicLong();

    private final PoItemStorage inventory = new PoItemStorage(1) {
        @Override
        protected void onContentsChanged(int slot, ItemStack previous) {
            if (level != null && !level.isClientSide()) {
                refreshSession();
                updateGameState();
                markStatusChanged();
            }
        }
    };
    private final Map<UUID, Map<String, Integer>> bestScores = new HashMap<>();
    private int rewardCount;
    private ServerGame game;
    private long cartridgeSession;
    private long lastSentCartridgeSession;
    @Nullable
    private CompoundTag clientSnapshot;
    private UUID activePlayer;
    private boolean scoreSettled;
    private boolean serverInitialized;
    private boolean debugMode;
    private int debugCheckCooldown;

    public ArcadeBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.ARCADE_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean hasCartridge() {
        return !getCartridge().isEmpty();
    }

    public ItemStack getCartridge() {
        return inventory.getStackInSlot(0);
    }

    public long getCartridgeSession() {
        return cartridgeSession;
    }

    @Nullable
    public CompoundTag getClientSnapshot() {
        return clientSnapshot;
    }

    public boolean acceptClientSnapshot(long session, CompoundTag snapshot) {
        if (session == 0 || session != cartridgeSession || snapshot.isEmpty()) {
            return false;
        }
        clientSnapshot = snapshot;
        return true;
    }

    public boolean insertCartridge(ItemStack stack) {
        if (hasCartridge() || stack.isEmpty() || !(stack.getItem() instanceof GameDiskItem)) {
            return false;
        }

        ItemStack cartridge = stack.copy();
        cartridge.setCount(1);
        inventory.setStackInSlot(0, cartridge);
        return true;
    }

    public ItemStack ejectCartridge() {
        ItemStack cartridge = getCartridge();
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        return cartridge;
    }

    public void updateGameState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean game = hasCartridge();
        updateGameStateAt(getBlockPos(), game);
        updateGameStateAt(getBlockPos().above(), game);
    }

    private void updateGameStateAt(BlockPos pos, boolean game) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ArcadeBlock && state.getValue(ArcadeBlock.GAME) != game) {
            level.setBlock(pos, state.setValue(ArcadeBlock.GAME, game), 3);
        }
    }

    public void handleInput(ServerPlayer player, Button button, boolean pressed) {
        if (game == null) {
            refreshSession();
            if (game == null) {
                return;
            }
            markStatusChanged();
        }
        if (canControl(player)) {
            return;
        }
        if (game.isResultInputLocked()) {
            return;
        }
        if (activePlayer == null || game.getStage() == GameStage.START) {
            beginControl(player.getUUID());
        }
        if (game.getStage() == GameStage.START && rewardCount >= MAX_REWARD_COUNT) {
            if (pressed) {
                player.sendOverlayMessage(Component.translatable("message.poopsky.arcade.reward_full"));
            }
            return;
        }
        if (!scoreSettled && (game.getStage() == GameStage.DIED || game.getStage() == GameStage.WON)) {
            settleActiveGame();
        }
        game.setButton(button, pressed);
        if (game.getStage() == GameStage.START) {
            resetSessionState();
        }
        sendGameSnapshotIfDirty();
    }

    public void resetGame(ServerPlayer player) {
        if (game != null) {
            if (canControl(player)) {
                return;
            }
            if (game.isResultInputLocked()) {
                return;
            }
            if (!scoreSettled) {
                settleActiveGame();
            }
            game.prepare();
            resetSessionState();
            sendGameSnapshotIfDirty();
        }
    }

    public void startControl(ServerPlayer player) {
        if (!hasCartridge() || canControl(player)) {
            return;
        }
        beginControl(player.getUUID());
        if (level != null) {
            level.playSound(null, getBlockPos(), PoSoundEvents.BLOCK_ARCADE_CLICK.get(), SoundSource.BLOCKS, 0.5F, 0.6F);
        }
    }

    public void stopControl(ServerPlayer player) {
        if (activePlayer == null || !activePlayer.equals(player.getUUID())) {
            return;
        }
        endControl();
        if (level != null) {
            level.playSound(null, getBlockPos(), PoSoundEvents.BLOCK_ARCADE_CLICK.get(), SoundSource.BLOCKS, 0.5F, 0.5F);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcadeBlockEntity arcade) {
        arcade.serverTickInternal();
    }

    private void serverTickInternal() {
        if (level instanceof ServerLevel serverLevel && activePlayer != null) {
            ServerPlayer controlling = serverLevel.getServer().getPlayerList().getPlayer(activePlayer);
            if (controlling != null) {
                controlling.setDeltaMovement(Vec3.ZERO);
            }
        }
        if (game == null) {
            return;
        }

        if (game instanceof ServerTouhouGame touhouGame && level instanceof ServerLevel serverLevel) {
            if (activePlayer != null && --debugCheckCooldown <= 0) {
                debugCheckCooldown = DEBUG_CHECK_INTERVAL;
                debugMode = hasDebugFrame(serverLevel);
            }
            touhouGame.setDebugMode(activePlayer != null && debugMode);
        }

        game.tick();
        if (!scoreSettled && (game.getStage() == GameStage.DIED || game.getStage() == GameStage.WON)) {
            settleActiveGame();
        }
        sendGameSnapshotIfDirty();
    }

    private boolean hasDebugFrame(ServerLevel serverLevel) {
        Direction back = getBlockState().getValue(ArcadeBlock.FACING).getOpposite();
        BlockPos framePos = getBlockPos().relative(back);
        return !serverLevel.getEntitiesOfClass(
                GlowItemFrame.class,
                new AABB(framePos),
                frame -> frame.getPos().equals(framePos)
                        && frame.getDirection() == back
                        && frame.getItem().is(PoItems.TIME_BELL.get())
        ).isEmpty();
    }

    private void refreshSession() {
        if (!(getCartridge().getItem() instanceof GameDiskItem disc)) {
            clearSession();
            return;
        }
        game = ServerGame.create(disc);
        cartridgeSession = CARTRIDGE_SESSIONS.incrementAndGet();
        resetSessionState();
        game.setSoundEmitter((event, pitch, volume) -> {
            if (level != null) {
                ServerPlayer player = level instanceof ServerLevel serverLevel && activePlayer != null
                        && serverLevel.getPlayerByUUID(activePlayer) instanceof ServerPlayer serverPlayer
                        ? serverPlayer
                        : null;
                level.playSound(player, getBlockPos().above(), event, SoundSource.BLOCKS, volume, pitch);
                if (player != null) {
                    BlockPos soundPos = getBlockPos().above();
                    player.connection.send(new ClientboundSoundPacket(
                            BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event),
                            SoundSource.BLOCKS,
                            soundPos.getX() + 0.5,
                            soundPos.getY() + 0.5,
                            soundPos.getZ() + 0.5,
                            volume,
                            pitch,
                            level.getRandom().nextLong()));
                }
            }
        });
        game.setItemEmitter(stack -> spawnRewards(List.of(stack.copy())));
    }

    private void beginControl(UUID player) {
        activePlayer = player;
        debugCheckCooldown = 0;
        if (game == null || game.getStage() != GameStage.DIED && game.getStage() != GameStage.WON) {
            scoreSettled = false;
        }
        markStatusChanged();
    }

    private void endControl() {
        activePlayer = null;
        markStatusChanged();
    }

    private void clearSession() {
        game = null;
        cartridgeSession = 0;
        activePlayer = null;
        resetSessionState();
    }

    private void resetSessionState() {
        scoreSettled = false;
    }

    private boolean canControl(ServerPlayer player) {
        if (activePlayer == null || activePlayer.equals(player.getUUID())) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel
                && serverLevel.getServer().getPlayerList().getPlayer(activePlayer) == null) {
            activePlayer = player.getUUID();
            markStatusChanged();
            return false;
        }
        return true;
    }

    public boolean isController(Player player) {
        if (activePlayer == null || activePlayer.equals(player.getUUID())) {
            return false;
        }
        return !(player instanceof ServerPlayer serverPlayer) || canControl(serverPlayer);
    }

    public boolean isControlling(Player player) {
        return activePlayer != null && activePlayer.equals(player.getUUID());
    }

    private void initializeServer() {
        if (level == null || level.isClientSide() || serverInitialized) {
            return;
        }
        serverInitialized = true;
        refreshSession();
        updateGameState();
        markStatusChanged();
    }

    private void settleActiveGame() {
        if (!(level instanceof ServerLevel serverLevel) || game == null) {
            return;
        }

        int currentScore = Math.max(0, game.getScore());
        rewardCount += Math.max(0, game.getRewardScore());

        if (activePlayer != null) {
            ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(activePlayer);
            if (player != null) {
                bestScores.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>())
                        .merge(game.getGameName(), currentScore, Math::max);
            }
        }

        scoreSettled = true;
        markStatusChanged();
    }

    public int getBestScore(UUID player, String game) {
        return bestScores.getOrDefault(player, Map.of()).getOrDefault(game, 0);
    }

    public int getRewardCount() {
        return rewardCount;
    }

    public boolean giveReward(ServerPlayer player) {
        if (!(level instanceof ServerLevel) || rewardCount <= 0 || isController(player)) {
            return false;
        }

        List<ItemStack> rewards = rollRewards();
        rewardCount--;
        markStatusChanged();
        spawnRewards(rewards);
        return true;
    }

    public void spillAllRewards() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (rewardCount <= 0) {
            level.playSound(null, getBlockPos(), PoSoundEvents.BLOCK_ARCADE_REWARD_FAIL.get(), SoundSource.BLOCKS, 1.0F, 1.2F);
            return;
        }

        while (rewardCount > 0) {
            List<ItemStack> rewards = rollRewards();
            rewardCount--;
            spawnRewardsSilent(rewards);
        }

        Direction facing = getBlockState().getValue(ArcadeBlock.FACING);
        level.playSound(null, getBlockPos(), PoSoundEvents.BLOCK_ARCADE_REWARD.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.levelEvent(2000, getBlockPos(), facing.get3DDataValue());
        markStatusChanged();
    }

    private List<ItemStack> rollRewards() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return List.of();
        }
        LootTable lootTable = serverLevel.getServer().reloadableRegistries()
                .getLootTable(ArcadeLootGen.lootTableKey(getBlockState().getBlock()));
        LootParams params = new LootParams.Builder(serverLevel).create(LootContextParamSets.EMPTY);
        return lootTable.getRandomItems(params).stream()
                .filter(stack -> !stack.isEmpty())
                .toList();
    }

    private void spawnRewards(List<ItemStack> rewards) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Direction facing = getBlockState().getValue(ArcadeBlock.FACING);
        for (ItemStack stack : rewards) {
            DispenseUtil.spawnItem(serverLevel, stack, 0.1, facing, getBlockPos(), PoSoundEvents.BLOCK_ARCADE_REWARD.get());
        }
    }

    private void spawnRewardsSilent(List<ItemStack> rewards) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Direction facing = getBlockState().getValue(ArcadeBlock.FACING);
        for (ItemStack stack : rewards) {
            Vec3 spawnPos = Vec3.atCenterOf(getBlockPos())
                    .add(facing.getStepX() * 0.7, 0.1 - 0.5, facing.getStepZ() * 0.7);
            ItemEntity itemEntity = new ItemEntity(serverLevel, spawnPos.x(), spawnPos.y(), spawnPos.z(), stack);
            itemEntity.setDeltaMovement(facing.getStepX() * 0.1, 0.1, facing.getStepZ() * 0.1);
            itemEntity.setDefaultPickUpDelay();
            serverLevel.addFreshEntity(itemEntity);
        }
    }

    private void markStatusChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    private void sendGameSnapshotIfDirty() {
        if (!(level instanceof ServerLevel serverLevel) || game == null || !game.consumeSnapshotDirty()) {
            return;
        }
        List<ServerPlayer> viewers = serverLevel.getChunkSource().chunkMap.getPlayers(ChunkPos.containing(getBlockPos()), false);
        if (viewers.isEmpty()) {
            return;
        }
        ArcadeGameSnapshotPacket snapshot = new ArcadeGameSnapshotPacket(getBlockPos(), cartridgeSession, game.writeSnapshot());
        ClientboundCustomPayloadPacket packet = new ClientboundCustomPayloadPacket(snapshot);
        for (ServerPlayer viewer : viewers) {
            viewer.connection.send(packet);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        initializeServer();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return createStatusTag(registries, true);
    }

    private CompoundTag createStatusTag(HolderLookup.Provider registries, boolean includeSnapshot) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (activePlayer != null) {
            tag.putString("active_player", activePlayer.toString());
        }
        tag.putLong("cartridge_session", cartridgeSession);
        if (includeSnapshot && game != null) {
            tag.put("game_snapshot", game.writeSnapshot());
        }
        return tag;
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        // The cartridge and its first frame must arrive together because a live snapshot can precede this update.
        boolean cartridgeChanged = lastSentCartridgeSession != cartridgeSession;
        lastSentCartridgeSession = cartridgeSession;
        return ClientboundBlockEntityDataPacket.create(this, (entity, registries) -> createStatusTag(registries, cartridgeChanged));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inventory.serialize(output.child("cartridge"));
        output.putInt("reward_count", rewardCount);
        if (activePlayer != null) output.putString("active_player", activePlayer.toString());
        var scores = output.child("best_scores");
        bestScores.forEach((id, games) -> {
            var values = scores.child(id.toString());
            games.forEach(values::putInt);
        });
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.child("cartridge").ifPresent(inventory::deserialize);
        rewardCount = input.getIntOr("reward_count", 0);
        bestScores.clear();
        activePlayer = input.getString("active_player").map(UUID::fromString).orElse(null);
        if (input.getLong("cartridge_session").isPresent()) {
            long session = input.getLongOr("cartridge_session", 0L);
            if (session != cartridgeSession) {
                cartridgeSession = session;
                clientSnapshot = null;
            }
            if (clientSnapshot == null) {
                clientSnapshot = input.read("game_snapshot", CompoundTag.CODEC).orElse(null);
            }
        }

        input.child("best_scores").ifPresent(scores -> {
            for (String playerId : scores.keySet()) {
                var playerScores = scores.childOrEmpty(playerId);
                Map<String, Integer> scoresByGame = new HashMap<>();
                for (String game : playerScores.keySet()) {
                    scoresByGame.put(game, playerScores.getIntOr(game, 0));
                }
                bestScores.put(UUID.fromString(playerId), scoresByGame);
            }
        });
        initializeServer();
    }
}
