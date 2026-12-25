package com.altnoir.poopsky.content.item.p;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.Nullable;

public class PoopSkyWandItem extends Item {
    private static final int RANGE = 88;

    public PoopSkyWandItem(Properties properties) {
        super(properties);
    }

    // BlockItem 已向附近的其他玩家播放放置音效。制杖没有客户端预测放置，只需给操作者补发落点音效。
    private static void playPlacementSound(ServerPlayer player, BlockPos pos) {
        Level level = player.level();
        var type = level.getBlockState(pos).getSoundType(level, pos, player);
        var sound = type.getPlaceSound();
        float volume = (type.getVolume() + 1.0F) / 2.0F;
        Vec3 center = Vec3.atCenterOf(pos);
        if (!player.position().closerThan(center, sound.getRange(volume))) return;
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound),
                SoundSource.BLOCKS, center.x, center.y, center.z, volume, type.getPitch() * 0.8F,
                player.getRandom().nextLong()));
    }

    public static @Nullable Placement findPlacement(Player player) {
        if (!player.onGround() || player.isSpectator() || !player.getAbilities().mayBuild
                || !(player.getMainHandItem().getItem() instanceof PoopSkyWandItem wand)
                || player.getCooldowns().isOnCooldown(wand)) return null;

        Level level = player.level();
        BlockPos origin = player.getOnPos();
        BlockState footing = level.getBlockState(origin);
        if (footing.getCollisionShape(level, origin, CollisionContext.of(player)).isEmpty()) return null;
        var extension = player.getOffhandItem().getItem() instanceof BlockItem held ? held.getBlock() : footing.getBlock();

        Direction forward = player.getDirection();
        float pitch = player.getXRot();
        int rise = pitch < -30 ? 1 : pitch > 30 ? -1 : 0;
        boolean vertical = Math.abs(pitch) > 60;
        Direction face = rise > 0 ? Direction.UP : rise < 0 ? Direction.DOWN : forward;
        // 从起点迈出第一步。向上搭柱时先在身前同高处起步，避开玩家。
        BlockPos.MutableBlockPos cursor = origin.mutable();
        if (vertical && rise > 0) cursor.move(forward).move(Direction.DOWN);
        for (int step = 1; step <= RANGE; step++) {
            if (!vertical) cursor.move(forward);
            cursor.move(0, rise, 0);
            if (!level.isInWorldBounds(cursor) || !level.getWorldBorder().isWithinBounds(cursor)
                    || !level.hasChunkAt(cursor)) return null;

            BlockState current = level.getBlockState(cursor);
            if (current.canBeReplaced()) {
                return checkPlacement(player, cursor.immutable(), face, materialFor(player, footing));
            }
            // 只跨过原有路面或副手选定的建材，不能穿过异种方块在另一侧搭建。
            if (!current.is(footing.getBlock()) && !current.is(extension)) return null;
        }
        return null;
    }

    private static ItemStack materialFor(Player player, BlockState footing) {
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty()) return offhand;

        Item item = footing.getBlock().asItem();
        if (player.hasInfiniteMaterials()) return item.getDefaultInstance();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item) && !stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static @Nullable Placement checkPlacement(Player player, BlockPos pos, Direction face, ItemStack stack) {
        Level level = player.level();
        if (!(stack.getItem() instanceof BlockItem item) || !item.isEnabled(level.enabledFeatures())
                || !item.getBlock().isEnabled(level.enabledFeatures()) || player.getCooldowns().isOnCooldown(item)
                || !level.mayInteract(player, pos) || !player.mayUseItemAt(pos, face, stack)) return null;

        var hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
        var context = new BlockPlaceContext(player, InteractionHand.OFF_HAND, stack, hit);
        if (!context.replacingClickedOnBlock()) return null;
        var placement = item.updatePlacementContext(context);
        if (placement == null || !pos.equals(placement.getClickedPos())) return null;
        var state = item.getBlock().getStateForPlacement(placement);
        if (state == null) return null;
        state = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).apply(state);
        if (!state.canSurvive(level, pos)
                || !level.isUnobstructed(state, pos, CollisionContext.of(player))) return null;
        return new Placement(hit, stack, state);
    }

    // 点击方块和点击空气分别走这两个入口。消费本次点击，避免再触发副手的普通放置。
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        return build(player);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack wand = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(wand);
        return new InteractionResultHolder<>(build(player), wand);
    }

    private InteractionResult build(Player player) {
        if (player.level().isClientSide()) return InteractionResult.SUCCESS;
        Placement placement = findPlacement(player);
        if (placement == null) return InteractionResult.FAIL;

        // 实际落点可能远离准星。先让领地等模组检查该位置，再由 ItemStack 处理放置事件、回滚及扣料。
        var event = CommonHooks.onRightClickBlock(player, InteractionHand.OFF_HAND, placement.pos(), placement.hit());
        if (event.isCanceled() || event.getUseItem().isFalse() || event.getUseBlock().isFalse()) {
            return InteractionResult.FAIL;
        }
        Level level = player.level();
        ItemStack material = placement.material();
        var context = new UseOnContext(level, player, InteractionHand.OFF_HAND, material, placement.hit());
        InteractionResult result = material.useOn(context);
        if (!result.consumesAction()) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer serverPlayer) playPlacementSound(serverPlayer, placement.pos());
        return InteractionResult.CONSUME;
    }

    public record Placement(BlockHitResult hit, ItemStack material, BlockState state) {
        public BlockPos pos() {
            return hit.getBlockPos();
        }
    }
}
