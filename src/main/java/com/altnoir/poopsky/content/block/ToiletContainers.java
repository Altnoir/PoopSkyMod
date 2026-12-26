package com.altnoir.poopsky.content.block;

import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.block.entity.GlassJarBlockEntity;
import com.altnoir.poopsky.content.item.p.GlassJarBlockItem;
import com.altnoir.poopsky.impl.PoAdvancements;
import com.altnoir.poopsky.init.PoBlocks;
import com.altnoir.poopsky.init.PoItems;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import org.jetbrains.annotations.Nullable;

import static net.neoforged.neoforge.fluids.FluidType.BUCKET_VOLUME;

/** Hand transfers change the block at most once; glass bottles sample fluids without draining them. Automation only sees the block entity's renewable source. */
public final class ToiletContainers {
    private ToiletContainers() {}

    public static InteractionResult interact(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || player.isSecondaryUseActive()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        ToiletFluid current = ToiletFluid.of(state);
        Transfer transfer = plan(level, held, current);
        if (transfer == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (transfer.result.isEmpty() || !player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (current == ToiletFluid.EMPTY && !ToiletFluid.property(state).getPossibleValues().contains(transfer.next)) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        var toilet = (AbstractToiletBlock) state.getBlock();
        if (transfer.next != current && current != ToiletFluid.END_MATTER
                && !toilet.changeFluid(level, pos, state, transfer.next)) {
            return InteractionResult.FAIL;
        }
        boolean filling = current == ToiletFluid.EMPTY;
        if (filling && transfer.next == ToiletFluid.WATER && held.is(Items.WATER_BUCKET)) {
            PoAdvancements.TOILET_SINK.award(player);
        }
        if (current == ToiletFluid.END_MATTER && held.is(Items.GLASS_BOTTLE)) {
            PoAdvancements.BOTTLED_VOID.award(player);
        }
        boolean urineBucket = filling ? held.is(PoItems.URINE_BUCKET.get())
                : current == ToiletFluid.URINE && held.is(Items.BUCKET);
        if (!filling || !player.hasInfiniteMaterials()) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, transfer.result));
        }
        level.playSound(null, pos, transfer.sound, SoundSource.BLOCKS, 1.0F, urineBucket ? 0.6F : 1.0F);
        level.gameEvent(player, filling ? GameEvent.FLUID_PLACE : GameEvent.FLUID_PICKUP, pos);
        return InteractionResult.CONSUME;
    }

    @Nullable
    private static Transfer plan(Level level, ItemStack held, ToiletFluid current) {
        if (held.getItem() instanceof GlassJarBlockItem) return jar(level, held, current);
        if (held.is(PoBlocks.COMPOOPER.get().asItem())) {
            var block = switch (current) {
                case URINE -> PoBlocks.URINE_COMPOOPER.get();
                case LAVA -> PoBlocks.LAVA_COMPOOPER.get();
                case WATER -> PoBlocks.WATER_COMPOOPER.get();
                default -> null;
            };
            return new Transfer(ToiletFluid.EMPTY, block == null ? ItemStack.EMPTY : new ItemStack(block),
                    current == ToiletFluid.LAVA ? PoSoundEvents.BLOCK_COMPOOPER_BUCKET_FILL_LAVA.get()
                            : PoSoundEvents.BLOCK_COMPOOPER_BUCKET_FILL.get());
        }
        if (held.is(Items.GLASS_BOTTLE)) {
            ItemStack bottle = switch (current) {
                case URINE -> PoItems.URINE_BOTTLE.get().getDefaultInstance();
                case END_MATTER -> PoItems.END_MATTER_BOTTLE.get().getDefaultInstance();
                case WATER -> PotionContents.createItemStack(Items.POTION, Potions.WATER);
                default -> ItemStack.EMPTY;
            };
            return new Transfer(current, bottle, SoundEvents.BOTTLE_FILL);
        }
        if (held.is(PoItems.URINE_BOTTLE.get())) return bottle(ToiletFluid.URINE, current);
        if (held.is(Items.POTION) && held.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
            return bottle(ToiletFluid.WATER, current);
        }
        if (held.is(Items.BUCKET)) {
            ItemStack result = current == ToiletFluid.EMPTY ? ItemStack.EMPTY : current.fluid().getBucket().getDefaultInstance();
            return pickup(current, result);
        }
        if (held.is(Items.WATER_BUCKET)) return pour(current, ToiletFluid.WATER, new ItemStack(Items.BUCKET));
        if (held.is(Items.LAVA_BUCKET)) return pour(current, ToiletFluid.LAVA, new ItemStack(Items.BUCKET));
        if (held.is(PoItems.URINE_BUCKET.get())) return pour(current, ToiletFluid.URINE, new ItemStack(Items.BUCKET));
        return capability(held, current);
    }

    private static Transfer bottle(ToiletFluid fluid, ToiletFluid current) {
        return new Transfer(fluid, current == ToiletFluid.EMPTY ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY,
                SoundEvents.BOTTLE_EMPTY);
    }

    private static Transfer jar(Level level, ItemStack held, ToiletFluid current) {
        var registries = level.registryAccess();
        FluidStack stored = GlassJarBlockItem.getStoredFluid(held, registries);
        if (current == ToiletFluid.EMPTY) {
            if (stored.getAmount() < BUCKET_VOLUME) return pickup(current, ItemStack.EMPTY);
            var rest = stored.copyWithAmount(stored.getAmount() - BUCKET_VOLUME);
            return pour(current, contents(stored), GlassJarBlockItem.withFluid(held, rest, registries));
        }
        if ((!stored.isEmpty() && (!stored.is(current.fluid()) || !stored.getComponentsPatch().isEmpty()))
                || stored.getAmount() > GlassJarBlockEntity.CAPACITY - BUCKET_VOLUME) {
            return pickup(current, ItemStack.EMPTY);
        }
        var filled = new FluidStack(current.fluid(), stored.getAmount() + BUCKET_VOLUME);
        return pickup(current, GlassJarBlockItem.withFluid(held, filled, registries));
    }

    // Simulate against a detached container, never the live renewable tank.
    @Nullable
    private static Transfer capability(ItemStack held, ToiletFluid current) {
        var container = new ItemStacksResourceHandler(1);
        container.set(0, ItemResource.of(held), 1);
        var handler = ItemAccess.forHandlerIndexStrict(container, 0).getCapability(Capabilities.Fluid.ITEM);
        if (handler == null) return null;

        var tank = new FluidStacksResourceHandler(1, BUCKET_VOLUME);
        if (current == ToiletFluid.EMPTY) {
            int moved = ResourceHandlerUtil.move(handler, tank, resource -> true, BUCKET_VOLUME, null);
            if (moved != BUCKET_VOLUME) return pickup(current, ItemStack.EMPTY);
            return pour(current, contents(FluidUtil.getStack(tank, 0)), container.getResource(0).toStack(container.getAmountAsInt(0)));
        }
        tank.set(0, FluidResource.of(current.fluid()), BUCKET_VOLUME);
        int moved = ResourceHandlerUtil.move(tank, handler, resource -> true, BUCKET_VOLUME, null);
        return pickup(current, moved > 0 ? container.getResource(0).toStack(container.getAmountAsInt(0)) : ItemStack.EMPTY);
    }

    private static ToiletFluid contents(FluidStack fluid) {
        if (fluid.getComponentsPatch().isEmpty()) {
            if (fluid.is(ToiletFluid.WATER.fluid())) return ToiletFluid.WATER;
            if (fluid.is(ToiletFluid.LAVA.fluid())) return ToiletFluid.LAVA;
            if (fluid.is(ToiletFluid.URINE.fluid())) return ToiletFluid.URINE;
        }
        return ToiletFluid.EMPTY;
    }

    private static Transfer pickup(ToiletFluid current, ItemStack result) {
        return new Transfer(ToiletFluid.EMPTY, result,
                current == ToiletFluid.LAVA ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL);
    }

    private static Transfer pour(ToiletFluid current, ToiletFluid fluid, ItemStack result) {
        if (current != ToiletFluid.EMPTY || fluid == ToiletFluid.EMPTY) result = ItemStack.EMPTY;
        return new Transfer(fluid, result, fluid == ToiletFluid.LAVA ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY);
    }

    private record Transfer(ToiletFluid next, ItemStack result, SoundEvent sound) {}
}
