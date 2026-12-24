package com.trick_casino.boss;

/** 큐브 골렘의 시간표(틱). 앞의 여섯은 모든 보스가 같은 번호를 쓴다. */
public enum GolemMove {
	NONE(0, 0), INTRO(30, 64), SHIFT(30, 60), STAGGER(0, 90), CAUGHT(0, 90), FALL(0, 70),
	/** 두 주먹으로 내리찍고 바닥이 갈라진다. */
	SLAM(20, 46),
	/** 바닥이 큐브처럼 돌며 부채꼴로 솟는다. */
	TURN(16, 84),
	/** 조각을 하늘로 던져 유성으로 떨어뜨린다. */
	METEOR(18, 80),
	/** 한 덩어리로 뭉쳐 세 번 뛰어 덮친다. */
	LEAP(18, 94),
	/** 자석으로 끌어당긴 뒤 밀쳐 낸다. 가슴이 벌어져 코어가 드러난다. */
	MAGNET(48, 80),
	/** 조각으로 흩어져 몰아친 뒤 다시 뭉친다. 뭉치는 동안 코어가 드러난다. */
	SCATTER(20, 112);

	public final int strike, total;

	GolemMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final GolemMove[] ALL = values();

	public static GolemMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
