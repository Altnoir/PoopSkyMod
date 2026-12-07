package com.altnoir.poopsky.content.item.p;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class ScalePelletItem extends Item {
    private static final double MIN_SCALE = 0.0625;
    private static final double MAX_SCALE = 2.0;
    private static final String RESIZED = "poopsky:resized_by_pellet";

    private final double step;

    public ScalePelletItem(Properties properties, double step) {
        super(properties);
        this.step = step;
    }

    public static void resetScaleAfterDeath(Player player) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(RESIZED)) {
            AttributeInstance scale = player.getAttribute(Attributes.SCALE);
            if (scale != null) {
                scale.setBaseValue(Attributes.SCALE.value().getDefaultValue());
            }
            persisted.remove(RESIZED);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            // The server starts the eating animation after checking size and available space.
            return InteractionResultHolder.consume(stack);
        }
        if (player instanceof ServerPlayer serverPlayer) {
            AttributeInstance scale = serverPlayer.getAttribute(Attributes.SCALE);
            if (scale == null || !canResize(serverPlayer, scale, nextScale(scale))) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            AttributeInstance scale = player.getAttribute(Attributes.SCALE);
            if (scale == null) {
                return stack;
            }
            double nextScale = nextScale(scale);
            if (!canResize(player, scale, nextScale)) {
                return stack;
            }
            scale.setBaseValue(nextScale);
            CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            persisted.putBoolean(RESIZED, true);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    private double nextScale(AttributeInstance scale) {
        double currentScale = scale.getBaseValue();
        if (this.step > 0 && currentScale <= MIN_SCALE) {
            // The minimum replaces the zero step, so growing starts on the quarter-step grid.
            currentScale = 0.0;
        }
        return Mth.clamp(currentScale + this.step, MIN_SCALE, MAX_SCALE);
    }

    private boolean canResize(ServerPlayer player, AttributeInstance scale, double nextScale) {
        if (this.step < 0 ? nextScale >= scale.getBaseValue() : nextScale <= scale.getBaseValue()) {
            String key = this.step < 0 ? "message.poopsky.scale_pellet.minimum" : "message.poopsky.scale_pellet.maximum";
            player.displayClientMessage(Component.translatable(key), true);
            return false;
        }

        // Preview the effective scale with the same modifiers as the live attribute.
        AttributeInstance preview = new AttributeInstance(Attributes.SCALE, ignored -> {});
        preview.replaceFrom(scale);
        preview.setBaseValue(nextScale);
        float effectiveScale = (float) preview.getValue();
        if (effectiveScale > player.getScale()) {
            var bounds = player.getDefaultDimensions(player.getPose()).scale(effectiveScale)
                    .makeBoundingBox(player.position()).deflate(1.0E-7);
            if (!player.level().noCollision(player, bounds)) {
                player.displayClientMessage(Component.translatable("message.poopsky.scale_pellet.blocked"), true);
                return false;
            }
        }
        return true;
    }
}
