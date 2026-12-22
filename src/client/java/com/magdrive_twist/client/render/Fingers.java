package com.magdrive_twist.client.render;

import org.joml.Vector3f;

/**
 * 1인칭 핑거트릭. 큐브에서 지금 도는 층을 보고 어느 손가락이 어떻게 움직일지 정한다. 좌표는 큐브 기준(조각 한 칸 = 1).
 * <ul>
 * <li>R / L: 그쪽 손이 손목째 층과 함께 돈다. 끝나면 홈 그립으로 고쳐 잡는다.
 * <li>U / U': 오른손 / 왼손 검지가 뒤쪽 모서리를 튕긴다. 두 번 돌 때는 검지 → 중지로 이어 튕긴다.
 * <li>D / D': 왼손 / 오른손 약지가 아래층을 당긴다.
 * <li>F / F': 오른손 / 왼손 검지가 앞층 위쪽을 넘긴다.
 * <li>M: 왼손 약지·중지가 뒤에서 가운데 줄을 밀어 올린다.
 * </ul>
 */
public final class Fingers {
	public static final int INDEX = 0, MIDDLE = 1, RING = 2, PINKY = 3, THUMB = 4;
	/** 오른손 홈 그립의 손끝 자리. 왼손은 x 를 뒤집는다. */
	private static final float[][] HOME = {{0.62f, 1.16f, -1.70f}, {0.55f, 0.26f, -1.72f}, {0.62f, -0.62f, -1.72f}, {1.22f, -1.30f, -1.62f}, {0.80f, -0.30f, 1.72f}};

	/** tips[손][손가락]. 손 0 = 오른손, 1 = 왼손. */
	public final Vector3f[][] tips = new Vector3f[2][5];
	/** 손목이 x축으로 돌아간 각도(도). */
	public final float[] wrist = new float[2];
	private float lastDegrees;
	private int lastMove = -1;

	public Fingers() {
		for (int hand = 0; hand < 2; hand++) {
			for (int i = 0; i < 5; i++) {
				tips[hand][i] = home(hand, i);
			}
		}
	}

	private static Vector3f home(int hand, int finger) {
		float[] h = HOME[finger];
		return new Vector3f(hand == 0 ? h[0] : -h[0], h[1], h[2]);
	}

	/** @param dt 지난 프레임부터 흐른 틱 */
	public void update(CubeLook look, float dt) {
		dt = Math.min(dt, 3f);
		boolean turning = !look.freeSpin && look.frac > 0.001f && look.frac < 0.999f;
		float delta = turning ? look.degrees - (look.moveId == lastMove ? lastDegrees : look.startDegrees) : 0f;
		lastDegrees = look.degrees;
		lastMove = turning ? look.moveId : -1;

		int[] active = {-1, -1};
		Vector3f[] follow = new Vector3f[2];
		if (turning) {
			switch (look.axis) {
				case 0 -> {
					if (look.layer == 1) {
						wrist[0] += delta;
					} else if (look.layer == -1) {
						wrist[1] += delta;
					} else {
						// 가운데 줄: 뒤에서 위로 밀거나(+) 아래로 당긴다(-)
						boolean second = look.half && look.frac > 0.5f;
						active[1] = second ? MIDDLE : RING;
						float k = look.half ? (look.frac * 2f) % 1f : look.frac;
						follow[1] = new Vector3f(-0.05f, look.sign * (-1.15f + 2.3f * k), -1.62f - 0.30f * (float) Math.sin(k * Math.PI) * 0.3f);
					}
				}
				case 1 -> {
					boolean clockwise = look.sign < 0;
					int hand = look.layer == 1 ? (clockwise ? 0 : 1) : (clockwise ? 0 : 1);
					boolean second = look.half && look.frac > 0.5f;
					active[hand] = look.layer == 1 ? (second ? MIDDLE : INDEX) : look.layer == 0 ? MIDDLE : RING;
					float k = look.half ? (look.frac * 2f) % 1f : look.frac;
					float side = hand == 0 ? 1f : -1f, height = look.layer * 1.12f;
					// 뒷면 가운데에서 걸어 옆으로 쓸어 내며 모서리를 지나면 떨어진다
					double a = Math.toRadians(-70 + 105 * k);
					follow[hand] = new Vector3f(side * (float) (Math.sin(a) * 1.75f + 1.45f * k), height, -(float) Math.cos(a) * 1.78f + 0.30f * k);
				}
				default -> {
					int hand = look.sign < 0 ? 0 : 1;
					active[hand] = INDEX;
					float side = hand == 0 ? 1f : -1f;
					double a = Math.toRadians(-35 + 100 * look.frac);
					follow[hand] = new Vector3f(side * (float) Math.sin(a) * 1.95f, (float) Math.cos(a) * 1.85f, look.layer * 1.0f);
				}
			}
		}
		for (int hand = 0; hand < 2; hand++) {
			boolean riding = turning && look.axis == 0 && look.layer == (hand == 0 ? 1 : -1);
			if (!riding) {
				// 다시 잡기: 손가락을 살짝 벌리며 원래 각도로
				wrist[hand] *= (float) Math.exp(-0.42f * dt);
			}
			wrist[hand] = Math.max(-120f, Math.min(120f, wrist[hand]));
			for (int i = 0; i < 5; i++) {
				Vector3f want = home(hand, i);
				float speed = 0.55f;
				if (active[hand] == i) {
					want = follow[hand];
					speed = 2.6f;
				} else if (!riding && Math.abs(wrist[hand]) > 12f && i != THUMB) {
					want.z -= Math.min(0.30f, Math.abs(wrist[hand]) * 0.008f);
				}
				tips[hand][i].lerp(want, 1f - (float) Math.exp(-speed * dt));
			}
		}
	}
}
