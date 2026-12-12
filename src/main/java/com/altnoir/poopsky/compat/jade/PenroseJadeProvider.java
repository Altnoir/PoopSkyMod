package com.altnoir.poopsky.compat.jade;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

import java.text.NumberFormat;

enum PenroseJadeProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID = PoopSky.loc("penrose_receiver");

    @Override
    public ResourceLocation getUid() {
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

    @Override
    public int getDefaultPriority() {
        return 1100;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        // The receiver exposes the remaining tick budget, not a battery charge.
        tooltip.remove(JadeIds.UNIVERSAL_ENERGY_STORAGE);
        CompoundTag data = accessor.getServerData();
        if (data.getBoolean("PoIncomplete")) {
            tooltip.add(Component.translatable("message.poopsky.penrose_receiver.incomplete"));
        } else if (data.contains("PoGeneration")) {
            if (!data.getBoolean("PoActive")) tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.black_hole_missing"));
            NumberFormat format = NumberFormat.getIntegerInstance();
            int power = data.getInt("PoGeneration");
            tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.generation")
                    .append("  " + (power == Integer.MAX_VALUE ? "∞" : format.format(power)) + " FE/t"));
            tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.output")
                    .append("  " + format.format(data.getLong("PoOutput")) + " FE/t"));
        }
    }
}
