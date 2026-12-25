package com.altnoir.poopsky.impl;

import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.core.UUIDUtil;
import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CloneSavedData extends SavedData {
    private static final SavedDataType<CloneSavedData> TYPE = new SavedDataType<>(
            Identifier.withDefaultNamespace("poopsky_clones"), ignored -> new CloneSavedData(),
            level -> CompoundTag.CODEC.xmap(tag -> load(tag, level.registryAccess()),
                    data -> data.save(new CompoundTag(), level.registryAccess())));
    private final Map<UUID, Entry> clones = new LinkedHashMap<>();
    private final Map<UUID, LinkedHashSet<Entry>> byOwner = new HashMap<>();
    private long sequence;

    public static CloneSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static CloneSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        CloneSavedData data = new CloneSavedData();
        data.sequence = tag.getLongOr("Sequence", 0L);
        for (Tag raw : tag.getListOrEmpty("Clones")) {
            CompoundTag item = (CompoundTag) raw;
            UUID id = item.read("Id", UUIDUtil.CODEC).orElseThrow();
            Identifier dimension = Identifier.tryParse(item.getStringOr("Dimension", ""));
            if (dimension != null) {
                data.index(new Entry(id, item.read("Owner", UUIDUtil.CODEC).orElseThrow(), ResourceKey.create(Registries.DIMENSION, dimension),
                        BlockPos.of(item.getLongOr("Position", 0L)), item.getLongOr("Order", 0L)));
            }
        }
        return data;
    }

    public void add(ServerLevel level, RegenerationChamberBlockEntity chamber) {
        UUID id = chamber.cloneId();
        index(new Entry(id, chamber.owner(), level.dimension(), chamber.getBlockPos(), ++sequence));
        setDirty();
    }

    private void index(Entry entry) {
        // Replacing a chamber must move it to the end in both indices, including after a save.
        unindex(entry.id);
        clones.put(entry.id, entry);
        byOwner.computeIfAbsent(entry.owner, ignored -> new LinkedHashSet<>()).add(entry);
    }

    private boolean unindex(UUID id) {
        Entry entry = clones.remove(id);
        if (entry == null) return false;
        var entries = byOwner.get(entry.owner);
        entries.remove(entry);
        if (entries.isEmpty()) byOwner.remove(entry.owner);
        return true;
    }

    public void remove(UUID id) {
        if (unindex(id)) setDirty();
    }

    List<Entry> candidates(UUID owner, long limit) {
        var entries = byOwner.get(owner);
        if (entries == null) return List.of();
        // Respawn may remove stale chambers while iterating the snapshot.
        return entries.reversed().stream()
                .filter(entry -> entry.order <= limit)
                .toList();
    }

    private CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Sequence", sequence);
        ListTag list = new ListTag();
        for (Entry entry : clones.values()) {
            CompoundTag item = new CompoundTag();
            item.store("Id", UUIDUtil.CODEC, entry.id);
            item.store("Owner", UUIDUtil.CODEC, entry.owner);
            item.putString("Dimension", entry.dimension.identifier().toString());
            item.putLong("Position", entry.pos.asLong());
            item.putLong("Order", entry.order);
            list.add(item);
        }
        tag.put("Clones", list);
        return tag;
    }

    record Entry(UUID id, UUID owner, ResourceKey<Level> dimension, BlockPos pos, long order) {}
}
