package com.trick_yoyo.client.anim;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.anim.PoseSolver;
import com.trick_yoyo.client.render.YoyoHands;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 3인칭: 자세 → 몸 부위와 요요의 자리. */
public final class YoyoSolver {
	/** 손 단위 1 = 몇 픽셀. 멀리서도 요요로 읽히게 조금 키운다. */
	public static final float UNIT = 2.7f;

	public final float[] torso = new float[3], right = new float[6], left = new float[6], rightLeg = new float[3], leftLeg = new float[3], body = new float[6];
	/** 장면(손 단위) → 모델 좌표(픽셀). */
	public final Matrix4f scene = new Matrix4f();
	public final Vector3f center = new Vector3f();
	public float unit = UNIT;

	/** @param lead 줄을 맨 손. 0 = 오른손, 1 = 왼손 */
	public YoyoSolver solve(CardPose p, int lead, float crouch, float pitch) {
		float[] v = p.v;
		torso[0] = v[CardPose.TORSO_PITCH] + 0.5f * crouch;
		torso[1] = v[CardPose.TORSO_YAW];
		torso[2] = v[CardPose.TORSO_ROLL];
		Matrix4f turn = new Matrix4f().rotateZ(torso[2]).rotateY(torso[1]);
		float shoulderY = 2f + 3.2f * crouch;
		unit = UNIT * v[CardPose.SCALE];
		Vector3f rs = turn.transformPosition(new Vector3f(-5f, shoulderY, 0f)), ls = turn.transformPosition(new Vector3f(5f, shoulderY, 0f));
		scene.identity().rotateY(torso[1] * 0.35f).translate(0, 3.2f * crouch + pitch * 0.35f * 9f, -1.2f * crouch).rotateZ((float) Math.PI).scale(unit);
		// 3인칭 손은 상자라서, 쥔 요요와 줄 고리가 손바닥 안에 오도록 상자 끝을 그쪽으로 민다
		PoseSolver.aim(right, rs, scene.transformPosition(reach(p, CardPose.RX, 0, lead)), 1f);
		PoseSolver.aim(left, ls, scene.transformPosition(reach(p, CardPose.LX, 1, lead)), -1f);
		scene.transformPosition(reach(p, lead == 0 ? CardPose.RX : CardPose.LX, lead, lead).get(center));

		float stance = v[CardPose.STANCE], step = v[CardPose.STEP];
		rightLeg[0] = 0.05f * stance + 0.20f * step;
		leftLeg[0] = -0.07f * stance - 0.20f * step;
		rightLeg[1] = 0.16f * stance;
		leftLeg[1] = -0.10f * stance;
		rightLeg[2] = 0.05f * stance + 0.05f * Math.abs(step);
		leftLeg[2] = -0.05f * stance - 0.05f * Math.abs(step);
		body[1] = v[CardPose.LIFT];
		body[3] = (float) Math.toRadians(-v[CardPose.LEAN]);
		body[4] = (float) Math.toRadians(-v[CardPose.SPIN]);
		return this;
	}

	private Vector3f reach(CardPose p, int at, int hand, int lead) {
		Matrix4f frame = YoyoHands.frame(p, at, unit);
		if (hand != lead) {
			return frame.transformPosition(new Vector3f(0, -0.1f, -0.7f));
		}
		float held = p.get(YoyoPose.HELD) * Math.max(0f, 1f - p.get(YoyoPose.DROP));
		Vector3f grip = frame.transformPosition(new Vector3f(hand == 0 ? -0.1f : 0.1f, 0.05f, -0.95f));
		return grip.lerp(YoyoHands.anchor(p, lead, unit), (1 - held) * 0.8f);
	}
}
