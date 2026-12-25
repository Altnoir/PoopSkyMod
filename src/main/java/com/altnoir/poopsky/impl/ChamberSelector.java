package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.Config;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.content.block.p.RegenerationChamberBlock;
import com.altnoir.poopsky.impl.network.ChamberViewPayload;
import com.altnoir.poopsky.impl.network.TransferViewPayload;
import com.altnoir.poopsky.impl.network.TransferViewPayload.Phase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.UUID;

public final class ChamberSelector {
    public static final double HEIGHT = 1.47;
    public static final double ARROW = 0.143;
    public static final int SLIDE_TICKS = 8;
    private UUID viewer;
    private UUID selected;
    private long transferAt;
    private long nextClick;
    private CompoundTag previous;

    public static boolean inside(Player player, BlockPos lower) {
        return player.isAlive() && !player.isSpectator() && player.blockPosition().equals(lower);
    }

    private static void cancel(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new TransferViewPayload(Phase.CANCEL, player.blockPosition(), false));
    }

    public void reset() {
        viewer = selected = null;
        previous = null;
        transferAt = 0;
        nextClick = 0;
    }

    public void tick(RegenerationChamberBlockEntity chamber, ServerLevel level) {
        if (viewer == null) return;
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(viewer);
        if (player == null || player.level() != level || !inside(player, chamber.getBlockPos()) || chamber.owner() != null) {
            if (transferAt != 0 && player != null) cancel(player);
            reset();
        } else if (transferAt != 0) {
            if (level.getGameTime() < transferAt) return;
            UUID target = selected;
            // Storing the old body resets this selector. End the pending action before entering swap.
            transferAt = 0;
            if (CloneManager.swap(player, chamber, target)) {
                PacketDistributor.sendToPlayer(player, new TransferViewPayload(Phase.LAND, player.blockPosition(), false));
            } else {
                cancel(player);
                player.displayClientMessage(Component.translatable("message.poopsky.chamber.unavailable"), true);
            }
            reset();
        } else if (level.getGameTime() % 20 == 0) {
            show(chamber, player, 0, false);
        }
    }

    public void removed(ServerLevel level) {
        if (transferAt != 0 && viewer != null) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(viewer);
            if (player != null) cancel(player);
        }
        reset();
    }

    public void click(RegenerationChamberBlockEntity chamber, ServerPlayer player, Vec3 hit) {
        BlockPos pos = chamber.getBlockPos();
        Direction front = chamber.getBlockState().getValue(RegenerationChamberBlock.FACING);
        Vec3 origin = Vec3.atBottomCenterOf(pos);
        Vec3 relative = hit.subtract(origin);
        Vec3 axis = Vec3.atLowerCornerOf(front.getNormal());
        if (!inside(player, pos) || player.level() != chamber.getLevel() || chamber.owner() != null
                || player.getLookAngle().dot(axis) < 0.25 || relative.dot(axis) < 0.36) return;
        long time = player.level().getGameTime();
        if (transferAt != 0) return;
        if (!player.getUUID().equals(viewer)) {
            reset();
            viewer = player.getUUID();
            show(chamber, player, 0, true);
            nextClick = time + SLIDE_TICKS;
            return;
        }
        if (time < nextClick || selected == null) return;
        double x = relative.dot(Vec3.atLowerCornerOf(front.getClockWise().getNormal()));
        double y = Math.abs(relative.y - HEIGHT);
        if (Math.abs(Math.abs(x) - ARROW) < 0.052 && y < 0.064) {
            show(chamber, player, x < 0 ? -1 : 1, true);
        } else if (Math.abs(x) < 0.088 && y < 0.19) {
            var target = CloneManager.find(player, Long.MAX_VALUE, selected);
            if (target == null) {
                player.displayClientMessage(Component.translatable("message.poopsky.chamber.unavailable"), true);
                show(chamber, player, 0, true);
            } else {
                transferAt = time + TransferViewPayload.TRANSFER_TICK;
                PacketDistributor.sendToPlayer(player, new TransferViewPayload(Phase.LIFT,
                        BlockPos.containing(target.transition().pos()), target.transition().newLevel() != player.level()));
            }
        }
        nextClick = time + SLIDE_TICKS;
    }

    private void show(RegenerationChamberBlockEntity chamber, ServerPlayer player, int step, boolean force) {
        ServerLevel level = player.serverLevel();
        List<CloneSavedData.Entry> choices = CloneSavedData.get(level.getServer())
                .candidates(player.getUUID(), Long.MAX_VALUE).stream()
                .filter(entry -> Config.CLONE_DIMENSIONS.get() || entry.dimension() == level.dimension())
                .filter(entry -> level.getServer().getLevel(entry.dimension()) != null)
                .toList();
        if (choices.isEmpty()) {
            if (force) player.displayClientMessage(Component.translatable("message.poopsky.chamber.empty"), true);
            PacketDistributor.sendToPlayer(player, new ChamberViewPayload(chamber.getBlockPos(), new CompoundTag()));
            reset();
            return;
        }
        int index = 0;
        for (int i = 0; i < choices.size(); i++) {
            if (choices.get(i).id().equals(selected)) index = i;
        }
        int count = choices.size();
        if (count == 1) step = 0;
        index = Math.floorMod(index + step, count);
        selected = choices.get(index).id();
        CompoundTag view = new CompoundTag();
        // Only load the visible neighbours. The server retains the selected UUID between clicks.
        for (int offset = count > 2 ? -1 : 0; offset <= (count > 1 ? 1 : 0); offset++) {
            var entry = choices.get(Math.floorMod(index + offset, count));
            ServerLevel world = level.getServer().getLevel(entry.dimension());
            if (world.getBlockEntity(entry.pos()) instanceof RegenerationChamberBlockEntity other
                    && entry.id().equals(other.cloneId()) && entry.owner().equals(other.owner())) {
                view.put(Integer.toString(offset), other.getUpdateTag(world.registryAccess()));
            } else {
                CloneSavedData.get(level.getServer()).remove(entry.id());
            }
        }
        if (!force && view.equals(previous)) return;
        previous = view.copy();
        view.putInt("Step", step);
        PacketDistributor.sendToPlayer(player, new ChamberViewPayload(chamber.getBlockPos(), view));
    }
}
