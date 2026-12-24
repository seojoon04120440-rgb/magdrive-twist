package com.trick_casino.item;

import net.minecraft.item.ItemStack;

/** 여섯 무기 어디에나 입히는 특별 도색. 원래 무늬 위에 색을 입힌다. */
public enum Finish {
	NONE(0xFFFFFF, 0xFFFFFF, 1f, 0f),
	/** 검은 바탕에 금빛. 딜러에게서만 나온다. */
	ALL_IN(0x3A3432, 0xFFB43A, 1.9f, 0.62f),
	/** 짙은 붉은색에 장밋빛 금. 버려진 카지노의 상자에서 나온다. */
	ROULETTE(0x9A2A36, 0xFF8A78, 1.5f, 0.34f);

	private static final String KEY = "Finish";
	public final int tint, sheen;
	/** 원래 광택의 배율, 겉면 전체에 덧입히는 금속빛의 세기. */
	public final float gloss, metal;

	Finish(int tint, int sheen, float gloss, float metal) {
		this.tint = tint;
		this.sheen = sheen;
		this.gloss = gloss;
		this.metal = metal;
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
