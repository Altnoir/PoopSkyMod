package com.altnoir.poopsky.content.effect;

import com.altnoir.poopsky.content.recipe.AnalPressingRecipe;
import com.altnoir.poopsky.impl.util.PoopTntUtil;
import com.altnoir.poopsky.init.PoEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

public class OnTheVergeEffect extends MobEffect {
    public OnTheVergeEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    private static boolean tryPress(Player player) {
        Level level = player.level();
        BlockPos pos = player.blockPosition().below();
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return false;

        BlockPos center = pos.below();
        ItemStack input = new ItemStack(level.getBlockState(pos).getBlock());
        var recipe = AnalPressingRecipe.find(level, input, level.getBlockState(center));
        if (recipe == null || !recipe.applyConversion(level, player, center, Direction.Axis.Y,
                target -> level.getWorldBorder().isWithinBounds(target) && level.mayInteract(player, target))) {
            return false;
        }
        level.removeBlock(pos, false);
        level.explode(player, player.getX(), player.getY(0.0625), player.getZ(), 2, Level.ExplosionInteraction.NONE);
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity livingEntity, int amplifier) {
        Level level = livingEntity.level();
        boolean result = false;
        boolean pressed = false;

        if (!level.isClientSide) {
            int duration = Objects.requireNonNull(livingEntity.getEffect(PoEffects.ON_THE_VERGE)).getDuration();
            boolean openTheDoor = false;

            if (livingEntity instanceof Player player) {
                if (player.isShiftKeyDown()) {
                    pressed = player.hasEffect(PoEffects.INTESTINAL_SPASM) && tryPress(player);
                    openTheDoor = true;
                    result = true;
                } else if (duration <= 1) {
                    openTheDoor = true;
                    result = true;
                }
            }
            if (amplifier >= 1 && duration > 200 && livingEntity.tickCount % 20 == 0) {
                openTheDoor = true;
            }
            Vec3 vec3 = livingEntity.getDeltaMovement().add(new Vec3(0, 1.6, 0));
            if (openTheDoor) {
                livingEntity.setDeltaMovement(vec3);
                ServerPlayer hiddenPlayer = null;
                if (livingEntity instanceof ServerPlayer serverPlayer) {
                    serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
                    hiddenPlayer = serverPlayer;
                } else {
                    livingEntity.hasImpulse = true;
                }
                int radius = Math.min(18, amplifier + 2);
                PoopTntUtil.triggerExplosion(livingEntity, radius, hiddenPlayer);
            }
        }

        if (result) {
            livingEntity.removeEffect(PoEffects.ON_THE_VERGE);
        }
        if (pressed) {
            livingEntity.removeEffect(PoEffects.INTESTINAL_SPASM);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
