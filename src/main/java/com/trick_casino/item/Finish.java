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
	JOKER(0x35D070, 0xC84CFF, 1.5f, 1.0f),
	/** 배틀 링에서 별 다섯을 딴 사람에게. */
	CHAMPION(0xFFF6E0, 0xFFC020, 1.6f, 1.0f),
	/** 여기부터 열셋은 연계를 처음 성공한 업적의 보상. 이름이 곧 연계의 이름이다. */
	CHIP_CARD(0x23925A, 0xFFE08A, 1.4f, 0.7f),
	CARD_CUBE(0x4656F0, 0x9AF0FF, 1.5f, 0.8f),
	CUBE_CHIP(0xF04030, 0xFFD060, 1.5f, 0.8f),
	YOYO_CHIP(0x10C4D4, 0xFF9AE0, 1.5f, 0.75f),
	YOYO_CARD(0xFF9CC8, 0xFFF4FA, 1.3f, 0.55f),
	CARD_YOYO(0xB4EE40, 0xF8FFB0, 1.4f, 0.6f),
	BALISONG_CHIP(0x5E687C, 0xE8F4FF, 1.6f, 1.0f),
	BALISONG_CARD(0xC01228, 0xFF8A90, 1.5f, 0.85f),
	YOYO_BALISONG(0x1B55B0, 0x5AE8FF, 1.5f, 0.85f),
	PEN_BALISONG(0x1C1826, 0x3FF0C6, 1.5f, 0.9f),
	BALISONG_PEN(0xF6E8CC, 0x8A6A3A, 1.2f, 0.45f),
	PEN_CHIP(0xC4F2FF, 0x7A9AFF, 1.5f, 0.7f),
	PEN_CARD(0xFF8444, 0xFF4AB0, 1.4f, 0.8f),
	/** 연계를 모두 성공한 사람에게. 색이 천천히 돈다. */
	MASTER(0xFFFFFF, 0xFFFFFF, 1.6f, 1.0f);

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

	/** 색이 도는 도색은 시간에 따라 바뀐다. */
	public int tint() {
		return this == MASTER ? hue(System.currentTimeMillis() % 9000 / 9000f, 0.42f) : tint;
	}

	public int sheen() {
		return this == MASTER ? hue((System.currentTimeMillis() % 9000 / 9000f + 0.45f) % 1f, 0.75f) : sheen;
	}

	private static int hue(float h, float saturation) {
		int out = 0;
		for (int i = 0; i < 3; i++) {
			float k = (i * 2 + h * 6 + (i == 0 ? 5 : i == 1 ? 1 : 3)) % 6, v = 1 - saturation * Math.max(0, Math.min(1, Math.min(k, 4 - k)));
			out = out << 8 | Math.round(255 * v);
		}
		return out;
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
