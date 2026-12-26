package com.altnoir.poopsky.impl.util;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class PoFluidTank extends FluidStacksResourceHandler {
    protected final int capacity;

    public PoFluidTank(int capacity) {
        super(1, capacity);
        this.capacity = capacity;
    }

    protected void refresh() {
    }

    @Override
    public FluidResource getResource(int index) {
        refresh();
        return super.getResource(index);
    }

    @Override
    public long getAmountAsLong(int index) {
        refresh();
        return super.getAmountAsLong(index);
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        refresh();
        return super.insert(index, resource, amount, transaction);
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        refresh();
        return super.extract(index, resource, amount, transaction);
    }

    public int getCapacity() {
        return capacity;
    }

    public int getFluidAmount() {
        return getAmountAsInt(0);
    }

    public FluidStack getFluid() {
        return getResource(0).toStack(getFluidAmount());
    }

    public boolean isEmpty() {
        return getResource(0).isEmpty();
    }

    public int drain(FluidResource resource, int amount) {
        if (resource.isEmpty() || amount <= 0) return 0;
        try (var transaction = Transaction.openRoot()) {
            int transferred = extract(0, resource, amount, transaction);
            transaction.commit();
            return transferred;
        }
    }

    @Override
    public void serialize(ValueOutput output) {
        var stack = getFluid();
        if (!stack.isEmpty()) output.store("Fluid", FluidStack.CODEC, stack);
    }

    @Override
    public void deserialize(ValueInput input) {
        stacks.set(0, input.read("Fluid", FluidStack.CODEC).orElse(FluidStack.EMPTY));
    }
}
