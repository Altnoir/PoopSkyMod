package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.content.recipe.CobblestonerRecipe;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CobblestonerBlockEntity extends BlockEntity implements Overclockable {
    private static final int TICKS_PER_OPERATION = 30;
    private static final String DISPLAY_STACK_TAG = "display_stack";
    private static final String PENDING_OUTPUT_TAG = "pending_output";
    // An end matter pair takes precedence even if the other two sides match a base-specific recipe.
    private static final Comparator<RecipeHolder<CobblestonerRecipe>> RECIPE_ORDER = Comparator
            .comparing((RecipeHolder<CobblestonerRecipe> recipe) -> !recipe.value().hasFluidWildcard())
            .thenComparing(recipe -> recipe.value().below().isEmpty())
            .thenComparing(recipe -> recipe.id().toString());

    private final OverclockState overclockState = new OverclockState();
    private @Nullable RecipeHolder<CobblestonerRecipe> activeRecipe;
    private boolean recipeInputsDirty = true;
    private ItemStack displayStack = ItemStack.EMPTY;
    private ItemStack pendingOutput = ItemStack.EMPTY;
    private int progress;

    @Override
    public OverclockState getOverclockState() {
        return overclockState;
    }

    public CobblestonerBlockEntity(BlockPos pos, BlockState state) {
        super(PoBlockEntityType.COBBLESTONER.get(), pos, state);
    }

    public static void tick(Level level, CobblestonerBlockEntity blockEntity) {
        blockEntity.tick(level);
    }

    private static @Nullable Match findMatch(RecipeManager recipes, CobblestonerRecipe.Input input) {
        Match best = null;
        for (var recipe : recipes.recipeMap().byType(PoRecipes.COBBLESTONER.type().get())) {
            if (best != null && RECIPE_ORDER.compare(recipe, best.recipe()) >= 0) {
                continue;
            }
            int pairs = recipe.value().matchingPairs(input);
            if (pairs > 0) {
                best = new Match(recipe, pairs);
            }
        }
        return best;
    }

    private static boolean hasSpace(ResourceHandler<ItemResource> output) {
        for (int slot = 0; slot < output.size(); slot++) {
            var resource = output.getResource(slot);
            if (output.getAmountAsLong(slot) >= output.getCapacityAsLong(slot, resource)) continue;
            if (resource.isEmpty()) return true;
            try (var transaction = Transaction.openRoot()) {
                if (output.insert(slot, resource, 1, transaction) == 1) return true;
            }
        }
        return false;
    }

    private static boolean canInsert(ResourceHandler<ItemResource> output, ItemStack result) {
        try (var transaction = Transaction.openRoot()) {
            return ResourceHandlerUtil.insertStacking(output, ItemResource.of(result), result.getCount(), transaction) == result.getCount();
        }
    }

    public ItemStack getDisplayStack() {
        return displayStack;
    }

    public void invalidateRecipeInputs() {
        recipeInputsDirty = true;
    }

    public void dropPendingOutput(Level level) {
        if (pendingOutput.isEmpty()) {
            return;
        }
        ItemStack stack = pendingOutput;
        pendingOutput = ItemStack.EMPTY;
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.store(DISPLAY_STACK_TAG, ItemStack.OPTIONAL_CODEC, registries.createSerializationContext(NbtOps.INSTANCE), displayStack);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        displayStack = input.read(DISPLAY_STACK_TAG, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        pendingOutput = input.read(PENDING_OUTPUT_TAG, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!pendingOutput.isEmpty()) output.store(PENDING_OUTPUT_TAG, ItemStack.CODEC, pendingOutput);
    }

    private void updateDisplayStack(Level level, ItemStack result) {
        if (ItemStack.matches(displayStack, result)) {
            return;
        }
        displayStack = result.copy();
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    private void tick(Level level) {
        BlockPos above = worldPosition.above();
        ResourceHandler<ItemResource> output = null;
        if (!level.getBlockState(above).isAir()) {
            output = level.getCapability(Capabilities.Item.BLOCK, above, Direction.DOWN);
            if (output == null) {
                updateDisplayStack(level, ItemStack.EMPTY);
                return;
            }
        }
        if (!pendingOutput.isEmpty()) {
            flushPendingOutput(level, output);
            return;
        }

        RecipeManager recipes = level.getServer().getRecipeManager();
        ItemStack checkedResult = ItemStack.EMPTY;
        if (output != null) {
            if (!recipeInputsDirty && activeRecipe != null
                    && recipes.byKey(activeRecipe.id()).orElse(null) == activeRecipe) {
                checkedResult = activeRecipe.value().result();
                if (!canInsert(output, checkedResult)) {
                    updateDisplayStack(level, ItemStack.EMPTY);
                    return;
                }
            } else if (!hasSpace(output)) {
                updateDisplayStack(level, ItemStack.EMPTY);
                return;
            }
        }

        var input = readInput(level);
        if (input == null) {
            recipeInputsDirty = true;
            updateDisplayStack(level, ItemStack.EMPTY);
            return;
        }
        recipeInputsDirty = false;
        var match = findMatch(recipes, input);
        var recipe = match == null ? null : match.recipe();
        if (activeRecipe != recipe) {
            activeRecipe = recipe;
            progress = 0;
        }
        if (match == null) {
            updateDisplayStack(level, ItemStack.EMPTY);
            return;
        }
        ItemStack result = match.recipe().value().result();
        if (output != null && result != checkedResult && !canInsert(output, result)) {
            updateDisplayStack(level, ItemStack.EMPTY);
            return;
        }

        updateDisplayStack(level, result);
        int overclock = updateOverclock(level, worldPosition);
        long work = progress + (long) overclock * match.pairs();
        long operations = work / TICKS_PER_OPERATION;
        progress = (int) (work % TICKS_PER_OPERATION);
        if (operations == 0) {
            return;
        }
        if (output == null) {
            eject(level, result, operations * result.getCount());
        } else {
            outputToContainer(output, result, operations);
        }
    }

    private @Nullable CobblestonerRecipe.Input readInput(Level level) {
        List<BlockState> sides = new ArrayList<>(4);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos side = worldPosition.relative(direction);
            if (!level.hasChunkAt(side)) {
                return null;
            }
            sides.add(level.getBlockState(side));
        }
        return new CobblestonerRecipe.Input(sides, level.getBlockState(worldPosition.below()));
    }

    private void outputToContainer(ResourceHandler<ItemResource> output, ItemStack result, long operations) {
        int resultCount = result.getCount();
        int operationsPerBatch = Math.max(1, result.getMaxStackSize() / resultCount);
        while (operations > 0) {
            int count = (int) Math.min(operations, operationsPerBatch) * resultCount;
            var resource = ItemResource.of(result);
            int accepted;
            try (var trial = Transaction.openRoot()) {
                accepted = ResourceHandlerUtil.insertStacking(output, resource, count, trial);
            }
            int fittingOperations = accepted / resultCount;
            if (fittingOperations == 0) return;
            try (var transaction = Transaction.openRoot()) {
                int transferAmount = fittingOperations * resultCount;
                if (ResourceHandlerUtil.insertStacking(output, resource, transferAmount, transaction) != transferAmount) return;
                transaction.commit();
            }
            if (accepted < count) {
                return;
            }
            operations -= fittingOperations;
        }
    }

    private void flushPendingOutput(Level level, @Nullable ResourceHandler<ItemResource> output) {
        updateDisplayStack(level, ItemStack.EMPTY);
        ItemStack previous = pendingOutput;
        if (output == null) {
            eject(level, previous, previous.getCount());
            pendingOutput = ItemStack.EMPTY;
        } else {
            try (var transaction = Transaction.openRoot()) {
                int inserted = ResourceHandlerUtil.insertStacking(output, ItemResource.of(previous), previous.getCount(), transaction);
                transaction.commit();
                pendingOutput = previous.copyWithCount(previous.getCount() - inserted);
            }
        }
        if (pendingOutput.getCount() != previous.getCount()) {
            setChanged();
        }
    }

    private void eject(Level level, ItemStack result, long count) {
        while (count > 0) {
            int batch = (int) Math.min(count, result.getMaxStackSize());
            ItemStack stack = result.copyWithCount(batch);
            count -= batch;
            DefaultDispenseItemBehavior.spawnItem(level, stack, 6, Direction.UP, worldPosition.getCenter().add(0.0D, 0.7D, 0.0D));
        }
    }

    private record Match(RecipeHolder<CobblestonerRecipe> recipe, int pairs) {
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) dropPendingOutput(level);
    }

}
