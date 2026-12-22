package com.magdrive_twist.cube;

/** 궁극기 24틱(1.2초)의 시간표. 서버 판정과 클라이언트 연출이 같은 표를 쓴다. */
public final class CfopTimeline {
	public static final int CROSS = 1, F2L = 2, OLL = 3, PLL = 4;
	public static final int TOTAL = 24;
	/** START[stage] = 그 단계가 시작되는 틱. START[5] = 끝. */
	public static final int[] START = {0, 0, 5, 13, 18, TOTAL};
	public static final int CROSS_HIT = 5;
	public static final int[] PAIR_HITS = {6, 8, 10, 12};
	public static final int RING_HIT = 17;
	public static final int PERMUTE = 20;
	public static final int BURST = TOTAL;
	/** 끝난 뒤 자세가 돌아오는 시간. */
	public static final int RECOVER = 9;

	private CfopTimeline() {
	}

	public static int stageAt(float tick) {
		for (int stage = PLL; stage > CROSS; stage--) {
			if (tick >= START[stage]) {
				return stage;
			}
		}
		return CROSS;
	}

	/** 궁극기 시작 뒤 tick 틱에 풀이가 몇 수 진행되었는지. */
	public static float solveProgress(float tick) {
		if (tick <= 0) {
			return 0;
		}
		if (tick >= TOTAL - 0.6f) {
			return SolveScript.LENGTH;
		}
		int stage = stageAt(tick);
		float from = START[stage], to = stage == PLL ? TOTAL - 0.6f : START[stage + 1];
		float t = Math.min(1f, (tick - from) / (to - from));
		return SolveScript.STAGE_END[stage - 1] + t * (SolveScript.STAGE_END[stage] - SolveScript.STAGE_END[stage - 1]);
	}
}
