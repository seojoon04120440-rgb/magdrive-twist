package com.cardistry_deck.client.anim;

import com.cardistry_deck.client.render.CardHands;
import com.cardistry_deck.client.render.DeckRig;
import com.magdrive_twist.client.anim.PoseSolver;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 3인칭: 자세 → 모델 부위의 위치·각도와 덱의 자리. 두 손이 묶음에 닿도록 팔을 역산한다. */
public final class CardSolver {
	/** 카드 1인치 = 몇 픽셀. 실제보다 크게 해서 멀리서도 읽힌다. */
	public static final float INCH = 1.62f;

	public final float[] torso = new float[3], right = new float[6], left = new float[6], rightLeg = new float[3], leftLeg = new float[3], body = new float[6];
	/** 덱 장면(인치) → 모델 좌표(픽셀). */
	public final Matrix4f scene = new Matrix4f();
	public final DeckRig rig = new DeckRig();
	/** 오른손의 장면 중심. 자세가 풀릴 때 덱을 손으로 옮기는 데 쓴다. */
	public final Vector3f center = new Vector3f();

	public CardSolver solve(CardPose p, float crouch, float pitch) {
		float[] v = p.v;
		torso[0] = v[CardPose.TORSO_PITCH] + 0.5f * crouch;
		torso[1] = v[CardPose.TORSO_YAW];
		torso[2] = v[CardPose.TORSO_ROLL];
		Matrix4f turn = new Matrix4f().rotateZ(torso[2]).rotateY(torso[1]);
		float shoulderY = 2f + 3.2f * crouch;
		Vector3f rs = turn.transformPosition(new Vector3f(-5f, shoulderY, 0f)), ls = turn.transformPosition(new Vector3f(5f, shoulderY, 0f));

		float follow = -pitch * 0.25f * 9f, inch = INCH * v[CardPose.SCALE];
		// 모델 좌표는 y 가 아래, 플레이어의 오른쪽이 x- 이다. z 로 반 바퀴 돌리면 화면 좌표와 같은 방향이 된다
		scene.identity().rotateY(torso[1] * 0.35f).translate(0, 3.2f * crouch - follow, -1.2f * crouch).rotateZ((float) Math.PI).scale(inch);
		CardHands.rig(p, rig, inch);

		Vector3f r = grip(p, CardPose.RIGHT_GRIP, rig.right, new Vector3f(1.55f, -1.3f, 0.2f), new Vector3f(0.7f, 0f, 1.5f), 1);
		Vector3f l = grip(p, CardPose.LEFT_GRIP, rig.left, new Vector3f(-1.0f, -1.2f, -0.9f), new Vector3f(-0.8f, -0.2f, -1.2f), -1);
		PoseSolver.aim(right, rs, scene.transformPosition(r), 1f);
		PoseSolver.aim(left, ls, scene.transformPosition(l), -1f);
		scene.transformPosition(rig.left.transformPosition(center.set(0, 0, 0)));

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

	/** 손이 가야 할 자리 (장면 좌표). */
	private static Vector3f grip(CardPose p, int channel, Matrix4f frame, Vector3f base, Vector3f flow, float side) {
		float fan = p.get(channel + CardPose.FAN) + p.get(channel + CardPose.FACE), squeeze = p.get(channel + CardPose.FLOW), rest = Math.max(0, 1 - fan - squeeze);
		Vector3f at = new Vector3f().fma(rest, base).fma(squeeze, flow).fma(fan, new Vector3f(side * 0.2f, -1.9f, 0f));
		return frame.transformPosition(at);
	}
}
