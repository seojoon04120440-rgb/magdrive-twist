package com.trick_chip.client.anim;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.anim.PoseSolver;
import com.trick_chip.client.render.ChipHands;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 3인칭: 자세 → 몸 부위와 칩의 자리. 팔이 손의 자리까지 뻗는다. */
public final class ChipSolver {
	/** 손 단위 1 = 몇 픽셀. 실제보다 크게 해서 멀리서도 칩으로 읽힌다. */
	public static final float UNIT = 2.15f;

	public final float[] torso = new float[3], right = new float[6], left = new float[6], rightLeg = new float[3], leftLeg = new float[3], body = new float[6];
	/** 장면(손 단위) → 모델 좌표(픽셀). */
	public final Matrix4f scene = new Matrix4f(), rightHand = new Matrix4f(), leftHand = new Matrix4f();
	public final Vector3f center = new Vector3f();

	public ChipSolver solve(CardPose p, float crouch, float pitch) {
		float[] v = p.v;
		torso[0] = v[CardPose.TORSO_PITCH] + 0.5f * crouch;
		torso[1] = v[CardPose.TORSO_YAW];
		torso[2] = v[CardPose.TORSO_ROLL];
		Matrix4f turn = new Matrix4f().rotateZ(torso[2]).rotateY(torso[1]);
		float shoulderY = 2f + 3.2f * crouch, unit = UNIT * v[CardPose.SCALE];
		Vector3f rs = turn.transformPosition(new Vector3f(-5f, shoulderY, 0f)), ls = turn.transformPosition(new Vector3f(5f, shoulderY, 0f));
		scene.identity().rotateY(torso[1] * 0.35f).translate(0, 3.2f * crouch + pitch * 0.35f * 9f, -1.2f * crouch).rotateZ((float) Math.PI).scale(unit);
		rightHand.set(ChipHands.frame(p, CardPose.RX, unit));
		leftHand.set(ChipHands.frame(p, CardPose.LX, unit));
		// 3인칭 손은 손가락이 없는 상자라서, 손가락 길이의 절반쯤 앞에서 칩을 쥔 것처럼 보이게 한다
		PoseSolver.aim(right, rs, scene.transformPosition(rightHand.transformPosition(reach(p, CardPose.RIGHT_GRIP, 1))), 1f);
		PoseSolver.aim(left, ls, scene.transformPosition(leftHand.transformPosition(reach(p, CardPose.LEFT_GRIP, -1))), -1f);
		scene.transformPosition(rightHand.transformPosition(center.set(0, 0, 0)));

		legs(v);
		return this;
	}

	private static Vector3f reach(CardPose p, int channel, float side) {
		float pinch = p.get(channel + ChipPose.PINCH), fist = p.get(channel + ChipPose.FIST);
		return new Vector3f(-side * (0.45f * pinch + 0.75f * fist), -0.45f + 0.15f * pinch, -0.2f - 1.35f * pinch - 0.55f * fist);
	}

	private void legs(float[] v) {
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
	}
}
