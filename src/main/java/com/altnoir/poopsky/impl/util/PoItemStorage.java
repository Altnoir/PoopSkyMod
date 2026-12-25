package com.altnoir.poopsky.impl.util;

import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class PoItemStorage extends ItemStacksResourceHandler {
    public PoItemStorage(int slots) {
        super(slots);
    }

    public ItemStack getStackInSlot(int slot) {
        return getResource(slot).toStack(getAmountAsInt(slot));
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        set(slot, ItemResource.of(stack), stack.getCount());
    }

    public int getSlotLimit(int slot) {
        return getCapacity(slot, getResource(slot));
    }

    public boolean isItemValid(int slot, ItemStack stack) {
        return isValid(slot, ItemResource.of(stack));
    }

    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        try (var transaction = Transaction.openRoot()) {
            int inserted = insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
            if (!simulate) transaction.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemResource resource = getResource(slot);
        if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        try (var transaction = Transaction.openRoot()) {
            int extracted = extract(slot, resource, amount, transaction);
            if (!simulate) transaction.commit();
            return resource.toStack(extracted);
        }
    }

    @Override
    public void deserialize(ValueInput input) {
        if (input.keySet().contains("Items")) {
            input.listOrEmpty("Items", ItemStackWithSlot.CODEC).forEach(slot -> {
                if (slot.isValidInContainer(size())) stacks.set(slot.slot(), slot.stack());
            });
        } else {
            super.deserialize(input);
        }
    }
}
