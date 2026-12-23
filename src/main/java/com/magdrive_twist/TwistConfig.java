package com.magdrive_twist;

/** 밸런스 숫자는 전부 여기 있다. */
public final class TwistConfig {
	public static final int TENSION_MIN = 1, TENSION_MAX = 12, TRAVEL_MIN = 1, TRAVEL_MAX = 6;
	public static final int CORNER_LIGHT = 0, CORNER_MEDIUM = 1, CORNER_STRONG = 2;
	public static final int LUBE_DRY = 0, LUBE_SILK = 1;

	// ---- 기본 공격 ----
	/** 콤보 단계별 피해 배율. */
	public static final float[] COMBO_MULTIPLIER = {1.0f, 1.1f, 1.55f};
	/** 콤보 단계별 공격 간격 배율. */
	public static final float[] COMBO_TIME = {1.0f, 1.0f, 1.35f};
	public static final int COMBO_RESET_TICKS = 24;
	/** 3타의 앞뒤 가리지 않는 회전 반경 비율 (사거리 대비). */
	public static final float FINISHER_RING = 0.75f;
	public static final float VERTICAL_REACH = 1.6f;
	/** 좁은 판정(낮은 트래블)의 조준 정확 판정 각도. */
	public static final float PRECISION_ANGLE = 14f;

	// ---- 자석 ----
	/** 코너 로드 단계별 견인 세기와 견인 거리 추가분. */
	public static final float[] PULL = {0.22f, 0.36f, 0.54f};
	public static final float[] PULL_RANGE = {0.8f, 1.6f, 2.6f};
	/** 주 대상을 끌어다 세우는 거리. */
	public static final double ALIGN_DISTANCE = 2.3;
	/** 자석 고정: 맞거나 끌려온 적은 가장 느린 공격 간격 + 이만큼 움직이지도 때리지도 못한다. 계속 때리면 풀리지 않는다. */
	public static final int[] LOCK_EXTRA = {6, 12, 20};
	public static final int CFOP_LOCK = 34;
	/** 고정되지 않는 보스를 때리는 동안 받는 저항 효과의 길이. */
	public static final int BOSS_GUARD_TICKS = 40;
	public static final float PULSE_RADIUS = 3.6f, PULSE_KNOCKBACK = 0.85f, PULSE_DAMAGE = 2f;
	public static final int BIND_TICKS = 16;

	// ---- 루브 ----
	public static final float DRY_SPEED = 0.82f;
	public static final int SILK_SLOW_TICKS = 30;
	public static final int SILK_CHAIN = 2;
	public static final float SILK_CHAIN_RANGE = 4f, SILK_CHAIN_DAMAGE = 0.30f;
	/** 드라이 상태에서 멈추지 않고 때리면 오르는 회전수 보너스(한 번에)와 한계. */
	public static final float DRY_RPM_STEP = 0.03f, DRY_RPM_MAX = 0.24f;

	// ---- 버티기 ----
	/** 맞힌 스윙의 간격 1틱마다 회복하는 체력. 느린 텐션이 손해 보지 않게 시간에 비례한다. */
	public static final float HEAL_PER_TICK = 0.035f, HEAL_EXTRA = 0.25f, HEAL_MAX_SCALE = 2f;
	public static final float KILL_HEAL = 1f, BURST_HEAL = 6f;
	public static final int KILL_FOOD = 1;
	public static final float KILL_SATURATION = 0.5f;

	// ---- 충전 ----
	public static final int CHARGE_PER_HIT = 10, CHARGE_PER_EXTRA = 3, CHARGE_CAP = 22, CHARGE_PER_KILL = 6;

	// ---- CFOP 궁극기 ----
	public static final float CFOP_RADIUS = 8f;
	public static final float CROSS_DAMAGE = 4f, PAIR_DAMAGE = 5f, RING_DAMAGE = 8f, BURST_DAMAGE = 15f;
	public static final float BURST_KNOCKBACK = 1.15f;
	/** 마지막 PLL 폭발의 히트스톱. */
	public static final int PLL_HITSTOP = 2;
	public static final float LOOK_AHEAD_BONUS = 1.35f;
	/** 인스펙션(우클릭)을 이만큼 유지하면 룩어헤드. */
	public static final int LOOK_AHEAD_HOLD = 14;
	/** 우클릭을 뗀 뒤에도 룩어헤드가 남아 있는 시간. */
	public static final int LOOK_AHEAD_GRACE = 50;

	private TwistConfig() {
	}
}
