package com.trick_pen;

/** 펜의 밸런스 숫자와 시간표는 전부 여기 있다. 시간은 틱(1/20초), 회전수 비율은 0~1. */
public final class PenConfig {
	/** 무게 추: 0 = 라이트, 1 = 밸런스, 2 = 헤비 DC. */
	public static final int MODS = 3, LIGHT = 0, BALANCED = 1, HEAVY = 2;
	/** 가만히 돌릴 때의 회전수와 최고 회전수 (분당). NBT 의 rpm 은 이 단위 그대로다. */
	public static final float RPM_IDLE = 110f, RPM_MAX = 900f;
	/** 무게 추마다: 가속, 마찰(틱마다 잃는 비율), 피해, 대시 쿨다운. 가벼우면 빨리 돌고, 무거우면 천천히 돌지만 잘 안 죽고 세게 때린다. */
	public static final float[] GAIN = {1.35f, 1f, 0.78f}, FRICTION = {0.0085f, 0.0060f, 0.0032f}, POWER = {0.86f, 1f, 1.28f};
	public static final int[] DASH_COOLDOWN = {14, 18, 22};
	/** 이만큼 치지 않고 있으면 그때부터 회전이 풀리기 시작한다. */
	public static final int COAST_TICKS = 24;

	// ---- 좌클릭: 핑거 패스 연타 ----
	/** 누른 뒤 맞기까지. 다음 연타까지의 간격은 회전수가 오르면 SLOW 에서 FAST 까지 줄어든다. */
	public static final int HIT = 2, SLOW = 5, FAST = 3, COMBO_RESET_TICKS = 24, LOCK_TICKS = 28;
	public static final float RANGE = 3.5f, ARC = 70f, THRUST_RANGE = 4.4f, THRUST_ARC = 28f;
	/** 피해 = BASE × (1 + 회전수 비율 × SPIN + 가속 비율 × ACCEL). 막 빨라지는 순간이 가장 아프다. */
	public static final float BASE = 2.3f, SPIN = 0.75f, ACCEL = 0.45f, THRUST = 1.25f;
	/** 한 번 휘두를 때, 맞혔을 때 오르는 회전수. */
	public static final float SPIN_SWING = 30f, SPIN_HIT = 22f;
	public static final float SHOVE_RADIUS = 2.1f;

	// ---- 우클릭: 캐치 & 윕 ----
	/** 이 비율부터 잉크 웨이브가 나간다. 모자라면 가볍게 띄웠다 받아 회전을 올린다. */
	public static final float WHIP_NEED = 0.40f, WHIP_COST = 0.45f, CATCH_SPIN = 170f;
	public static final int WHIP_CATCH = 4, WHIP_FIRE = 6, WHIP_COOLDOWN = 16, WAVE_TICKS = 9;
	public static final float WAVE_SPEED = 1.8f, WAVE_WIDTH = 0.9f, WAVE_DAMAGE = 8f, WAVE_SPIN_DAMAGE = 9f, WAVE_PIERCE = 0.25f;
	/** 잉크에 맞은 적은 잠깐 느려진다. */
	public static final int INK_TICKS = 50;

	// ---- Shift+우클릭: 블링크 스핀 ----
	public static final int DASH_TICKS = 4, DASH_SAFE = 7;
	public static final double DASH_SPEED = 1.15;
	public static final float DASH_DAMAGE = 5f, DASH_WIDTH = 1.3f, DASH_SPIN = 120f;

	// ---- R: 잉크 스톰 (모멘텀 100) ----
	public static final int STORM_FIRST = 5, STORM_EVERY = 2, STORM_HITS = 11, STORM_END = 31, STORM_TOTAL = 41;
	public static final float STORM_RADIUS = 5f, STORM_DAMAGE = 4f, STORM_END_DAMAGE = 22f;

	// ---- 연계 ----
	/** 펜 ↔ 발리송 (트윈 스핀): 스왑 버퍼가 이만큼으로 늘고, 그동안 두 무기의 공격 간격이 짧아진다. */
	public static final int TWIN_BUFFER = 30, TWIN_TICKS = 70;
	public static final float TWIN_HASTE = 0.72f;
	/** 펜 → 칩: 펜에 닿은 칩은 이만큼 제자리에서 빠르게 돌다가 갈라진다. */
	public static final int CHIP_SPIN_TICKS = 5;
	public static final double CHIP_REACH = 1.5;
	/** 펜 → 카드: 카드 스프링에 잔상 카드가 겹쳐 나가는 시간과 그 피해 비율. */
	public static final int ECHO_TICKS = 34;
	public static final float ECHO_DAMAGE = 0.55f;

	// ---- V: 무게 추 바꾸기 ----
	public static final int SWAP_AT = 8, SWAP_TICKS = 18;

	private PenConfig() {
	}

	/** 회전수 → 0~1. */
	public static float ratio(float rpm) {
		return Math.max(0f, Math.min(1f, (rpm - RPM_IDLE) / (RPM_MAX - RPM_IDLE)));
	}

	/** 이 회전수에서 다음 연타까지의 간격. 서버와 클라이언트가 같은 식을 쓴다. */
	public static int interval(float rpm) {
		return Math.round(SLOW + (FAST - SLOW) * Math.min(1f, ratio(rpm) * 1.25f));
	}

	/** 트윈 스핀 동안의 간격. */
	public static int hasten(int ticks) {
		return Math.max(2, Math.round(ticks * TWIN_HASTE));
	}
}
