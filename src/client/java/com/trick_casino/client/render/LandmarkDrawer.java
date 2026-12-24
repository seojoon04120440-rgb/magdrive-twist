package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 한 블록 자리에서 크게 그리는 것들: 도는 룰렛 간판, 네온 글씨, 색유리 돔, 룰렛 바닥, 거대한 카드, 큰 샹들리에. 앞 = z- */
public final class LandmarkDrawer {
	public static final int WHEEL = 0, NEON = 1, DOME = 2, FLOOR = 3, SPADE = 4, HEART = 5, CROWN = 6, SCENERY = 7, VAULT = 8, FIREBOX = 9, KINDS = 10;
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
	private static Sculpt[] letters, bulbs, trees;
	private static Sculpt vault, spokes, boiler, embers;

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
			case SCENERY -> scenery(painter, m, time);
			case VAULT -> bigVault(painter, m, time);
			case FIREBOX -> firebox(painter, m, time);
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

	/** 유령 열차의 창밖: 푸르스름한 전나무 숲과 언덕이 뒤로 흘러간다. 원점은 지붕 위, 열차는 z 를 따라 달린다. */
	private static void scenery(Painter painter, Matrix4f m, float time) {
		if (trees == null) {
			trees = new Sculpt[3];
			for (int k = 0; k < 3; k++) {
				trees[k] = new Sculpt().lean();
				float h = 5.5f + k * 1.6f;
				trees[k].loft(PATENT, 6, 2f, r(-1f, .22f), r(h * .4f, .14f));
				for (int i = 0; i < 4; i++) {
					trees[k].loft(PATENT, 8, 2f, r(h * (.16f + i * .20f), 1.75f - i * .36f), r(h * (.44f + i * .20f), 0));
				}
				trees[k].done();
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int row = 0; row < 3; row++) {
				float gap = 5.2f + row * 1.7f, far = 8.5f + row * 7.5f, speed = .62f - row * .17f, span = gap * 13;
				for (int i = 0; i < 13; i++) {
					float z = ((i * gap + time * speed) % span + span) % span - span / 2, wob = (float) Math.sin(i * 12.9f + row * 4.1f);
					trees[Math.floorMod(i * 5 + row, 3)].draw(painter, new Matrix4f(m).translate(side * (far + wob * 1.6f), -10.5f - row * .4f, -z).rotateY(i * 1.7f).scale(1.15f + row * .28f + .16f * wob), false, new int[] {0x4FA8A0, 0x2F7480, 0x1E4C5E}[row], 0, 0);
				}
			}
		}
	}

	/** 벽을 꽉 채우는 금고문. 바퀴 손잡이가 천천히 돈다. */
	private static void bigVault(Painter painter, Matrix4f m, float time) {
		if (vault == null) {
			vault = new Sculpt().turn(-90, 0, 0).loft(STEEL, 56, 2f, r(-.5f, 4.6f), r(-.1f, 4.6f), r(.05f, 4.45f), r(.05f, 4.1f), r(.28f, 3.95f), r(.42f, 3.7f), r(.42f, 0)).loft(BRASS, 56, 2f, r(.30f, 3.72f), r(.50f, 3.62f), r(.50f, 3.36f), r(.40f, 3.30f)).loft(BRASS, 40, 2f, r(.40f, 1.55f), r(.52f, 1.45f), r(.52f, 1.2f), r(.42f, 1.1f));
			for (int i = 0; i < 24; i++) {
				vault.reset().turn(0, 0, i * 15).move(0, 4.27f, -.07f).ball(BRASS, .13f, .13f, .08f, 10, false);
			}
			for (int i = 0; i < 8; i++) {
				// 문짝을 물고 있는 빗장
				vault.reset().turn(0, 0, i * 45 + 22.5f).move(0, 2.5f, -.52f).box(CHROME, .17f, .72f, .13f, .06f).move(0, .5f, -.05f).box(BRASS, .24f, .10f, .14f, .04f);
			}
			vault.done();
			spokes = new Sculpt().turn(-90, 0, 0).loft(CHROME, 40, 2f, r(.80f, 1.75f), r(.92f, 1.82f), r(1.0f, 1.72f), r(.92f, 1.62f), r(.80f, 1.75f)).loft(BRASS, 32, 2f, r(.42f, .5f), r(1.0f, .42f), r(1.12f, .25f), r(1.14f, 0));
			for (int i = 0; i < 5; i++) {
				spokes.reset().turn(0, 0, i * 72).tube(CHROME, 10, .09f, .07f, false, new float[] {0, .3f, -.90f}, new float[] {0, 1.7f, -.90f}).move(0, 1.98f, -.90f).ball(BRASS, .16f, .20f, .16f, 14, false);
			}
			spokes.done();
		}
		vault.draw(painter, m, true, 0xFFFFFF, 0, 0);
		float cycle = time % 260f;
		spokes.draw(painter, new Matrix4f(m).rotateZ((float) Math.toRadians(72) * ((int) (time / 260f) % 5 + Figure.smooth((cycle - 180) / 60f))), true, 0xFFFFFF, 0, 0);
	}

