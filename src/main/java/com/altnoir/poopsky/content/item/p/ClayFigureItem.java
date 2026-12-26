package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.item.PoItemTooltip;
import com.altnoir.poopsky.init.PoComponents;
import com.altnoir.poopsky.init.PoItems;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.UUID;
import java.util.function.Consumer;

public final class ClayFigureItem extends Item implements PoItemTooltip {
    public ClayFigureItem(Properties properties) {
        super(properties);
    }

    public static ItemStack bind(ItemStack stack, Player player) {
        if (!player.level().isClientSide() && stack.is(PoItems.CLAY_FIGURE.get()) && !stack.has(PoComponents.CLONE_OWNER)) {
            stack.set(PoComponents.CLONE_OWNER, new Owner(player.getUUID(), player.getGameProfile().name()));
        }
        return stack;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        if (entity instanceof Player player) bind(stack, player);
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        Owner owner = stack.get(PoComponents.CLONE_OWNER);
        if (owner != null) lines.accept(Component.translatable("tooltip.poopsky.clay_figure.bound", owner.name()));
    }

    public record Owner(UUID id, String name) {
        public static final Codec<Owner> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Owner::id),
                Codec.STRING.fieldOf("name").forGetter(Owner::name)
        ).apply(instance, Owner::new));
        public static final StreamCodec<ByteBuf, Owner> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Owner::id, ByteBufCodecs.STRING_UTF8, Owner::name, Owner::new);
    }
}
