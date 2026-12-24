package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 유령 열차의 겉모습. 원점 = 타는 객차의 바닥 한가운데 아래, 앞 = z-. 기관차 → 객차 → 꼬리차. */
public final class TrainDrawer {
	/** 비치는 듯한 청록빛 색조와 창과 등불의 빛. */
	public static final int TINT = 0xBCEAE4, LIGHT = 0x8CFFF0;
	/** 기관차와 꼬리차의 자리. */
	private static final float ENGINE = -10.6f, CABOOSE = 9.6f;
	private static Sculpt engine, car, tail, wheel, small, rod;

	private TrainDrawer() {
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	private static float[] r(float y, float q) {
		return new float[] {y, q, q};
	}

	private static void truck(Sculpt s, float z) {
		s.reset().move(0, .62f, z).box(DARK, .95f, .10f, .95f, .04f);
		for (int k = -1; k <= 1; k += 2) {
			s.reset().move(k * 1.05f, .60f, z).box(BRASS, .05f, .09f, .80f, .03f);
		}
	}

	private static Sculpt coach(boolean end) {
		Sculpt s = new Sculpt();
		s.move(0, .98f, 0).box(DARK, 1.42f, .14f, 4.45f, .05f).reset().move(0, 1.62f, 0).box(LACQUER, 1.40f, .52f, 4.40f, .06f).reset().move(0, 2.98f, 0).box(LACQUER, 1.40f, .22f, 4.40f, .05f).reset().move(0, 1.14f, 0).box(BRASS, 1.43f, .035f, 4.43f, .015f).reset().move(0, 2.14f, 0).box(BRASS, 1.43f, .035f, 4.43f, .015f).reset().move(0, 3.20f, 0).box(BRASS, 1.46f, .045f, 4.46f, .02f);
		// 둥근 지붕과 환기창
		s.reset().move(0, 3.18f, 0).turn(90, 0, 0).loft(DARK, 40, 2.4f, r(-4.55f, 0, 0), r(-4.55f, 1.46f, .52f), r(-4.40f, 1.55f, .60f), r(4.40f, 1.55f, .60f), r(4.55f, 1.46f, .52f), r(4.55f, 0, 0));
		s.reset().move(0, 3.86f, 0).box(DARK, .55f, .16f, 3.6f, .06f).reset().move(0, 4.03f, 0).box(BRASS, .62f, .03f, 3.7f, .015f);
		for (int k = -1; k <= 1; k += 2) {
			for (int i = 0; i < 6; i++) {
				float z = -3.55f + i * 1.42f;
				boolean door = !end && i >= 2 && i <= 3;
				if (door) {
					continue;
				}
				// 환한 창과 묶인 커튼
				s.reset().move(k * 1.385f, 2.46f, z).box(OPAL, .02f, .32f, .46f, .01f).reset().move(k * 1.40f, 2.46f, z).turn(0, k * 90, 0);
				for (int e = -1; e <= 1; e += 2) {
					s.reset().move(k * 1.41f, 2.46f, z + e * .50f).box(BRASS, .03f, .36f, .035f, .012f).reset().move(k * 1.41f, 2.46f + e * .34f, z).box(BRASS, .03f, .030f, .53f, .012f);
				}
				s.reset().move(k * 1.41f, 2.46f, z).box(BRASS, .018f, .33f, .018f, .006f);
				s.reset().move(k * 1.41f, 1.62f, z).box(LACQUER, .03f, .34f, .46f, .02f).reset().move(k * 1.445f, 1.62f, z).turn(0, 90, 0).plate(BRASS, suit(i % 4), .17f, .012f);
			}
			for (int i = 0; i < 4; i++) {
				s.reset().move(k * .30f, 3.86f, -2.6f + i * 1.75f).box(OPAL, .27f, .09f, .5f, .02f);
			}
			if (!end) {
				// 타는 문: 안쪽이 환하게 열려 있다
				s.reset().move(k * 1.36f, 2.10f, 0).box(OPAL, .06f, .96f, .62f, .02f);
				for (int e = -1; e <= 1; e += 2) {
					s.reset().move(k * 1.44f, 2.10f, e * .70f).box(BRASS, .06f, 1.02f, .07f, .025f);
				}
				s.reset().move(k * 1.44f, 3.10f, 0).box(BRASS, .08f, .08f, .80f, .03f);
				for (int i = 0; i < 3; i++) {
					s.reset().move(k * (1.52f + i * .20f), .94f - i * .28f, 0).box(BRASS, .16f, .03f, .62f - i * .03f, .012f);
				}
			}
		}
		truck(s, -3.0f);
		truck(s, 3.0f);
		if (end) {
			// 꼬리: 난간 달린 발코니와 붉은 후미등
			s.reset().move(0, 1.0f, 4.95f).box(DARK, 1.30f, .08f, .55f, .03f);
			for (int i = 0; i < 7; i++) {
				s.reset().move(-1.2f + i * .4f, 1.45f, 5.42f).box(BRASS, .025f, .40f, .025f, .008f);
			}
			s.reset().move(0, 1.86f, 5.42f).box(BRASS, 1.28f, .035f, .04f, .012f).reset().move(0, 2.1f, 4.42f).box(OPAL, .42f, .80f, .02f, .02f);
			for (int k = -1; k <= 1; k += 2) {
				s.reset().move(k * 1.05f, 2.75f, 4.55f).turn(90, 0, 0).loft(BRASS, 20, 2f, r(-.1f, .18f), r(.06f, .20f)).loft(NEON_RED, 20, 2f, r(.05f, .16f), r(.12f, .10f), r(.13f, 0));
			}
		}
		return s.done();
	}

	private static void build() {
		car = coach(false);
		tail = coach(true);
		engine = new Sculpt();
		// 보일러
		engine.move(0, 2.28f, -.6f).turn(90, 0, 0).loft(DARK, 48, 2f, r(-3.9f, 0), r(-3.9f, .80f), r(-3.82f, .92f), r(-3.7f, .96f), r(3.1f, 1.02f), r(3.1f, 0));
		for (int i = 0; i < 6; i++) {
			engine.reset().move(0, 2.28f, -.6f).turn(90, 0, 0).loft(BRASS, 48, 2f, r(-3.40f + i * 1.24f, .98f), r(-3.39f + i * 1.24f, 1.035f), r(-3.28f + i * 1.24f, 1.04f), r(-3.27f + i * 1.24f, .98f));
		}
		// 앞얼굴: 커다란 스페이드와 전조등
		engine.reset().move(0, 2.28f, -4.52f).turn(-90, 0, 0).loft(BRASS, 40, 2f, r(0, .80f), r(.05f, .78f), r(.05f, .70f), r(0, .69f)).reset().move(0, 2.20f, -4.54f).plate(BRASS, suit(0), .46f, .05f).reset().move(0, 2.20f, -4.60f).plateLit(suit(0), .30f, .03f);
		engine.reset().move(0, 3.42f, -4.05f).turn(-90, 0, 0).loft(BRASS, 32, 2f, r(-.30f, 0), r(-.30f, .20f), r(-.1f, .34f), r(.16f, .40f), r(.20f, .40f), r(.18f, .34f)).loft(EYE, 28, 2f, -180, 180, true, r(.15f, .33f, .33f), r(.20f, 0, 0));
		// 굴뚝, 모래통, 종
		engine.reset().loft(DARK, 32, 2f, new float[] {3.10f, .26f, .26f, -3.35f}, new float[] {3.95f, .24f, .24f, -3.35f}, new float[] {4.35f, .46f, .46f, -3.35f}, new float[] {4.62f, .50f, .50f, -3.35f}, new float[] {4.74f, .40f, .40f, -3.35f}, new float[] {4.60f, .30f, .30f, -3.35f}).loft(BRASS, 32, 2f, new float[] {4.50f, .49f, .49f, -3.35f}, new float[] {4.52f, .54f, .54f, -3.35f}, new float[] {4.62f, .54f, .54f, -3.35f}, new float[] {4.64f, .49f, .49f, -3.35f});
		engine.reset().loft(BRASS, 32, 2f, new float[] {3.18f, .36f, .36f, -1.3f}, new float[] {3.45f, .36f, .36f, -1.3f}, new float[] {3.66f, .28f, .28f, -1.3f}, new float[] {3.74f, .10f, .10f, -1.3f}, new float[] {3.78f, 0, 0, -1.3f}).reset().loft(BRASS, 28, 2f, new float[] {3.28f, .24f, .24f, .2f}, new float[] {3.34f, .20f, .20f, .2f}, new float[] {3.55f, .13f, .13f, .2f}, new float[] {3.62f, 0, 0, .2f});
		// 쟁기 같은 배장기
		for (int i = -4; i <= 4; i++) {
			engine.reset().tube(BRASS, 6, .045f, .035f, false, new float[] {i * .16f, 1.10f, -4.75f}, new float[] {i * .26f, .22f, -5.75f + Math.abs(i) * .16f});
		}
		engine.reset().move(0, 1.12f, -4.66f).box(LACQUER, 1.05f, .16f, .16f, .05f).reset().move(0, 1.05f, -.6f).box(DARK, 1.0f, .16f, 4.1f, .05f);
		for (int k = -1; k <= 1; k += 2) {
			// 발판, 실린더, 손잡이 관
			engine.reset().move(k * 1.16f, 1.52f, -.8f).box(DARK, .20f, .05f, 3.4f, .02f).reset().move(k * 1.37f, 1.52f, -.8f).box(BRASS, .02f, .06f, 3.42f, .01f).reset().move(k * 1.18f, .95f, -3.45f).turn(90, 0, 0).loft(BRASS, 24, 2f, r(-.5f, 0), r(-.5f, .30f), r(.5f, .30f), r(.5f, 0));
			engine.reset().tube(BRASS, 6, .030f, .030f, false, new float[] {k * .98f, 2.75f, -4.3f}, new float[] {k * 1.06f, 2.80f, -2f}, new float[] {k * 1.08f, 2.82f, 1.8f});
		}
		// 기관실
		engine.reset().move(0, 1.95f, 3.35f).box(LACQUER, 1.38f, .80f, .95f, .06f).reset().move(0, 3.62f, 3.45f).box(DARK, 1.62f, .09f, 1.30f, .05f).reset().move(0, 3.50f, 3.45f).box(BRASS, 1.58f, .04f, 1.26f, .02f);
		for (int k = -1; k <= 1; k += 2) {
			for (int e = -1; e <= 1; e += 2) {
				engine.reset().move(k * 1.32f, 3.12f, 3.35f + e * .86f).box(LACQUER, .07f, .42f, .09f, .02f);
			}
			engine.reset().move(k * 1.28f, 3.10f, 3.35f).box(OPAL, .02f, .36f, .78f, .01f).reset().move(k * 1.40f, 2.0f, 3.35f).turn(0, 90, 0).plate(BRASS, suit(0), .32f, .02f);
		}
		engine.done();
		// 바퀴: 스페이드 살
		wheel = new Sculpt().turn(0, 0, 90).loft(STEEL, 40, 2f, r(-.08f, .78f), r(-.08f, .90f), r(.08f, .90f), r(.08f, .78f), r(-.08f, .78f)).loft(BRASS, 24, 2f, r(-.13f, 0), r(-.13f, .17f), r(.13f, .17f), r(.13f, 0));
		for (int i = 0; i < 10; i++) {
			wheel.reset().turn(i * 36, 0, 0).move(0, .48f, 0).box(LACQUER, .035f, .34f, .035f, .012f);
		}
		wheel.reset().turn(20, 0, 0).move(0, .40f, 0).box(LACQUER, .05f, .20f, .22f, .03f).done();
		small = new Sculpt().turn(0, 0, 90).loft(STEEL, 28, 2f, r(-.07f, 0), r(-.07f, .44f), r(.07f, .44f), r(.07f, 0)).loft(BRASS, 20, 2f, r(-.10f, 0), r(-.10f, .13f), r(.10f, .13f), r(.10f, 0)).done();
		rod = new Sculpt().box(CHROME, .035f, .07f, 1.95f, .02f).reset().move(0, 0, -1.9f).box(BRASS, .05f, .12f, .12f, .03f).reset().move(0, 0, 1.9f).box(BRASS, .05f, .12f, .12f, .03f).done();
	}

	private static void wheels(Painter painter, Matrix4f m, float z, float turn, boolean fine) {
		for (int e = -1; e <= 1; e += 2) {
			for (int k = -1; k <= 1; k += 2) {
				small.draw(painter, new Matrix4f(m).translate(k * .92f, .46f, z + e * .58f).rotateX(-turn * 2f), fine, TINT, 0, 0);
			}
		}
	}

	/** @param travel 지금까지 달린 거리(블록). 바퀴가 이만큼 돈다. whole 이 거짓이면 기관차만 그린다 */
	public static void draw(Painter painter, Matrix4f m, float travel, float glow, boolean whole, boolean fine) {
		if (engine == null) {
			build();
		}
		float turn = travel / .9f;
		Matrix4f front = whole ? new Matrix4f(m).translate(0, 0, ENGINE) : m;
		engine.draw(painter, front, fine, TINT, LIGHT, glow);
		for (int k = -1; k <= 1; k += 2) {
			for (int i = 0; i < 3; i++) {
				wheel.draw(painter, new Matrix4f(front).translate(k * 1.0f, .92f, -1.95f + i * 1.95f).rotateX(-turn + (k > 0 ? 0 : 1.57f)), fine, TINT, 0, 0);
			}
			float a = turn + (k > 0 ? 0 : -1.57f);
			rod.draw(painter, new Matrix4f(front).translate(k * 1.17f, .92f + .42f * (float) Math.cos(a), .42f * (float) -Math.sin(a)), fine, TINT, 0, 0);
		}
		for (int e = -1; e <= 1; e += 2) {
			for (int k = -1; k <= 1; k += 2) {
				small.draw(painter, new Matrix4f(front).translate(k * .92f, .46f, e < 0 ? -3.9f : 3.4f).rotateX(-turn * 2f), fine, TINT, 0, 0);
			}
		}
		if (whole) {
			car.draw(painter, m, fine, TINT, LIGHT, glow);
			wheels(painter, m, -3.0f, turn, fine);
			wheels(painter, m, 3.0f, turn, fine);
			Matrix4f back = new Matrix4f(m).translate(0, 0, CABOOSE);
			tail.draw(painter, back, fine, TINT, LIGHT, glow);
			wheels(painter, back, -3.0f, turn, fine);
			wheels(painter, back, 3.0f, turn, fine);
		}
	}
}
