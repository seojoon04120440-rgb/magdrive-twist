package com.magdrive_twist.client.anim;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 자세(Pose) → 모델 부위의 위치·각도. 모델 좌표는 y 가 아래로 +, 앞이 z-, 플레이어의 오른쪽이 x- 이다. */
public final class PoseSolver {
	/** 3인칭 큐브 한 칸의 크기(픽셀). */
	public static final float CUBIE = 1.72f;

	public final float[] torso = new float[3];
	/** 위치 3 + 각도 3. */
	public final float[] right = new float[6], left = new float[6], rightLeg = new float[3], leftLeg = new float[3];
	/** playerAnimator 의 body: 위치(블록) 3 + 각도 3. */
	public final float[] body = new float[6];
	/** 큐브 중심의 모델 좌표계 행렬. 단위 1 = 조각 한 칸, y 는 위로 +. */
	public final Matrix4f cube = new Matrix4f();
	public final Vector3f cubeCenter = new Vector3f();

	/**
	 * @param crouch 1 = 웅크림. 어깨가 내려가고 몸통이 숙은 바닐라 자세 위에 얹는다.
	 * @param pitch  머리 상하 각(라디안). 큐브를 시선 쪽으로 조금 따라가게 한다.
	 */
	public PoseSolver solve(Pose p, float crouch, float pitch) {
		float yaw = p.v[Pose.TORSO_YAW];
		torso[0] = p.v[Pose.TORSO_PITCH] + 0.5f * crouch;
		torso[1] = yaw;
		torso[2] = p.v[Pose.TORSO_ROLL];
		// 몸통을 따라 도는 어깨. 목(원점)이 회전축이다
		Matrix4f turn = new Matrix4f().rotateZ(torso[2]).rotateY(torso[1]);
		float shoulderY = 2f + 3.2f * crouch;
		Vector3f rs = turn.transformPosition(new Vector3f(-5f, shoulderY, 0f)), ls = turn.transformPosition(new Vector3f(5f, shoulderY, 0f));

		// 큐브. 시선을 25% 만큼 따라 오르내린다
		float follow = -pitch * 0.25f * 9f;
		cubeCenter.set(-p.v[Pose.CUBE_RIGHT], -p.v[Pose.CUBE_UP] - follow + 3.2f * crouch, -p.v[Pose.CUBE_FWD] - 1.2f * crouch);
		new Matrix4f().rotateY(torso[1] * 0.35f).transformPosition(cubeCenter);
		float scale = CUBIE * p.v[Pose.SCALE];
		// 앞면(F)이 플레이어 얼굴 쪽, 윗면이 위
		cube.identity().translate(cubeCenter).rotateY(torso[1] * 0.5f).rotateZ((float) Math.PI)
				.rotateY(rad(p.v[Pose.CUBE_YAW])).rotateX(rad(p.v[Pose.CUBE_PITCH])).rotateZ(rad(p.v[Pose.CUBE_ROLL])).scale(scale);

		float side = 1.5f * CUBIE * Math.min(1.15f, p.v[Pose.SCALE]) + 0.4f;
		Vector3f gripR = turn.transformDirection(new Vector3f(-side, 0.5f, 0.6f)).add(cubeCenter), gripL = turn.transformDirection(new Vector3f(side, 0.5f, 0.6f)).add(cubeCenter);
		Vector3f freeL = turn.transformPosition(new Vector3f(-p.v[Pose.LEFT_RIGHT], -p.v[Pose.LEFT_UP] + 3.2f * crouch, -p.v[Pose.LEFT_FWD]));
		Vector3f freeR = turn.transformPosition(new Vector3f(-p.v[Pose.RIGHT_RIGHT], -p.v[Pose.RIGHT_UP] + 3.2f * crouch, -p.v[Pose.RIGHT_FWD]));
		aim(right, rs, freeR.lerp(gripR, p.v[Pose.RIGHT_GRIP]), 1f);
		aim(left, ls, freeL.lerp(gripL, p.v[Pose.LEFT_GRIP]), -1f);

		float stance = p.v[Pose.STANCE], step = p.v[Pose.STEP];
		rightLeg[0] = 0.05f * stance + 0.20f * step;
		leftLeg[0] = -0.07f * stance - 0.20f * step;
		rightLeg[1] = 0.16f * stance;
		leftLeg[1] = -0.10f * stance;
		rightLeg[2] = 0.05f * stance + 0.05f * Math.abs(step);
		leftLeg[2] = -0.05f * stance - 0.05f * Math.abs(step);

		body[0] = 0f;
		body[1] = p.v[Pose.LIFT];
		body[2] = 0f;
		body[3] = rad(-p.v[Pose.LEAN]);
		body[4] = rad(-p.v[Pose.SPIN]);
		body[5] = 0f;
		return this;
	}

	/** 어깨에서 목표까지 팔을 뻗는다. 팔 상자의 중심선이 어깨 축에서 1픽셀 바깥이라 그만큼 보정한다. */
	private static void aim(float[] out, Vector3f shoulder, Vector3f target, float side) {
		float dx = target.x - shoulder.x + side * 0.9f, dy = target.y - shoulder.y, dz = target.z - shoulder.z;
		float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		// 멀리 뻗을 때 어깨가 앞으로 최대 2픽셀 따라 나간다
		float push = Math.max(0f, Math.min(2f, (length - 10.5f) * 0.7f));
		out[0] = shoulder.x + dx / length * push * 0.5f;
		out[1] = shoulder.y + dy / length * push * 0.5f;
		out[2] = shoulder.z + dz / length * push;
		out[3] = -(float) Math.acos(Math.max(-1f, Math.min(1f, dy / length)));
		out[4] = (float) Math.atan2(-dx, -dz);
		out[5] = 0f;
	}

	private static float rad(float degrees) {
		return (float) Math.toRadians(degrees);
	}
}
