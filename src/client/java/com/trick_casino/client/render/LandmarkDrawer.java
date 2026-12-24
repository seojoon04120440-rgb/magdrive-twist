package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 한 블록 자리에서 크게 그리는 것들: 도는 룰렛 간판, 네온 글씨, 색유리 돔, 룰렛 바닥, 거대한 카드, 큰 샹들리에. 앞 = z- */
public final class LandmarkDrawer {
	public static final int WHEEL = 0, NEON = 1, DOME = 2, FLOOR = 3, SPADE = 4, HEART = 5, CROWN = 6, KINDS = 7;
	private static final CardMesh CARDS = new CardMesh();
	/** 글자를 이루는 관: 칸 좌표 0~2 x 0~3 */
	private static final String LETTERS = "CASINO";
	private static final float[][][] STROKES = {
			{{2, 2.5f}, {1.5f, 3}, {.5f, 3}, {0, 2.4f}, {0, .6f}, {.5f, 0}, {1.5f, 0}, {2, .5f}},
			{{0, 0}, {.5f, 1.5f}, {1, 3}, {1.5f, 1.5f}, {2, 0}},
			{{1.9f, 2.6f}, {1.2f, 3}, {.4f, 2.9f}, {.1f, 2.2f}, {.6f, 1.7f}, {1.5f, 1.35f}, {1.9f, .8f}, {1.5f, .1f}, {.7f, 0}, {.05f, .4f}},
			{{.5f, 0}, {.5f, 1.5f}, {.5f, 3}},
			{{0, 0}, {0, 1.5f}, {0, 3}, {1, 1.5f}, {2, 0}, {2, 1.5f}, {2, 3}},
			{{1, 3}, {.35f, 2.75f}, {0, 1.5f}, {.35f, .25f}, {1, 0}, {1.65f, .25f}, {2, 1.5f}, {1.65f, 2.75f}, {1, 3}}};
	private static Sculpt rim, wheel, hub, dome, ribs, floor, crown;
	private static Sculpt[] letters, bulbs;

	private LandmarkDrawer() {
	}

	private static float[] r(float y, float radius) {
		return new float[] {y, radius, radius};
	}

	/** @param time 틱. 도는 것과 깜빡이는 것이 이 시간으로 움직인다 */
	public static void draw(Painter painter, Matrix4f m, int kind, float time, boolean fine) {
		switch (kind) {
			case WHEEL -> wheel(painter, m, time);
			case NEON -> neon(painter, m, time);
			case DOME -> dome(painter, m, time);
			case FLOOR -> {
				if (floor == null) {
					floor = new Sculpt().disc(32, 4, .012f, 10.6f, 72).loft(BRASS, 72, 2f, r(.0f, 10.5f), r(.03f, 10.55f), r(.03f, 10.95f), r(0, 11f)).done();
				}
				floor.draw(painter, m, true, 0xFFFFFF, 0, 0);
			}
			case SPADE, HEART -> card(painter, m, kind == SPADE ? 0 : 25);
			case CROWN -> {
				if (crown == null) {
					crown = Decor.build("chandelier");
				}
				float sway = 1.2f * (float) Math.sin(time * .03f);
				Matrix4f big = new Matrix4f(m).translate(0, 1, 0).rotateZ((float) Math.toRadians(sway)).translate(0, -3.0f, 0).scale(3.0f);
				crown.draw(painter, big, true, 0xFFFFFF, 0, 0);
				crown.draw(painter, new Matrix4f(big).translate(0, -.42f, 0).rotateY(.26f).scale(.62f), true, 0xFFFFFF, 0, 0);
			}
			default -> {
			}
		}
	}

	private static void wheel(Painter painter, Matrix4f m, float time) {
		if (rim == null) {
			rim = new Sculpt().turn(-90, 0, 0).loft(BRASS, 72, 2f, r(-.45f, 4.0f), r(-.50f, 4.55f), r(-.20f, 4.75f), r(.30f, 4.75f), r(.42f, 4.6f), r(.45f, 4.15f), r(.25f, 4.0f), r(.25f, 3.9f)).loft(LACQUER, 64, 2f, r(-.46f, 0), r(-.45f, 4.6f)).done();
			wheel = new Sculpt().turn(-90, 0, 0).disc(32, 4, .30f, 4.02f, 72);
			// 솟은 금 칸막이
			for (int i = 0; i < 37; i++) {
				wheel.reset().turn(0, 0, 360f / 37 * (i + .5f)).move(0, 2.66f, -.33f).box(BRASS, .030f, .78f, .06f, .01f);
			}
			wheel.done();
			hub = new Sculpt().turn(-90, 0, 0).loft(BRASS, 40, 2f, r(.28f, 1.75f), r(.42f, 1.70f), r(.55f, 1.30f), r(.62f, .7f), r(.80f, .55f), r(.86f, 0));
			for (int i = 0; i < 8; i++) {
				hub.reset().turn(0, 0, i * 45).tube(BRASS, 8, .07f, .05f, false, new float[] {0, .3f, -.70f}, new float[] {0, .9f, -.72f}, new float[] {0, 1.45f, -.60f}).move(0, 1.5f, -.60f).ball(BRASS, .14f, .14f, .14f, 12, false);
			}
			hub.done();
			bulbs = new Sculpt[2];
			for (int k = 0; k < 2; k++) {
				bulbs[k] = new Sculpt();
				for (int i = 0; i < 20; i++) {
					bulbs[k].reset().turn(0, 0, 18f * i + 9 * k).move(0, 4.42f, -.52f).ball(BULB, .12f, .12f, .10f, 8, true);
				}
				bulbs[k].done();
			}
		}
		rim.draw(painter, m, true, 0xFFFFFF, 0, 0);
		// 느리게 돌다가 가끔 휙 돈다
		float cycle = time % 400f, spin = time * .004f + 6.2831853f * 2 * Figure.smooth((cycle - 260) / 120f);
		Matrix4f turn = new Matrix4f(m).rotateZ(spin);
		wheel.draw(painter, turn, true, 0xFFFFFF, 0, 0);
		hub.draw(painter, new Matrix4f(m).rotateZ(-spin * .6f), true, 0xFFFFFF, 0, 0);
		int on = (int) (time / 8) % 2;
		for (int k = 0; k < 2; k++) {
			bulbs[k].draw(painter, m, true, 0xFFFFFF, k == on ? 0xFFF2C8 : 0x6A5230, k == on ? 1f : .05f);
		}
	}

