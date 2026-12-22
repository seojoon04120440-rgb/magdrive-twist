package com.magdrive_twist.client.anim;

import static com.magdrive_twist.client.anim.Pose.*;

import com.magdrive_twist.cube.CfopTimeline;

/**
 * 동작 표. 스피드솔빙 영상을 프레임 단위로 보고 뽑은 원칙을 따른다.
 * <ul>
 * <li>홈 그립: 두 엄지는 앞면, 나머지 손가락은 뒤. 큐브는 가슴 앞, 윗면이 살짝 이쪽으로 기운다.
 * <li>R 은 오른 손목 전체가 층과 함께 돌고, U 는 검지가 뒤쪽 모서리를 튕기며 손은 제자리다.
 * <li>한 수는 천천히 떼고 → 가운데가 가장 빠르고 → 자석에 붙으며 딱 멈춘다. 다음 수는 앞 수가 끝나기 직전에 시작한다.
 * <li>큐브 전체가 도는 층의 반대쪽으로 아주 조금 딸려 기운다.
 * <li>마지막 층 앞에서 한 박자 멈칫(인식)하고, 다 맞추면 한 손이 큐브를 잡은 채 다른 손이 타이머를 내려친다.
 * </ul>
 */
public final class Motions {
	/** 1타 "R 컷": 오른쪽 아래 허리에서 왼쪽 위로 손목째 돌려 올려 벤다. */
	public static final Motion R_CUT = new Motion(11f, 0.40f)
			.body(CUBE_RIGHT, 0, 0, 0.20f, 9.5f, 0.40f, 2.5f, 0.56f, -9.5f, 0.70f, -8.5f, 1, 0)
			.body(CUBE_UP, 0, -6.4f, 0.20f, -12f, 0.40f, -5f, 0.56f, 2.5f, 0.70f, 2f, 1, -6.4f)
			.body(CUBE_FWD, 0, 8.3f, 0.20f, 0.5f, 0.40f, 12.5f, 0.56f, 7f, 0.70f, 6.5f, 1, 8.3f)
			.body(CUBE_ROLL, 0, 0, 0.20f, -35, 0.40f, 20, 0.56f, 70, 1, 0)
			.body(CUBE_YAW, 0, 0, 0.20f, 40, 0.56f, -45, 1, 0)
			.body(TORSO_YAW, 0, 0, 0.20f, 0.62f, 0.40f, -0.05f, 0.56f, -0.68f, 0.70f, -0.62f, 1, 0)
			.body(TORSO_ROLL, 0, 0, 0.20f, 0.10f, 0.56f, -0.10f, 1, 0)
			.body(LEAN, 0, 0, 0.20f, -3, 0.45f, 6, 0.70f, 4, 1, 0)
			.body(LEFT_GRIP, 0, 1, 0.10f, 0, 0.78f, 0, 1, 1)
			.body(LEFT_RIGHT, 0, -4, 0.20f, -5, 0.56f, -11, 1, -4)
			.body(LEFT_UP, 0, -7, 0.20f, -5, 0.56f, -11, 1, -7)
			.body(LEFT_FWD, 0, 6, 0.20f, 8, 0.56f, -5, 1, 6)
			.body(STEP, 0, 0, 0.20f, -0.5f, 0.45f, 1, 0.75f, 0.9f, 1, 0)
			.body(EXPLODE, 0, 0, 0.20f, 0, 0.38f, 0.30f, 0.62f, 0.22f, 0.78f, 0, 1, 0)
			.body(GLOW, 0, 0.1f, 0.38f, 1, 0.7f, 0.8f, 1, 0.1f)
			.body(SCALE, 0, 1, 0.38f, 1.35f, 0.62f, 1.3f, 0.80f, 1, 1, 1)
			.hands(HandPose.X, 0, 0, 0.18f, 0.34f, 0.40f, 0.10f, 0.56f, -0.42f, 0.70f, -0.38f, 1, 0)
			.hands(HandPose.Y, 0, -0.325f, 0.18f, -0.40f, 0.40f, -0.18f, 0.56f, 0.06f, 0.70f, 0.02f, 1, -0.325f)
			.hands(HandPose.Z, 0, -0.88f, 0.18f, -0.72f, 0.40f, -0.96f, 0.56f, -0.90f, 1, -0.88f)
			.hands(HandPose.ROLL, 0, 0, 0.18f, -38, 0.40f, 14, 0.56f, 62, 0.70f, 56, 1, 0)
			.hands(HandPose.YAW, 0, -9, 0.18f, -34, 0.56f, 34, 1, -9)
			.hands(HandPose.PITCH, 0, 33, 0.18f, 46, 0.40f, 8, 1, 33)
			.hands(HandPose.LEFT_OUT, 0, 0, 0.12f, 1, 0.74f, 1, 0.94f, 0, 1, 0)
			.hands(HandPose.EXPLODE, 0, 0, 0.18f, 0, 0.38f, 0.26f, 0.60f, 0.18f, 0.76f, 0, 1, 0)
			.hands(HandPose.GLOW, 0, 0, 0.38f, 1, 0.70f, 0.6f, 1, 0);

