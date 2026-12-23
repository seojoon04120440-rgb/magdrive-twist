package com.magdrive_twist.momentum;

import com.cardistry_deck.item.CardistryDeckItem;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.trick_chip.item.TrickChipItem;
import net.minecraft.item.ItemStack;

/** 콤보를 이어 가는 세 무기. */
public enum Weapon {
	NONE, CUBE, CARD, CHIP;

	public static Weapon of(ItemStack stack) {
		return stack.getItem() instanceof MagDriveCubeItem ? CUBE : stack.getItem() instanceof CardistryDeckItem ? CARD : stack.getItem() instanceof TrickChipItem ? CHIP : NONE;
	}
}
