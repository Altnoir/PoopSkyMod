package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.UUID;

public final class CloneSavedData extends SavedData {
    private final SequencedMap<UUID, Entry> clones = new LinkedHashMap<>();
    private long sequence;

    public static CloneSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(CloneSavedData::new, CloneSavedData::load), "poopsky_clones");
    }

    private static CloneSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CloneSavedData data = new CloneSavedData();
        data.sequence = tag.getLong("Sequence");
        for (Tag raw : tag.getList("Clones", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) raw;
            UUID id = item.getUUID("Id");
            ResourceLocation dimension = ResourceLocation.tryParse(item.getString("Dimension"));
            if (dimension != null) {
                data.clones.put(id, new Entry(id, item.getUUID("Owner"), ResourceKey.create(Registries.DIMENSION, dimension),
                        BlockPos.of(item.getLong("Position")), item.getLong("Order")));
            }
        }
        return data;
    }

    public void add(ServerLevel level, RegenerationChamberBlockEntity chamber) {
        UUID id = chamber.cloneId();
        clones.put(id, new Entry(id, chamber.owner(), level.dimension(), chamber.getBlockPos(), ++sequence));
        setDirty();
    }

    public void remove(UUID id) {
        if (clones.remove(id) != null) setDirty();
    }

    List<Entry> candidates(UUID owner, long limit) {
        return clones.reversed().values().stream()
                .filter(entry -> entry.owner.equals(owner) && entry.order <= limit)
                .toList();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Sequence", sequence);
        ListTag list = new ListTag();
        for (Entry entry : clones.values()) {
            CompoundTag item = new CompoundTag();
            item.putUUID("Id", entry.id);
            item.putUUID("Owner", entry.owner);
            item.putString("Dimension", entry.dimension.location().toString());
            item.putLong("Position", entry.pos.asLong());
            item.putLong("Order", entry.order);
            list.add(item);
        }
        tag.put("Clones", list);
        return tag;
    }

    record Entry(UUID id, UUID owner, ResourceKey<Level> dimension, BlockPos pos, long order) {}
}
