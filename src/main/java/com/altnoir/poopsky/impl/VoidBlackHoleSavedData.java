package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.impl.network.VoidBlackHolePayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

public final class VoidBlackHoleSavedData extends SavedData {
    private static final String DATA_NAME = "poopsky_void_black_hole";
    private static final Factory<VoidBlackHoleSavedData> FACTORY =
            new Factory<>(VoidBlackHoleSavedData::new, VoidBlackHoleSavedData::load);

    private boolean active;

    public static VoidBlackHoleSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    private static VoidBlackHoleSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        VoidBlackHoleSavedData data = new VoidBlackHoleSavedData();
        data.active = tag.getBoolean("active");
        return data;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            setDirty();
            PacketDistributor.sendToAllPlayers(new VoidBlackHolePayload(active));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("active", active);
        return tag;
    }
}
