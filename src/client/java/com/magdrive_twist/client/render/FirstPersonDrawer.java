package com.magdrive_twist.client.render;

import com.magdrive_twist.client.anim.HandPose;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 1인칭 화면 한 장: 큐브 + 두 손. */
public final class FirstPersonDrawer {
	private static final float CUBIE = 0.100f;
	private static final HandDrawer HANDS = new HandDrawer();

	private FirstPersonDrawer() {
	}

	/** @param view 화면 좌표계. mirror = 왼손잡이면 큐브 자리만 좌우로 옮긴다 */
	public static void draw(Painter painter, Matrix4f view, HandPose pose, CubeLook look, Fingers fingers, boolean slim, boolean showHands, boolean bothHands, boolean mirror) {
		float side = mirror ? -1f : 1f;
		float[] v = pose.v;
		Matrix4f base = new Matrix4f(view).translate(v[HandPose.X] * side, v[HandPose.Y], v[HandPose.Z])
				.rotateY((float) Math.toRadians(v[HandPose.YAW] * side)).rotateX((float) Math.toRadians(v[HandPose.PITCH])).rotateZ((float) Math.toRadians(v[HandPose.ROLL] * side)).scale(CUBIE);
		look.explode = v[HandPose.EXPLODE];
		look.glow = v[HandPose.GLOW];
		look.resolve();
		CubeDrawer.draw(painter, base, look);

		Matrix4f toCube = new Matrix4f(base).invert().mul(view);
		for (int hand = 0; showHands && hand < 2; hand++) {
			boolean main = hand == 0 != mirror;
			float out = v[main ? HandPose.RIGHT_OUT : HandPose.LEFT_OUT];
			if (!main && !bothHands || out > 0.97f) {
				continue;
			}
			float at = hand == 0 ? 1f : -1f;
			// 팔꿈치는 화면 아래 바깥쪽에 있고 큐브를 절반쯤 따라다닌다
			Vector3f elbow = toCube.transformPosition(new Vector3f(at * 0.52f + v[HandPose.X] * side * 0.55f, -0.90f + (v[HandPose.Y] + 0.325f) * 0.35f, -0.36f + (v[HandPose.Z] + 0.88f) * 0.5f));
			HANDS.draw(painter, base, fingers, hand, elbow, out, main ? v[HandPose.PALM] : 0f, slim);
		}
	}
}
