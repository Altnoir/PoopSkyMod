package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.content.block.entity.RoundwormConnectorEntity;
import com.altnoir.poopsky.content.block.p.RoundwormConnectorBlock;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.*;

public final class WormNetwork extends SavedData {
    public static final int RANGE = 32;
    public static final int LIMIT = 16;
    public static final int ITEM_INTERVAL = 20;
    public static final double CARRIER_SPEED = 2.0 / 20;
    // Allow for the curved path and arrival flash at maximum range.
    public static final int MAX_CARRIERS = (int) Math.ceil((RANGE + 4) / (CARRIER_SPEED * ITEM_INTERVAL));
    private final Map<BlockPos, List<Link>> index = new HashMap<>();

    public static WormNetwork get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(WormNetwork::new, WormNetwork::load), "poopsky_worms");
    }

    private static WormNetwork load(CompoundTag tag, HolderLookup.Provider registries) {
        WormNetwork data = new WormNetwork();
        for (Tag entry : tag.getList("Links", Tag.TAG_COMPOUND)) data.add(Link.read((CompoundTag) entry));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        index.forEach((pos, links) -> {
            for (Link link : links) if (pos.equals(link.from.pos)) list.add(link.save());
        });
        tag.put("Links", list);
        return tag;
    }

    public List<Link> links(BlockPos pos) {
        return index.getOrDefault(pos, List.of());
    }

    public void add(Link link) {
        for (Port port : List.of(link.from, link.to)) {
            index.computeIfAbsent(port.pos, k -> new ArrayList<>()).add(link);
        }
    }

    public void update(ServerLevel level, Link link) {
        setDirty();
        for (Port port : List.of(link.from, link.to)) {
            if (level.hasChunkAt(port.pos)) {
                var state = level.getBlockState(port.pos);
                level.sendBlockUpdated(port.pos, state, state, Block.UPDATE_CLIENTS);
            }
        }
    }

    // Both endpoints reference the same entry even when the other chunk is offline.
    public void remove(ServerLevel level, Link link, BlockPos drop) {
        if (!links(link.from.pos).contains(link)) return;
        for (Port port : List.of(link.from, link.to)) {
            List<Link> list = index.get(port.pos);
            list.remove(link);
            if (list.isEmpty()) index.remove(port.pos);
        }
        update(level, link);
        if (link.refund) Block.popResource(level, drop, link.item().getDefaultInstance());
    }

    public record Port(BlockPos pos, Direction face) {
        public static Port at(Level level, BlockPos pos) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof RoundwormConnectorEntity)) return null;
            return new Port(pos, level.getBlockState(pos).getValue(RoundwormConnectorBlock.FACING));
        }

        public BlockPos machine() {
            return pos.relative(face.getOpposite());
        }
    }

    public record Dispatch(long tick, ItemStack cargo) {}

    public record Flow(long tick, FluidStack fluid) {}

    public static final class Link {
        public final UUID id;
        public final int kind;
        public final boolean refund;
        public final List<String> filters = new ArrayList<>();
        public Port from, to;
        public boolean paused, deny;
        public long pulse;
        public Item cargo = Items.AIR;
        public List<Dispatch> dispatches = List.of();
        // Only the client retains past changes, never the saved network or update payload.
        public List<Flow> flowHistory = List.of();
        public FluidStack displayFluid = FluidStack.EMPTY;
        public int slot;

        public Link(UUID id, Port from, Port to, int kind, boolean refund) {
            this.id = id;
            this.from = from;
            this.to = to;
            this.kind = kind;
            this.refund = refund;
        }

        public static Link read(CompoundTag t) {
            Link link = new Link(t.getUUID("Id"),
                    new Port(BlockPos.of(t.getLong("A")), Direction.from3DDataValue(t.getInt("FaceA"))),
                    new Port(BlockPos.of(t.getLong("B")), Direction.from3DDataValue(t.getInt("FaceB"))),
                    t.getInt("Kind"), t.getBoolean("Refund"));
            link.paused = t.getBoolean("Paused");
            link.deny = t.getBoolean("Deny");
            if (!t.getString("Filter").isEmpty()) Collections.addAll(link.filters, t.getString("Filter").split(","));
            return link;
        }

        public Port other(BlockPos pos) {
            return from.pos.equals(pos) ? to : from;
        }

        public boolean accepts(String key) {
            return filters.isEmpty() || filters.contains(key) != deny;
        }

        public Item item() {
            return switch (kind) {
                case 0 -> PoItems.ITEM_ROUNDWORM.get();
                case 1 -> PoItems.FLUID_ROUNDWORM.get();
                default -> PoItems.ENERGY_ROUNDWORM.get();
            };
        }

        public CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putUUID("Id", id);
            t.putLong("A", from.pos.asLong());
            t.putLong("B", to.pos.asLong());
            t.putInt("FaceA", from.face.ordinal());
            t.putInt("FaceB", to.face.ordinal());
            t.putInt("Kind", kind);
            t.putBoolean("Refund", refund);
            t.putBoolean("Paused", paused);
            t.putBoolean("Deny", deny);
            t.putString("Filter", String.join(",", filters));
            return t;
        }
    }
}
