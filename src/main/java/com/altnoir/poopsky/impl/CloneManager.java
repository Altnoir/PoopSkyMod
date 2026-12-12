package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.altnoir.poopsky.impl.network.TransferViewPayload;
import com.altnoir.poopsky.impl.network.TransferViewPayload.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.LinkedHashSet;
import java.util.UUID;

public final class CloneManager {
    private static final String PENDING = "poopsky:clone_order";

    public static void prepare(ServerPlayer player) {
        player.getPersistentData().remove(PENDING);
        Target target = find(player, Long.MAX_VALUE);
        if (target == null) return;
        // Persist the cutoff on the dying player so a delayed request cannot use a clone grown after death.
        player.getPersistentData().putLong(PENDING, target.entry.order());
        PacketDistributor.sendToPlayer(player, new TransferViewPayload(Phase.DEATH,
                BlockPos.containing(target.transition.pos()), target.transition.newLevel() != player.level()));
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.IMMEDIATE_RESPAWN, 1));
    }

    public static Target claim(ServerPlayer player) {
        long order = player.getPersistentData().getLong(PENDING);
        if (order <= 0) return null;
        player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.IMMEDIATE_RESPAWN,
                player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN) ? 1 : 0));
        player.getPersistentData().remove(PENDING);
        Target target = find(player, order);
        if (target == null) finishView(player, false);
        return target;
    }

    private static void finishView(ServerPlayer player, boolean restored) {
        PacketDistributor.sendToPlayer(player, new TransferViewPayload(
                restored ? Phase.LAND : Phase.CANCEL, player.blockPosition(), false));
    }

    private static Target find(ServerPlayer player, long limit) {
        var server = player.serverLevel().getServer();
        if (player.isSpectator() || (server.isHardcore() && !Config.CLONE_HARDCORE.get())) return null;
        return find(player, limit, null);
    }

    static Target find(ServerPlayer player, long limit, UUID selected) {
        var server = player.serverLevel().getServer();
        CloneSavedData data = CloneSavedData.get(server);
        for (var entry : data.candidates(player.getUUID(), limit)) {
            if (selected != null && !entry.id().equals(selected)) continue;
            if (!Config.CLONE_DIMENSIONS.get() && entry.dimension() != player.level().dimension()) continue;
            ServerLevel level = server.getLevel(entry.dimension());
            if (level == null) continue;
            BlockPos pos = entry.pos();
            if (!(level.getBlockEntity(pos) instanceof RegenerationChamberBlockEntity chamber)
                    || !entry.id().equals(chamber.cloneId()) || !entry.owner().equals(chamber.owner())) {
                data.remove(entry.id());
                continue;
            }
            var state = chamber.getBlockState();
            if (level.getBlockState(pos.above()) != state.setValue(RegenerationChamberBlock.HALF, DoubleBlockHalf.UPPER)) continue;
            Direction front = state.getValue(RegenerationChamberBlock.FACING);
            var exits = new LinkedHashSet<BlockPos>();
            for (Direction direction : new Direction[]{front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
                exits.add(pos.relative(direction));
            }
            BlockPos.withinManhattan(pos, 2, 0, 2).forEach(p -> exits.add(p.immutable()));
            for (BlockPos exit : exits) {
                if (pos.distSqr(exit) > 4 || !level.getWorldBorder().isWithinBounds(exit)) continue;
                var ground = level.getBlockState(exit.below());
                if (!ground.isFaceSturdy(level, exit.below(), Direction.UP) || ground.is(Blocks.MAGMA_BLOCK)
                        || ground.is(Blocks.CACTUS) || !ground.getFluidState().isEmpty()) continue;
                if (!level.isEmptyBlock(exit) || !level.isEmptyBlock(exit.above())) continue;
                Vec3 feet = Vec3.atBottomCenterOf(exit);
                if (!level.noCollision(player.getType().getDimensions().makeBoundingBox(feet))) continue;
                return new Target(entry, chamber, new DimensionTransition(level, feet, Vec3.ZERO, front.toYRot(), 0,
                        DimensionTransition.DO_NOTHING));
            }
        }
        return null;
    }

    static boolean swap(ServerPlayer player, RegenerationChamberBlockEntity source, UUID selected) {
        if (selected == null || source.isRemoved() || source.getLevel() != player.level()
                || !ChamberSelector.inside(player, source.getBlockPos())
                || source.owner() != null || player.isPassenger() || player.isSleeping()
                || player.containerMenu != player.inventoryMenu) return false;
        Target target = find(player, Long.MAX_VALUE, selected);
        if (target == null || target.chamber.body() == null) return false;
        ServerLevel origin = player.serverLevel();
        var originChunk = origin.getChunkAt(source.getBlockPos());
        var destination = target.transition;
        Vec3 feet = destination.pos();
        player.stopUsingItem();
        player.teleportTo(destination.newLevel(), feet.x, feet.y, feet.z, destination.yRot(), 0);
        // A mod can veto travel. Do not move any inventory until the actual transition has succeeded.
        if (player.serverLevel() != destination.newLevel() || player.position().distanceToSqr(feet) > 0.01) return false;
        if (source.isRemoved() || originChunk.getBlockEntity(source.getBlockPos()) != source || source.owner() != null
                || target.chamber.isRemoved() || !selected.equals(target.chamber.cloneId())) return false;
        source.store(player, StoredBody.take(player));
        target.chamber.wake(player, false);
        player.setDeltaMovement(Vec3.ZERO);
        player.serverLevel().sendParticles(ParticleTypes.FLASH, feet.x, feet.y + 1, feet.z, 1, 0, 0, 0, 0);
        return true;
    }

    public static boolean complete(ServerPlayer player, Target target) {
        ServerLevel level = player.serverLevel();
        if (target == null) return false;
        if (level != target.transition.newLevel() || player.position().distanceToSqr(target.transition.pos()) > 0.01
                || target.chamber.isRemoved() || !target.entry.id().equals(target.chamber.cloneId())) {
            finishView(player, false);
            return false;
        }
        target.chamber.wake(player, true);
        finishView(player, true);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1, player.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.BLOCKS, 1, 1);
        int left = CloneSavedData.get(level.getServer()).candidates(player.getUUID(), Long.MAX_VALUE).size();
        player.displayClientMessage(Component.translatable("message.poopsky.chamber.return", left), true);
        return true;
    }

    public interface Destination {
        void poopsky$setDestination(DimensionTransition transition);
    }

    public record Target(CloneSavedData.Entry entry, RegenerationChamberBlockEntity chamber, DimensionTransition transition) {}
}
