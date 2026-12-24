package com.trick_casino.boss;

/** 금고지기의 시간표(틱). 앞의 여섯은 모든 보스가 같은 번호를 쓴다. */
public enum VaultMove {
	NONE(0, 0), INTRO(30, 64), SHIFT(30, 60), STAGGER(0, 90), CAUGHT(0, 90), FALL(0, 70),
	/** 두 주먹으로 내리찍고 바닥이 갈라진다. */
	SLAM(22, 48),
	/** 금괴를 뿌린다. */
	BARS(20, 56),
	/** 천장에서 금괴가 쏟아진다. */
	RAIN(24, 76),
	/** 가슴의 금고문을 열고 빨아들인 뒤 문을 쾅 닫는다. 열려 있을 때는 속이 드러나 더 아프다. */
	VACUUM(58, 88),
	/** 어깨로 들이받는다. */
	CHARGE(24, 54),
	/** 몸을 말아 금고가 되어 구른다. */
	SPIN(18, 92);

	public final int strike, total;

	VaultMove(int strike, int total) {
		this.strike = strike;
		this.total = total;
	}

	private static final VaultMove[] ALL = values();

	public static VaultMove byId(int id) {
		return id < 0 || id >= ALL.length ? NONE : ALL[id];
	}
}
