package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.block.p.AnusBlock;
import com.altnoir.poopsky.impl.WormNetwork;
import com.altnoir.poopsky.impl.WormNetwork.Dispatch;
import com.altnoir.poopsky.impl.WormNetwork.Flow;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.impl.WormNetwork.Port;
import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

public final class AnusBlockEntity extends BlockEntity {
    public final List<Link> view = new ArrayList<>();
    private int cursor;

    public AnusBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.ANUS.get(), pos, state);
    }

    private static ItemStack items(ServerLevel level, Link link) {
        var source = level.getCapability(Capabilities.ItemHandler.BLOCK, link.from.machine(), link.from.face());
        var sink = level.getCapability(Capabilities.ItemHandler.BLOCK, link.to.machine(), link.to.face());
        if (source == null || sink == null || source == sink) return ItemStack.EMPTY;
        int slots = source.getSlots();
        for (int i = 0; i < Math.min(slots, 32); i++) {
            int slot = Math.floorMod(link.slot++, slots);
            int available = source.getStackInSlot(slot).getCount();
            if (available == 0) continue;
            ItemStack offer = source.extractItem(slot, available, true);
            if (offer.isEmpty()) continue;
            if (!link.filters.isEmpty() && !link.accepts(BuiltInRegistries.ITEM.getKey(offer.getItem()).toString())) continue;
            int amount = offer.getCount() - ItemHandlerHelper.insertItemStacked(sink, offer, true).getCount();
            if (amount <= 0) continue;
            var taken = source.extractItem(slot, amount, false);
            if (taken.isEmpty()) continue;
            var rest = ItemHandlerHelper.insertItemStacked(sink, taken, false);
            boolean sent = rest.getCount() < taken.getCount();
            if (!rest.isEmpty()) {
                rest = source.insertItem(slot, rest, false);
                if (!rest.isEmpty()) Block.popResource(level, link.from.pos(), rest);
            }
            if (sent) return taken;
        }
        return ItemStack.EMPTY;
    }

    private static FluidStack fluid(ServerLevel level, Link link) {
        IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, link.from.machine(), link.from.face());
        IFluidHandler sink = level.getCapability(Capabilities.FluidHandler.BLOCK, link.to.machine(), link.to.face());
        if (source == null || sink == null || source == sink) return FluidStack.EMPTY;
        for (int i = 0; i < source.getTanks(); i++) {
            FluidStack fluid = source.getFluidInTank(i);
            if (fluid.isEmpty()) continue;
            if (!link.filters.isEmpty() && !link.accepts(BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString())) continue;
            FluidStack offer = source.drain(fluid.copyWithAmount(400), SIMULATE);
            if (offer.isEmpty()) continue;
            int amount = sink.fill(offer, SIMULATE);
            if (amount <= 0) continue;
            FluidStack taken = source.drain(offer.copyWithAmount(amount), EXECUTE);
            if (taken.isEmpty()) continue;
            int filled = sink.fill(taken, EXECUTE);
            if (filled < taken.getAmount()) source.fill(taken.copyWithAmount(taken.getAmount() - filled), EXECUTE);
            return filled > 0 ? taken : FluidStack.EMPTY;
        }
        return FluidStack.EMPTY;
    }

    private static int energy(ServerLevel level, Link link) {
        var source = level.getCapability(Capabilities.EnergyStorage.BLOCK, link.from.machine(), link.from.face());
        var sink = level.getCapability(Capabilities.EnergyStorage.BLOCK, link.to.machine(), link.to.face());
        if (source == null || sink == null || source == sink) return 0;
        int amount = sink.receiveEnergy(source.extractEnergy(4000, true), true);
        if (amount <= 0) return 0;
        int taken = source.extractEnergy(amount, false);
        int filled = sink.receiveEnergy(taken, false);
        if (filled < taken) source.receiveEnergy(taken - filled, false);
        return filled;
    }

    public void tick(ServerLevel server) {
        if (!getBlockState().canSurvive(server, worldPosition)) {
            server.destroyBlock(worldPosition, true);
            return;
        }
        long now = server.getGameTime();
        if ((now + worldPosition.asLong()) % 4 != 0) return;
        var data = WormNetwork.get(server);
        var links = data.links(worldPosition);
        if (links.isEmpty()) return;
        var support = worldPosition.relative(getBlockState().getValue(AnusBlock.FACING).getOpposite());
        int count = links.size();
        for (int i = 0; i < count && links.size() == count; i++) {
            Link link = links.get((cursor + i) % count);
            if (!link.from.pos().equals(worldPosition)) continue;
            if (!server.hasChunkAt(support) || !server.hasChunkAt(link.to.pos())
                    || !server.hasChunkAt(link.to.machine())) {
                if (!link.displayFluid.isEmpty()) syncFluid(server, link, FluidStack.EMPTY);
                continue;
            }
            if (!link.to.equals(Port.at(server, link.to.pos()))) {
                data.remove(server, link, worldPosition);
                return;
            }
            if (link.kind == 1) {
                FluidStack moved = fluid(server, link);
                if (!FluidStack.isSameFluidSameComponents(link.displayFluid, moved)) syncFluid(server, link, moved);
                continue;
            }
            if (link.kind == 0) {
                if (link.cargo != Items.AIR && now - link.pulse < WormNetwork.ITEM_INTERVAL) continue;
                var cargo = items(server, link);
                if (cargo.isEmpty()) continue;
                link.cargo = cargo.getItem();
            } else {
                int sent = energy(server, link);
                if (sent <= 0 || link.pulse != 0 && now - link.pulse < 20 - sent * 12L / 4000) continue;
            }
            link.pulse = now;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        cursor = (cursor + 1) % count;
    }

    private void syncFluid(ServerLevel server, Link link, FluidStack moved) {
        link.displayFluid = moved.isEmpty() ? FluidStack.EMPTY : moved.copyWithAmount(1);
        link.pulse = server.getGameTime();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        if (level instanceof ServerLevel server) {
            for (var link : WormNetwork.get(server).links(worldPosition)) {
                CompoundTag entry = link.save();
                if (link.from.pos().equals(worldPosition)) {
                    entry.putLong("Pulse", link.pulse);
                    if (!link.displayFluid.isEmpty()) entry.put("Fluid", link.displayFluid.save(registries));
                    // Only the item type is public. Never broadcast a container's contents to bystanders.
                    if (link.cargo != Items.AIR) entry.putString("Cargo", BuiltInRegistries.ITEM.getKey(link.cargo).toString());
                }
                list.add(entry);
            }
        }
        tag.put("Links", list);
        return tag;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var previous = List.copyOf(view);
        view.clear();
        for (Tag raw : tag.getList("Links", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            Link link = Link.read(entry);
            link.pulse = entry.getLong("Pulse");
            view.add(link);
            if (!link.from.pos().equals(worldPosition)) continue;
            for (Link old : previous) {
                if (old.id.equals(link.id) && old.from.equals(link.from)) {
                    link.flowHistory = old.flowHistory;
                    link.dispatches = old.dispatches;
                    break;
                }
            }
            if (link.kind == 1) {
                link.displayFluid = FluidStack.parseOptional(registries, entry.getCompound("Fluid"));
                var history = link.flowHistory;
                if (history.isEmpty() || history.getLast().tick() != link.pulse
                        || !FluidStack.isSameFluidSameComponents(history.getLast().fluid(), link.displayFluid)) {
                    var changes = new ArrayList<>(history);
                    // Keep one preceding state for the far end of the longest visible pipe.
                    while (changes.size() > 1 && changes.get(1).tick() < link.pulse - 200) changes.removeFirst();
                    changes.add(new Flow(link.pulse, link.displayFluid));
                    link.flowHistory = changes;
                }
            } else if (link.pulse > 0 && (link.dispatches.isEmpty() || link.dispatches.getLast().tick() < link.pulse)) {
                ItemStack cargo = link.kind == 0 && entry.contains("Cargo")
                        ? BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.getString("Cargo"))).getDefaultInstance()
                        : ItemStack.EMPTY;
                var batches = new ArrayList<>(link.dispatches);
                if (batches.size() >= (link.kind == 0 ? WormNetwork.MAX_CARRIERS : 12)) batches.removeFirst();
                batches.add(new Dispatch(link.pulse, cargo));
                link.dispatches = batches;
            }
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
