package com.magdrive_twist.item;

import com.magdrive_twist.TwistConfig;

/**
 * 튜닝 값 → 전투 수치. 서버 판정과 GUI 미리보기가 같은 식을 쓰므로 화면에 보이는 숫자가 곧 실제 숫자다.
 *
 * @param damage     1타 피해
 * @param pierce     방어 관통 비율 0~1
 * @param hitstop    히트스톱 틱
 * @param interval   1타 공격 간격 (틱)
 * @param halfArc    앞쪽 부채꼴 반각 (도)
 * @param range      사거리 (블록)
 * @param precision  조준점에 정확히 들어온 대상의 피해 배율
 * @param cornerCut  모서리 너머를 볼 수 있는 거리 (블록). 0 이면 벽 뒤는 못 때린다
 * @param pull       견인 세기
 * @param pullRange  견인이 닿는 거리
 * @param lockExtra  공격 간격에 더해지는 자석 고정 시간 (틱)
 */
public record TuningStats(float damage, float pierce, int hitstop, float interval, float halfArc, float range, float precision, float cornerCut, float pull, float pullRange, int lockExtra) {
	public static TuningStats of(int tension, int travel, int cornerRod, boolean edge, int lube) {
		int t = clamp(tension, TwistConfig.TENSION_MIN, TwistConfig.TENSION_MAX) - 1, v = clamp(travel, TwistConfig.TRAVEL_MIN, TwistConfig.TRAVEL_MAX) - 1;
		int rod = clamp(cornerRod, 0, 2);
		float interval = (5f + t * 0.72f) * (lube == TwistConfig.LUBE_DRY ? TwistConfig.DRY_SPEED : 1f);
		float range = 3.3f + v * 0.32f;
		return new TuningStats(5f + t * 0.85f, t * 0.045f, 1 + t / 4, Math.max(4f, interval), 34f + v * 17f, range, 1f + (5 - v) * 0.08f,
				v < 3 ? 0f : (v - 2) * 0.35f, TwistConfig.PULL[rod], range + TwistConfig.PULL_RANGE[rod], TwistConfig.LOCK_EXTRA[rod]);
	}

	public static TuningStats of(CubeData d) {
		return of(d.tensionGear, d.travelGear, d.cornerRod, d.edgeRepulsion, d.lubeMode);
	}

	/** 콤보 단계의 실제 간격 (틱, 정수). */
	public int ticks(int combo) {
		return Math.max(4, Math.round(interval * TwistConfig.COMBO_TIME[combo]));
	}

	/** 맞거나 끌려온 적이 꼼짝 못 하는 시간 (틱). 다음 타격보다 늘 길어서 때리는 동안에는 반격당하지 않는다. */
	public int lockTicks() {
		return ticks(2) + windup(2) + lockExtra;
	}

	/** 입력에서 타격까지 (틱). 모션의 정점과 맞는 순간이며, 답답하지 않게 상한을 둔다. */
	public int windup(int combo) {
		return combo == 2 ? Math.min(5, Math.max(3, Math.round(ticks(combo) * 0.42f))) : Math.min(3, Math.max(2, Math.round(ticks(combo) * 0.32f)));
	}

	/** 1초에 때리는 횟수 (콤보 한 바퀴 평균). */
	public float attacksPerSecond() {
		return 60f / (ticks(0) + ticks(1) + ticks(2));
	}

	/** 조준이 정확할 때 대상 하나에 들어가는 초당 피해. */
	public float dps() {
		float sum = 0;
		for (float m : TwistConfig.COMBO_MULTIPLIER) {
			sum += damage * m * precision;
		}
		return sum * 20f / (ticks(0) + ticks(1) + ticks(2));
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}
}
