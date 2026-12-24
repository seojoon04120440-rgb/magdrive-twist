package com.trick_casino.gear;

import com.trick_casino.registry.CasinoItems;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** 장비 세 칸과 인벤토리. */
public class GearScreenHandler extends ScreenHandler {
	public static final int GEAR_X = 80, GLOVES_Y = 19, BAND_Y = 45, TAROT_Y = 71, INVENTORY_Y = 108, SLOTS = GearInventory.SLOTS;
	private final Inventory gear;

	public GearScreenHandler(int syncId, PlayerInventory inventory) {
		this(syncId, inventory, new SimpleInventory(SLOTS));
	}

	public GearScreenHandler(int syncId, PlayerInventory inventory, Inventory gear) {
		super(CasinoItems.GEAR_SCREEN, syncId);
		this.gear = gear;
		for (int i = 0; i < SLOTS; i++) {
			int index = i;
			addSlot(new Slot(gear, i, GEAR_X, GLOVES_Y + i * 26) {
				@Override
				public boolean canInsert(ItemStack stack) {
					return index == GearInventory.TAROT ? stack.getItem() instanceof TarotItem : stack.getItem() instanceof GearItem item && item.slot == index;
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
		boolean moved = index < SLOTS ? insertItem(stack, SLOTS, slots.size(), true) : stack.getItem() instanceof GearItem || stack.getItem() instanceof TarotItem ? insertItem(stack, 0, SLOTS, false) : index < SLOTS + 27 ? insertItem(stack, SLOTS + 27, SLOTS + 36, false) : insertItem(stack, SLOTS, SLOTS + 27, false);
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
