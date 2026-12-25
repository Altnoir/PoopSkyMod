package com.altnoir.poopsky.init;

import com.altnoir.poopsky.content.block.abs.AbstractToiletBlock;
import com.altnoir.poopsky.content.entity.p.BlackHoleEntity;
import com.altnoir.poopsky.content.entity.p.PoopTntEntity;
import com.altnoir.poopsky.content.item.p.JinKeLaItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.gameevent.GameEvent;

public final class PoDispenserBehaviors {
    private PoDispenserBehaviors() {
    }

    public static void register() {
        DispenserBlock.registerProjectileBehavior(PoItems.POOP_BALL);
        DispenserBlock.registerProjectileBehavior(PoItems.SEA_POOP_BALL);
        DispenserBlock.registerProjectileBehavior(PoItems.WITHER_POOP_BALL);
        DispenserBlock.registerProjectileBehavior(PoItems.GACHAPON);
        DispenserBlock.registerBehavior(PoBlocks.BLACK_HOLE.asItem(), PoDispenserBehaviors::dispenseBlackHole);
        DispenserBlock.registerBehavior(PoBlocks.SHIT.asItem(), ArmorItem.DISPENSE_ITEM_BEHAVIOR);
        DispenserBlock.registerBehavior(PoBlocks.CHILI_SHIT.asItem(), ArmorItem.DISPENSE_ITEM_BEHAVIOR);
        DispenserBlock.registerBehavior(PoBlocks.GOLDEN_SHIT.asItem(), ArmorItem.DISPENSE_ITEM_BEHAVIOR);
        DispenserBlock.registerBehavior(PoItems.POOP.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource blockSource, ItemStack item) {
                this.setSuccess(true);
                Level level = blockSource.level();
                BlockPos pos = targetPos(blockSource);

                if (!BoneMealItem.applyBonemeal(item, level, pos, null) && !BoneMealItem.growWaterPlant(item, level, pos, null)) {
                    this.setSuccess(false);
                } else if (!level.isClientSide()) {
                    level.levelEvent(1505, pos, 15);
                }
                return item;
            }
        });
        DispenserBlock.registerBehavior(PoItems.JINKELA.get(), new OptionalDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource blockSource, ItemStack item) {
                boolean success = false;
                if (blockSource.level() instanceof ServerLevel serverLevel) {
                    BlockPos pos = targetPos(blockSource);
                    success = JinKeLaItem.tryApplyToBlock(serverLevel, pos, serverLevel.getBlockState(pos));
                }
                this.setSuccess(success);
                if (success) {
                    item.shrink(1);
                }
                return item;
            }
        });
        DispenserBlock.registerBehavior(PoBlocks.POP.asItem(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource blockSource, ItemStack item) {
                Level level = blockSource.level();
                BlockPos pos = targetPos(blockSource);

                PoopTntEntity tnt = new PoopTntEntity(level, pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, null);
                level.addFreshEntity(tnt);
                level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.ENTITY_PLACE, pos);
                item.shrink(1);
                return item;
            }
        });
        DispenseItemBehavior filledBucketBehavior = new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

            @Override
            protected ItemStack execute(BlockSource blockSource, ItemStack item) {
                DispensibleContainerItem container = (DispensibleContainerItem) item.getItem();
                BlockPos pos = targetPos(blockSource);
                Level level = blockSource.level();
                if (container.emptyContents(null, level, pos, null, item)) {
                    container.checkExtraContent(null, level, item, pos);
                    return this.consumeWithRemainder(blockSource, item, new ItemStack(Items.BUCKET));
                }
                return fallback.dispense(blockSource, item);
            }
        };
        DispenserBlock.registerBehavior(PoItems.URINE_BUCKET.get(), filledBucketBehavior);
        DispenserBlock.registerBehavior(PoItems.END_MATTER_BUCKET.get(), filledBucketBehavior);

        DispenseItemBehavior glassBottleBehavior = DispenserBlock.DISPENSER_REGISTRY.get(Items.GLASS_BOTTLE);
        DispenseItemBehavior fillBottleBehavior = new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource blockSource, ItemStack item) {
                BlockPos pos = targetPos(blockSource);
                Level level = blockSource.level();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.6F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
                var bottle = level.getFluidState(pos).is(PoFluids.END_MATTER.get())
                        ? PoItems.END_MATTER_BOTTLE.get() : PoItems.URINE_BOTTLE.get();
                return this.consumeWithRemainder(blockSource, item, new ItemStack(bottle));
            }
        };
        DispenserBlock.registerBehavior(Items.GLASS_BOTTLE, (blockSource, item) -> {
            var fluidState = blockSource.level().getFluidState(targetPos(blockSource));
            if (fluidState.isSource() && (fluidState.is(PoFluids.URINE.get()) || fluidState.is(PoFluids.END_MATTER.get()))) {
                return fillBottleBehavior.dispense(blockSource, item);
            }
            return glassBottleBehavior.dispense(blockSource, item);
        });

        AbstractToiletBlock.dispenserToiletExplosion(Items.FLINT_AND_STEEL, (toilet, level, pos, stack) ->
                stack.hurtAndBreak(1, level, null, player -> {
                }));
        AbstractToiletBlock.dispenserToiletExplosion(Items.FIRE_CHARGE, (toilet, level, pos, stack) -> stack.shrink(1));
    }

    private static ItemStack dispenseBlackHole(BlockSource source, ItemStack stack) {
        ServerLevel level = source.level();
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        if (facing != Direction.DOWN) {
            // Normal removal drops the full inventory, including the stack selected by the dispenser.
            if (level.destroyBlock(source.pos(), false)) {
                level.playSound(null, source.pos(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
                return ItemStack.EMPTY;
            }
            return stack;
        }

        Position muzzle = DispenserBlock.getDispensePosition(source);
        BlackHoleEntity blackHole = new BlackHoleEntity(PoEntityType.BLACK_HOLE.get(), level);
        // Start the entire projectile below the dispenser so its first sweep only cuts the path beneath it.
        double bottomY = source.pos().getY() - (double) blackHole.getBbHeight();
        blackHole.setPos(muzzle.x(), bottomY, muzzle.z());
        blackHole.shoot(0.0, -1.0, 0.0, 1.1F, 0.0F);
        if (level.addFreshEntity(blackHole)) {
            stack.shrink(1);
            level.levelEvent(LevelEvent.SOUND_DISPENSER_PROJECTILE_LAUNCH, source.pos(), 0);
            level.levelEvent(LevelEvent.PARTICLES_SHOOT_SMOKE, source.pos(), facing.get3DDataValue());
        } else {
            level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, source.pos(), 0);
        }
        return stack;
    }

    private static BlockPos targetPos(BlockSource blockSource) {
        Direction facing = blockSource.state().getValue(DispenserBlock.FACING);
        return blockSource.pos().relative(facing);
    }
}
