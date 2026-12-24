package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.render.ChipDrawer;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;

/** 연습용 더미. 원점 = 바닥, 앞 = z-. 용수철 위에서 몸이 기울고, 팔과 머리는 맞으면 돈다. 가슴에는 네온 숫자판. */
public final class DummyDrawer {
	/** 숫자마다의 획. 칸은 가로 0.5, 세로 1. */
	private static final float[][][][] GLYPHS = {
			{{{.25f, 0}, {.02f, .22f}, {0, .5f}, {.02f, .78f}, {.25f, 1}, {.48f, .78f}, {.5f, .5f}, {.48f, .22f}, {.25f, 0}}},
			{{{.08f, .78f}, {.28f, 1}}, {{.28f, 1}, {.28f, 0}}},
			{{{.01f, .76f}, {.25f, 1}, {.49f, .74f}, {.30f, .40f}, {0, 0}}, {{0, 0}, {.5f, 0}}},
			{{{.02f, .88f}, {.26f, 1}, {.47f, .77f}, {.20f, .54f}}, {{.20f, .54f}, {.5f, .30f}, {.26f, 0}, {0, .13f}}},
			{{{.38f, 0}, {.38f, 1}}, {{.38f, 1}, {0, .30f}}, {{0, .30f}, {.52f, .30f}}},
			{{{.46f, 1}, {.08f, 1}}, {{.08f, 1}, {.04f, .56f}}, {{.04f, .56f}, {.28f, .64f}, {.5f, .33f}, {.26f, 0}, {0, .10f}}},
			{{{.42f, 1}, {.10f, .64f}, {0, .28f}, {.25f, 0}, {.5f, .28f}, {.26f, .55f}, {.03f, .36f}}},
			{{{0, 1}, {.5f, 1}}, {{.5f, 1}, {.18f, 0}}},
			{{{.25f, .53f}, {.05f, .76f}, {.25f, 1}, {.45f, .76f}, {.25f, .53f}}, {{.25f, .53f}, {0, .26f}, {.25f, 0}, {.5f, .26f}, {.25f, .53f}}},
			{{{.47f, .64f}, {.24f, .45f}, {0, .72f}, {.25f, 1}, {.5f, .72f}, {.40f, .36f}, {.08f, 0}}},
			{{{.18f, 0}, {.22f, .02f}}},
			{{{.05f, .06f}, {.45f, .60f}}, {{.45f, .06f}, {.05f, .60f}}},
	};
	private static final Map<Integer, Sculpt> NEON = new HashMap<>();
	private static Sculpt stand, body, turn, spring;

	private DummyDrawer() {
	}

	private static float[] r(float y, float radius) {
		return new float[] {y, radius, radius};
	}

	private static void build() {
		stand = new Sculpt().loft(DARK, 36, 2f, r(0, 0), r(0, .40f), r(.05f, .42f), r(.10f, .40f), r(.13f, .33f), r(.13f, 0)).loft(BRASS, 36, 2f, r(.04f, .405f), r(.045f, .435f), r(.075f, .435f), r(.08f, .405f)).loft(BRASS, 28, 2f, r(.12f, .22f), r(.13f, .24f), r(.17f, .22f), r(.18f, .12f));
		for (int i = 0; i < 8; i++) {
			stand.reset().turn(0, i * 45, 0).move(0, .118f, -.31f).ball(GOLD, .022f, .012f, .022f, 8, false);
		}
		stand.done();
		float[][] coil = new float[41][];
		for (int i = 0; i <= 40; i++) {
			double a = i * Math.PI * 2 / 8;
			coil[i] = new float[] {(float) Math.cos(a) * .125f, i / 40f, (float) Math.sin(a) * .125f};
		}
		spring = new Sculpt().tube(CHROME, 8, .020f, .020f, false, coil).done();
		body = new Sculpt().loft(BRASS, 30, 2f, r(.46f, 0), r(.46f, .17f), r(.49f, .25f), r(.53f, .265f), r(.56f, .25f)).loft(TUFT, 32, 2f, r(.53f, .245f), r(.66f, .285f), r(.90f, .315f), r(1.10f, .315f), r(1.24f, .285f), r(1.33f, .20f), r(1.37f, .10f)).loft(LEATHER, 32, 2f, r(.67f, .292f), r(.675f, .305f), r(.715f, .312f), r(.72f, .30f)).loft(BRASS, 20, 2f, r(1.31f, .19f), r(1.33f, .215f), r(1.36f, .20f), r(1.38f, .09f), r(1.62f, .07f));
		// 네온판: 검은 판, 금테, 네 귀의 전구
		body.reset().move(0, .98f, -.30f).box(DARK, .305f, .185f, .055f, .03f).reset().move(0, .98f, -.352f).box(PATENT, .272f, .152f, .008f, .006f);
		for (int k = -1; k <= 1; k += 2) {
			body.reset().move(k * .288f, .98f, -.355f).box(BRASS, .014f, .17f, .012f, .006f).reset().move(0, .98f + k * .168f, -.355f).box(BRASS, .29f, .014f, .012f, .006f);
			for (int j = -1; j <= 1; j += 2) {
				body.reset().move(k * .288f, .98f + j * .168f, -.366f).ball(BULB, .020f, .020f, .016f, 10, true);
			}
		}
		body.done();
		// 도는 부분: 가로대와 패드, 머리
		turn = new Sculpt().move(0, 1.45f, 0).loft(BRASS, 20, 2f, r(-.06f, .09f), r(-.05f, .115f), r(.05f, .115f), r(.06f, .09f)).reset().tube(WOOD, 14, .042f, .042f, false, new float[] {-.62f, 1.45f, 0}, new float[] {0, 1.45f, 0}, new float[] {.62f, 1.45f, 0});
		for (int k = -1; k <= 1; k += 2) {
			turn.reset().move(k * .56f, 1.45f, 0).turn(0, 0, 90).loft(VELVET, 20, 2f, r(-.15f, 0), r(-.145f, .06f), r(-.11f, .088f), r(.11f, .088f), r(.145f, .06f), r(.15f, 0)).loft(BRASS, 20, 2f, r(-.075f, .086f), r(-.07f, .097f), r(-.05f, .097f), r(-.045f, .086f)).loft(BRASS, 20, 2f, r(.045f, .086f), r(.05f, .097f), r(.07f, .097f), r(.075f, .086f));
		}
		turn.reset().move(0, 1.80f, 0).ball(LEATHER, .200f, .220f, .200f, 28, false).reset().move(0, 1.80f, 0).loft(BRASS, 28, 2f, r(-.012f, .200f), r(-.008f, .211f), r(.008f, .211f), r(.012f, .200f)).reset().loft(BRASS, 16, 2f, r(2.00f, .05f), r(2.02f, .06f), r(2.04f, .045f)).move(0, 2.115f, 0).plate(LACQUER, suit(0), .17f, .022f);
		turn.done();
	}