	/** 2타 "U 플릭": 왼쪽에서 오른쪽으로 수평 백핸드. 왼손이 튕겨 보낸다. */
	public static final Motion U_FLICK = new Motion(11f, 0.40f)
			.body(CUBE_RIGHT, 0, 0, 0.20f, -9, 0.40f, 2.5f, 0.58f, 13, 0.70f, 12, 1, 0)
			.body(CUBE_UP, 0, -6.4f, 0.20f, -4, 0.40f, -5, 0.58f, -3, 1, -6.4f)
			.body(CUBE_FWD, 0, 8.3f, 0.20f, 5.5f, 0.40f, 13, 0.58f, 3, 0.70f, 3.5f, 1, 8.3f)
			.body(CUBE_YAW, 0, 0, 0.20f, 55, 0.58f, -80, 1, 0)
			.body(CUBE_PITCH, 0, 22, 0.40f, 0, 0.60f, 0, 1, 22)
			.body(TORSO_YAW, 0, 0, 0.20f, -0.70f, 0.40f, 0.05f, 0.58f, 0.72f, 0.70f, 0.64f, 1, 0)
			.body(TORSO_ROLL, 0, 0, 0.20f, -0.08f, 0.58f, 0.10f, 1, 0)
			.body(LEAN, 0, 0, 0.20f, -2, 0.45f, 5, 1, 0)
			.body(LEFT_GRIP, 0, 1, 0.22f, 1, 0.34f, 0, 0.78f, 0, 1, 1)
			.body(LEFT_RIGHT, 0, -4, 0.34f, -7, 0.58f, -11, 1, -4)
			.body(LEFT_UP, 0, -7, 0.34f, -5, 0.58f, -6, 1, -7)
			.body(LEFT_FWD, 0, 6, 0.34f, 9, 0.58f, 1, 1, 6)
			.body(STEP, 0, 0, 0.20f, 0.6f, 0.45f, -1, 0.75f, -0.8f, 1, 0)
			.body(EXPLODE, 0, 0, 0.20f, 0, 0.38f, 0.30f, 0.62f, 0.22f, 0.78f, 0, 1, 0)
			.body(GLOW, 0, 0.1f, 0.38f, 1, 0.7f, 0.8f, 1, 0.1f)
			.body(SCALE, 0, 1, 0.38f, 1.35f, 0.62f, 1.3f, 0.80f, 1, 1, 1)
			.hands(HandPose.X, 0, 0, 0.18f, -0.36f, 0.40f, 0.06f, 0.58f, 0.60f, 0.70f, 0.55f, 1, 0)
			.hands(HandPose.Y, 0, -0.325f, 0.18f, -0.20f, 0.40f, -0.20f, 0.58f, -0.16f, 1, -0.325f)
			.hands(HandPose.Z, 0, -0.88f, 0.18f, -0.80f, 0.40f, -0.98f, 0.58f, -0.88f, 1, -0.88f)
			.hands(HandPose.YAW, 0, -9, 0.18f, 48, 0.40f, -6, 0.58f, -74, 0.70f, -66, 1, -9)
			.hands(HandPose.PITCH, 0, 33, 0.40f, 6, 0.62f, 10, 1, 33)
			.hands(HandPose.ROLL, 0, 0, 0.18f, 10, 0.58f, -14, 1, 0)
			.hands(HandPose.LEFT_OUT, 0, 0, 0.20f, 0, 0.34f, 1, 0.74f, 1, 0.94f, 0, 1, 0)
			.hands(HandPose.EXPLODE, 0, 0, 0.18f, 0, 0.38f, 0.26f, 0.60f, 0.18f, 0.76f, 0, 1, 0)
			.hands(HandPose.GLOW, 0, 0, 0.38f, 1, 0.70f, 0.6f, 1, 0);

