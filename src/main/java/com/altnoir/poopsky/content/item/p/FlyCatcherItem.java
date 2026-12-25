package com.altnoir.poopsky.content.item.p;

import net.minecraft.server.level.ServerLevel;
import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.content.entity.p.FlyEntity;
import com.altnoir.poopsky.init.FlyTypes;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class FlyCatcherItem extends Item {
    public FlyCatcherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof FlyEntity fly && fly.isAlive() && !fly.isBaby()) {
            if (fly.isVehicle()) {
                return InteractionResult.FAIL;
            }
            Level level = player.level();
            if (!level.isClientSide()) {
                FlyType.Type type = getFlyTypeFromEntity(fly);
                ItemStack flyItem = FlyItem.withType(type);

                if (!player.getInventory().add(flyItem)) {
                    fly.spawnAtLocation((ServerLevel) fly.level(), flyItem);
                }

                level.playSound(null, fly.getX(), fly.getY(), fly.getZ(),
                        PoSoundEvents.ENTITY_FLY_CAPTURE.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);

                if (!player.getAbilities().instabuild) {
                    stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
                }

                fly.dropSaddle();
                fly.discard();
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static FlyType.Type getFlyTypeFromEntity(FlyEntity fly) {
        DyeColor color = fly.getColor();
        return color == DyeColor.WHITE ? FlyTypes.NORMAL.get() : FlyTypes.valueOf(color.name()).get();
    }
}
