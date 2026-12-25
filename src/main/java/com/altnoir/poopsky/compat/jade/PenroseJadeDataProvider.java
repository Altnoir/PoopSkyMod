package com.altnoir.poopsky.compat.jade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;

enum PenroseJadeDataProvider implements IServerDataProvider<BlockAccessor> {
    INSTANCE;

    static final Identifier UID = PoopSky.loc("penrose_receiver");

    @Override
    public Identifier getUid() {
        return UID;
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof PenroseReceiverBlockEntity member)) return;
        var core = member.getController();
        if (core == null || !core.isOperational()) {
            tag.putBoolean("PoIncomplete", true);
            return;
        }
        tag.putBoolean("PoActive", core.hasActiveBlackHole());
        tag.putInt("PoGeneration", core.getPenrosePower());
        tag.putLong("PoOutput", core.getPreviousOutput());
    }
}
