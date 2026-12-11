package com.altnoir.poopsky.client.inventory;

import com.altnoir.poopsky.content.block.entity.PenroseReceiverBlockEntity;
import com.altnoir.poopsky.init.PoMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class PenroseReceiverMenu extends AbstractContainerMenu {
    private static final int DATA_COUNT = 5;
    private final ContainerData data;
    private final @Nullable PenroseReceiverBlockEntity controller;
    private final @Nullable BlockPos openedAt;

    public PenroseReceiverMenu(MenuType<PenroseReceiverMenu> type, int id, Inventory inventory) {
        this(type, id, null, null);
    }

    public PenroseReceiverMenu(int id, PenroseReceiverBlockEntity controller, BlockPos openedAt) {
        this(PoMenuTypes.PENROSE_RECEIVER.get(), id, controller, openedAt.immutable());
    }

    private PenroseReceiverMenu(MenuType<PenroseReceiverMenu> type, int id,
                                @Nullable PenroseReceiverBlockEntity controller, @Nullable BlockPos openedAt) {
        super(type, id);
        this.controller = controller;
        this.openedAt = openedAt;
        data = controller == null ? new SimpleContainerData(DATA_COUNT) : new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> controller.getDisplayedPenroseMaterials();
                    case 1 -> controller.getPenrosePower();
                    case 2 -> (int) controller.getPreviousOutput();
                    case 3 -> (int) (controller.getPreviousOutput() >>> 32);
                    case 4 -> controller.hasActiveBlackHole() ? 1 : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
        addDataSlots(data);
    }

    public int getMaterials() {
        return data.get(0);
    }

    public int getPower() {
        return data.get(1);
    }

    public long getPreviousOutput() {
        return ((long) data.get(3) << 32) | Integer.toUnsignedLong(data.get(2));
    }

    public boolean hasActiveBlackHole() {
        return data.get(4) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        if (controller == null) {
            return true;
        }
        var level = controller.getLevel();
        return level != null && level == player.level() && openedAt != null
                && player.canInteractWithBlock(openedAt, 4.0) && controller.isOperational();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
