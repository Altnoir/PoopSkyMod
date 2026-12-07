package com.altnoir.poopsky.content.item.p;


import com.altnoir.poopsky.content.block.abs.AbstractCompooperBlock;
import com.altnoir.poopsky.content.block.entity.GlassJarBlockEntity;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GlassJarBlockItem extends BlockItem {
    public GlassJarBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    private static @Nullable BlockHitResult getSourceHit(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        return hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).isSource() ? hit : null;
    }

    private static boolean canUseAt(Level level, Player player, ItemStack stack, BlockHitResult hit, BlockPos destination) {
        return level.isInWorldBounds(destination) && level.getWorldBorder().isWithinBounds(destination)
                && level.mayInteract(player, hit.getBlockPos()) && player.mayUseItemAt(destination, hit.getDirection(), stack);
    }

    private static ItemStack storePickup(ItemStack stack, Player player, InteractionHand hand, FluidStack stored,
                                         FluidStack filled, HolderLookup.Provider registries) {
        ItemStack result = withFluid(stack, filled, registries);
        if (!player.hasInfiniteMaterials() || stored.isEmpty()) {
            return ItemUtils.createFilledResult(stack, player, result);
        }
        if (stack.getCount() > 1) {
            player.setItemInHand(hand, result);
            player.getInventory().placeItemBackInInventory(stack.copyWithCount(stack.getCount() - 1));
        }
        return result;
    }

    private static void playTransferSound(Level level, Player player, BlockPos pos, FluidStack fluid, boolean pickup) {
        var action = pickup ? SoundActions.BUCKET_FILL : SoundActions.BUCKET_EMPTY;
        var sound = fluid.getFluidType().getSound(player, level, pos, action);
        if (sound == null) {
            boolean lava = fluid.getFluid().is(FluidTags.LAVA);
            sound = pickup ? (lava ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL)
                    : (lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY);
        }
        level.playSound(null, pos, jarSound(sound), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, pickup ? GameEvent.FLUID_PICKUP : GameEvent.FLUID_PLACE, pos);
    }

    private static SoundEvent jarSound(SoundEvent sound) {
        if (sound == SoundEvents.BUCKET_FILL) {
            return PoSoundEvents.BLOCK_GLASS_JAR_FILL.get();
        }
        if (sound == SoundEvents.BUCKET_FILL_LAVA) {
            return PoSoundEvents.BLOCK_GLASS_JAR_FILL_LAVA.get();
        }
        if (sound == SoundEvents.BUCKET_EMPTY) {
            return PoSoundEvents.BLOCK_GLASS_JAR_EMPTY.get();
        }
        if (sound == SoundEvents.BUCKET_EMPTY_LAVA) {
            return PoSoundEvents.BLOCK_GLASS_JAR_EMPTY_LAVA.get();
        }
        return sound;
    }

    private static ItemStack withFluid(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        ItemStack result = stack.copyWithCount(1);
        if (fluid.isEmpty()) {
            result.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            CompoundTag tank = new CompoundTag();
            tank.put("Fluid", fluid.save(registries));
            CompoundTag contents = new CompoundTag();
            contents.put("tank", tank);
            setBlockEntityData(result, PoBlockEntityType.GLASS_JAR.get(), contents);
        }
        return result;
    }

    public static FluidStack getStoredFluid(ItemStack stack, HolderLookup.Provider registries) {
        return FluidStack.parseOptional(registries, getStoredFluidTag(stack));
    }

    private static CompoundTag getStoredFluidTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY)
                .copyTag().getCompound("tank").getCompound("Fluid");
    }

    private static boolean hasFluidAccessElsewhere(Level level, BlockPos pos, Direction clickedFace) {
        if (FluidUtil.getFluidHandler(level, pos, null).isPresent()) return true;
        for (Direction face : Direction.values()) {
            if (face != clickedFace && FluidUtil.getFluidHandler(level, pos, face).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || stack.isEmpty() || !isEnabled(context.getLevel().enabledFeatures())
                || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            var hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
            var result = useFluid(context.getLevel(), player, context.getHand(), hit);
            if (result.getObject() != player.getItemInHand(context.getHand())) {
                player.setItemInHand(context.getHand(), result.getObject());
            }
            return result.getResult();
        }

        // Keep NeoForge's block placement checks and events when placing before block interaction.
        return switch (stack.useOn(context)) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> InteractionResult.SUCCESS_NO_ITEM_USED;
            case CONSUME, CONSUME_PARTIAL -> InteractionResult.CONSUME_PARTIAL;
            case PASS, FAIL -> InteractionResult.FAIL;
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        return player != null && player.isSecondaryUseActive() ? InteractionResult.FAIL : super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) {
            return InteractionResultHolder.pass(player.getItemInHand(hand));
        }
        var result = useFluid(level, player, hand, getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE));
        if (result.getResult() == InteractionResult.FAIL) {
            // Consume the click so a failed attempt cannot fall through to the off hand.
            return new InteractionResultHolder<>(InteractionResult.CONSUME_PARTIAL, result.getObject());
        }
        if (!level.isClientSide && result.getResult().indicateItemUse()) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return result;
    }

    private InteractionResultHolder<ItemStack> useFluid(Level level, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        FluidStack stored = getStoredFluid(stack, level.registryAccess());
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            Direction face = hit.getDirection();
            var handler = FluidUtil.getFluidHandler(level, pos, face)
                    .orElseGet(() -> AbstractCompooperBlock.bucketFluidHandler(level, pos));
            if (handler != null) {
                return canUseAt(level, player, stack, hit, pos)
                        ? transferWithContainer(level, player, hand, stack, stored, pos, handler)
                        : InteractionResultHolder.fail(stack);
            }
            if (hasFluidAccessElsewhere(level, pos, face)
                    || level.getBlockState(pos).getBlock() instanceof AbstractCompooperBlock) {
                return InteractionResultHolder.fail(stack);
            }
        }

        // A source hit commits this click to pickup, even when the jar cannot accept it.
        BlockHitResult sourceHit = getSourceHit(level, player);
        if (sourceHit != null) {
            return pickUpFluid(level, player, hand, stack, stored, sourceHit);
        }
        if (hit.getType() == HitResult.Type.BLOCK && stored.getAmount() >= FluidType.BUCKET_VOLUME) {
            return pourFluid(level, player, stack, stored, hit);
        }
        return hit.getType() == HitResult.Type.MISS ? InteractionResultHolder.pass(stack) : InteractionResultHolder.fail(stack);
    }

    private InteractionResultHolder<ItemStack> transferWithContainer(Level level, Player player, InteractionHand hand,
                                                                      ItemStack stack, FluidStack stored, BlockPos pos,
                                                                      IFluidHandler handler) {
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        var registries = level.registryAccess();
        var jar = new FluidTank(GlassJarBlockEntity.CAPACITY);
        jar.setFluid(stored.copy());

        if (stored.isEmpty()) {
            FluidStack pickedUp = FluidUtil.tryFluidTransfer(jar, handler, FluidType.BUCKET_VOLUME, true);
            if (pickedUp.isEmpty()) {
                return InteractionResultHolder.fail(stack);
            }
            playTransferSound(level, player, pos, pickedUp, true);
            return InteractionResultHolder.consume(storePickup(stack, player, hand, stored, jar.getFluid(), registries));
        }

        FluidStack poured = FluidUtil.tryFluidTransfer(handler, jar, FluidType.BUCKET_VOLUME, true);
        if (poured.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        playTransferSound(level, player, pos, poured, false);
        if (player.hasInfiniteMaterials()) {
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.consume(ItemUtils.createFilledResult(stack, player, withFluid(stack, jar.getFluid(), registries)));
    }

    private InteractionResultHolder<ItemStack> pickUpFluid(Level level, Player player, InteractionHand hand, ItemStack stack,
                                                           FluidStack stored, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var source = level.getFluidState(pos);
        if (!(state.getBlock() instanceof BucketPickup pickup)
                || !source.isSource()
                || stored.getAmount() > GlassJarBlockEntity.CAPACITY - FluidType.BUCKET_VOLUME) {
            return InteractionResultHolder.fail(stack);
        }
        var dose = new FluidStack(source.getType(), FluidType.BUCKET_VOLUME);
        if (!stored.isEmpty() && !FluidStack.isSameFluidSameComponents(stored, dose)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!canUseAt(level, player, stack, hit, pos.relative(hit.getDirection()))) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        FluidStack filled = dose.copyWithAmount(stored.getAmount() + FluidType.BUCKET_VOLUME);
        if (pickup.pickupBlock(player, level, pos, state).isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }
        SoundEvent sound = pickup.getPickupSound(state).orElse(SoundEvents.BUCKET_FILL);
        level.playSound(null, pos, jarSound(sound), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return InteractionResultHolder.consume(storePickup(stack, player, hand, stored, filled, level.registryAccess()));
    }

    private InteractionResultHolder<ItemStack> pourFluid(Level level, Player player, ItemStack stack, FluidStack stored,
                                                         BlockHitResult hit) {
        var fluid = stored.getFluid();
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var container = state.getBlock() instanceof LiquidBlockContainer liquidContainer
                && state.getFluidState().isEmpty() && liquidContainer.canPlaceLiquid(player, level, pos, state, fluid)
                ? liquidContainer : null;
        BlockPos destination = container != null ? pos : pos.relative(hit.getDirection());
        if (!canUseAt(level, player, stack, hit, destination)) {
            return InteractionResultHolder.fail(stack);
        }
        var fluidType = stored.getFluidType();
        FluidStack dose = stored.copyWithAmount(FluidType.BUCKET_VOLUME);
        var fluidState = fluidType.getStateForPlacement(level, destination, dose);
        var fluidBlock = fluidType.getBlockForFluidState(level, destination, fluidState);
        if (fluidBlock.isAir() || (container == null && !level.getBlockState(destination).canBeReplaced(fluid))) {
            return InteractionResultHolder.fail(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        if (fluidType.isVaporizedOnPlacement(level, destination, dose)) {
            fluidType.onVaporize(player, level, destination, dose);
        } else {
            boolean placed = container != null
                    ? container.placeLiquid(level, destination, state, fluidState)
                    : level.setBlock(destination, fluidBlock, Block.UPDATE_ALL_IMMEDIATE);
            if (!placed) {
                return InteractionResultHolder.fail(stack);
            }
            playTransferSound(level, player, destination, dose, false);
        }

        if (player.hasInfiniteMaterials()) {
            return InteractionResultHolder.consume(stack);
        }
        FluidStack remaining = stored.copyWithAmount(stored.getAmount() - FluidType.BUCKET_VOLUME);
        return InteractionResultHolder.consume(ItemUtils.createFilledResult(stack, player, withFluid(stack, remaining, level.registryAccess())));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        }
        FluidStack fluid = getStoredFluid(stack, registries);
        MutableComponent contents = fluid.isEmpty()
                ? Component.translatable("tooltip.poopsky.glass_jar.empty")
                : Component.translatable("tooltip.poopsky.glass_jar.fluid_amount", fluid.getHoverName(), fluid.getAmount());
        tooltip.add(contents.withStyle(ChatFormatting.GRAY));
    }
}
