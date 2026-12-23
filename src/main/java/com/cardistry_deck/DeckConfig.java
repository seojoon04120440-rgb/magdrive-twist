package com.cardistry_deck;

/** 카드 덱의 밸런스 숫자는 전부 여기 있다. */
public final class DeckConfig {
	public static final int RED = 0, BLUE = 1, TIGER = 2, GOLD = 3, GILDED = 4, HOLO = 5, SKINS = 6;
	public static final int TENSION_MIN = 1, TENSION_MAX = 5;

	// ---- 좌클릭: 리플 컷 & 패킷 콤보 ----
	public static final float RADIUS = 4.5f;
	public static final float BASE_DAMAGE = 7f;
	/** 부채로 떠 있는 칩을 베는 거리. */
	public static final float CHIP_REACH = 8f;
	/** 오버핸드 팬, 패킷 크로스(한 번에), 더블리프트 스냅의 피해 배율. */
	public static final float[] COMBO_MULTIPLIER = {1.0f, 0.65f, 1.7f};
	public static final int[] COMBO_TICKS = {9, 11, 14};
	/** 입력 → 타격(틱). 크로스는 두 번 때린다. */
	public static final int[] COMBO_WINDUP = {3, 3, 5};
	public static final int CROSS_SECOND = 6;
	/** 앞쪽 부채꼴의 반각. 스냅은 둘레 전부를 친다. */
	public static final float[] COMBO_ARC = {95f, 80f, 180f};
	public static final int COMBO_RESET_TICKS = 26;
	/** 맞은 적이 반격하지 못하는 시간. 가장 느린 공격 간격보다 길다. */
	public static final int LOCK_TICKS = 26;

	// ---- 우클릭: 스프링 ----
	/** 이만큼 쏟으면 가득 찬다. 그 뒤로도 계속 쏠 수 있다. */
	public static final int SPRING_FULL = 60;
	public static final int SPRING_START_DELAY = 3;
	public static final float CARD_RANGE = 14f;
	public static final int CARD_LOCK = 14;
	/** 날아간 카드가 바닥에 꽂혀 함정이 될 확률과, 한 사람이 깔 수 있는 함정 수. */
	public static final float TRAP_CHANCE = 0.35f;
	public static final int TRAP_LIMIT = 8;
	/** 베고 늦추는 시간 0.4초. 그 뒤로는 바닥에 누운 채 5초쯤 남아 큐브와 칩의 연계에 쓰인다. */
	public static final int TRAP_TICKS = 8, TRAP_LINGER = 100;
	public static final float TRAP_RADIUS = 1.25f, TRAP_DAMAGE = 1f;

	// ---- 릴리스: 아나콘다 ----
	/** 이보다 짧게 눌렀다 떼면 그냥 멈춘다. */
	public static final int RELEASE_MIN = 8;
	public static final int SNAKE_TICKS = 9;
	public static final float SNAKE_WIDTH = 1.8f;

	// ---- 컷 캔슬 ----
	public static final float CUT_RADIUS = 4.5f, CUT_KNOCKBACK = 1.05f;
	public static final int CUT_TICKS = 12;

	// ---- 뒷면 ----
	public static final float RED_CRIT = 0.25f, RED_CRIT_DAMAGE = 1.6f;
	public static final float BLUE_RANGE = 1.5f, BLUE_COOLDOWN = 0.88f;
	public static final float TIGER_PIERCE = 0.5f;
	public static final int TIGER_SLOW_TICKS = 40;
	public static final float GOLD_SNAP_RADIUS = 1.5f, GOLD_CHARGE = 1.5f;

	/** 길디드 골드: 아나콘다 폭발 반경. */
	public static final float GILDED_BURST = 1.6f;
	/** 홀로: 잇달아 맞힐수록 오르는 치명타 확률과 한계, 치명타 배율, 끊기는 시간. */
	public static final float HOLO_STEP = 0.03f, HOLO_MAX = 0.45f, HOLO_CRIT_DAMAGE = 1.6f;
	public static final int HOLO_RESET_TICKS = 40;
	/** 컷 캔슬이 돌려주는 모멘텀. */
	public static final float CUT_MOMENTUM = 6f;

	// ---- 충전과 버티기 ----
	public static final int CHARGE_HIT = 7, CHARGE_EXTRA = 2, CHARGE_CAP = 16, CHARGE_KILL = 5;
	/** 카드 한 장이 맞을 때마다. */
	public static final float CHARGE_CARD = 0.8f;
	public static final float HEAL_HIT = 0.35f, HEAL_CARD = 0.06f, HEAL_SYBIL = 6f;

	// ---- 궁극기: 시빌 컷 ----
	public static final float SYBIL_RADIUS = 7.5f, SYBIL_DISTANCE = 4f, SYBIL_BLAST = 4f;
	public static final float SYBIL_DAMAGE = 6.5f, SYBIL_FINAL_DAMAGE = 15f;
	/** 당기기 시작, 첫 폭발, 폭발 간격(3틱), 끝. */
	public static final int SYBIL_GATHER = 6, SYBIL_FIRST = 24, SYBIL_GAP = 3, SYBIL_TOTAL = 40;

	private DeckConfig() {
	}

	/** 스프링 텐션 단계별 성질. 팽팽할수록 적게, 곧고 세게 나간다. */
	public static float cardDamage(int tension) {
		return 0.75f + 0.35f * tension;
	}

	public static float cardSpeed(int tension) {
		return 1.05f + 0.17f * tension;
	}

	/** 1초에 쏘는 장 수. */
	public static float cardRate(int tension) {
		return 22f - 2.4f * tension;
	}

	/** 활처럼 휘어 나가는 폭. */
	public static float cardSpread(int tension) {
		return 0.46f - 0.065f * tension;
	}

	public static int ticks(int combo, int skin) {
		return Math.max(6, Math.round(COMBO_TICKS[combo] * (skin == BLUE ? BLUE_COOLDOWN : 1f)));
	}
}
