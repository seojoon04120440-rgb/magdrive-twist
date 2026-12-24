package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import com.trick_casino.ring.RingPlan;
import org.joml.Matrix4f;

/** 배틀 링: 기둥 위에 떠 있다가 솟아오르는 네 면 전광판, 땅에서 올라오는 여덟 기둥과 벨벳 줄. 원점 = 종 블록의 바닥 가운데. */
public final class RingDrawer {
	private static final int IDLE = 0, COUNT = 1, ON = 2;
	private static final float[][] STAR = {{0, 1}, {.24f, .32f}, {1, .30f}, {.40f, -.12f}, {.62f, -.82f}, {0, -.42f}, {-.62f, -.82f}, {-.40f, -.12f}, {-1, .30f}, {-.24f, .32f}};
	private static Sculpt board, post, rope, lit, dark;
	private static Sculpt[] bulbs;

	private RingDrawer() {
	}

	private static float[] r(float y, float radius) {
		return new float[] {y, radius, radius};
	}

	private static float ease(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	private static void build() {
		board = new Sculpt().box(DARK, 1.22f, .80f, 1.22f, .06f);
		bulbs = new Sculpt[] {new Sculpt(), new Sculpt()};
		for (int k = 0; k < 4; k++) {
			board.reset().turn(0, k * 90, 0).move(0, 0, -1.225f).box(PATENT, 1.10f, .69f, .012f, .008f);
			for (int j = -1; j <= 1; j += 2) {
				board.reset().turn(0, k * 90, 0).move(0, j * .755f, -1.23f).box(BRASS, 1.25f, .055f, .05f, .02f).reset().turn(0, k * 90, 0).move(j * 1.165f, 0, -1.23f).box(BRASS, .055f, .72f, .04f, .02f);
				for (int i = 0; i < 9; i++) {
					bulbs[(i + (j > 0 ? 1 : 0)) % 2].reset().turn(0, k * 90, 0).move(-1.08f + i * .27f, j * .755f, -1.285f).ball(BULB, .042f, .042f, .03f, 10, true);
				}
			}
			board.reset().turn(0, k * 90 + 45, 0).move(0, 0, -1.70f).loft(BRASS, 14, 2f, r(-.86f, 0), r(-.82f, .07f), r(.82f, .07f), r(.86f, 0));
			// 지붕의 문양
			board.reset().turn(0, k * 90, 0).move(0, 1.02f, -1.10f).plate(k % 2 == 0 ? VELVET : LACQUER, suit(k), .26f, .05f).reset().turn(0, k * 90, 0).move(0, 1.02f, -1.09f).plate(BRASS, suit(k), .32f, .03f);
		}
		board.reset().move(0, .84f, 0).loft(BRASS, 4, 9f, new float[] {0, 1.18f, 1.18f}, new float[] {.05f, 1.10f, 1.10f}, new float[] {.30f, .55f, .55f}, new float[] {.34f, 0, 0}).reset().move(0, -.84f, 0).loft(BRASS, 28, 2f, r(-.26f, 0), r(-.24f, .20f), r(-.10f, .62f), r(0, .95f), r(.02f, 0));
		board.done();
		bulbs[0].done();
		bulbs[1].done();
		post = new Sculpt().loft(DARK, 24, 2f, r(0, .22f), r(.05f, .22f), r(.09f, .14f)).loft(BRASS, 24, 2f, r(.06f, .15f), r(.09f, .17f), r(.12f, .12f), r(.14f, .075f)).loft(TUFT, 20, 2f, r(.12f, .075f), r(.16f, .095f), r(1.02f, .095f), r(1.06f, .075f)).loft(BRASS, 20, 2f, r(1.05f, .08f), r(1.07f, .12f), r(1.11f, .12f), r(1.13f, .07f));
		for (int j = 0; j < 2; j++) {
			post.reset().move(0, .48f + j * .40f, 0).loft(BRASS, 18, 2f, r(-.035f, .094f), r(-.03f, .125f), r(.03f, .125f), r(.035f, .094f));
		}
		post.reset().move(0, 1.24f, 0).ball(BULB, .115f, .12f, .115f, 16, true);
		post.done();
		rope = new Sculpt();
		float[][] sag = new float[13][];
		for (int i = 0; i <= 12; i++) {
			float u = i / 12f - .5f;
			sag[i] = new float[] {u, -.16f + .64f * u * u, 0};
		}
		rope.tube(VELVET, 10, .038f, .038f, false, sag).done();
		lit = new Sculpt().plate(NEON_GOLD, STAR, .15f, .025f).done();
		dark = new Sculpt().plate(BRASS, STAR, .13f, .012f).done();
	}

	private static void stars(Painter p, Matrix4f face, int count, float y, float pop, boolean fine) {
		for (int i = 0; i < 5; i++) {
			Matrix4f m = new Matrix4f(face).translate((2 - i) * .40f, y, 0);
			if (i < count) {
				lit.draw(p, m.translate(0, 0, -.02f).scale(i == count - 1 ? 1 + pop : 1), fine, 0xFFFFFF, 0xFFD870, 1f);
			} else {
				dark.draw(p, m, fine, 0x6A6258, 0, 0);
			}
		}
	}

	/** @param open 솟은 정도 0~1, posts 기둥 자리의 바닥 높이 */
	public static void draw(Painter p, Matrix4f base, int state, float clock, float open, boolean duel, int[] score, int[] streak, int stars, int best, int bestStars, float[] posts, float time, boolean fine) {
		if (board == null) {
			build();
		}
		float up = ease(open);
		Matrix4f m = new Matrix4f(base).translate(0, 2.05f + 2.70f * up + .04f * (float) Math.sin(time * .05f), 0).rotateY(time * .006f).scale(.36f + .74f * up);
		board.draw(p, m, fine, 0xFFFFFF, 0, 0);
		int on = (int) (time / (state == ON ? 4 : 10)) % 2;
		for (int k = 0; k < 2; k++) {
			bulbs[k].draw(p, m, fine, 0xFFFFFF, k == on ? 0xFFF2C8 : 0x9A7A4A, k == on ? 1f : .15f);
		}
		float left = (duel ? RingPlan.DUEL_TICKS : RingPlan.SOLO_TICKS) - clock;
		for (int k = 0; k < 4; k++) {
			Matrix4f face = new Matrix4f(m).rotateY(k * (float) Math.PI / 2).translate(0, 0, -1.275f);
			if (state == IDLE) {
				number(p, face, best, -.34f, .52f, false, .8f, fine);
				stars(p, face, bestStars, .42f, 0, fine);
			} else if (state == COUNT) {
				int n = 3 - (int) (clock / 20);
				if (n > 0) {
					float beat = 1 - clock % 20 / 20f, size = 1.0f + .22f * beat;
					DummyDrawer.neon(p, new Matrix4f(face).translate(0, -.5f * size, 0).scale(size), String.valueOf(n), true, .6f + .4f * beat, fine);
				}
			} else if (duel) {
				number(p, face, score[0], .16f, .40f, false, .95f, fine);
				number(p, face, score[1], -.36f, .40f, true, .95f, fine);
				if (state == ON) {
					DummyDrawer.neon(p, new Matrix4f(face).translate(0, -.64f, 0).scale(.18f), String.valueOf((int) Math.ceil(left / 20f)), false, .8f, fine);
				}
			} else if (state == ON) {
				int now = RingPlan.stars(score[0]);
				stars(p, face, now, .46f, 0, fine);
				number(p, face, score[0], -.20f, .46f, false, 1f, fine);
				float hurry = left < 200 ? .6f + .4f * (float) Math.abs(Math.sin(clock * .3f)) : .85f;
				DummyDrawer.neon(p, new Matrix4f(face).translate(.62f, -.58f, 0).scale(.26f), String.valueOf((int) Math.ceil(left / 20f)), true, hurry, fine);
				if (streak[0] > 1) {
					DummyDrawer.neon(p, new Matrix4f(face).translate(-.55f, -.58f, 0).scale(.26f), "x" + Math.min(999, streak[0]), false, .9f, fine);
				}
			} else {
				// 별이 하나씩 켜진다
				int shown = Math.min(stars, (int) (clock / 14));
				stars(p, face, shown, .44f, shown > 0 && clock / 14 < stars + 1 ? .5f * (1 - clock % 14 / 14f) : 0, fine);
				number(p, face, score[0], -.38f, .60f, stars == 0, 1f, fine);
			}
		}
		if (open > .01f && posts != null) {
			posts(p, base, up, posts, time, fine);
		}
	}

	private static void number(Painter p, Matrix4f face, int value, float y, float size, boolean red, float power, boolean fine) {
		String text = String.valueOf(value);
		float s = Math.min(size, 2.0f / (text.length() * .74f));
		DummyDrawer.neon(p, new Matrix4f(face).translate(0, y, 0).scale(s), text, red, power, fine);
	}

	private static void posts(Painter p, Matrix4f base, float up, float[] ground, float time, boolean fine) {
		float[][] at = new float[8][];
		for (int i = 0; i < 8; i++) {
			double a = Math.PI / 4 * i + Math.PI / 8;
			// 하나씩 차례로 솟는다
			float rise = ease(up * 1.8f - i * .1f);
			at[i] = new float[] {(float) Math.cos(a) * RingPlan.RADIUS, ground[i] - 1.45f * (1 - rise), (float) Math.sin(a) * RingPlan.RADIUS, rise};
			if (rise > .01f) {
				post.draw(p, new Matrix4f(base).translate(at[i][0], at[i][1], at[i][2]), fine, 0xFFFFFF, 0xFFE8B0, .8f + .2f * (float) Math.sin(time * .1f + i));
			}
		}
		for (int i = 0; i < 8; i++) {
			float[] a = at[i], b = at[(i + 1) % 8];
			float rise = Math.min(a[3], b[3]);
			if (rise < .3f) {
				continue;
			}
			float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], flat = (float) Math.sqrt(dx * dx + dz * dz);
			for (int j = 0; j < 2; j++) {
				Matrix4f m = new Matrix4f(base).translate((a[0] + b[0]) / 2, (a[1] + b[1]) / 2 + .48f + j * .40f, (a[2] + b[2]) / 2).rotateY((float) Math.atan2(-dz, dx)).rotateZ((float) Math.atan2(dy, flat)).scale((float) Math.sqrt(flat * flat + dy * dy), 1 + .06f * (float) Math.sin(time * .08f + i * 2 + j), 1);
				rope.draw(p, m, fine, j == 0 ? 0xFFFFFF : 0xFFE0B0, 0, 0);
			}
		}
	}
}