	private static Sculpt glyph(int glyph, boolean red) {
		return NEON.computeIfAbsent(glyph * 2 + (red ? 1 : 0), key -> {
			Sculpt s = new Sculpt();
			for (float[][] stroke : GLYPHS[glyph]) {
				float[][] points = new float[stroke.length][];
				for (int i = 0; i < stroke.length; i++) {
					points[i] = new float[] {.25f - stroke[i][0], stroke[i][1], 0};
				}
				s.reset().tube(red ? NEON_RED : NEON_GOLD, 7, .048f, .048f, true, points);
			}
			return s.done();
		});
	}

	/** 네온 글씨 한 줄. 가운데 정렬, m 의 원점이 글씨 아랫줄 가운데이고 단위 = 글자 높이. */
	public static void neon(Painter p, Matrix4f m, String text, boolean red, float power, boolean fine) {
		float width = 0;
		for (char c : text.toCharArray()) {
			width += c == '.' ? .34f : .74f;
		}
		float x = width / 2;
		for (char c : text.toCharArray()) {
			float w = c == '.' ? .34f : .74f;
			glyph(c == '.' ? 10 : c == 'x' ? 11 : c - '0', red).draw(p, new Matrix4f(m).translate(x - w / 2, 0, 0), fine, 0xFFFFFF, 0xFFFFFF, power);
			x -= w;
		}
	}

	/** @param tx tz 기운 정도(라디안), spin 팔이 돈 각도, flash 방금 맞은 빛 0~1 */
	public static void draw(Painter p, Matrix4f m, float tx, float tz, float spin, float flash, String number, int combo, boolean sum, boolean fine) {
		if (stand == null) {
			build();
		}
		stand.draw(p, m, fine, 0xFFFFFF, 0, 0);
		float lean = (float) Math.sqrt(tx * tx + tz * tz);
		// 용수철은 휘는 만큼 짧아지고 기운다
		spring.draw(p, new Matrix4f(m).translate(0, .16f, 0).rotateX(tz * .45f).rotateZ(-tx * .45f).scale(1, .32f - .05f * lean, 1), fine, 0xFFFFFF, 0, 0);
		Matrix4f top = new Matrix4f(m).translate(0, .30f - .04f * lean, 0).rotateX(tz).rotateZ(-tx).translate(0, -.30f, 0);
		body.draw(p, top, fine, 0xFFFFFF, 0xFFE8B8, .55f + .45f * flash);
		Matrix4f arms = new Matrix4f(top).rotateY(spin);
		turn.draw(p, arms, fine, 0xFFFFFF, 0, 0);
		ChipDrawer.draw(p, new Matrix4f(arms).translate(0, 1.80f, -.185f).rotateX(-.04f).scale(.165f), 0, fine, .2f + .5f * flash);
		if (!number.isEmpty()) {
			float size = number.length() > 3 ? .135f : .155f;
			neon(p, new Matrix4f(top).translate(0, .968f, -.378f).scale(size, size, size), number, sum, .75f + .25f * flash, fine);
			if (combo > 0) {
				neon(p, new Matrix4f(top).translate(0, .848f, -.378f).scale(.088f), "x" + Math.min(999, combo), !sum, .7f + .3f * flash, fine);
			}
		}
	}
}
