package com.trick_casino.item;

import net.minecraft.item.ItemStack;

/** 여섯 무기 어디에나 입히는 특별 도색. 원래 무늬 위에 색을 입힌다. */
public enum Finish {
	NONE(0xFFFFFF, 0xFFFFFF, 1f, 0f),
	/** 검은 바탕에 금빛. 딜러에게서만 나온다. */
	ALL_IN(0x26221F, 0xFFAE32, 1.3f, 1.0f),
	/** 짙은 붉은색에 장밋빛 금. 버려진 카지노의 상자에서 나온다. */
	ROULETTE(0x84222E, 0xFF6A52, 1.3f, 0.75f),
	/** 도자기 흰색에 보랏빛. 맨얼굴의 딜러에게서만 나온다. */
	HOUSE(0xF2ECF8, 0xB05CFF, 1.4f, 0.65f),
	/** 통째로 순금. 금고지기에게서. */
	BULLION(0xE8B23A, 0xFFD870, 1.5f, 1.0f),
	/** 비치는 듯한 청록빛. 유령 열차의 차장에게서. */
	GHOST(0x8FE0DA, 0x5AF0E0, 1.3f, 0.8f),
	/** 주황 스티커에 파란 자석빛. 큐브 골렘에게서. */
	STICKER(0xFF8A2A, 0x3FA8FF, 1.4f, 0.75f),
	/** 막이 내린 극장의 밤: 짙은 남보라에 금빛. 인형술사에게서. */
	CURTAIN(0x40307E, 0xFFC860, 1.4f, 0.8f),
	/** 조커의 초록과 보라. 조커에게서만. */
	JOKER(0x35D070, 0xC84CFF, 1.5f, 1.0f);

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
