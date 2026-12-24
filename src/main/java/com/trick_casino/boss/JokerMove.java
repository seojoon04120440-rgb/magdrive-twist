package com.trick_casino.boss;

/** 조커의 시간표(틱). 앞의 여섯은 모든 보스가 같은 번호를 쓴다. */
public enum JokerMove {
	NONE(0, 0), INTRO(30, 64), SHIFT(30, 60), STAGGER(0, 90), CAUGHT(0, 90), FALL(0, 70),
	/** 큐브: 바닥을 돌리고 유성을 떨어뜨린다. */
	CUBE(14, 80),
	/** 카드: 부채로 뿌리고 큰 카드를 꽂는다. */
	CARDS(14, 66),
	/** 칩: 굴리고 기둥을 솟게 하고 덮친다. */
	CHIPS(16, 76),
	/** 요요: 둘레를 크게 돌며 조여 온다. */
	YOYO(14, 72),
	/** 발리송: 사라졌다 나타나며 네 번 벤다. */
	KNIVES(10, 76),
	/** 펜: 잉크 획을 겹쳐 긋는다. */
	PEN(14, 72),
	/** 웃으며 부하를 부른다. */
	LAUGH(22, 50),
	/** 깜짝 상자: 상자만 남기고 사라졌다가 등 뒤에서 나온다. */
	BOX(18, 60),
	/** 앙코르: 여섯 무기를 한꺼번에. */
	ENCORE(20, 170);

	public final int strike, total;

	JokerMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final JokerMove[] ALL = values();

	public static JokerMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
