package com.magdrive_twist.momentum;

import com.cardistry_deck.item.CardistryDeckItem;
import com.flipping_balisong.item.FlippingBalisongItem;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.trick_chip.item.TrickChipItem;
import com.trick_pen.item.TrickPenItem;
import com.trick_yoyo.item.TrickYoyoItem;
import net.minecraft.item.ItemStack;

/** 콤보를 이어 가는 여섯 무기. */
public enum Weapon {
	NONE, CUBE, CARD, CHIP, YOYO, BALISONG, PEN;

	public static Weapon of(ItemStack stack) {
		return stack.getItem() instanceof MagDriveCubeItem ? CUBE : stack.getItem() instanceof CardistryDeckItem ? CARD : stack.getItem() instanceof TrickChipItem ? CHIP : stack.getItem() instanceof TrickYoyoItem ? YOYO : stack.getItem() instanceof FlippingBalisongItem ? BALISONG : stack.getItem() instanceof TrickPenItem ? PEN : NONE;
	}
}
