package com.trick_casino.gear;

import net.minecraft.text.Text;

/** 장비에 붙는 옵션. 이름은 저장 형식이므로 바꾸지 않는다. */
public enum Affix {
	/** 무기를 바꾼 뒤 콤보가 이어지는 시간 (틱). */
	LINK(3, 12, false),
	/** 모멘텀을 더 얻는다 (%). */
	GAIN(6, 32, true),
	/** 쉬는 동안 모멘텀이 천천히 준다 (%). */
	KEEP(12, 55, true),
	/** 여섯 무기의 피해 (%). */
	POWER(3, 15, true),
	/** 1.6배로 맞을 확률 (%). */
	CRIT(4, 18, true),
	/** 준 피해의 일부만큼 회복 (%). */
	LEECH(1, 5, true),
	/** 연계 직후 2초 동안의 피해 (%). */
	CROSS(8, 36, true),
	/** 이동 속도 (%). */
	SPEED(3, 12, true),
	/** 최대 체력. */
	HEALTH(2, 8, false),
	/** 받는 피해 감소 (%). */
	GUARD(3, 11, true),
	/** 처치할 때 얻는 모멘텀. */
	SLAYER(4, 18, false),
	/** 보스에게 주는 피해 (%). */
	BOSS(5, 22, true),
	/** 더 좋은 장비가 나온다 (%). */
	LUCK(5, 25, true);

	public final int min, max;
	public final boolean percent;

	Affix(int min, int max, boolean percent) {
		this.min = min;
		this.max = max;
		this.percent = percent;
	}

	public static Affix byName(String name) {
		for (Affix affix : values()) {
			if (affix.name().equals(name)) {
				return affix;
			}
		}
		return null;
	}

	/** 옵션 한 줄. 틱은 초로 바꿔 보여 준다. */
	public Text line(int value) {
		String shown = this == LINK ? String.format(java.util.Locale.ROOT, "%.2f", value / 20f) : Integer.toString(value);
		return Text.translatable("affix.trick_casino." + name().toLowerCase(java.util.Locale.ROOT), shown);
	}
}
