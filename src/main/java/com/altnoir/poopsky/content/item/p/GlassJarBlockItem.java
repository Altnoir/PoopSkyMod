package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.block.abs.AbstractCompooperBlock;
import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.GlassJarBlockEntity;
import com.altnoir.poopsky.content.item.PoItemTooltip;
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
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public class GlassJarBlockItem extends BlockItem implements PoItemTooltip {
    public GlassJarBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    private static @Nullable BlockHitResult getSourceHit(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        return hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).isSource() ? hit : null;
    }

    private static boolean canUseAt(Level level, Player player, ItemStack stack, BlockPos pos, Direction face) {
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.mayInteract(player, pos) && player.mayUseItemAt(pos, face, stack);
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

    private static void playPickupSound(Level level, Player player, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, jarSound(sound), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
    }

    private static SoundEvent jarSound(SoundEvent sound) {
        if (sound == SoundEvents.BUCKET_FILL) {
            return PoSoundEvents.BLOCK_GLASS_JAR_FILL.get();
        }
        if (sound == SoundEvents.BUCKET_FILL_LAVA) {
            return PoSoundEvents.BLOCK_GLASS_JAR_FILL_LAVA.get();
        }
        return sound;
    }

    public static ItemStack withFluid(ItemStack stack, FluidStack fluid, HolderLookup.Provider registries) {
        ItemStack result = stack.copyWithCount(1);
        if (fluid.isEmpty()) {
            result.remove(DataComponents.BLOCK_ENTITY_DATA);
            return result;
        }
        CompoundTag tank = new CompoundTag();
        tank.store("Fluid", FluidStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE), fluid);
        CompoundTag contents = new CompoundTag();
        contents.put("tank", tank);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        output.store(contents);
        setBlockEntityData(result, PoBlockEntityType.GLASS_JAR.get(), output);
        return result;
    }

    public static FluidStack getStoredFluid(ItemStack stack, HolderLookup.Provider registries) {
        return getStoredFluidTag(stack).read("Fluid", FluidStack.CODEC, registries.createSerializationContext(NbtOps.INSTANCE)).orElse(FluidStack.EMPTY);
    }

    private static CompoundTag getStoredFluidTag(ItemStack stack) {
        return stack.get(DataComponents.BLOCK_ENTITY_DATA) == null ? new CompoundTag()
                : stack.get(DataComponents.BLOCK_ENTITY_DATA).copyTagWithoutId().getCompoundOrEmpty("tank");
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || player.isSecondaryUseActive() || stack.isEmpty()
                || !isEnabled(level.enabledFeatures()) || player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.PASS;
        }

        // The normal block hit can be behind a liquid source. Scoop it before interacting with that block.
        InteractionHand hand = context.getHand();
        BlockHitResult source = getSourceHit(level, player);
        InteractionResult result;
        if (source != null) {
            result = pickUpFluid(level, player, hand, stack, source);
        } else {
            BlockPos pos = context.getClickedPos();
            Direction face = context.getClickedFace();
            if (level.getBlockState(pos).getBlock() instanceof AbstractToiletBlock) return InteractionResult.PASS;
            var handler = level.getCapability(Capabilities.Fluid.BLOCK, pos, face);
            if (handler == null) {
                handler = AbstractCompooperBlock.bucketFluidHandler(level, pos);
            }
            if (handler == null) {
                return InteractionResult.PASS;
            }
            if (!canUseAt(level, player, stack, pos, face)) {
                return InteractionResult.FAIL;
            }
            result = pickUpFromContainer(level, player, hand, stack, pos, handler);
        }
        if (result instanceof InteractionResult.Success success && success.heldItemTransformedTo() != null) {
            player.setItemInHand(hand, success.heldItemTransformedTo());
        }
        return result;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        return player == null || player.isSecondaryUseActive() ? super.useOn(context) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        BlockHitResult source = getSourceHit(level, player);
        if (source == null) {
            return InteractionResult.PASS;
        }
        var result = pickUpFluid(level, player, hand, stack, source);
        if (result == InteractionResult.FAIL) {
            // Consume the click so a failed attempt cannot fall through to the off hand.
            return InteractionResult.CONSUME;
        }
        if (!level.isClientSide() && result instanceof InteractionResult.Success success && success.wasItemInteraction()) {
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return result;
    }

    private InteractionResult pickUpFromContainer(Level level, Player player, InteractionHand hand,
                                                                   ItemStack stack, BlockPos pos, ResourceHandler<FluidResource> handler) {
        var registries = level.registryAccess();
        FluidStack stored = getStoredFluid(stack, registries);
        int amount = Math.min(FluidType.BUCKET_VOLUME, GlassJarBlockEntity.CAPACITY - stored.getAmount());
        if (amount <= 0) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        var jar = new FluidStacksResourceHandler(1, GlassJarBlockEntity.CAPACITY);
        if (!stored.isEmpty()) {
            jar.set(0, FluidResource.of(stored), stored.getAmount());
        }
        var moved = ResourceHandlerUtil.moveFirst(handler, jar, resource -> stored.isEmpty() || resource.matches(stored), amount, null);
        if (moved == null) {
            return InteractionResult.FAIL;
        }
        var pickedUp = moved.resource().toStack(moved.amount());
        var sound = pickedUp.getFluidType().getSound(player, level, pos, SoundActions.BUCKET_FILL);
        if (sound == null) {
            sound = pickedUp.is(FluidTags.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL;
        }
        playPickupSound(level, player, pos, sound);
        return InteractionResult.CONSUME.heldItemTransformedTo(storePickup(stack, player, hand, stored, FluidUtil.getStack(jar, 0), registries));
    }

    private InteractionResult pickUpFluid(Level level, Player player, InteractionHand hand,
                                                           ItemStack stack, BlockHitResult hit) {
        FluidStack stored = getStoredFluid(stack, level.registryAccess());
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var source = level.getFluidState(pos);
        if (!(state.getBlock() instanceof BucketPickup pickup)
                || !source.isSource()
                || stored.getAmount() > GlassJarBlockEntity.CAPACITY - FluidType.BUCKET_VOLUME) {
            return InteractionResult.FAIL;
        }
        var dose = new FluidStack(source.getType(), FluidType.BUCKET_VOLUME);
        if (!stored.isEmpty() && !FluidStack.isSameFluidSameComponents(stored, dose)) {
            return InteractionResult.FAIL;
        }
        if (!canUseAt(level, player, stack, pos, hit.getDirection())) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        FluidStack filled = dose.copyWithAmount(stored.getAmount() + FluidType.BUCKET_VOLUME);
        if (pickup.pickupBlock(player, level, pos, state).isEmpty()) {
            return InteractionResult.FAIL;
        }
        playPickupSound(level, player, pos, pickup.getPickupSound(state).orElse(SoundEvents.BUCKET_FILL));
        return InteractionResult.CONSUME.heldItemTransformedTo(storePickup(stack, player, hand, stored, filled, level.registryAccess()));
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        HolderLookup.Provider registries = context.registries();
        if (registries == null) {
            registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        }
        FluidStack fluid = getStoredFluid(stack, registries);
        MutableComponent contents = fluid.isEmpty()
                ? Component.translatable("tooltip.poopsky.glass_jar.empty")
                : Component.translatable("tooltip.poopsky.glass_jar.fluid_amount", fluid.getHoverName(), fluid.getAmount());
        tooltip.accept(contents.withStyle(ChatFormatting.GRAY));
    }
}
