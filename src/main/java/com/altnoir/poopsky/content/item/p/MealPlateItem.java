package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.impl.PoAdvancements;
import com.altnoir.poopsky.content.block.Meal;
import com.altnoir.poopsky.init.PoComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class MealPlateItem extends BlockItem {
    public MealPlateItem(Block block, Properties properties) {
        super(block, properties);
    }

    private static int duration(Meal meal) {
        return Meal.FIRST_TICKS + Math.max(0, meal.size() - 1) * Meal.NEXT_TICKS;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Meal.of(stack).name();
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        var meal = Meal.of(stack);
        return meal.isEmpty() ? Optional.empty() : Optional.of(new Preview(meal));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!Meal.of(context.getItemInHand()).isEmpty() && !context.isSecondaryUseActive()) return InteractionResult.PASS;
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (Meal.of(stack).isEmpty() || player.isSecondaryUseActive()) return InteractionResult.PASS;
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return Meal.of(stack).isEmpty() ? ItemUseAnimation.NONE : ItemUseAnimation.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return duration(Meal.of(stack));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof Player player) {
            var meal = Meal.of(stack);
            if (!player.hasInfiniteMaterials()) stack.remove(PoComponents.MEAL.get());
            meal.eatAll(player);
            if (meal.size() == 1) PoAdvancements.SINGLE_MEAL.award(player);
            if (meal.size() == Meal.CAPACITY) PoAdvancements.FULL_MEAL.award(player);
        }
        return stack;
    }

    public record Preview(Meal meal) implements TooltipComponent {}
}