	private static void neon(Painter painter, Matrix4f m, float time) {
		if (letters == null) {
			letters = new Sculpt[LETTERS.length() * 2 + 1];
			float width = 2.35f, x = LETTERS.length() * width / 2f - width / 2f;
			for (int i = 0; i < LETTERS.length(); i++) {
				float[][] p = new float[STROKES[i].length][], back = new float[p.length][];
				for (int k = 0; k < p.length; k++) {
					// 앞에서 보면 x+ 가 왼쪽이라 좌우를 뒤집는다
					p[k] = new float[] {x + (1 - STROKES[i][k][0]) * .82f, STROKES[i][k][1] * .82f, -.30f};
					back[k] = new float[] {p[k][0], p[k][1], -.08f};
				}
				letters[i] = new Sculpt().tube(SPOT, 9, .085f, .085f, true, p);
				if (i == 1) {
					letters[i].tube(SPOT, 9, .07f, .07f, true, new float[] {x + .42f, .95f, -.30f}, new float[] {x, .95f, -.30f}, new float[] {x - .42f, .95f, -.30f});
				}
				letters[i].done();
				// 뒤를 받치는 금 테
				letters[i + LETTERS.length()] = new Sculpt().tube(BRASS, 6, .20f, .20f, false, back).done();
				x -= width;
			}
			letters[LETTERS.length() * 2] = new Sculpt().tube(SPOT, 7, .05f, .05f, true, new float[] {-7.4f, -.45f, -.25f}, new float[] {0, -.45f, -.25f}, new float[] {7.4f, -.45f, -.25f}).tube(SPOT, 7, .05f, .05f, true, new float[] {-7.4f, 2.95f, -.25f}, new float[] {0, 2.95f, -.25f}, new float[] {7.4f, 2.95f, -.25f}).done();
		}
		int n = LETTERS.length();
		for (int i = 0; i < n; i++) {
			letters[i + n].draw(painter, m, true, 0xFFFFFF, 0, 0);
			float power = 1f;
			if (i == 2) {
				// 고장 난 S: 불규칙하게 껌뻑인다
				float t = time * .13f;
				power = (Math.sin(t * 7.1) + Math.sin(t * 2.3) + Math.sin(t * 13.7)) > .35 ? .9f : .10f;
			} else if (i == 4) {
				power = Math.sin(time * .21) > .985 ? .3f : 1f;
			}
			letters[i].draw(painter, m, true, 0xFFFFFF, power > .5f ? 0xFF5648 : 0x5A2420, power);
		}
		letters[n * 2].draw(painter, m, true, 0xFFFFFF, 0xFFC65A, 1f);
	}

	private static void dome(Painter painter, Matrix4f m, float time) {
		if (dome == null) {
			dome = new Sculpt().glassDome(8.2f, 5.6f, 48, 10).done();
			ribs = new Sculpt().loft(BRASS, 64, 2f, r(-.25f, 8.0f), r(-.25f, 8.55f), r(.10f, 8.6f), r(.22f, 8.35f), r(.22f, 8.05f), r(-.25f, 8.0f));
			for (int i = 0; i < 16; i++) {
				float[][] p = new float[8][];
				for (int k = 0; k < 8; k++) {
					double b = Math.PI / 2 * k / 7 * .96;
					p[k] = new float[] {0, 5.62f * (float) Math.sin(b), -8.22f * (float) Math.cos(b)};
				}
				ribs.reset().turn(0, i * 22.5f, 0).tube(BRASS, 6, .10f, .07f, false, p);
			}
			ribs.reset().loft(BRASS, 24, 2f, r(5.2f, 0), r(5.35f, 1.0f), r(5.65f, .9f), r(5.9f, .35f), r(6.4f, .16f), r(7.2f, .05f), r(7.6f, 0)).done();
		}
		dome.draw(painter, m, true, 0xFFFFFF, 0, 0);
		ribs.draw(painter, m, true, 0xFFFFFF, 0, 0);
	}

	private static void card(Painter painter, Matrix4f m, int id) {
		// 폭 3.6, 높이 5 인 카드. 금 테두리에 끼워 벽에 기대 놓았다
		CARDS.reset();
		CARDS.card(new Matrix4f().translate(0, 2.75f, -.16f).rotateZ(id == 0 ? .06f : -.06f).scale(1.44f), id, 4, 0f, true, 1f);
		DeckDrawer.flush(painter, m, CARDS, 4, false, .5f);
	}
}
