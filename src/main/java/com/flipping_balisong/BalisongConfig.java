package com.flipping_balisong;

/** 발리송의 밸런스 숫자와 시간표는 전부 여기 있다. 시간은 틱(1/20초). */
public final class BalisongConfig {
	public static final int FINISHES = 4;

	// ---- 좌클릭: Y2K 롤오버 → 채플린 → 아이스픽 ----
	/** 누른 뒤 맞기까지, 다음 공격까지의 간격. 다섯 무기 가운데 가장 빠르다. */
	public static final int[] HIT = {3, 3, 5}, INTERVAL = {7, 7, 13};
	public static final int COMBO_RESET_TICKS = 24, LOCK_TICKS = 28;
	/** 벨 때 이 안에 붙어 있던 적은 살짝 밀려나고 굳는다. */
	public static final float SHOVE_RADIUS = 2.2f;
	public static final float[] DAMAGE = {5.5f, 6f, 13f}, RANGE = {3.4f, 3.4f, 4.4f}, ARC = {75f, 75f, 26f};
	/** 아이스픽: 방어력 절반 관통, 앞으로 파고드는 힘. */
	public static final float ICEPICK_PIERCE = 0.55f;
	public static final double ICEPICK_STEP = 0.52;
	/** NBT flipAngle 에 적는, 각 동작이 끝났을 때 칼이 돈 각도. */
	public static final float[] FLIP_ANGLE = {360f, 720f, 196f};

	// ---- 우클릭: 패링 ----
	public static final int PARRY_WINDOW = 8, PARRY_COOLDOWN = 17, PARRY_LINGER = 4, RIPOSTE_TICKS = 26, STAGGER_TICKS = 45;
	public static final float PARRY_MOMENTUM = 24f, RIPOSTE = 1.6f, PARRY_ARC = -0.15f;
	public static final double PARRY_PUSH = 0.45, DEFLECT_REACH = 2.8;

	// ---- Shift+우클릭: 스냅 윕 ----
	public static final int WHIP_FIRE = 5, WHIP_COOLDOWN = 20, WHIP_TICKS = 9;
	public static final float WHIP_SPEED = 1.7f, WHIP_WIDTH = 0.8f, WHIP_DAMAGE = 9f;

	// ---- 연계 ----
	/** BALISONG → CARD: 칼날에 감긴 카드 파편. 사거리가 늘고 맞은 적이 피를 흘리며 느려진다. */
	public static final int WRAP_TICKS = 140, BLEED_TICKS = 60, BLEED_EVERY = 10;
	public static final float WRAP_REACH = 1.4f, WRAP_FIND = 3.4f, BLEED_DAMAGE = 1.3f;
	/** YOYO → BALISONG: 끌려온 적으로 치는 시간, 추가 피해. */
	public static final int PULLED_TICKS = 60;
	public static final float SNAP_DAMAGE = 11f;
	/** BALISONG → CHIP: 칼에 베인 칩이 닿는 거리와 그 도탄의 치명타. */
	public static final double CHIP_REACH = 1.5;

	// ---- R: 블레이드 스톰 (모멘텀 100) ----
	public static final int STORM_FIRST = 7, STORM_EVERY = 3, STORM_SLASHES = 6, STORM_STAB = 28, STORM_TOTAL = 39;
	public static final float STORM_RADIUS = 4.8f, STORM_DAMAGE = 7f, STORM_STAB_DAMAGE = 24f;

	// ---- V: 마감 바꾸기 ----
	/** 칼이 접혀 있어 색이 바뀌어도 티가 나지 않는 순간. */
	public static final int SWAP_AT = 7, SWAP_TICKS = 18;

	private BalisongConfig() {
	}
}
