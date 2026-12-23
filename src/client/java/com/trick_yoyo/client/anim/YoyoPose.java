package com.trick_yoyo.client.anim;

import static com.cardistry_deck.client.anim.CardPose.*;

import com.cardistry_deck.client.anim.CardPose;

/**
 * 요요를 쥔 자세. 채널 묶음은 카드와 같은 CardPose 를 쓰고 뜻만 여기서 다시 정한다.
 * 손 좌표계는 z- 가 손가락 쪽, y+ 가 손등, 오른손은 x- 가 엄지 쪽이다.
 */
public final class YoyoPose {
	/** 손에 든 요요의 크기 0~1. 던진 순간 0 이 된다. */
	public static final int HELD = SPLIT;
	/** 가운뎃손가락에서 늘어뜨린 줄의 길이(손 단위). 0 이면 손에 쥐고 있다. */
	public static final int DROP = RIBBON;
	/** 두 손 사이의 별 모양 줄: 이어진 변의 수 0~5, 5~6 은 조여드는 정도. */
	public static final int STAR = SYBIL;
	/** 요요가 손 안에서 기운 각도(도). */
	public static final int TILT = BEND_R;
	/** 오른손 그립. 아무것도 없으면 엄지와 중지로 양쪽 허브를 집어 검지로 돌린다. */
	public static final int PALM = 0, OUT = 1, STRING = 2;
	/** 왼손 그립: 검지로 줄을 받친다. 나머지는 오른손과 같다. */
	public static final int POINT = 0;

	private YoyoPose() {
	}

	/** 1인칭 기본: 손바닥을 위로 하고 손가락 끝에서 요요를 돌린다. */
	public static CardPose hands() {
		return new CardPose().right(0.20f, -0.245f, -0.50f, 30, 12, 168).left(-0.24f, -0.42f, -0.60f, 30, -20, 0).set(LEFT_OUT, 1).set(HELD, 1).set(SCALE, 1f);
	}

	/** 줄을 늘어뜨리고 서 있는 자세: 손등이 위, 가운뎃손가락 고리에서 줄이 나간다. */
	public static CardPose hold(CardPose p) {
		return p.right(0.225f, -0.215f, -0.62f, 32, 20, -10).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + STRING, 0).set(RIGHT_GRIP + OUT, 1);
	}

	/** 3인칭 기본. 왼팔은 바닐라에 맡긴다. */
	public static CardPose body() {
		return new CardPose().right(4.6f, -8.2f, -8.2f, 20, 20, 150).left(-5f, -8f, -7f, 20, -20, 0).set(LEFT_OUT, 1).set(HELD, 1).set(SCALE, 1f);
	}

	public static CardPose holdBody(CardPose p) {
		return p.right(4.6f, -3.2f, -10.2f, 0, 8, -10).set(HELD, 0).set(RIGHT_GRIP + PALM, 0).set(RIGHT_GRIP + STRING, 0).set(RIGHT_GRIP + OUT, 1);
	}

	/** 왼손잡이: 좌우 손의 역할과 좌우 방향을 통째로 바꾼다. */
	public static CardPose mirror(CardPose p) {
		CardPose out = p.copy();
		for (int i = 0; i < 6; i++) {
			float flip = i == 0 || i == 4 || i == 5 ? -1 : 1;
			out.set(LX + i, p.get(RX + i) * flip).set(RX + i, p.get(LX + i) * flip);
		}
		for (int i = 0; i < 3; i++) {
			out.set(LEFT_GRIP + i, p.get(RIGHT_GRIP + i)).set(RIGHT_GRIP + i, p.get(LEFT_GRIP + i));
		}
		return out.set(LEFT_OUT, p.get(RIGHT_OUT)).set(RIGHT_OUT, p.get(LEFT_OUT)).set(TORSO_YAW, -p.get(TORSO_YAW)).set(TORSO_ROLL, -p.get(TORSO_ROLL)).set(SPIN, -p.get(SPIN));
	}
}
