package com.altnoir.poopsky.content.item.p;

import com.altnoir.poopsky.content.block.PenroseReceiverPart;
import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.content.block.p.PenroseReceiverBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class PenroseReceiverItem extends BlockItem {
    public PenroseReceiverItem(Block block, Properties properties) {
        super(block, properties);
    }

    private static BlockPos baseFromAnchor(BlockPos anchor, Direction face) {
        return face.getAxis().isHorizontal() ? anchor.relative(face) : anchor;
    }

    private static void rollback(ServerLevel level, List<BlockSnapshot> changed, int snapshotStart) {
        boolean capturing = level.captureBlockSnapshots;
        boolean restoring = level.restoringBlockSnapshots;
        level.captureBlockSnapshots = false;
        level.restoringBlockSnapshots = true;
        try {
            for (BlockSnapshot snapshot : changed.reversed()) {
                snapshot.restore();
            }
            level.capturedBlockSnapshots.subList(snapshotStart, level.capturedBlockSnapshots.size()).clear();
        } finally {
            level.captureBlockSnapshots = capturing;
            level.restoringBlockSnapshots = restoring;
        }
    }

    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        if (context.getItemInHand().has(DataComponents.BLOCK_STATE)) {
            return null;
        }
        Direction face = context.getClickedFace();
        BlockPos anchor = face.getAxis().isHorizontal() ? context.getClickedPos().below() : context.getClickedPos();
        if (!canPlaceStructure(context, baseFromAnchor(anchor, face))) {
            return null;
        }
        return BlockPlaceContext.at(context, anchor, face);
    }

    private boolean canPlaceStructure(BlockPlaceContext context, BlockPos base) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && !player.mayBuild()) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-1, 0, -1), base.offset(1, 2, 1))) {
            if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.hasChunkAt(pos) || player != null && !level.mayInteract(player, pos)) {
                return false;
            }
            BlockState existing = level.getBlockState(pos);
            if (PenroseReceiverPart.isOpening(pos.subtract(base))) {
                if (!existing.isAir()) return false;
            } else if (existing.hasBlockEntity() || !existing.getFluidState().isEmpty()
                    || !BlockPlaceContext.at(context, pos, context.getClickedFace()).replacingClickedOnBlock()) {
                return false;
            }
        }
        CollisionContext collision = player == null ? CollisionContext.empty() : CollisionContext.of(player);
        for (PenroseReceiverPart part : PenroseReceiverPart.PARTS) {
            if (!level.isUnobstructed(getBlock().defaultBlockState().setValue(PenroseReceiverBlock.PART, part),
                    part.at(base), collision)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        BlockPos anchor = context.getClickedPos();
        BlockPos base = baseFromAnchor(anchor, context.getClickedFace());
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return super.placeBlock(context, state);
        }
        UUID structure = UUID.randomUUID();
        int snapshotStart = level.capturedBlockSnapshots.size();
        List<BlockSnapshot> changed = new ArrayList<>(PenroseReceiverPart.PARTS.size());
        // Put the anchor first so NeoForge's multi-place event reports the clicked block.
        List<PenroseReceiverPart> parts = new ArrayList<>(PenroseReceiverPart.PARTS);
        parts.sort((first, second) -> Boolean.compare(second.at(base).equals(anchor), first.at(base).equals(anchor)));
        for (PenroseReceiverPart part : parts) {
            BlockPos pos = part.at(base);
            BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, pos, Block.UPDATE_ALL);
            if (!level.setBlock(pos, state.setValue(PenroseReceiverBlock.PART, part), Block.UPDATE_ALL)) {
                rollback(level, changed, snapshotStart);
                return false;
            }
            changed.add(snapshot);
            if (!(level.getBlockEntity(pos) instanceof PenroseReceiverBlockEntity member)) {
                rollback(level, changed, snapshotStart);
                return false;
            }
            member.link(structure);
        }
        return true;
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
                                                 ItemStack stack, BlockState state) {
        return false;
    }
}
