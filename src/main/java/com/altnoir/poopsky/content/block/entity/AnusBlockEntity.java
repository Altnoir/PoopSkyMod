package com.altnoir.poopsky.content.block.entity;

import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.minecraft.world.level.storage.ValueInput;
import com.mojang.serialization.MapCodec;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;


public final class AnusBlockEntity extends BlockEntity {
    public final List<Link> view = new ArrayList<>();
    private int cursor;

    public AnusBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.ANUS.get(), pos, state);
    }

    private static ItemStack items(ServerLevel level, Link link) {
        var source = level.getCapability(Capabilities.Item.BLOCK, link.from.machine(), link.from.face());
        var sink = level.getCapability(Capabilities.Item.BLOCK, link.to.machine(), link.to.face());
        if (source == null || sink == null || source == sink) return ItemStack.EMPTY;
        int slots = source.size();
        for (int i = 0; i < Math.min(slots, 32); i++) {
            int slot = Math.floorMod(link.slot++, slots);
            var resource = source.getResource(slot);
            int available = source.getAmountAsInt(slot);
            if (resource.isEmpty() || available <= 0
                    || !link.accepts(BuiltInRegistries.ITEM.getKey(resource.getItem()).toString())) continue;
            try (var transaction = Transaction.openRoot()) {
                int inserted = ResourceHandlerUtil.insertStacking(sink, resource, available, transaction);
                if (inserted > 0 && source.extract(slot, resource, inserted, transaction) == inserted) {
                    transaction.commit();
                    return resource.toStack(inserted);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static FluidStack fluid(ServerLevel level, Link link) {
        var source = level.getCapability(Capabilities.Fluid.BLOCK, link.from.machine(), link.from.face());
        var sink = level.getCapability(Capabilities.Fluid.BLOCK, link.to.machine(), link.to.face());
        if (source == null || sink == null || source == sink) return FluidStack.EMPTY;
        var moved = ResourceHandlerUtil.moveFirst(source, sink,
                resource -> link.accepts(BuiltInRegistries.FLUID.getKey(resource.getFluid()).toString()), 400, null);
        return moved == null ? FluidStack.EMPTY : moved.resource().toStack(moved.amount());
    }

    private static int energy(ServerLevel level, Link link) {
        var source = level.getCapability(Capabilities.Energy.BLOCK, link.from.machine(), link.from.face());
        var sink = level.getCapability(Capabilities.Energy.BLOCK, link.to.machine(), link.to.face());
        return source == null || sink == null || source == sink ? 0 : EnergyHandlerUtil.move(source, sink, 4000, null);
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
                    if (!link.displayFluid.isEmpty()) entry.store("Fluid", FluidStack.CODEC, link.displayFluid);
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
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        var previous = List.copyOf(view);
        view.clear();
        for (Tag raw : tag.getListOrEmpty("Links")) {
            CompoundTag entry = (CompoundTag) raw;
            Link link = Link.read(entry);
            link.pulse = entry.getLongOr("Pulse", 0L);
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
                link.displayFluid = entry.read("Fluid", FluidStack.CODEC).orElse(FluidStack.EMPTY);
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
                        ? BuiltInRegistries.ITEM.getValue(Identifier.parse(entry.getStringOr("Cargo", ""))).getDefaultInstance()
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
