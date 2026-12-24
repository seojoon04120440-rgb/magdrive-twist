package com.trick_casino.gear;

import com.trick_casino.registry.CasinoItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** 장비 두 칸과 인벤토리. */
public class GearScreenHandler extends ScreenHandler {
	public static final int GEAR_X = 80, GLOVES_Y = 26, BAND_Y = 52, INVENTORY_Y = 104;
	private final Inventory gear;

	public GearScreenHandler(int syncId, PlayerInventory inventory) {
		this(syncId, inventory, new SimpleInventory(2));
	}

	public GearScreenHandler(int syncId, PlayerInventory inventory, Inventory gear) {
		super(CasinoItems.GEAR_SCREEN, syncId);
		this.gear = gear;
		for (int i = 0; i < 2; i++) {
			int index = i;
			addSlot(new Slot(gear, i, GEAR_X, i == 0 ? GLOVES_Y : BAND_Y) {
				@Override
				public boolean canInsert(ItemStack stack) {
					return stack.getItem() instanceof GearItem item && item.slot == index;
				}

				@Override
				public int getMaxItemCount() {
					return 1;
				}
			});
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
		}
	}

	@Override
	public ItemStack quickMove(PlayerEntity player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasStack()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getStack(), before = stack.copy();
		boolean moved = index < 2 ? insertItem(stack, 2, slots.size(), true) : stack.getItem() instanceof GearItem ? insertItem(stack, 0, 2, false) : index < 29 ? insertItem(stack, 29, 38, false) : insertItem(stack, 2, 29, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setStack(ItemStack.EMPTY);
		} else {
			slot.markDirty();
		}
		return before;
	}

	@Override
	public boolean canUse(PlayerEntity player) {
		return player.isAlive();
	}
}
