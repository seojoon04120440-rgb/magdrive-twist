package com.cardistry_deck.client.anim;

/**
 * 자세 한 장. 1인칭과 3인칭이 같은 채널을 쓴다.
 * 두 손의 "카드 묶음"이 어디에 있는지만 정하면 손과 팔은 CardHands / CardSolver 가 그 자리로 맞춰 온다.
 * 1인칭은 화면 기준 블록, 3인칭은 목 기준 픽셀이며 둘 다 x 오른쪽, y 위, z- 가 앞이다.
 */
public final class CardPose {
	public static final int LX = 0, LY = 1, LZ = 2, LPITCH = 3, LYAW = 4, LROLL = 5, RX = 6, RY = 7, RZ = 8, RPITCH = 9, RYAW = 10, RROLL = 11,
			SPLIT = 12, FAN_L = 13, FAN_R = 14, BEND_L = 15, BEND_R = 16, SPRING = 17, RIBBON = 18, SYBIL = 19, GLOW = 20, LEFT_OUT = 21, RIGHT_OUT = 22, LEFT_GRIP = 23, RIGHT_GRIP = 26,
			TORSO_YAW = 29, TORSO_PITCH = 30, TORSO_ROLL = 31, SPIN = 32, LIFT = 33, LEAN = 34, STEP = 35, STANCE = 36, HEAD_PITCH = 37, SCALE = 38, COUNT = 39;
	/**
	 * 그립. LEFT_GRIP + n, RIGHT_GRIP + n 채널이 그 그립의 비율이고, 모두 0 이면 기본 그립(왼손 딜러 그립, 오른손 집게)이다.
	 * FAN = 뒷면이 이쪽을 보는 부채, FLOW = 스프링(오른손은 휘어 쥐고 왼손은 받친다), FACE = 앞면이 이쪽을 보는 부채.
	 */
	public static final int BASE = -1, FAN = 0, FLOW = 1, FACE = 2;

	public final float[] v = new float[COUNT];

	/** 1인칭 기본: 왼손에 덱, 오른손은 오른쪽 아래 모서리를 살짝 쥔다. */
	public static CardPose hands() {
		CardPose p = new CardPose();
		return p.left(-0.01f, -0.255f, -0.78f, -42, 5, 8).right(-0.01f, -0.255f, -0.78f, -42, 5, 8).set(SCALE, 1f);
	}

	/** 3인칭 기본. */
	public static CardPose body() {
		CardPose p = new CardPose();
		return p.left(0f, -6.2f, -8.4f, -52, 6, 8).right(0f, -6.2f, -8.4f, -52, 6, 8).set(SCALE, 1f);
	}

	public CardPose left(float x, float y, float z, float pitch, float yaw, float roll) {
		return set(LX, x).set(LY, y).set(LZ, z).set(LPITCH, pitch).set(LYAW, yaw).set(LROLL, roll);
	}

	public CardPose right(float x, float y, float z, float pitch, float yaw, float roll) {
		return set(RX, x).set(RY, y).set(RZ, z).set(RPITCH, pitch).set(RYAW, yaw).set(RROLL, roll);
	}

	public CardPose grips(int left, int right) {
		for (int i = 0; i < 3; i++) {
			v[LEFT_GRIP + i] = left == i ? 1 : 0;
			v[RIGHT_GRIP + i] = right == i ? 1 : 0;
		}
		return this;
	}

	/** 부채 각도: 왼손, 오른손. */
	public CardPose fans(float left, float right) {
		return set(FAN_L, left).set(FAN_R, right);
	}

	public CardPose torso(float yaw, float pitch, float roll) {
		return set(TORSO_YAW, yaw).set(TORSO_PITCH, pitch).set(TORSO_ROLL, roll);
	}

	public CardPose set(int channel, float value) {
		v[channel] = value;
		return this;
	}

	public CardPose add(int channel, float value) {
		v[channel] += value;
		return this;
	}

	public float get(int channel) {
		return v[channel];
	}

	public CardPose copy() {
		CardPose p = new CardPose();
		System.arraycopy(v, 0, p.v, 0, COUNT);
		return p;
	}

	public CardPose mix(CardPose to, float w) {
		for (int i = 0; i < COUNT; i++) {
			v[i] += (to.v[i] - v[i]) * w;
		}
		return this;
	}
}
