package com.altnoir.poopsky.content.block.entity;

import net.minecraft.core.HolderLookup;
import com.altnoir.poopsky.impl.util.PoItemStorage;
import net.minecraft.nbt.CompoundTag;
import com.altnoir.poopsky.client.inventory.BreedingChestMenu;
import com.altnoir.poopsky.content.FlyType;
import com.altnoir.poopsky.content.item.p.FlyItem;
import com.altnoir.poopsky.content.recipe.BreedingChestRecipe;
import com.altnoir.poopsky.content.recipe.PFlyRecipes;
import com.altnoir.poopsky.impl.PoTags;
import com.altnoir.poopsky.impl.util.BlockEntityUtil;
import com.altnoir.poopsky.init.PoBlockEntityType;
import com.altnoir.poopsky.init.PoSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class BreedingChestBlockEntity extends BlockEntity implements MenuProvider, Overclockable {
    private final OverclockState overclockState = new OverclockState();

    @Override
    public OverclockState getOverclockState() {
        return overclockState;
    }

    public static final int SLOT_FECES = 0;
    public static final int SLOT_FLY_1 = 1;
    public static final int SLOT_FLY_2 = 2;
    public static final int SLOT_OUTPUT_1 = 3;
    public static final int SLOT_OUTPUT_2 = 4;
    public static final int SLOT_OUTPUT_3 = 5;
    public static final int TOTAL_SLOTS = 6;

    private static final int BASE_TICK_INTERVAL = 1200; // 基础繁殖间隔（tick）
    private static final int SCAN_INTERVAL = 80;         // 环境扫描间隔（tick）
    private static final int SCAN_RANGE = 2;             // 扫描范围（5x5x5）

    private static final int SCAN_EDGE = (SCAN_RANGE << 1) + 1;
    private static final int SCAN_BLOCKS_PER_TICK = 10;
    private static final int TOTAL_SCAN_BLOCKS = SCAN_EDGE * SCAN_EDGE * SCAN_EDGE;
    private int progress = 0;
    private int currentInterval = BASE_TICK_INTERVAL;
    private int currentPoopBonus = 0;
    private int currentMaggotsBonus = 0;
    private int scanCooldown = 0;
    private int scanIndex = -1;
    private int scanPoop;
    private int scanMaggots;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> BreedingChestBlockEntity.this.progress;
                case 1 -> BreedingChestBlockEntity.this.currentInterval;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                BreedingChestBlockEntity.this.progress = value;
            } else if (index == 1) {
                BreedingChestBlockEntity.this.currentInterval = value;
            }
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    private final PoItemStorage itemHandler = new PoItemStorage(TOTAL_SLOTS) {
        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
            BlockEntityUtil.syncToClient(BreedingChestBlockEntity.this, Block.UPDATE_ALL);
        }

        @Override
        public boolean isValid(int slot, ItemResource resource) {
            ItemStack stack = resource.toStack(1);
            if (slot == SLOT_FECES) return BreedingChestRecipe.materialLevel(stack) > 0;
            if (slot == SLOT_FLY_1 || slot == SLOT_FLY_2) return FlyItem.isFlyItem(stack);
            return false;
        }

        @Override
        protected int getCapacity(int slot, ItemResource resource) {
            if (slot == SLOT_FECES) return Math.min(88, resource.getMaxStackSize());
            if (slot == SLOT_FLY_1 || slot == SLOT_FLY_2) return 1;
            return resource.getMaxStackSize();
        }
    };

    // 自动化：上面/侧面 = 输入（粪便 + 苍蝇）
    private final ResourceHandler<ItemResource> topSideHandler = new RangedResourceHandler<>(itemHandler, SLOT_FECES, SLOT_FECES + 1) {
        @Override
        public int extract(int slot, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }
    };

    // 自动化：下面 = 输出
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

    public BreedingChestBlockEntity(BlockPos pos, BlockState blockState) {
        super(PoBlockEntityType.BREEDING_CHEST.get(), pos, blockState);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BreedingChestBlockEntity be) {
        if (level.isClientSide()) return;

        ItemStack fly1 = be.getStackInSlot(SLOT_FLY_1);
        ItemStack fly2 = be.getStackInSlot(SLOT_FLY_2);
        ItemStack feces = be.getStackInSlot(SLOT_FECES);

        if (fly1.isEmpty() || fly2.isEmpty() || feces.isEmpty()) {
            be.progress = 0;
            be.currentInterval = BASE_TICK_INTERVAL;
            return;
        }

        if (!FlyItem.isFlyItem(fly1) || !FlyItem.isFlyItem(fly2)) {
            be.progress = 0;
            be.currentInterval = BASE_TICK_INTERVAL;
            return;
        }

        // 所有输出槽满则停止
        if (be.areOutputsFull()) return;

        int materialLevel = BreedingChestRecipe.materialLevel(feces);
        FlyType.Type type1 = FlyItem.getFlyType(fly1);
        FlyType.Type type2 = FlyItem.getFlyType(fly2);
        var match = PFlyRecipes.findBreedingMatch(level, type1, type2, materialLevel);
        if (!match.canBreed()) {
            be.progress = 0;
            be.currentInterval = BASE_TICK_INTERVAL;
            return;
        }

        if (be.scanIndex >= 0) {
            be.continueScan(level, pos);
        }

        if (be.scanIndex < 0 && be.scanCooldown <= 0) {
            be.scanCooldown = SCAN_INTERVAL;
            be.startScan();
            be.continueScan(level, pos);
        } else {
            be.scanCooldown--;
        }

        // 检查粪便数量是否满足当前产量需求
        int neededFeces = 1 + be.currentMaggotsBonus;
        if (feces.getCount() < neededFeces) {
            be.progress = 0;
            be.currentInterval = BASE_TICK_INTERVAL;
            return;
        }

        be.currentInterval = Math.max(20, BASE_TICK_INTERVAL - be.currentPoopBonus * 10);
        be.progress += be.updateOverclock(level, pos);

        while (be.progress >= be.currentInterval) {
            if (be.itemHandler.getStackInSlot(SLOT_FECES).getCount() < neededFeces || be.areOutputsFull()) {
                be.progress = 0;
                break;
            }
            if (!be.breed(type1, type2, match, neededFeces)) {
                be.progress = 0;
                break;
            }
            be.progress -= be.currentInterval;
        }

        if (level.getRandom().nextDouble() < 0.005) {
            level.playSound(null, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, PoSoundEvents.BLOCK_BREEDING_CHEST_WORK.get(), SoundSource.BLOCKS, 1.0F, 1.2F);
        }

        level.blockEntityChanged(pos);
    }

    private void startScan() {
        scanIndex = 0;
        scanPoop = 0;
        scanMaggots = 0;
    }

    private void continueScan(Level level, BlockPos pos) {
        int checked = 0;
        BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();
        while (checked < SCAN_BLOCKS_PER_TICK && scanIndex < TOTAL_SCAN_BLOCKS) {
            int index = scanIndex++;
            int dz = index % SCAN_EDGE - SCAN_RANGE;
            int dy = (index / SCAN_EDGE) % SCAN_EDGE - SCAN_RANGE;
            int dx = index / (SCAN_EDGE * SCAN_EDGE) - SCAN_RANGE;
            checkPos.setWithOffset(pos, dx, dy, dz);
            if (!checkPos.equals(pos)) {
                BlockState state = level.getBlockState(checkPos);
                if (state.is(PoTags.Blocks.BREEDING_CHEST_ACCELERATOR)) {
                    scanPoop++;
                }
                if (state.is(PoTags.Blocks.BREEDING_CHEST_PARALLELISM)) {
                    scanMaggots++;
                }
            }
            checked++;
        }

        if (scanIndex >= TOTAL_SCAN_BLOCKS) {
            scanIndex = -1;
            currentPoopBonus = scanPoop;
            currentMaggotsBonus = scanMaggots;
        }
    }

    private boolean areOutputsFull() {
        for (int i = SLOT_OUTPUT_1; i <= SLOT_OUTPUT_3; i++) {
            ItemStack stack = itemHandler.getStackInSlot(i);
            if (stack.isEmpty() || stack.getCount() < Math.min(stack.getMaxStackSize(), itemHandler.getSlotLimit(i))) return false;
        }
        return true;
    }

    private boolean breed(FlyType.Type first, FlyType.Type second, PFlyRecipes.BreedingMatch match, int foodCost) {
        // Stage the complete batch before consuming food. Partly filled slots may hold incompatible fly types.
        ItemStack[] outputs = new ItemStack[SLOT_OUTPUT_3 - SLOT_OUTPUT_1 + 1];
        for (int i = 0; i < outputs.length; i++) {
            outputs[i] = itemHandler.getStackInSlot(SLOT_OUTPUT_1 + i).copy();
        }
        int offspring = foodCost * match.offspringPerFood();
        for (int i = 0; i < offspring; i++) {
            ItemStack child = FlyItem.withType(match.roll(level, first, second));
            if (!insertChild(outputs, child)) return false;
        }

        ItemStack food = itemHandler.getStackInSlot(SLOT_FECES);
        itemHandler.setStackInSlot(SLOT_FECES, food.copyWithCount(food.getCount() - foodCost));
        for (int i = 0; i < outputs.length; i++) {
            int slot = SLOT_OUTPUT_1 + i;
            if (!ItemStack.matches(itemHandler.getStackInSlot(slot), outputs[i])) {
                itemHandler.setStackInSlot(slot, outputs[i]);
            }
        }
        return true;
    }

    private boolean insertChild(ItemStack[] outputs, ItemStack child) {
        for (int i = 0; i < outputs.length; i++) {
            ItemStack stack = outputs[i];
            if (stack.isEmpty()) {
                outputs[i] = child;
                return true;
            }
            int limit = Math.min(stack.getMaxStackSize(), itemHandler.getSlotLimit(SLOT_OUTPUT_1 + i));
            if (stack.getCount() < limit && ItemStack.isSameItemSameComponents(stack, child)) {
                stack.grow(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.poopsky.breeding_chest");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new BreedingChestMenu(id, playerInventory, createContainerProxy(), data);
    }

    private Container createContainerProxy() {
        return new SimpleContainer(TOTAL_SLOTS) {
            @Override
            public ItemStack getItem(int slot) {
                return getStackInSlot(slot);
            }

            @Override
            public void setItem(int slot, ItemStack stack) {
                if (!stack.isEmpty() && stack.getCount() > itemHandler.getCapacityAsInt(slot, ItemResource.of(stack))) {
                    stack = stack.copy();
                    stack.setCount(itemHandler.getCapacityAsInt(slot, ItemResource.of(stack)));
                }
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
                BreedingChestBlockEntity.this.setChanged();
            }

            @Override
            public boolean stillValid(Player player) {
                return Container.stillValidBlockEntity(BreedingChestBlockEntity.this, player);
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

    public ResourceHandler<ItemResource> getTopSideHandler() {
        return topSideHandler;
    }

    public ResourceHandler<ItemResource> getBottomHandler() {
        return bottomHandler;
    }

    public ItemStack getStackInSlot(int slot) {
        ItemResource resource = itemHandler.getResource(slot);
        long amount = itemHandler.getAmountAsLong(slot);
        return resource.isEmpty() || amount <= 0 ? ItemStack.EMPTY : resource.toStack((int) amount);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            itemHandler.set(slot, ItemResource.EMPTY, 0);
        } else {
            itemHandler.set(slot, ItemResource.of(stack), stack.getCount());
        }
    }

    private ItemStack extractItem(int slot, int amount, boolean simulate) {
        ItemResource resource = itemHandler.getResource(slot);
        if (resource.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = itemHandler.extract(slot, resource, amount, tx);
            if (!simulate) tx.commit();
            return resource.toStack(extracted);
        }
    }

    private boolean isItemValid(int slot, ItemStack stack) {
        return itemHandler.isValid(slot, ItemResource.of(stack));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        itemHandler.serialize(output.child("inventory"));
        output.putInt("progress", progress);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