	/** 기관실: 둥근 보일러 뒷판, 이글거리는 화구, 계기와 밸브. */
	private static void firebox(Painter painter, Matrix4f m, float time) {
		if (boiler == null) {
			boiler = new Sculpt().move(0, 2.6f, 0).turn(-90, 0, 0).loft(DARK, 48, 2f, r(-.6f, 2.9f), r(.1f, 2.9f), r(.32f, 2.72f), r(.36f, 0)).loft(BRASS, 48, 2f, r(.05f, 2.92f), r(.16f, 2.98f), r(.27f, 2.90f));
			for (int i = 0; i < 20; i++) {
				boiler.reset().move(0, 2.6f, 0).turn(0, 0, i * 18).move(0, 2.52f, -.36f).ball(BRASS, .075f, .075f, .05f, 8, false);
			}
			// 화구 테, 계기 셋, 관
			boiler.reset().move(0, 1.5f, -.40f).turn(-90, 0, 0).loft(STEEL, 32, 2.8f, new float[] {-.1f, 1.0f, .78f}, new float[] {.14f, .98f, .76f}, new float[] {.16f, .80f, .58f}, new float[] {-.05f, .78f, .56f});
			for (int i = -1; i <= 1; i++) {
				boiler.reset().move(i * .95f, 3.75f - Math.abs(i) * .25f, -.38f).turn(-90, 0, 0).loft(BRASS, 24, 2f, r(0, .36f), r(.14f, .36f), r(.16f, .30f)).loft(IVORY, 24, 2f, r(.11f, .30f), r(.12f, 0));
				boiler.reset().move(i * .95f, 3.75f - Math.abs(i) * .25f, -.52f).turn(0, 0, 40 - i * 65).box(DARK, .016f, .20f, .012f, .004f);
			}
			for (int k = -1; k <= 1; k += 2) {
				boiler.reset().tube(BRASS, 10, .075f, .075f, false, new float[] {k * 1.7f, .2f, -.45f}, new float[] {k * 1.9f, 1.6f, -.55f}, new float[] {k * 1.6f, 3.0f, -.50f}, new float[] {k * .98f, 3.4f, -.42f});
				boiler.reset().move(k * 1.85f, 1.9f, -.72f).turn(-90, 0, 0).loft(VELVET, 20, 2f, r(0, .26f), r(.06f, .30f), r(.10f, .26f), r(.06f, .20f), r(0, .26f)).loft(BRASS, 12, 2f, r(-.1f, .06f), r(.10f, .07f), r(.12f, 0));
			}
			boiler.done();
			embers = new Sculpt().move(0, 1.5f, -.36f).turn(-90, 0, 0).loft(AMBER, 28, 2.8f, new float[] {0, .80f, .58f}, new float[] {.02f, 0, 0});
			for (int i = 0; i < 9; i++) {
				embers.reset().move(-.6f + i * .15f, 1.0f, -.42f).plateLit(new float[][] {{-.5f, 0}, {.5f, 0}, {.35f, .9f}, {.1f, 1.8f + (i * 7 % 4) * .4f}, {-.3f, .8f}}, .26f, .02f);
			}
			embers.done();
		}
		boiler.draw(painter, m, true, 0xFFFFFF, 0, 0);
		embers.draw(painter, m, true, 0xFFFFFF, 0x6FF0DC, .8f + .2f * (float) Math.sin(time * .7f));
	}
}
