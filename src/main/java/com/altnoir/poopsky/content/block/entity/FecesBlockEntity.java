package com.altnoir.poopsky.content.block.entity;

import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.mojang.serialization.MapCodec;
import com.altnoir.poopsky.init.PoBlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FecesBlockEntity extends BlockEntity {
    private static final int WOBBLE_EVENT = 1;
    private static final int INSERT_WOBBLE_TICKS = 7;
    private final PoItemStorage inventory = new PoItemStorage(1) {
        @Override
        protected int getCapacity(int slot, ItemResource resource) {
            return 99;
        }

        @Override
        protected void onContentsChanged(int slot, ItemStack previousContents) {
            setChanged();
        }
    };
    private long wobbleStart;
    private int wobbleDuration;

    public FecesBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.FECES.get(), pos, state);
    }

    public ResourceHandler<ItemResource> getInventory() {
        return inventory;
    }

    public boolean insertOne(ItemStack stack) {
        return inventory.insertItem(0, stack.copyWithCount(1), false).isEmpty();
    }

    public float fullness() {
        ItemStack stack = inventory.getStackInSlot(0);
        return stack.isEmpty() ? 0.0F : (float) stack.getCount() / stack.getMaxStackSize();
    }

    public void dropContents() {
        if (level != null && !level.isClientSide()) {
            ItemStack stack = inventory.extractItem(0, Integer.MAX_VALUE, false);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
    }

    public void wobble(boolean inserted) {
        if (level != null && !level.isClientSide()) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), WOBBLE_EVENT, inserted ? 1 : 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id != WOBBLE_EVENT || level == null) return super.triggerEvent(id, value);
        if (level.isClientSide()) {
            wobbleStart = level.getGameTime();
            wobbleDuration = value == 1 ? INSERT_WOBBLE_TICKS : 10;
        }
        return true;
    }

    public float wobbleProgress(long gameTime, float partialTick) {
        return wobbleDuration == 0 ? 1.0F : (gameTime - wobbleStart + partialTick) / wobbleDuration;
    }

    public boolean wasInsertionSuccessful() {
        return wobbleDuration == INSERT_WOBBLE_TICKS;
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
        dropContents();
    }

}
