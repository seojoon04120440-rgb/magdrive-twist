package com.trick_casino.gear;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.random.Random;

/** 등급이 옵션 수와 숫자의 바닥을 정한다. */
public enum GearRarity {
	COMMON(1, 0f, Formatting.WHITE), RARE(2, 0.15f, Formatting.AQUA), EPIC(3, 0.30f, Formatting.LIGHT_PURPLE), LEGENDARY(4, 0.45f, Formatting.GOLD);

	/** 옵션 수, 굴림의 최솟값(범위의 비율), 이름 색. */
	public final int options;
	public final float floor;
	public final Formatting color;

	GearRarity(int options, float floor, Formatting color) {
		this.options = options;
		this.floor = floor;
		this.color = color;
	}

	public static GearRarity byId(int id) {
		return values()[Math.max(0, Math.min(3, id))];
	}

	public MutableText label() {
		return Text.translatable("rarity.trick_casino." + name().toLowerCase(java.util.Locale.ROOT)).formatted(color);
	}

	/** @param bonus 등급이 오를 확률을 키우는 값. 0 이면 보통 몹, 1 이면 보스 */
	public static GearRarity roll(Random random, float bonus) {
		float r = random.nextFloat();
		float legendary = 0.015f + 0.30f * bonus, epic = 0.10f + 0.45f * bonus, rare = 0.33f + 0.25f * bonus;
		return r < legendary ? LEGENDARY : r < legendary + epic ? EPIC : r < legendary + epic + rare ? RARE : COMMON;
	}
}
