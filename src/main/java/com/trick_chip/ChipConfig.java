package com.trick_chip;

import com.cardistry_deck.DeckConfig;

/** 트릭 칩의 밸런스 숫자는 전부 여기 있다. 스킨 번호는 덱 뒷면 번호와 같다. */
public final class ChipConfig {
	// ---- 좌클릭: 칩 스냅 ----
	public static final int[] SNAP_TICKS = {7, 8, 14};
	/** 입력 → 타격(틱). */
	public static final int[] SNAP_WINDUP = {2, 3, 6};
	public static final int COMBO_RESET_TICKS = 24;
	public static final float SNAP_DAMAGE = 6.5f, SPREAD_DAMAGE = 10f;
	/** 겨냥한 적에게 날아가는 거리와, 손 닿는 곳의 적을 함께 치는 부채꼴. */
	public static final float SNAP_RANGE = 18f, SWEEP_RANGE = 4f, SWEEP_ARC = 70f, SPREAD_RANGE = 8f, SPREAD_ARC = 48f;
	public static final int LOCK_TICKS = 26;

	// ---- 우클릭: 토스 ----
	public static final int MAX_CHIPS = 3, TOSS_COOLDOWN = 5, TOSS_REST = 14;
	public static final double TOSS_FORWARD = 0.34, TOSS_UP = 0.43, GRAVITY = 0.043, DRAG = 0.99;
	/** 플레이어의 움직임을 물려받는 비율 (옆·앞, 위). */
	public static final double INHERIT = 0.85, INHERIT_UP = 0.35;
	/** 황금 스윗스팟: 던진 뒤 10~22틱. 이동안 중력이 이만큼만 걸려 정점에 머문다. */
	public static final int SWEET_FROM = 10, SWEET_TO = 22;
	public static final double SWEET_GRAVITY = 0.30;
	/** 큐브 펄스 중에 던진 칩: 넓은 스윗스팟과 빠른 첫 속도. */
	public static final int WIDE_FROM = 6, WIDE_TO = 28;
	public static final double PULSE_SPEED = 1.35;
	/** 떠 있는 칩을 겨냥하는 여유(블록)와 거리. */
	public static final double AIM_RADIUS = 0.95, AIM_RANGE = 28;

	// ---- 도탄 ----
	/** 갈래 수: 일반, 스윗스팟, 카드 관통, 발리송, 펜. */
	public static final int[] SPLIT = {1, 2, 4, 3, 3}, HOPS = {2, 3, 3, 5, 3};
	public static final float[] RICOCHET_DAMAGE = {8f, 12f, 10f, 11f, 10f};
	/** 펜이 돌린 칩은 튈 때마다 한 갈래가 더 꺾여 나간다. 꺾인 갈래의 피해 비율. */
	public static final float REFRACT = 0.6f;
	/** 발리송에 베인 칩의 치명타 확률과 배율. */
	public static final float BLADE_CRIT = 0.45f, BLADE_CRIT_POWER = 1.6f;
	public static final float HOP_FALLOFF = 0.75f;
	/** 한 번 튀는 데 걸리는 틱. */
	public static final int HOP_TICKS = 3;
	public static final int BLOCK_BOUNCES = 3;
	public static final float SHOCK_RADIUS = 3f, SHOCK_DAMAGE = 7f;
	/** 다음 칩이 이어 터지는 간격(0.05초)과 이어지는 거리. */
	public static final int CHAIN_TICKS = 1;
	public static final double CHAIN_RANGE = 9;
	/** 도탄 사거리: 레드, 블루, 흑호, 골드, 길디드, 홀로. */
	private static final float[] RICOCHET_RANGE = {11f, 13f, 11f, 14f, 13f, 14f};

	// ---- 바닥 ----
	/** 땅에 떨어진 뒤 1.5초가 지나면 자석으로 돌아온다. */
	public static final int GROUND_TICKS = 30;
	public static final float RETURN_DAMAGE = 2f, RETURN_MOMENTUM = 3f;
	/** 함정 도미노: 0.08초 간격. */
	public static final float DOMINO_TICKS = 1.6f, DOMINO_RADIUS = 2.2f, DOMINO_DAMAGE = 6f, DOMINO_REACH = 2f, DOMINO_LINK = 4f;

	// ---- 올인 (모멘텀 100) ----
	public static final int ALL_IN_THROW = 7, ALL_IN_FIRE = 18, ALL_IN_TOTAL = 30;

	private ChipConfig() {
	}

	public static float ricochetRange(int skin) {
		return RICOCHET_RANGE[Math.max(0, Math.min(RICOCHET_RANGE.length - 1, skin))];
	}

	public static boolean sweet(int age, boolean wide) {
		return age >= (wide ? WIDE_FROM : SWEET_FROM) && age <= (wide ? WIDE_TO : SWEET_TO);
	}

	public static float pierce(int skin) {
		return skin == DeckConfig.TIGER ? 0.4f : 0f;
	}
}
