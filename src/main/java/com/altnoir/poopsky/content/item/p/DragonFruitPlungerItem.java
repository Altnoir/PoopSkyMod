package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.item.PToolTiers;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class DragonFruitPlungerItem extends DiggerItem {
    private static final int BLOCK_BREAK_EFFECT = 2001;
    private boolean miningArea;

    public DragonFruitPlungerItem(Properties properties) {
        super(PToolTiers.MILOS, PoTags.Blocks.PLUNGER_MINEABLE, properties);
    }

    public static List<BlockPos> adjacentMiningTargets(Level level, Player player, ItemStack stack, BlockHitResult hit) {
        BlockPos center = hit.getBlockPos();
        if (!canMine(stack, level, center, level.getBlockState(center))) return List.of();
        Direction.Axis axis = hit.getDirection().getAxis();
        List<BlockPos> targets = new ArrayList<>(8);
        for (int u = -1; u <= 1; u++) {
            for (int v = -1; v <= 1; v++) {
                if (u == 0 && v == 0) continue;
                BlockPos target = switch (axis) {
                    case X -> center.offset(0, u, v);
                    case Y -> center.offset(u, 0, v);
                    case Z -> center.offset(u, v, 0);
                };
                if (level.isInWorldBounds(target) && level.hasChunkAt(target)
                        && level.getWorldBorder().isWithinBounds(target) && level.mayInteract(player, target)
                        && player.canInteractWithBlock(target, 1.0D)
                        && canMine(stack, level, target, level.getBlockState(target))) {
                    targets.add(target);
                }
            }
        }
        return targets;
    }

    private static boolean canMine(ItemStack stack, Level level, BlockPos pos, BlockState state) {
        return !state.isAir() && stack.isCorrectToolForDrops(state) && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean mined = super.mineBlock(stack, level, state, pos, miner);
        if (miningArea || stack.isEmpty() || !(miner instanceof ServerPlayer player)
                || player.getMainHandItem() != stack || !stack.isCorrectToolForDrops(state)) {
            return mined;
        }
        if (!(player.pick(player.blockInteractionRange() + 1.0D, 1.0F, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) {
            return mined;
        }

        // Adjacent breaks reenter mineBlock to handle their own durability, but must not expand again.
        miningArea = true;
        try {
            for (BlockPos target : adjacentMiningTargets(level, player, stack, hit)) {
                if (stack.isEmpty() || player.getMainHandItem() != stack) break;
                BlockState neighbor = level.getBlockState(target);
                if (canMine(stack, level, target, neighbor) && player.gameMode.destroyBlock(target)
                        && level.getBlockState(target) != neighbor) {
                    // Vanilla excludes the miner, who only predicts the center block breaking.
                    player.connection.send(new ClientboundLevelEventPacket(BLOCK_BREAK_EFFECT, target, Block.getId(neighbor), false));
                }
            }
        } finally {
            miningArea = false;
        }
        return mined;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND || !player.mayBuild()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos center = context.getClickedPos();
        if (!level.mayInteract(player, center)) {
            return InteractionResult.FAIL;
        }

        ItemStack material = player.getOffhandItem();
        if (material.isEmpty()) {
            return InteractionResult.PASS;
        }

        BlockState target = level.getBlockState(center);
        var input = new SingleRecipeInput(material);
        var match = level.getRecipeManager().getAllRecipesFor(PoRecipes.ANAL_PRESSING.type().get()).stream()
                .filter(holder -> target.is(holder.value().replaceTarget()) && holder.value().matches(input, level))
                .min(Comparator.comparing(holder -> holder.id()))
                .orElse(null);
        if (match == null) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }

        var face = context.getClickedFace();
        boolean changed = match.value().applyConversion(level, center, face.getAxis(),
                pos -> level.getWorldBorder().isWithinBounds(pos) && level.mayInteract(player, pos)
                        && player.mayUseItemAt(pos, face, stack));
        if (!changed) {
            return InteractionResult.FAIL;
        }

        material.consume(1, player);
        player.awardStat(Stats.ITEM_USED.get(this));
        var impact = context.getClickLocation();
        serverLevel.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(),
                SoundSource.BLOCKS, 4.0F, 0.7F);
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, impact.x, impact.y, impact.z, 1, 0, 0, 0, 0);
        return InteractionResult.CONSUME;
    }
}
