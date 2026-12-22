package com.magdrive_twist.client.anim;

/** 1인칭 자세 한 장. 좌표는 화면 기준 블록 단위: x+ 오른쪽, y+ 위, z- 앞. */
public final class HandPose {
	public static final int X = 0, Y = 1, Z = 2, PITCH = 3, YAW = 4, ROLL = 5, LEFT_OUT = 6, RIGHT_OUT = 7, EXPLODE = 8, GLOW = 9, PALM = 10, COUNT = 11;

	public final float[] v = new float[COUNT];

	public static HandPose home() {
		HandPose p = new HandPose();
		p.v[X] = 0.0f;
		p.v[Y] = -0.275f;
		p.v[Z] = -0.86f;
		p.v[PITCH] = 33f;
		p.v[YAW] = -9f;
		return p;
	}

	/** 한 손 솔빙. 왼손에 다른 아이템을 들었을 때. */
	public static HandPose oneHanded() {
		HandPose p = home();
		p.v[X] = 0.30f;
		p.v[Y] = -0.30f;
		p.v[YAW] = -20f;
		p.v[LEFT_OUT] = 1f;
		return p;
	}

	public HandPose copy() {
		HandPose p = new HandPose();
		System.arraycopy(v, 0, p.v, 0, COUNT);
		return p;
	}

	public HandPose mix(HandPose to, float w) {
		for (int i = 0; i < COUNT; i++) {
			v[i] += (to.v[i] - v[i]) * w;
		}
		return this;
	}
}
