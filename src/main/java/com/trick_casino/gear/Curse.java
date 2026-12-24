package com.trick_casino.gear;

import net.minecraft.text.Text;

/** 저주받은 장비에 하나 붙는 나쁜 옵션. 이름은 저장 형식이므로 바꾸지 않는다. */
public enum Curse {
	/** 최대 체력이 절반. */
	FRAIL,
	/** 이동 속도 -20%. */
	HEAVY,
	/** 모멘텀이 세 배 빨리 샌다. */
	LEAK,
	/** 받는 피해 +40%. */
	GLASS,
	/** 배가 네 배 빨리 고프다. */
	HUNGER;

	public static Curse byName(String name) {
		for (Curse curse : values()) {
			if (curse.name().equals(name)) {
				return curse;
			}
		}
		return null;
	}

	public Text line() {
		return Text.translatable("curse.trick_casino." + name().toLowerCase(java.util.Locale.ROOT));
	}
}
