package com.altnoir.poopsky.content.block.entity;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.mojang.serialization.MapCodec;
import com.altnoir.poopsky.content.block.PigstyPart;
import com.altnoir.poopsky.content.block.p.PigstyBlock;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class PigstyBlockEntity extends BlockEntity {
    private final PoItemStorage inventory = new PoItemStorage(1) {
        @Override
        public boolean isValid(int slot, ItemResource resource) {
            ItemStack stack = resource.toStack(1);
            return slot == 0 && (stack.is(PoItems.POOP.get()) || stack.is(PoItems.CHILI_POOP.get()));
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            setChanged();
        }
    };

    private final ResourceHandler<ItemResource> output = new RangedResourceHandler<>(inventory, 0, 1) {
        @Override
        public boolean isValid(int slot, ItemResource resource) { return false; }

        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) { return 0; }
    };

    public PigstyBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.PIGSTY.get(), pos, state);
    }

    public static boolean insertProduct(PigstyBlockEntity[] pair, ItemLike item) {
        ItemStack product = new ItemStack(item);
        for (int pass = 0; pass < 2; pass++) {
            for (PigstyBlockEntity part : pair) {
                ItemStack stored = part.inventory.getStackInSlot(0);
                if (stored.isEmpty() == (pass == 0)) continue;
                if (part.inventory.insertItem(0, product, false).isEmpty()) return true;
            }
        }
        return false;
    }

    private static @Nullable PairPositions resolvePairPositions(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PigstyBlock)) return null;
        BlockPos backPos = PigstyBlock.mainPos(state, pos);
        BlockPos frontPos = backPos.relative(state.getValue(PigstyBlock.FACING).getOpposite());
        if (!level.hasChunkAt(backPos) || !level.hasChunkAt(frontPos)) return null;
        BlockState backState = level.getBlockState(backPos);
        BlockState frontState = level.getBlockState(frontPos);
        if (!(backState.getBlock() instanceof PigstyBlock) || !frontState.is(backState.getBlock())
                || backState.getValue(PigstyBlock.PART) != PigstyPart.BACK
                || frontState.getValue(PigstyBlock.PART) != PigstyPart.FRONT
                || backState.getValue(PigstyBlock.FACING) != frontState.getValue(PigstyBlock.FACING)) return null;
        return new PairPositions(backPos, frontPos);
    }

    public ResourceHandler<ItemResource> getOutputHandler() {
        return output;
    }

    private @Nullable PigstyBlockEntity getTarget(int slot) {
        if (slot < 0 || slot >= 2) throw new IndexOutOfBoundsException("Pigsty slot: " + slot);
        PigstyBlockEntity[] pair = getPair();
        return pair == null ? null : pair[slot];
    }

    public @Nullable PigstyBlockEntity[] getPair() {
        Level level = this.level;
        if (level == null || isRemoved()) return null;
        PairPositions positions = resolvePairPositions(level, worldPosition);
        if (positions == null) return null;
        if (!(level.getBlockEntity(positions.back()) instanceof PigstyBlockEntity back)
                || !(level.getBlockEntity(positions.front()) instanceof PigstyBlockEntity front)
                || back.isRemoved() || front.isRemoved()) return null;
        return new PigstyBlockEntity[]{back, front};
    }

    private record PairPositions(BlockPos back, BlockPos front) {
    }

    public void dropContents(Level level, BlockPos pos) {
        ItemStack stack = inventory.extractItem(0, Integer.MAX_VALUE, false);
        if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        output.putChild("inventory", inventory);
        output.store(tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        input.readChild("inventory", inventory);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) dropContents(level, pos);
    }

}