	/** 3타 "더블 플릭": 한 바퀴 돌며 두 손으로 머리 위에서 내려찍는다. */
	public static final Motion DOUBLE_FLICK = new Motion(15f, 0.52f)
			.body(CUBE_RIGHT, 0, 0, 0.18f, 5, 0.36f, 1, 0.52f, 0, 1, 0)
			.body(CUBE_UP, 0, -6.4f, 0.14f, -9, 0.36f, 12, 0.44f, 9, 0.52f, -9.5f, 0.66f, -10, 1, -6.4f)
			.body(CUBE_FWD, 0, 8.3f, 0.14f, 6, 0.36f, 1.5f, 0.44f, 8, 0.52f, 11.5f, 0.66f, 11, 1, 8.3f)
			.body(CUBE_PITCH, 0, 22, 0.36f, -40, 0.52f, 70, 0.66f, 64, 1, 22)
			.body(CUBE_YAW, 0, 0, 0.36f, 45, 0.52f, 0, 1, 0)
			.body(TORSO_YAW, 0, 0, 0.16f, 0.45f, 0.40f, -0.25f, 0.55f, 0, 1, 0)
			.body(TORSO_PITCH, 0, 0, 0.36f, -0.12f, 0.52f, 0.14f, 0.68f, 0.12f, 1, 0)
			.body(LEAN, 0, 0, 0.36f, -6, 0.54f, 8, 0.70f, 7, 1, 0)
			.body(SPIN, 0, 0, 0.08f, 6, 0.48f, 360, 1, 360)
			.body(LIFT, 0, 0, 0.12f, -0.05f, 0.34f, 0.22f, 0.52f, -0.06f, 0.66f, -0.05f, 1, 0)
			.body(LEFT_GRIP, 0, 1, 1, 1)
			.body(STEP, 0, 0, 0.34f, 0.4f, 0.54f, 1, 0.75f, 0.9f, 1, 0)
			.body(EXPLODE, 0, 0, 0.30f, 0.12f, 0.50f, 0.50f, 0.60f, 0.42f, 0.74f, 0, 1, 0)
			.body(GLOW, 0, 0.1f, 0.34f, 1, 0.72f, 1, 1, 0.1f)
			.body(SCALE, 0, 1, 0.36f, 1.25f, 0.52f, 1.65f, 0.64f, 1.55f, 0.80f, 1, 1, 1)
			.hands(HandPose.X, 0, 0, 0.18f, 0.10f, 0.52f, 0, 1, 0)
			.hands(HandPose.Y, 0, -0.325f, 0.12f, -0.42f, 0.36f, 0.34f, 0.44f, 0.24f, 0.53f, -0.50f, 0.66f, -0.52f, 1, -0.325f)
			.hands(HandPose.Z, 0, -0.88f, 0.36f, -0.80f, 0.52f, -0.98f, 0.66f, -0.96f, 1, -0.88f)
			.hands(HandPose.PITCH, 0, 33, 0.36f, -34, 0.53f, 66, 0.66f, 62, 1, 33)
			.hands(HandPose.YAW, 0, -9, 0.30f, 26, 0.53f, 0, 1, -9)
			.hands(HandPose.ROLL, 0, 0, 0.30f, 16, 0.53f, 0, 1, 0)
			.hands(HandPose.EXPLODE, 0, 0, 0.30f, 0.08f, 0.50f, 0.44f, 0.60f, 0.38f, 0.74f, 0, 1, 0)
			.hands(HandPose.GLOW, 0, 0, 0.34f, 1, 0.72f, 0.8f, 1, 0);

