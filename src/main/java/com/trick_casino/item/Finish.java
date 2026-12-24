package com.trick_casino.item;

import net.minecraft.item.ItemStack;

/** 여섯 무기 어디에나 입히는 특별 도색. 원래 무늬 위에 색을 입힌다. */
public enum Finish {
	NONE(0xFFFFFF, 0xFFFFFF, 1f),
	/** 검은 바탕에 금빛. 딜러에게서만 나온다. */
	ALL_IN(0x5A4C3C, 0xFFC040, 2.6f),
	/** 짙은 붉은색에 장밋빛 금. 버려진 카지노의 상자에서 나온다. */
	ROULETTE(0xB8323C, 0xFFB08A, 1.7f);

	private static final String KEY = "Finish";
	public final int tint, sheen;
	public final float gloss;

	Finish(int tint, int sheen, float gloss) {
		this.tint = tint;
		this.sheen = sheen;
		this.gloss = gloss;
	}

	public static Finish of(ItemStack stack) {
		int id = stack.getNbt() == null ? 0 : stack.getNbt().getInt(KEY);
		return id <= 0 || id >= values().length ? NONE : values()[id];
	}

	public void apply(ItemStack stack) {
		if (this == NONE) {
			stack.removeSubNbt(KEY);
		} else {
			stack.getOrCreateNbt().putInt(KEY, ordinal());
		}
	}
}
