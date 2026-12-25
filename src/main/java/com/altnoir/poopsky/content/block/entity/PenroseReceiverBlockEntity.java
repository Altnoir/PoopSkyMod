package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.p.PenroseReceiverBlock;
import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PenroseReceiverBlockEntity extends BlockEntity implements IEnergyStorage {
    private @Nullable UUID structure;
    private boolean disabled;
    private long checkedTick = Long.MIN_VALUE;
    private boolean complete;
    private long outputTick = Long.MIN_VALUE;
    private long sentThisTick;
    private long sentLastTick;
    private final List<BlockCapabilityCache<IEnergyStorage, Direction>> outputs = new ArrayList<>();
    private int nextOutput;
    // Older machines have five open cells. Never claim blocks players placed there.
    private boolean openFrame;
    private Display display = new Display(false, false, 0, 0);

    public static void tick(Level level, BlockPos pos, BlockState state, PenroseReceiverBlockEntity receiver) {
        if (!(level instanceof ServerLevel server)) return;
        boolean operational = receiver.isOperational();
        if (operational) receiver.pushEnergy(server);
        if (Math.floorMod(server.getGameTime() + pos.asLong(), 5) == 0) {
            receiver.syncDisplay(server, operational);
        }
    }

    public PenroseReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.PENROSE_RECEIVER.get(), pos, state);
    }

    private boolean checkStructure(ServerLevel level) {
        BlockPos base = getBase();
        for (PenroseReceiverPart part : PenroseReceiverPart.PARTS) {
            if (openFrame && part.wasOpening()) continue;
            BlockPos pos = part.at(base);
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof PenroseReceiverBlockEntity member)
                    || member.part() != part || !structure.equals(member.structure)
                    || member.facing() != facing()) {
                return false;
            }
        }
        return true;
    }

    public void link(UUID structure) {
        this.structure = structure;
        disabled = false;
        checkedTick = Long.MIN_VALUE;
        setChanged();
    }

    public void unlink() {
        structure = null;
        disable();
        setChanged();
    }

    public void disable() {
        disabled = true;
    }

    public boolean isLinked() {
        return structure != null;
    }

    public @Nullable UUID getStructure() {
        return structure;
    }

    private PenroseReceiverPart part() {
        return getBlockState().getValue(PenroseReceiverBlock.PART);
    }

    public BlockPos getBase() {
        return part().baseFrom(worldPosition);
    }

    public @Nullable PenroseReceiverBlockEntity getController() {
        if (!isLinked() || isRemoved() || !(level instanceof ServerLevel server)) {
            return null;
        }
        if (part() == PenroseReceiverPart.C_MIDDLE) {
            return this;
        }
        BlockPos center = getBase().above();
        if (server.hasChunkAt(center) && server.getBlockEntity(center) instanceof PenroseReceiverBlockEntity core
                && core.part() == PenroseReceiverPart.C_MIDDLE && structure.equals(core.structure)) {
            return core;
        }
        return null;
    }

    public boolean isOperational() {
        if (disabled || isRemoved() || !isLinked() || !(level instanceof ServerLevel server)) {
            return false;
        }
        long tick = server.getGameTime();
        if (checkedTick != tick) {
            checkedTick = tick;
            complete = checkStructure(server);
        }
        return complete;
    }

    public Direction facing() {
        return getBlockState().getValue(PenroseReceiverBlock.FACING);
    }

    public boolean hasActiveBlackHole() {
        return level instanceof ServerLevel server && VoidBlackHoleSavedData.get(server.getServer()).isActive();
    }

    public int getPenrosePower() {
        return level instanceof ServerLevel server
                ? VoidBlackHoleSavedData.get(server.getServer()).getPenrosePower() : 0;
    }

    private void refreshTick() {
        if (level == null) {
            return;
        }
        long now = level.getGameTime();
        if (now != outputTick) {
            sentLastTick = outputTick == now - 1 ? sentThisTick : 0;
            sentThisTick = 0;
            outputTick = now;
        }
    }

    public long getPreviousOutput() {
        refreshTick();
        return sentLastTick;
    }

    private int available() {
        if (!isOperational()) {
            return 0;
        }
        refreshTick();
        int limit = getPenrosePower();
        return limit == Integer.MAX_VALUE ? limit : (int) Math.max(0, limit - sentThisTick);
    }

    public boolean canOutput(@Nullable Direction side) {
        return side != null && side != facing() && part().isOutsideFace(side);
    }

    private void collectOutputs(ServerLevel server) {
        BlockPos base = getBase();
        for (PenroseReceiverPart member : PenroseReceiverPart.PARTS) {
            if (openFrame && member.wasOpening()) continue;
            BlockPos pos = member.at(base);
            for (Direction side : Direction.values()) {
                if (side == facing() || !member.isOutsideFace(side)) continue;
                outputs.add(BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, server,
                        pos.relative(side), side.getOpposite(), () -> !isRemoved(), () -> {}));
            }
        }
    }

    public Display display() {
        return display;
    }

    private void pushEnergy(ServerLevel server) {
        int offer = available();
        if (offer == 0) return;
        if (outputs.isEmpty()) collectOutputs(server);
        // Resume after the port that exhausted the budget so a hungry neighbour cannot starve the others.
        for (int i = 0; i < outputs.size() && offer > 0; i++) {
            var port = outputs.get(nextOutput);
            nextOutput = (nextOutput + 1) % outputs.size();
            IEnergyStorage input = port.getCapability();
            if (input == null || !input.canReceive()) continue;
            int sent = 0;
            sentThisTick += offer;
            try {
                sent = Mth.clamp(input.receiveEnergy(offer, false), 0, offer);
            } finally {
                sentThisTick += (long) sent - offer;
            }
            offer = available();
        }
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        PenroseReceiverBlockEntity controller = getController();
        if (controller == null || maxExtract <= 0) {
            return 0;
        }
        int extracted = Math.min(maxExtract, controller.available());
        if (!simulate) {
            controller.sentThisTick += extracted;
        }
        return extracted;
    }

    @Override
    public int getEnergyStored() {
        PenroseReceiverBlockEntity controller = getController();
        return controller == null ? 0 : controller.available();
    }

    @Override
    public int getMaxEnergyStored() {
        PenroseReceiverBlockEntity controller = getController();
        return controller != null && controller.isOperational() ? controller.getPenrosePower() : 0;
    }

    @Override
    public boolean canExtract() {
        return getMaxEnergyStored() > 0;
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        return 0;
    }

    @Override
    public boolean canReceive() {
        return false;
    }

    private void syncDisplay(ServerLevel server, boolean operational) {
        VoidBlackHoleSavedData data = VoidBlackHoleSavedData.get(server.getServer());
        Display next = new Display(operational, data.isActive(), data.getDisplayedPenroseMaterials(), getPreviousOutput());
        if (!next.equals(display)) {
            display = next;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (part() == PenroseReceiverPart.C_MIDDLE) {
            tag.putBoolean("Complete", display.complete());
            tag.putBoolean("Active", display.active());
            tag.putInt("Materials", display.materials());
            tag.putLong("Output", display.output());
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (structure != null) {
            tag.putUUID("structure", structure);
            if (part() == PenroseReceiverPart.C_MIDDLE) tag.putBoolean("ClosedFrame", !openFrame);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Materials")) {
            display = new Display(tag.getBoolean("Complete"), tag.getBoolean("Active"),
                    tag.getInt("Materials"), tag.getLong("Output"));
            return;
        }
        openFrame = part() == PenroseReceiverPart.C_MIDDLE && tag.hasUUID("structure") && !tag.getBoolean("ClosedFrame");
        structure = tag.hasUUID("structure") ? tag.getUUID("structure") : null;
        checkedTick = Long.MIN_VALUE;
    }

    public record Display(boolean complete, boolean active, int materials, long output) {}
}