	/** 궁극기. 진행도 1 = 24틱 + 회복 9틱. 단계 경계는 CfopTimeline 을 따른다. */
	public static final Motion CFOP;

	static {
		float total = CfopTimeline.TOTAL + CfopTimeline.RECOVER;
		float cross = 5 / total, f2l = 13 / total, oll = 18 / total, slam = 23.2f / total, hit = 24.4f / total, hold = 28 / total;
		CFOP = new Motion(total, hit)
				.body(CUBE_RIGHT, 0, 0, 6 / total, 1.6f, 8 / total, -1.6f, 10 / total, 1.6f, 12 / total, -1.6f, f2l, 0, oll, 0, hold, -1.5f, 1, 0)
				.body(CUBE_UP, 0, -6.4f, 2 / total, -8.5f, cross, -6.5f, f2l, -5, 15 / total, 10.5f, oll, 11, 20 / total, -4, slam, -5, hit, -7.5f, hold, -7, 1, -6.4f)
				.body(CUBE_FWD, 0, 8.3f, 2 / total, 6.5f, cross, 9.5f, f2l, 8.5f, 15 / total, 3, oll, 3, 20 / total, 9.5f, hit, 9.5f, hold, 9, 1, 8.3f)
				.body(CUBE_PITCH, 0, 22, cross, 60, f2l, 25, 15 / total, -30, oll, -30, 20 / total, 30, hit, 20, 1, 22)
				.body(CUBE_YAW, 0, 0, cross, 45, 7 / total, 20, 9 / total, -20, 11 / total, 20, f2l, -10, oll, 180, 20 / total, 360, 1, 360)
				.body(TORSO_YAW, 0, 0, 6 / total, 0.30f, 8 / total, -0.30f, 10 / total, 0.30f, 12 / total, -0.30f, f2l, 0, 21 / total, 0.12f, slam, 0.35f, hit, -0.22f, hold, -0.18f, 1, 0)
				.body(TORSO_PITCH, 0, 0, 2 / total, 0.13f, cross, 0.10f, f2l, 0, 16 / total, -0.14f, oll, -0.12f, 20 / total, 0.06f, slam, -0.04f, hit, 0.14f, hold, 0.12f, 1, 0)
				.body(LEAN, 0, 0, cross, 5, f2l, 2, 16 / total, -6, slam, -3, hit, 8, hold, 6, 1, 0)
				.body(LIFT, 0, 0, 2 / total, -0.05f, cross, -0.03f, f2l, 0, 16 / total, 0.28f, oll, 0.26f, slam, 0.12f, hit, -0.06f, hold, -0.04f, 1, 0)
				.body(RIGHT_GRIP, 0, 1, 21 / total, 1, 22.2f / total, 0, hold, 0, 1, 1)
				.body(RIGHT_RIGHT, 0, 4, 21 / total, 4, slam, 7, hit, 1.5f, hold, 2, 1, 4)
				.body(RIGHT_UP, 0, -6, 21 / total, -5, slam, 9, hit, -4.4f, hold, -4, 1, -6)
				.body(RIGHT_FWD, 0, 8, 21 / total, 8, slam, 4, hit, 10, hold, 9.5f, 1, 8)
				.body(STEP, 0, 0, cross, 0.8f, f2l, 0.6f, oll, 0, hit, 1, hold, 0.9f, 1, 0)
				.body(EXPLODE, 0, 0, 2 / total, 0.10f, f2l, 0.10f, 16 / total, 0.22f, oll, 0.18f, slam, 0.12f, hit, 0.75f, 26 / total, 0.45f, hold, 0, 1, 0)
				.body(GLOW, 0, 0.6f, 2 / total, 1, hold, 1, 1, 0.1f)
				.body(SCALE, 0, 1, 2 / total, 1.25f, f2l, 1.3f, oll, 1.55f, slam, 1.4f, hit, 1.8f, hold, 1.2f, 1, 1)
				.hands(HandPose.X, 0, 0, 6 / total, 0.05f, 8 / total, -0.05f, 10 / total, 0.05f, 12 / total, -0.05f, f2l, 0, slam, -0.03f, hit, -0.02f, hold, -0.03f, 1, 0)
				.hands(HandPose.Y, 0, -0.325f, 2 / total, -0.36f, cross, -0.27f, f2l, -0.25f, 15.5f / total, 0.02f, oll, 0.02f, 20 / total, -0.22f, slam, -0.22f, hit, -0.40f, hold, -0.36f, 1, -0.325f)
				.hands(HandPose.Z, 0, -0.88f, cross, -0.80f, f2l, -0.80f, 15.5f / total, -0.94f, oll, -0.94f, 20 / total, -0.80f, hit, -0.88f, 1, -0.88f)
				.hands(HandPose.PITCH, 0, 33, 2 / total, 50, cross, 38, f2l, 28, 15.5f / total, 2, oll, 0, 20 / total, 36, slam, 30, hit, 42, hold, 36, 1, 33)
				.hands(HandPose.YAW, 0, -9, cross, 6, 6.5f / total, -24, 8.5f / total, 20, 10.5f / total, -24, 12.5f / total, 20, f2l, -4, oll, -30, 20 / total, -9, 1, -9)
				.hands(HandPose.ROLL, 0, 0, 6 / total, -7, 8 / total, 7, 10 / total, -7, 12 / total, 7, f2l, 0, slam, 5, hit, -5, hold, -3, 1, 0)
				.hands(HandPose.PALM, 0, 0, 21.2f / total, 0, slam, 1, hit, 2, hold, 2, 0.94f, 0, 1, 0)
				.hands(HandPose.EXPLODE, 0, 0, 2 / total, 0.04f, slam, 0.05f, hit, 0.62f, 26 / total, 0.34f, hold, 0, 1, 0)
				.hands(HandPose.GLOW, 0, 0.5f, 2 / total, 1, hold, 1, 1, 0);
	}

