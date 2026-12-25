package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PenroseReceiverCleanup extends SavedData {
    private static final String DATA_NAME = "poopsky_penrose_receiver_cleanup";
    private static final Factory<PenroseReceiverCleanup> FACTORY =
            new Factory<>(PenroseReceiverCleanup::new, PenroseReceiverCleanup::load);
    private final Map<BlockPos, UUID> pending = new HashMap<>();

    public static void dismantle(ServerLevel level, PenroseReceiverBlockEntity broken) {
        UUID structure = broken.getStructure();
        if (structure == null) {
            return;
        }
        if (isPending(level, broken)) {
            broken.unlink();
            return;
        }
        BlockPos base = broken.getBase();
        PenroseReceiverBlockEntity controller = broken.getController();
        if (controller != null) {
            controller.disable();
        }
        for (PenroseReceiverPart part : PenroseReceiverPart.PARTS) {
            BlockPos pos = part.at(base);
            if (!pos.equals(broken.getBlockPos()) && !removePart(level, pos, structure)) {
                var cleanup = level.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
                cleanup.pending.put(pos, structure);
                cleanup.setDirty();
            }
        }
    }

    public static boolean isPending(ServerLevel level, PenroseReceiverBlockEntity part) {
        var cleanup = level.getDataStorage().get(FACTORY, DATA_NAME);
        return cleanup != null && part.isLinked() && part.getStructure().equals(cleanup.pending.get(part.getBlockPos()));
    }

    private static boolean removePart(ServerLevel level, BlockPos pos, UUID structure) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof PenroseReceiverBlockEntity part)
                || !structure.equals(part.getStructure())) {
            return true;
        }
        part.unlink();
        // Keep chunk-edge cleanup local. The controller has already stopped producing power.
        if (level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS)) {
            return true;
        }
        part.link(structure);
        return false;
    }

    public static void cleanLoadedParts(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        var cleanup = level.getDataStorage().get(FACTORY, DATA_NAME);
        if (cleanup != null && cleanup.pending.entrySet().removeIf(
                entry -> removePart(level, entry.getKey(), entry.getValue()))) {
            cleanup.setDirty();
        }
    }

    private static PenroseReceiverCleanup load(CompoundTag tag, HolderLookup.Provider registries) {
        var cleanup = new PenroseReceiverCleanup();
        for (Tag entry : tag.getList("pending", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag part && part.hasUUID("structure")) {
                cleanup.pending.put(BlockPos.of(part.getLong("pos")), part.getUUID("structure"));
            }
        }
        return cleanup;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var entries = new ListTag();
        pending.forEach((pos, structure) -> {
            var part = new CompoundTag();
            part.putLong("pos", pos.asLong());
            part.putUUID("structure", structure);
            entries.add(part);
        });
        tag.put("pending", entries);
        return tag;
    }
}
