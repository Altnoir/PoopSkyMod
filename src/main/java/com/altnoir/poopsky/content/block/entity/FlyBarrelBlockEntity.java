package com.altnoir.poopsky.content.block.entity;

import com.altnoir.poopsky.impl.util.PoItemStorage;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import com.mojang.serialization.MapCodec;
import com.altnoir.poopsky.client.inventory.FlyBarrelMenu;
import com.altnoir.poopsky.content.item.p.FlyItem;
import com.altnoir.poopsky.content.recipe.FlyBarrelRecipe;
import com.altnoir.poopsky.content.recipe.PFlyRecipes;
import com.altnoir.poopsky.impl.util.BlockEntityUtil;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

public class FlyBarrelBlockEntity extends BlockEntity implements MenuProvider, Overclockable {
    private final OverclockState overclockState = new OverclockState();

    @Override
    public OverclockState getOverclockState() {
        return overclockState;
    }

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT_1 = 1;
    public static final int SLOT_OUTPUT_2 = 2;
    public static final int SLOT_OUTPUT_3 = 3;
    public static final int SLOT_OUTPUT_4 = 4;
    public static final int TOTAL_SLOTS = 5;
    public static final int FLUID_CAPACITY = 8000;
    private static final int TOILET_PULL_INTERVAL = 20;

    private static final int BASE_TICK_INTERVAL = 850;  // 基础生产间隔（tick），1只苍蝇=42.5秒
    private static final int STACK_BONUS_PER_ITEM = 10;  // 输入堆叠每多1个减少的tick数（0.5秒=10tick）
    private static final int MIN_INTERVAL = 20;          // 最快生产间隔（1秒=20tick）
    private static final Direction[] TOILET_DIRECTIONS = {
            Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    private final FluidTank fluidTank = new FluidTank(FLUID_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            BlockEntityUtil.syncToClient(FlyBarrelBlockEntity.this, Block.UPDATE_ALL);
        }
    };

