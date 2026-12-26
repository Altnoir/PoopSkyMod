package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.item.PoItemTooltip;
import com.altnoir.poopsky.impl.WormNetwork;
import com.altnoir.poopsky.impl.WormNetwork.Link;
import com.altnoir.poopsky.impl.WormNetwork.Port;
import com.altnoir.poopsky.init.PoComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.UUID;
import java.util.function.Consumer;

public final class RoundwormPipeItem extends Item implements PoItemTooltip {
    private final int kind;

    public RoundwormPipeItem(Properties properties, int kind) {
        super(properties);
        this.kind = kind;
    }

    private static boolean valid(ServerLevel level, Player player, Port port, ItemStack stack) {
        BlockPos pos = port.pos();
        if (!level.isLoaded(pos) || !level.isLoaded(port.machine()) || !level.isInWorldBounds(pos)
                || !level.mayInteract(player, pos) || !level.mayInteract(player, port.machine())
                || !player.mayUseItemAt(pos, port.face(), stack)) return false;
        var state = level.getBlockState(pos);
        return port.equals(Port.at(level, pos)) && state.canSurvive(level, pos);
    }

    public int kind() { return kind; }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(PoComponents.WORM_START) || super.isFoil(stack);
    }

    @Override
    public void appendPoopSkyTooltip(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        CustomData start = stack.get(PoComponents.WORM_START);
        if (start == null) lines.accept(Component.translatable("gui.poopsky.worm.hint"));
        else lines.accept(Component.translatable("gui.poopsky.worm.start",
                BlockPos.of(start.copyTag().getLongOr("Pos", 0)).toShortString()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !stack.has(PoComponents.WORM_START)) return InteractionResult.PASS;
        stack.remove(PoComponents.WORM_START);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.mayBuild()) return InteractionResult.FAIL;
        BlockPos pos = context.getClickedPos();
        Port end = Port.at(context.getLevel(), pos);
        if (end == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (valid(level, player, end, stack)) {
            CustomData data = stack.get(PoComponents.WORM_START);
            if (!player.isShiftKeyDown() || data == null) {
                CompoundTag tag = new CompoundTag();
                tag.putString("Dim", level.dimension().identifier().toString());
                tag.putLong("Pos", end.pos().asLong());
                tag.putInt("Face", end.face().ordinal());
                stack.set(PoComponents.WORM_START, CustomData.of(tag));
                player.sendOverlayMessage(Component.translatable("gui.poopsky.worm.start", end.pos().toShortString()));
                return InteractionResult.CONSUME;
            }
            CompoundTag tag = data.copyTag();
            Port start = new Port(BlockPos.of(tag.getLongOr("Pos", 0L)), Direction.from3DDataValue(tag.getIntOr("Face", 0)));
            if (tag.getStringOr("Dim", "").equals(level.dimension().identifier().toString())
                    && connect(level, player, start, end, stack)) return InteractionResult.CONSUME;
        }
        player.sendOverlayMessage(Component.translatable("gui.poopsky.worm.invalid", WormNetwork.RANGE));
        return InteractionResult.FAIL;
    }

    private boolean connect(ServerLevel level, Player player, Port a, Port b, ItemStack stack) {
        if (a.pos().equals(b.pos()) || a.machine().equals(b.machine())
                || a.pos().distSqr(b.pos()) > WormNetwork.RANGE * WormNetwork.RANGE || !valid(level, player, a, stack)) return false;
        WormNetwork network = WormNetwork.get(level);
        if (network.links(a.pos()).size() >= WormNetwork.LIMIT || network.links(b.pos()).size() >= WormNetwork.LIMIT) return false;
        for (Link link : network.links(a.pos())) {
            if (link.kind == kind && link.other(a.pos()).equals(b)) return false;
        }
        Link link = new Link(UUID.randomUUID(), a, b, kind, !player.isCreative());
        network.add(link);
        network.update(level, link);
        stack.consume(1, player);
        return true;
    }
}
