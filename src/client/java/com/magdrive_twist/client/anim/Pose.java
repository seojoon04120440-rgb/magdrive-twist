package com.magdrive_twist.client.anim;

/**
 * 3인칭 자세 한 장. 좌표는 플레이어 기준 픽셀이고 원점은 목이다: right+ 오른쪽, up+ 위, fwd+ 앞.
 * 팔 각도는 직접 정하지 않는다. 큐브 자리만 정하면 PoseSolver 가 두 손이 큐브에 닿게 팔을 계산한다.
 */
public final class Pose {
	public static final int CUBE_RIGHT = 0, CUBE_UP = 1, CUBE_FWD = 2, CUBE_PITCH = 3, CUBE_YAW = 4, CUBE_ROLL = 5,
			TORSO_YAW = 6, TORSO_PITCH = 7, TORSO_ROLL = 8, SPIN = 9, LIFT = 10, LEFT_GRIP = 11, LEFT_RIGHT = 12, LEFT_UP = 13, LEFT_FWD = 14,
			STANCE = 15, STEP = 16, EXPLODE = 17, GLOW = 18, SCALE = 19, HEAD_PITCH = 20, RIGHT_GRIP = 21, RIGHT_RIGHT = 22, RIGHT_UP = 23, RIGHT_FWD = 24, LEAN = 25, COUNT = 26;

	public final float[] v = new float[COUNT];

	public static Pose home() {
		Pose p = new Pose();
		p.set(CUBE_UP, -6.4f).set(CUBE_FWD, 8.3f).set(CUBE_PITCH, 22f).set(LEFT_GRIP, 1f).set(RIGHT_GRIP, 1f).set(SCALE, 1f);
		p.set(LEFT_RIGHT, -8f).set(LEFT_UP, -10f).set(LEFT_FWD, 2f).set(RIGHT_RIGHT, 8f).set(RIGHT_UP, -10f).set(RIGHT_FWD, 2f);
		return p;
	}

	public Pose set(int channel, float value) {
		v[channel] = value;
		return this;
	}

	public Pose add(int channel, float value) {
		v[channel] += value;
		return this;
	}

	public float get(int channel) {
		return v[channel];
	}

	public Pose copy() {
		Pose p = new Pose();
		System.arraycopy(v, 0, p.v, 0, COUNT);
		return p;
	}

	/** this → to 로 w 만큼 섞는다. */
	public Pose mix(Pose to, float w) {
		for (int i = 0; i < COUNT; i++) {
			v[i] += (to.v[i] - v[i]) * w;
		}
		return this;
	}
}