	private Motions() {
	}

	/** 서 있을 때의 숨쉬기와, 걸을 때의 가벼운 흔들림. */
	public static void idle(Pose pose, float time, float moving) {
		float breathe = (float) Math.sin(time * 0.09f), step = (float) Math.sin(time * 0.62f);
		pose.add(CUBE_UP, breathe * 0.22f + step * 0.30f * moving).add(CUBE_FWD, breathe * 0.12f).add(CUBE_ROLL, (float) Math.sin(time * 0.053f) * 3f).add(CUBE_YAW, (float) Math.sin(time * 0.071f + 1f) * 5f);
		pose.add(TORSO_YAW, 0.05f + breathe * 0.012f).set(STANCE, 1f - moving).set(GLOW, 0.1f);
	}

	/** 인스펙션(우클릭 유지): 큐브를 눈앞으로 들어 올려 이리저리 돌려 본다. */
	public static void inspect(Pose pose, float time, float w) {
		Pose to = pose.copy();
		to.set(CUBE_UP, -1.6f).set(CUBE_FWD, 9.6f).set(CUBE_PITCH, 12f + 16f * stepWave(time * 0.075f)).set(CUBE_YAW, 90f * stepWave(time * 0.058f + 0.3f)).set(HEAD_PITCH, 0.16f).set(GLOW, 0.8f).set(TORSO_YAW, 0f);
		pose.mix(to, w);
	}

	public static void inspect(HandPose pose, float time, float w) {
		HandPose to = pose.copy();
		to.v[HandPose.Y] = -0.13f;
		to.v[HandPose.Z] = -0.80f;
		to.v[HandPose.PITCH] = 24f + 16f * stepWave(time * 0.075f);
		to.v[HandPose.YAW] = -4f + 32f * stepWave(time * 0.058f + 0.3f);
		to.v[HandPose.GLOW] = 0.8f;
		pose.mix(to, w);
	}

	/** -1 과 1 사이를 오가되 끝에서 잠깐 멈추는 파형. 사람이 면을 하나씩 확인하는 박자다. */
	private static float stepWave(float t) {
		float s = (float) Math.sin(t * Math.PI * 2);
		return Math.max(-1f, Math.min(1f, s * 1.9f)) * (1f - 0.08f * (float) Math.cos(t * 9f));
	}
}
