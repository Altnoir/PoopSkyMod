package com.altnoir.poopsky.compat.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;

import java.text.NumberFormat;

enum PenroseJadeProvider implements IBlockComponentProvider {
    INSTANCE;

    @Override
    public Identifier getUid() {
        return PenroseJadeDataProvider.UID;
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
        if (data.getBooleanOr("PoIncomplete", false)) {
            tooltip.add(Component.translatable("message.poopsky.penrose_receiver.incomplete"));
        } else if (data.contains("PoGeneration")) {
            if (!data.getBooleanOr("PoActive", false)) tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.black_hole_missing"));
            NumberFormat format = NumberFormat.getIntegerInstance();
            int power = data.getIntOr("PoGeneration", 0);
            tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.generation")
                    .append("  " + (power == Integer.MAX_VALUE ? "∞" : format.format(power)) + " FE/t"));
            tooltip.add(Component.translatable("gui.poopsky.penrose_receiver.output")
                    .append("  " + format.format(data.getLongOr("PoOutput", 0L)) + " FE/t"));
        }
    }
}
