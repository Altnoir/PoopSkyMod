package com.altnoir.poopsky.client.inventory;

import com.altnoir.poopsky.content.block.entity.RegenerationChamberBlockEntity;
import com.altnoir.poopsky.impl.StoredBody;
import com.altnoir.poopsky.init.PoMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CloneInventoryMenu extends AbstractContainerMenu {
    private final RegenerationChamberBlockEntity chamber;
    private final Container body;

    public CloneInventoryMenu(MenuType<CloneInventoryMenu> type, int id, Inventory player) {
        this(type, id, player, null);
    }

    public CloneInventoryMenu(int id, Inventory player, RegenerationChamberBlockEntity chamber) {
        this(PoMenuTypes.CLONE_INVENTORY.get(), id, player, chamber);
    }

    private CloneInventoryMenu(MenuType<CloneInventoryMenu> type, int id, Inventory player, RegenerationChamberBlockEntity chamber) {
        super(type, id);
        this.chamber = chamber;
        body = chamber == null ? new SimpleContainer(StoredBody.SIZE) : chamber.body();
        for (EquipmentSlot equipment : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            int index = equipment.getIndex();
            addSlot(new Slot(body, 36 + index, 8 + (3 - index) * 18, 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.canEquip(equipment, player.player);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addSlot(new Slot(body, 40, 80, 18));
        addPack(body, 36, 90);
        addPack(player, 121, 179);
    }

    private void addPack(Container inventory, int y, int hotbarY) {
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, 9 + i, 8 + 18 * (i % 9), y + 18 * (i / 9)));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + 18 * i, hotbarY));
    }

    @Override
    public boolean stillValid(Player player) {
        return chamber == null || (!chamber.isRemoved() && chamber.body() == body
                && chamber.getLevel() == player.level() && player.isWithinBlockInteractionRange(chamber.getBlockPos(), 4));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index < StoredBody.SIZE) {
            moved = moveItemStackTo(stack, StoredBody.SIZE, slots.size(), true);
        } else {
            moved = moveItemStackTo(stack, 0, 4, false) || moveItemStackTo(stack, 5, StoredBody.SIZE, false);
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
