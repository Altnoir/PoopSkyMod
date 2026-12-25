package com.altnoir.poopsky.impl;

import com.altnoir.poopsky.impl.network.VoidBlackHolePayload;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.network.PacketDistributor;

public final class VoidBlackHoleSavedData extends SavedData {
    public static final int INITIAL_RADIUS_DEGREES = 15;
    public static final int MAX_RADIUS_DEGREES = 64;
    public static final int VOID_TRIGGER_DEPTH = 32;

    private static final boolean RADIUS_GROWTH_ENABLED = false;
    private static final String DATA_NAME = "poopsky_void_black_hole";
    private static final SavedDataType<VoidBlackHoleSavedData> TYPE = new SavedDataType<>(
            Identifier.withDefaultNamespace(DATA_NAME), ignored -> new VoidBlackHoleSavedData(),
            level -> CompoundTag.CODEC.xmap(tag -> load(tag, level.registryAccess()),
                    data -> data.save(new CompoundTag(), level.registryAccess())));

    private boolean active;
    private long activationTick = -1L;
    private int radiusDegrees = INITIAL_RADIUS_DEGREES;
    private int penroseMaterials;
    private int penrosePreviewStage;

    public static VoidBlackHoleSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static VoidBlackHoleSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        VoidBlackHoleSavedData data = new VoidBlackHoleSavedData();
        data.active = tag.getBooleanOr("active", false);
        if (tag.contains("activation_tick")) {
            data.activationTick = tag.getLongOr("activation_tick", 0L);
        }
        if (tag.contains("radius_degrees")) {
            data.radiusDegrees = Mth.clamp(tag.getIntOr("radius_degrees", 0), INITIAL_RADIUS_DEGREES, MAX_RADIUS_DEGREES);
        }
        data.penroseMaterials = Mth.clamp(tag.getIntOr("penrose_materials", 0), 0, PenroseProgress.MAX_MATERIALS);
        return data;
    }

    public boolean isActive() {
        return active;
    }

    public int getRadiusDegrees() {
        return RADIUS_GROWTH_ENABLED ? radiusDegrees : INITIAL_RADIUS_DEGREES;
    }

    public VoidBlackHolePayload createPayload() {
        int builtStage = PenroseProgress.stageForMaterials(penroseMaterials);
        return new VoidBlackHolePayload(active, activationTick, getRadiusDegrees(), penrosePreviewStage, builtStage);
    }

    public int getDisplayedPenroseMaterials() {
        return penrosePreviewStage > 0 ? PenroseProgress.materialsForStage(penrosePreviewStage) : penroseMaterials;
    }

    public int getPenrosePower() {
        return active ? PenroseProgress.powerForMaterials(getDisplayedPenroseMaterials()) : 0;
    }

    public void setPenrosePreviewStage(int stage) {
        stage = Mth.clamp(stage, 0, PenroseProgress.MAX_STAGE);
        if (penrosePreviewStage != stage) {
            penrosePreviewStage = stage;
            // The visual test is session-only, so it cannot mark the actual structure as completed.
            PacketDistributor.sendToAllPlayers(createPayload());
        }
    }

    public boolean absorbPenroseMaterials(int count) {
        if (!active || count <= 0) {
            return false;
        }
        int next = (int) Math.min(PenroseProgress.MAX_MATERIALS, penroseMaterials + (long) count);
        if (next != penroseMaterials) {
            int previousStage = PenroseProgress.stageForMaterials(penroseMaterials);
            penroseMaterials = next;
            setDirty();
            // The sky needs updates only at a construction milestone. Receivers sync exact counts separately.
            if (penrosePreviewStage == 0 && PenroseProgress.stageForMaterials(next) != previousStage) {
                PacketDistributor.sendToAllPlayers(createPayload());
            }
        }
        return true;
    }

    public void absorbBlackHole(MinecraftServer server) {
        if (!active) {
            setActive(server, true);
        } else if (RADIUS_GROWTH_ENABLED && radiusDegrees < MAX_RADIUS_DEGREES) {
            radiusDegrees++;
            sync();
        }
    }

    public void setActive(MinecraftServer server, boolean active) {
        if (this.active != active) {
            this.active = active;
            activationTick = active ? server.overworld().getGameTime() : -1L;
            sync();
            if (active) {
                for (var player : server.getPlayerList().getPlayers()) {
                    player.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvents.END_PORTAL_SPAWN), SoundSource.HOSTILE, player.getX(), player.getY(), player.getZ(), 1.0F, 1.0F, player.getRandom().nextLong()));
                }
            }
        }
    }

    private void sync() {
        setDirty();
        PacketDistributor.sendToAllPlayers(createPayload());
    }

    private CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("active", active);
        tag.putLong("activation_tick", activationTick);
        tag.putInt("radius_degrees", radiusDegrees);
        tag.putInt("penrose_materials", penroseMaterials);
        return tag;
    }
}
