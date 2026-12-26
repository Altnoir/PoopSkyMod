package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.impl.network.TimeBellFreezePayload;
import com.altnoir.poopsky.init.PoEffects;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TimeBellItem extends Item {
    private static final int DELAY_TICKS = 20;
    private static final int FREEZE_TICKS = 160;
    private static final AttributeModifier FREEZE_SPEED = new AttributeModifier(
            PoopSky.loc("time_bell_freeze"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    private static final Map<UUID, SavedState> PLAYERS = new HashMap<>();
    private static volatile UUID owner;

    private record SavedState(boolean mayFly, boolean flying, boolean noGravity, Vec3 position) {}

    public static boolean isTimeBellFreeze() {
        return owner != null;
    }

    public TimeBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        player.startUsingItem(usedHand);
        player.level().playSound(null, player, PoSoundEvents.ITEM_TIME_BELL_OPEN.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity livingEntity, ItemStack stack, int remainingUseDuration) {
        if (!(livingEntity instanceof Player player)) return;
        if (level.isClientSide()) return;

        int usedTicks = this.getUseDuration(stack, livingEntity) - remainingUseDuration;
        if (usedTicks != DELAY_TICKS) return;

        MinecraftServer server = level.getServer();
        if (server == null) return;

        if (isTimeBellFreeze()) {
            executeUnfreeze(server, player);
        } else {
            if (server.tickRateManager().isFrozen()) return;
            executeFreeze(server, player);
        }

        player.getCooldowns().addCooldown(stack, FREEZE_TICKS + 1);
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeLeft) {
        if (!(livingEntity instanceof Player)) return false;

        int usedTicks = this.getUseDuration(stack, livingEntity) - timeLeft;

        if (usedTicks < DELAY_TICKS) {
            Minecraft.getInstance().getSoundManager().stop(PoSoundEvents.ITEM_TIME_BELL_OPEN.get().location(), SoundSource.PLAYERS);
        }
        return true;
    }

    private static void executeFreeze(MinecraftServer server, Player player) {
        owner = player.getUUID();
        server.tickRateManager().setFrozen(true);
        broadcastFreezeState(server, true);

        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            applyFreeze(sp);
        }

        if (!Config.unlimitedFreeze) {
            player.addEffect(new MobEffectInstance(PoEffects.MOMENT_OF_PTYME, FREEZE_TICKS, 0, false, false));
        }
        player.sendOverlayMessage(Component.translatable("message.poopsky.time_bell.frozen"));
    }

    private static void applyFreeze(ServerPlayer player) {
        var abilities = player.getAbilities();
        boolean caster = player.getUUID().equals(owner);
        PLAYERS.put(player.getUUID(), new SavedState(abilities.pack().mayFly(), abilities.flying, player.isNoGravity(), player.position()));
        setFlight(abilities, caster, caster);
        if (!caster) {
            player.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(FREEZE_SPEED);
            player.setNoGravity(true);
            player.setDeltaMovement(0, 0, 0);
        }
        player.onUpdateAbilities();
    }

    private static void setFlight(Abilities abilities, boolean mayFly, boolean flying) {
        var current = abilities.pack();
        abilities.apply(new Abilities.Packed(current.invulnerable(), flying, mayFly, current.instabuild(),
                current.mayBuild(), current.flyingSpeed(), current.walkingSpeed()));
    }

    private static void restore(ServerPlayer player) {
        SavedState saved = PLAYERS.remove(player.getUUID());
        if (saved == null) return;
        setFlight(player.getAbilities(), saved.mayFly(), saved.flying());
        player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(FREEZE_SPEED.id());
        player.setNoGravity(saved.noGravity());
        player.onUpdateAbilities();
    }

    public static void onLogin(ServerPlayer player) {
        if (owner == null) return;
        applyFreeze(player);
        PacketDistributor.sendToPlayer(player, new TimeBellFreezePayload(true));
    }

    public static void onLogout(ServerPlayer player) {
        if (player.getUUID().equals(owner)) {
            player.removeEffect(PoEffects.MOMENT_OF_PTYME);
            restore(player);
            executeUnfreeze(player.level().getServer(), player);
        } else {
            restore(player);
        }
    }

    private static void executeUnfreeze(MinecraftServer server, Player player) {
        ServerPlayer caster = server.getPlayerList().getPlayer(owner);
        owner = null;
        if (caster != null) caster.removeEffect(PoEffects.MOMENT_OF_PTYME);
        server.tickRateManager().setFrozen(false);
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            restore(sp);
        }
        PLAYERS.clear();

        broadcastFreezeState(server, false);
        player.level().playSound(null, player, PoSoundEvents.ITEM_TIME_BELL_CLOSE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        player.sendOverlayMessage(Component.translatable("message.poopsky.time_bell.unfrozen"));
    }

    public static void unfreeze(MinecraftServer server, Player player) {
        if (player.getUUID().equals(owner)) executeUnfreeze(server, player);
    }

    public static void freezeTick(MinecraftServer server) {
        if (owner == null) return;
        ServerPlayer caster = server.getPlayerList().getPlayer(owner);
        if (caster != null && (!server.tickRateManager().isFrozen() || !caster.isAlive()
                || (!Config.unlimitedFreeze && !caster.hasEffect(PoEffects.MOMENT_OF_PTYME)))) {
            executeUnfreeze(server, caster);
            return;
        }
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            SavedState saved = PLAYERS.get(sp.getUUID());
            if (saved != null && !sp.getUUID().equals(owner)) {
                Vec3 pos = saved.position();
                if (!sp.position().equals(pos)) sp.teleportTo(pos.x, pos.y, pos.z);
                sp.setDeltaMovement(0, 0, 0);
                sp.setNoGravity(true);
                sp.resetFallDistance();
            }
        }
    }

    private static void broadcastFreezeState(MinecraftServer server, boolean frozen) {
        for (ServerPlayer serverPlayer : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(serverPlayer, new TimeBellFreezePayload(frozen));
        }
    }
}
