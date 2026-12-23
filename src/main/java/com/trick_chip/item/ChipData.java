package com.trick_chip.item;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.MathHelper;

/** 칩의 NBT. 스킨은 가진 덱을 따라 저절로 정해진다. */
public final class ChipData {
	private ChipData() {
	}

	public static int skin(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		return nbt == null ? 0 : MathHelper.clamp(nbt.getInt("chipSkin"), 0, DeckConfig.SKINS - 1);
	}

	public static int combo(ItemStack stack) {
		NbtCompound nbt = stack.getNbt();
		return nbt == null ? 0 : MathHelper.clamp(nbt.getInt("chipCombo"), 0, 2);
	}

	public static void setCombo(ItemStack stack, int combo) {
		stack.getOrCreateNbt().putInt("chipCombo", combo);
	}

	/** 손에 든 덱, 핫바, 나머지 순서로 찾은 첫 덱의 뒷면. 덱이 없으면 클래식 레드. */
	public static int deckSkin(PlayerEntity player) {
		if (player.getOffHandStack().getItem() instanceof CardistryDeckItem) {
			return DeckData.read(player.getOffHandStack()).backDesign;
		}
		PlayerInventory inventory = player.getInventory();
		for (int i = 0; i < inventory.main.size(); i++) {
			if (inventory.main.get(i).getItem() instanceof CardistryDeckItem) {
				return DeckData.read(inventory.main.get(i)).backDesign;
			}
		}
		return 0;
	}
}