    private int progress = 0;
    private final int toiletPullOffset;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> FlyBarrelBlockEntity.this.progress;
                case 1 -> FlyBarrelBlockEntity.this.currentInterval;
                case 2 -> FlyBarrelBlockEntity.this.fluidTank.getFluidAmount();
                case 3 -> BuiltInRegistries.FLUID.getId(FlyBarrelBlockEntity.this.fluidTank.getFluid().getFluid());
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                FlyBarrelBlockEntity.this.progress = value;
            } else if (index == 1) {
                FlyBarrelBlockEntity.this.currentInterval = value;
            }
        }

        @Override
        public int getCount() {
            return 4;
        }
    };
    private int currentInterval = BASE_TICK_INTERVAL;
    @Nullable private Identifier activeRecipe;
    @Nullable private FlyBarrelRecipe cachedRecipe;
    private FluidStack requiredFluid = FluidStack.EMPTY;
    private ItemStack productTemplate = ItemStack.EMPTY;

    private final PoItemStorage itemHandler = new PoItemStorage(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
            BlockEntityUtil.syncToClient(FlyBarrelBlockEntity.this, Block.UPDATE_ALL);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            if (slot == SLOT_INPUT) return !resource.isEmpty() && FlyItem.isFlyItem(resource.toStack(1));
            return false;
        }

        @Override
        protected int getCapacity(int slot, ItemResource resource) {
            return Math.min(slot == SLOT_INPUT ? 88 : 64, resource.getMaxStackSize());
        }
    };

    // 自动化：上面/侧面 = 输入（只接受苍蝇）
    private final ResourceHandler<ItemResource> topSideHandler = new RangedResourceHandler<>(itemHandler, SLOT_INPUT, SLOT_INPUT + 1) {
        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return super.isValid(slot, resource) && !resource.isEmpty() && FlyItem.isFlyItem(resource.toStack(1));
        }

        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };

    // 自动化：下面 = 输出（只允许提取）
    private final ResourceHandler<ItemResource> bottomHandler = new RangedResourceHandler<>(itemHandler, SLOT_OUTPUT_1, TOTAL_SLOTS) {
        @Override
        public boolean isValid(int slot, ItemResource resource) {
            return false;
        }

        @Override
        public int insert(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int insert(ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };

    public FlyBarrelBlockEntity(BlockPos pos, BlockState blockState) {
        super(PoBlockEntityType.FLY_BARREL.get(), pos, blockState);
        this.toiletPullOffset = Math.floorMod(pos.hashCode(), TOILET_PULL_INTERVAL);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, FlyBarrelBlockEntity be) {
        if (level.isClientSide()) return;

        if (be.fluidTank.getFluidAmount() < be.fluidTank.getCapacity()
                && level.getGameTime() % TOILET_PULL_INTERVAL == be.toiletPullOffset) {
            be.pullFromToilets(level, pos);
        }

        ItemStack inputStack = be.itemHandler.getStackInSlot(SLOT_INPUT);
        if (inputStack.isEmpty() || !FlyItem.isFlyItem(inputStack)) {
            be.progress = 0;
            be.activeRecipe = null;
            be.currentInterval = BASE_TICK_INTERVAL;
            return;
        }

        var holder = PFlyRecipes.getBarrelRecipe(level, FlyItem.getFlyType(inputStack), be.fluidTank.getFluid()).orElse(null);
        if (holder == null) return;
        if (!holder.id().equals(be.activeRecipe)) {
            be.progress = 0;
            be.activeRecipe = holder.id().identifier();
            be.setChanged();
        }
        FlyBarrelRecipe recipe = holder.value();
        // The recipe object changes on reload even when the ID stays the same.
        if (be.cachedRecipe != recipe) {
            be.cachedRecipe = recipe;
            be.requiredFluid = recipe.fluidInputs().toStack();
            be.productTemplate = recipe.resultStack();
        }
        FluidStack required = be.requiredFluid;
        ItemStack product = be.productTemplate;
        if (!FluidStack.isSameFluidSameComponents(be.fluidTank.getFluid(), required)
                || be.fluidTank.getFluidAmount() < required.getAmount()
                || product.isEmpty() || !be.canInsert(product)) return;

        // 堆叠加速：输入堆叠每多1个减少0.5秒（10tick）
        int stackBonus = (inputStack.getCount() - 1) * STACK_BONUS_PER_ITEM;
        be.currentInterval = Math.max(MIN_INTERVAL, BASE_TICK_INTERVAL - stackBonus);
        be.progress += be.updateOverclock(level, pos);

        while (be.progress >= be.currentInterval) {
            if (!be.fluidTank.getFluid().is(required.getFluid())
                    || be.fluidTank.getFluidAmount() < required.getAmount() || !be.canInsert(product)) {
                be.progress = 0;
                break;
            }
            be.produce(product, required);
            be.progress -= be.currentInterval;
            be.pullFromToilets(level, pos);
        }

        if (level.getRandom().nextDouble() < 0.005) {
            level.playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, PoSoundEvents.BLOCK_FLY_BARREL_WORK.get(), SoundSource.BLOCKS, 1.0F, 1.2F);
        }

        // Progress is persistent, but only inventory and tank changes affect neighbors.
        level.blockEntityChanged(pos);
    }

    private void pullFromToilets(Level level, BlockPos pos) {
        for (Direction direction : TOILET_DIRECTIONS) {
            int space = fluidTank.getCapacity() - fluidTank.getFluidAmount();
            if (space <= 0) return;

            BlockPos neighborPos = pos.relative(direction);
            if (!level.hasChunkAt(neighborPos) || !(level.getBlockEntity(neighborPos) instanceof ToiletBlockEntity toilet)
                    || toilet.isEndPortal()) {
                continue;
            }

            var source = toilet.getFluidHandler();
            FluidStack available = source.drain(space, IFluidHandler.FluidAction.SIMULATE);
            int accepted = fluidTank.fill(available, IFluidHandler.FluidAction.SIMULATE);
            if (accepted > 0) {
                FluidStack extracted = source.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                fluidTank.fill(extracted, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    private boolean canInsert(ItemStack product) {
        int remaining = product.getCount();
        for (int i = SLOT_OUTPUT_1; i <= SLOT_OUTPUT_4; i++) {
            ItemStack current = itemHandler.getStackInSlot(i);
            if (current.isEmpty()) {
                remaining -= Math.min(itemHandler.getSlotLimit(i), product.getMaxStackSize());
            } else if (ItemStack.isSameItemSameComponents(current, product)) {
                remaining -= Math.max(0, Math.min(itemHandler.getSlotLimit(i), current.getMaxStackSize()) - current.getCount());
            }
            if (remaining <= 0) return true;
        }
        return false;
    }

    private void produce(ItemStack product, FluidStack required) {
        fluidTank.drain(required, IFluidHandler.FluidAction.EXECUTE);
        ItemStack toInsert = product.copy();
        for (int i = SLOT_OUTPUT_1; i <= SLOT_OUTPUT_4; i++) {
            toInsert = tryInsert(i, toInsert);
            if (toInsert.isEmpty()) break;
        }
    }

    private ItemStack tryInsert(int slot, ItemStack stack) {
        ItemStack current = getStackInSlot(slot);
        if (current.isEmpty()) {
            int amount = Math.min(stack.getCount(), Math.min(itemHandler.getSlotLimit(slot), stack.getMaxStackSize()));
            itemHandler.setStackInSlot(slot, stack.copyWithCount(amount));
            stack.shrink(amount);
            return stack;
        }
        if (ItemStack.isSameItemSameComponents(current, stack)) {
            int space = Math.min(itemHandler.getSlotLimit(slot), current.getMaxStackSize()) - current.getCount();
            int toAdd = Math.min(space, stack.getCount());
            if (toAdd > 0) {
                current.grow(toAdd);
                setStackInSlot(slot, current);
                stack.shrink(toAdd);
            }
        }
        return stack;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.poopsky.fly_barrel");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new FlyBarrelMenu(id, playerInventory, createContainerProxy(), data);
    }

    private Container createContainerProxy() {
        return new SimpleContainer(TOTAL_SLOTS) {
            @Override
            public ItemStack getItem(int slot) {
                return getStackInSlot(slot);
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                setStackInSlot(slot, stack);
            }

            @Override
            public ItemStack removeItem(int slot, int amount) {
                return extractItem(slot, amount, false);
            }

            @Override
            public ItemStack removeItemNoUpdate(int slot) {
                ItemStack stack = getStackInSlot(slot);
                setStackInSlot(slot, ItemStack.EMPTY);
                return stack;
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return isItemValid(slot, stack);
            }

            @Override
            public void setChanged() {
                FlyBarrelBlockEntity.this.setChanged();
            }

            @Override
            public boolean stillValid(Player player) {
                return Container.stillValidBlockEntity(FlyBarrelBlockEntity.this, player);
            }

            @Override
            public void stopOpen(ContainerUser containerUser) {
                super.stopOpen(containerUser);
                if (level != null && !level.isClientSide()) {
                    level.playSound(null, worldPosition, PoSoundEvents.BLOCK_FLY_BARREL_CLOSE.get(), SoundSource.BLOCKS, 0.5F, 0.7F);
                }
            }

            @Override
            public int getContainerSize() {
                return TOTAL_SLOTS;
            }

            @Override
            public boolean isEmpty() {
                for (int i = 0; i < TOTAL_SLOTS; i++) {
                    if (!getStackInSlot(i).isEmpty()) return false;
                }
                return true;
            }
        };
    }

    public ItemStacksResourceHandler getItemHandler() {
        return itemHandler;
    }

    public IFluidHandler getFluidHandler() {
        return fluidTank;
    }

    public ResourceHandler<ItemResource> getTopSideHandler() {
        return topSideHandler;
    }

    public ResourceHandler<ItemResource> getBottomHandler() {
        return bottomHandler;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        HolderLookup.Provider registries = level.registryAccess();
        output.putChild("inventory", itemHandler);
        tag.putInt("progress", progress);
        if (activeRecipe != null) tag.putString("active_recipe", activeRecipe.toString());
        output.putChild("fluid", fluidTank);
        output.store(tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        HolderLookup.Provider registries = input.lookup();
        input.readChild("inventory", itemHandler);
        progress = tag.getIntOr("progress", 0);
        activeRecipe = Identifier.tryParse(tag.getStringOr("active_recipe", ""));
        input.readChild("fluid", fluidTank);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
