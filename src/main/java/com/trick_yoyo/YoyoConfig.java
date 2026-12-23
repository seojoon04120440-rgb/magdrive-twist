package com.trick_yoyo;

/** 요요의 밸런스 숫자와 시간표는 전부 여기 있다. */
public final class YoyoConfig {
	public static final int RESPONSIVE = 0, UNRESPONSIVE = 1, FINISHES = 4;

	// ---- 회전수 ----
	public static final float MAX_RPM = 9000f, THROW_RPM = 1700f, HIT_RPM = 130f, LOOP_RPM = 90f;
	/** 틱마다 줄어드는 양: 반응형, 비반응형. 손에 쥐면 훨씬 빨리 멎는다. */
	public static final float[] SLEEP_DECAY = {34f, 15f};
	public static final float HELD_DECAY = 70f;
	/** 회전수에 따른 피해 배율: 멈춰 있을 때, 최고일 때. */
	public static final float POWER_MIN = 0.85f, POWER_MAX = 1.40f;

	// ---- 좌클릭: 포워드 패스 → 사이드 스로우 → 브레이크어웨이 ----
	/** 던지는 데 걸리는 틱, 요요가 나가 있는 틱, 다음 공격까지의 간격. */
	public static final int[] WINDUP = {2, 2, 3}, FLIGHT = {9, 11, 14}, INTERVAL = {11, 13, 17};
	public static final int COMBO_RESET_TICKS = 28;
	public static final float[] DAMAGE = {6f, 6.5f, 8f};
	public static final float PASS_REACH = 7f, PASS_PIERCE = 1.6f, SWEEP_RADIUS = 4.6f, BREAK_REACH = 4.2f, HIT_RADIUS = 0.75f;
	/** 브레이크어웨이가 땅을 찍는 순간(나가 있는 시간의 비율)과 충격파. */
	public static final float SLAM_AT = 0.56f, SLAM_RADIUS = 2.8f, SLAM_DAMAGE = 9f;
	/** 던질 때 코앞의 적은 줄에 스쳐 밀려나고 굳는다. 둘러싸여도 숨 돌릴 자리가 생긴다. */
	public static final float BRUSH_RANGE = 2.8f, BRUSH_ARC = 100f, BRUSH_DAMAGE = 2.5f;
	public static final int LOCK_TICKS = 28;
	/** 반응형은 손으로 빨리 돌아온다. */
	public static final float RESPONSIVE_SPEED = 0.86f;

	// ---- 우클릭 유지: 슬립 → 워크 더 독 ----
	public static final float SLEEP_REACH = 5.4f, SLEEP_STEP = 0.95f, SLEEP_RADIUS = 1.5f, SLEEP_DAMAGE = 1.9f, WALK_DAMAGE = 2.4f;
	public static final int SLEEP_HIT_TICKS = 4, SLEEP_MAX_TICKS = 200, SLOW_TICKS = 40;
	/** 비반응형은 더 넓고 세게 갈아 낸다. */
	public static final float UNRESPONSIVE_SLEEP = 1.35f;
	/** 무기를 바꿔도 요요가 그 자리에서 더 도는 시간. */
	public static final int LINGER_TICKS = 70;
	/** 바닥에 닿은 것으로 치는 높이와 요요 반지름. */
	public static final double GROUND_SNAP = 0.75, RADIUS = 0.21;

	// ---- 바인드(회수) ----
	public static final int BIND_TICKS = 7;
	public static final float BIND_DAMAGE = 5f, BIND_BURST = 9f, BIND_RADIUS = 2.4f;
	public static final double BIND_PULL = 0.42;
	/** 카드 함정을 삼킨 바인드 폭발: 기본 + 장마다. */
	public static final float TRAP_BURST = 8f, TRAP_BURST_EACH = 1.8f, TRAP_RADIUS = 2.6f, TRAP_RADIUS_EACH = 0.22f;
	public static final double TRAP_REACH = 1.9;

	// ---- Shift+우클릭: 루핑 ----
	public static final int LOOP_WINDUP = 3, LOOP_TICKS = 26, LOOP_REST = 16, LOOP_HIT_TICKS = 5;
	public static final float LOOP_RADIUS = 4.6f, LOOP_TURNS = 2.5f, LOOP_DAMAGE = 3.2f, LOOP_MOMENTUM = 1.6f;

	// ---- 연계 ----
	public static final int RELAY_LEG = 4, RELAY_TARGETS = 4;
	public static final float RELAY_DAMAGE = 9f;
	public static final double CHIP_TOUCH = 1.15, RELAY_RANGE = 10;
	public static final int CURTAIN_TICKS = 50, CURTAIN_HIT_TICKS = 5, CURTAIN_CARDS = 16;
	public static final float CURTAIN_RADIUS = 2.6f, CURTAIN_DAMAGE = 3.4f;

	// ---- R: 스트링 스타 (모멘텀 100) ----
	/** 별을 그리기 시작, 한 변에 걸리는 틱, 조이기 시작, 바인드, 끝. */
	public static final int STAR_FROM = 7, STAR_LEG = 3, STAR_PULL = 23, STAR_BIND = 31, STAR_TOTAL = 40;
	public static final float STAR_RADIUS = 4.6f, STAR_DISTANCE = 4.4f, STAR_LINE_DAMAGE = 6f, STAR_BIND_DAMAGE = 34f;

	private YoyoConfig() {
	}

	public static float power(float rpm) {
		return POWER_MIN + (POWER_MAX - POWER_MIN) * Math.max(0f, Math.min(1f, rpm / MAX_RPM));
	}

	/** 이 베어링에서의 공격 간격(틱). */
	public static int interval(int combo, int bearing) {
		return Math.round(INTERVAL[combo] * (bearing == RESPONSIVE ? RESPONSIVE_SPEED : 1f));
	}
}
