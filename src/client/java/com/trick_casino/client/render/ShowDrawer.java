package com.trick_casino.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_casino.client.anim.Moves;
import com.trick_casino.kit.ShowPlan;
import com.trick_chip.client.render.ChipDrawer;
import com.trick_pen.client.render.PenDrawer;
import com.trick_pen.client.render.PenMesh;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 자랑 모션의 무기. 원점 = 발밑, z+ 를 보고 서며 오른손은 x- 쪽, 단위 = 블록. 손 자리는 Moves 가 알려 준다. */
public final class ShowDrawer {
	private static final CardMesh CARDS = new CardMesh();
	private static final float TAU = (float) Math.PI * 2, PI = (float) Math.PI;

	private ShowDrawer() {
	}

	private static float smooth(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	private static float out(float t) {
		t = 1 - Math.max(0, Math.min(1, t));
		return 1 - t * t * t;
	}

	private static float span(float t, float a, float b) {
		return Math.max(0, Math.min(1, (t - a) / (b - a)));
	}

	private static Vector3f v(float x, float y, float z) {
		return new Vector3f(x, y, z);
	}

	/** 손바닥의 자리. */
	public static Vector3f palm(ShowPlan plan, float t, boolean left) {
		return Moves.hand(Moves.show(plan, t), left).transformPosition(new Vector3f(0, .02f, -.05f));
	}

	/** a 에서 b 까지 던진다. 가장 높은 곳은 둘을 잇는 선보다 h 위. */
	private static Vector3f toss(Vector3f a, Vector3f b, float k, float h) {
		return new Vector3f(a).lerp(b, k).add(0, 4 * h * k * (1 - k), 0);
	}

	public static void draw(Painter p, Matrix4f m, ShowPlan plan, float t, int skin, boolean fine) {
		switch (plan) {
			case CUBE -> cube(p, m, t);
			case CARD -> cards(p, m, t, skin);
			case CHIP -> chips(p, m, t, skin);
			case YOYO -> yoyo(p, m, t, skin, fine);
			case BALISONG -> knife(p, m, t, skin, fine);
			case PEN -> pen(p, m, t, skin, fine);
		}
	}

	// ---- 큐브 -------------------------------------------------------------------

	public static Vector3f cubeAt(float t) {
		ShowPlan plan = ShowPlan.CUBE;
		Vector3f mid = palm(plan, t, false).add(palm(plan, t, true)).mul(.5f), front = new Vector3f(mid).add(0, .02f, .10f), high = v(0, 2.95f + .06f * (float) Math.sin(t * .2f), .35f);
		if (t < 12) {
			return front;
		}
		if (t < 40) {
			return toss(front, high, out(span(t, 12, 22)), 0).lerp(front, smooth(span(t, 35, 40)));
		}
		if (t < 84) {
			return front;
		}
		Vector3f tip = palm(plan, t, false).add(0, .34f, 0);
		if (t < 98) {
			return front.lerp(tip, smooth(span(t, 82, 88)));
		}
		return toss(palm(plan, 98, false).add(0, .34f, 0), palm(plan, 104, true).add(0, .16f, 0), span(t, 98, 104), .5f).lerp(palm(plan, t, true).add(0, .10f, 0), span(t, 104, 105));
	}

	private static void cube(Painter p, Matrix4f m, float t) {
		float burst = smooth(span(t, 14, 24)) * (1 - span(t, 36, 40) * span(t, 36, 40)), solve = smooth(span(t, 42, 82)), end = 1 - smooth(span(t, 114, 120));
		CubeLook look = new CubeLook().progress(SolveScript.LENGTH * solve);
		look.explode = 1.9f * burst + .18f * (float) Math.sin(t * .3f) * burst;
		look.glow = Math.min(1, .2f + .8f * burst + .9f * Math.max(0, 1 - Math.abs(t - 84) / 8f));
		float size = (.075f + .035f * smooth(span(t, 36, 42)) - .02f * smooth(span(t, 98, 106))) * end;
		if (size < .004f) {
			return;
		}
		Matrix4f c = new Matrix4f(m).translate(cubeAt(t)).rotateY(.6f + burst * t * .10f + solve * TAU * .75f + (t > 86 ? (t - 86) * .55f * (1 - .5f * span(t, 100, 110)) : 0)).rotateX(.42f + .5f * burst);
		if (t > 86 && t < 99) {
			// 손끝에서 모서리로 서서 돈다
			c.rotateX(.62f - .42f).rotateZ(.78f);
		}
		CubeDrawer.draw(p, c.scale(size), look);
	}

	// ---- 카드 -------------------------------------------------------------------

	/** 카드 i 의 자리와 방향. */
	private static Matrix4f card(float t, int i) {
		ShowPlan plan = ShowPlan.CARD;
		Vector3f r = palm(plan, t, false), l = palm(plan, t, true);
		// 쏟아지는 다리: 앞의 절반은 오른손에서 왼손으로, 뒤의 절반은 거꾸로
		float dir = smooth(span(t, 26, 32)), flow = ((i * .618034f) % 1f + t * .055f) % 1f;
		Vector3f from = new Vector3f(r).lerp(l, dir), to = new Vector3f(l).lerp(r, dir), bridge = toss(from, to, flow, .42f).add(0, 0, .22f * (float) Math.sin(flow * PI));
		Matrix4f spring = new Matrix4f().translate(bridge).rotateY(.5f + flow * 2.2f + i * .3f).rotateX(-.6f + flow * 5f).scale(.13f);
		// 공작 부채: 등 뒤에 두 겹
		int ring = i % 2, n = i / 2;
		float open = out(span(t, 46, 54)), a = (-122 + 244f * n / 25) * open * PI / 180, wave = .05f * (float) Math.sin(t * .22f + n * .5f), rr = (ring == 0 ? .78f : 1.16f) * (.35f + .65f * open) + wave;
		Matrix4f fan = new Matrix4f().translate(0, 1.32f, -.34f - .05f * ring).rotateZ(-a).translate(0, rr, 0).rotateX(-.14f - .10f * ring).scale(.20f);
		// 하늘에 뿌린 뒤 소용돌이치며 내려온다
		float up = out(span(t, 82, 92)), fall = span(t, 90, 112), swirl = i * 2.39996f + t * .10f, rad = .5f + 1.5f * ((i * .37f) % 1f) * up;
		Matrix4f rain = new Matrix4f().translate((float) Math.cos(swirl) * rad, 1.5f + (1.6f + .9f * ((i * .71f) % 1f)) * up - 3.4f * fall * fall * (.7f + .5f * ((i * .53f) % 1f)), (float) Math.sin(swirl) * rad).rotateY(swirl).rotateX(t * .25f + i).rotateZ(i).scale(.17f);
		// 처음과 끝: 손에 쥔 한 덩어리
		Matrix4f deck = new Matrix4f().translate(new Vector3f(r).lerp(l, .5f).add(0, 0, .06f)).rotateY(.4f).rotateX(-.5f).translate(0, 0, (i - 26) * .0014f).scale(.13f);
		Matrix4f at = blend(deck, spring, smooth(span(t, 9 + i * .06f, 14 + i * .06f)));
		at = blend(at, fan, smooth(span(t, 44 + i * .05f, 50 + i * .05f)));
		return blend(at, rain, smooth(span(t, 82, 85)));
	}

	private static Matrix4f blend(Matrix4f a, Matrix4f b, float k) {
		if (k <= 0 || k >= 1) {
			return k <= 0 ? a : b;
		}
		Vector3f pa = a.getTranslation(new Vector3f()), pb = b.getTranslation(new Vector3f());
		Quaternionf q = a.getUnnormalizedRotation(new Quaternionf()).normalize().slerp(b.getUnnormalizedRotation(new Quaternionf()).normalize(), k);
		float s = a.getScale(new Vector3f()).x * (1 - k) + b.getScale(new Vector3f()).x * k;
		return new Matrix4f().translate(pa.lerp(pb, k)).rotate(q).scale(s);
	}

	private static void cards(Painter p, Matrix4f m, float t, int skin) {
		CARDS.reset();
		for (int i = 0; i < 52; i++) {
			Matrix4f at = card(t, i);
			if (t > 82 && at.m31() < .05f || t > 112) {
				continue;
			}
			CARDS.card(at, i, skin, t > 12 && t < 44 ? .12f : .03f, false, 1f);
		}
		if (t > 104) {
			// 마지막 한 장: 손끝에서 앞면을 보여 준다
			float in = span(t, 104, 108), gone = 1 - smooth(span(t, 118, 124));
			Vector3f hand = palm(ShowPlan.CARD, t, false).add(0, .16f, .06f);
			if (gone > .02f) {
				CARDS.card(new Matrix4f().translate(toss(v(hand.x - .5f, 3.4f, .5f), hand, in, 0)).rotateY((1 - in) * 9).rotateX(-.10f).scale(.19f * gone), 0, skin, 0, true, 1f);
			}
		}
		DeckDrawer.flush(p, m, CARDS, skin, false, .35f + .35f * Math.max(0, 1 - Math.abs(t - 54) / 9f));
	}

	// ---- 칩 --------------------------------------------------------------------

	private static void chips(Painter p, Matrix4f m, float t, int skin) {
		ShowPlan plan = ShowPlan.CHIP;
		float end = 1 - smooth(span(t, 114, 120));
		if (end < .02f) {
			return;
		}
		int n = 13;
		for (int i = 0; i < n; i++) {
			Vector3f r = palm(plan, t, false), l = palm(plan, t, true);
			// 다리: 줄지어 도는 칩
			float u = (i / (float) n + t * .014f) % 1f, swing = .5f + .5f * (float) Math.sin(t * .28f);
			Vector3f bridge = toss(r, l, u, .34f + .10f * swing);
			Vector3f d = toss(r, l, Math.min(1, u + .02f), .34f + .10f * swing).sub(bridge);
			Matrix4f arch = new Matrix4f().translate(bridge).rotateZ((float) Math.atan2(d.y, d.x)).rotateY(PI / 2).rotateZ(t * .2f + i).scale(.115f);
			Matrix4f at = arch;
			if (t > 40) {
				// 저글링: 다섯만 높이 돌고 나머지는 두 손에 쌓여 있다
				Matrix4f juggle;
				if (i < 5) {
					float cycle = (t * .075f + i / 5f) % 1f, side = (int) (t * .075f + i / 5f) % 2;
					Vector3f a = side == 0 ? r : l, b = side == 0 ? l : r;
					juggle = new Matrix4f().translate(toss(new Vector3f(a).add(0, .1f, .05f), new Vector3f(b).add(0, .1f, .05f), cycle, 1.15f)).rotateY(.4f).rotateX(cycle * TAU * 1.5f).scale(.15f);
				} else {
					Vector3f hand = new Vector3f(i % 2 == 0 ? r : l).add(0, .04f + (i / 2 - 2) * .030f, .03f);
					juggle = new Matrix4f().translate(hand).rotateX(PI / 2).rotateZ(i * .7f).scale(.115f);
				}
				at = blend(arch, juggle, smooth(span(t, 42, 47)));
			}
			if (t > 80) {
				// 탑: 하나씩 떨어져 손바닥 위에 쌓인다. 옆에서 보면 살짝 휘청인다
				float drop = span(t, 82 + i * 1.1f, 87 + i * 1.1f), y = i * .040f * 1.0f;
				Vector3f base = new Vector3f(r).add(0, .06f, .06f), top = new Vector3f(base).add(.02f * (float) Math.sin(i * 1.7f + t * .12f) * i * .12f, y + (1 - drop * drop) * 1.4f, 0);
				Matrix4f tower = new Matrix4f().translate(top).rotateX(PI / 2).rotateZ(i * 1.1f + (1 - drop) * 4).scale(.155f);
				at = blend(at, tower, smooth(span(t, 80 + i * .4f, 86 + i * .4f)));
			}
			if (t > 102) {
				Matrix4f sweep = new Matrix4f().translate(new Vector3f(r).lerp(l, .5f).add(0, (i - 6) * .026f, .08f)).rotateX(PI / 2).rotateZ(i).scale(.115f);
				at = blend(at, sweep, smooth(span(t, 102 + i * .15f, 106 + i * .15f)));
			}
			ChipDrawer.draw(p, new Matrix4f(m).mul(at).scale(end), (skin + (i % 3 == 0 ? 0 : i)) % 6, false, .35f);
		}
	}

	// ---- 요요 -------------------------------------------------------------------

	public static Vector3f yoyoAt(float t) {
		ShowPlan plan = ShowPlan.YOYO;
		Vector3f r = palm(plan, t, false), l = palm(plan, t, true), hold = new Vector3f(r).add(0, .02f, .06f);
		// 세계 일주: 팔과 함께 앞뒤로 도는 큰 원
		float turn = -PI / 2 + TAU * 3 * span(t, 10, 46), far = 1.28f * smooth(span(t, 8, 14));
		Vector3f world = new Vector3f(-.36f, 1.42f, 0).add(-.06f, (float) -Math.cos(turn - PI / 2 + PI) * far, (float) Math.sin(turn - PI / 2 + PI) * far);
		// 별: 두 손 가운데에서 그네를 탄다
		Vector3f star = new Vector3f(r).lerp(l, .5f + .10f * (float) Math.sin(t * .35f)).add(0, -.42f + .05f * (float) Math.sin(t * .7f), .12f + .12f * (float) Math.cos(t * .35f));
		// 허리를 감아 도는 원
		float a = -(t - 84) * .42f + 2.4f, rr = 1.12f - .5f * smooth(span(t, 103, 108));
		Vector3f orbit = v((float) Math.cos(a) * rr, 1.25f + .28f * (float) Math.sin(a * .5f), (float) Math.sin(a) * rr);
		Vector3f at = hold.lerp(world, smooth(span(t, 7, 13)));
		at.lerp(star, smooth(span(t, 44, 50))).lerp(orbit, smooth(span(t, 82, 88)));
		return at.lerp(palm(plan, t, false).add(0, .02f, .06f), smooth(span(t, 104, 108)));
	}

	private static void yoyo(Painter p, Matrix4f m, float t, int finish, boolean fine) {
		ShowPlan plan = ShowPlan.YOYO;
		float end = 1 - smooth(span(t, 118, 124));
		Vector3f at = yoyoAt(t), r = palm(plan, t, false), l = palm(plan, t, true), dir = yoyoAt(t + .4f).sub(at);
		if (end < .02f) {
			return;
		}
		List<Vector3f> line = new ArrayList<>();
		float web = Math.min(smooth(span(t, 47, 53)), 1 - smooth(span(t, 79, 84)));
		if (web > .02f) {
			// 두 손과 요요 사이에 걸린 다섯 꼭짓점 별
			Vector3f mid = new Vector3f(r).lerp(l, .5f).add(0, .10f, .05f);
			for (int k = 0; k <= 5; k++) {
				float a = PI / 2 + k * TAU * 2 / 5;
				line.add(new Vector3f(r).lerp(new Vector3f(mid).add((float) Math.cos(a) * .42f, (float) Math.sin(a) * .42f, 0), web));
			}
			YoyoDrawer.string(p, m, line, .011f, finish, fine, .8f);
			YoyoDrawer.string(p, m, List.of(r, at, l), .010f, finish, fine, .6f);
		} else if (t > 8 && t < 107) {
			YoyoDrawer.string(p, m, List.of(r, new Vector3f(r).lerp(at, .5f), at), .010f, finish, fine, .6f);
		}
		YoyoDrawer.Look look = new YoyoDrawer.Look();
		look.finish = finish;
		look.angle = t * 1.7f;
		look.rpm = .9f * smooth(span(t, 8, 16)) * (1 - smooth(span(t, 104, 110)));
		look.glow = .6f;
		look.fine = fine;
		Matrix4f y = new Matrix4f(m).translate(at);
		if (t > 84) {
			y.rotateY((float) Math.atan2(dir.x, dir.z) + PI / 2).rotateX(PI / 2 * .8f);
		} else {
			y.rotateY(PI / 2 * (1 - web));
		}
		YoyoDrawer.draw(p, y.scale(.155f * end), look);
	}

	// ---- 발리송 -----------------------------------------------------------------

	private static Matrix4f grip(float t, boolean left) {
		return Moves.hand(Moves.show(ShowPlan.BALISONG, t), left).translate(0, -.02f, -.03f).rotateX(-PI / 2).rotateY(PI / 2).scale(.090f);
	}

	public static Matrix4f knifeAt(float t) {
		// {던지는 때, 받는 때, 던지는 손(0 오른손), 받는 손, 높이, 바퀴}
		float[][] throwing = {{22, 27, 0, 1, .55f, 2}, {33, 37, 1, 0, .55f, 2}, {45, 66, 0, 1, 2.5f, 7}, {73, 78, 1, 0, .8f, 2}};
		int hand = 0;
		for (float[] s : throwing) {
			if (t < s[0]) {
				break;
			}
			if (t < s[1]) {
				float k = span(t, s[0], s[1]);
				Matrix4f a = grip(s[0], s[2] == 1), b = grip(s[1], s[3] == 1), mix = blend(a, b, k);
				return mix.translateLocal(0, 4 * s[4] * k * (1 - k), 0).rotateX(k * TAU * s[5]);
			}
			hand = (int) s[3];
		}
		return grip(t, hand == 1);
	}

	private static void knife(Painter p, Matrix4f m, float t, int finish, boolean fine) {
		float end = 1 - smooth(span(t, 110, 116));
		if (end < .02f) {
			return;
		}
		// 핸들: 처음에 펼치고, 돌리는 동안 엇갈려 접혔다 펴지고, 마지막에 착 접힌다
		boolean air = t > 45 && t < 66, roll = t > 8 && t < 42 || t > 78 && t < 98;
		float open = smooth(span(t, 4, 8)), spin = roll ? (t < 42 ? t - 8 : t - 78) * .36f : 0, a = roll ? .5f - .5f * (float) Math.cos(spin) : 0, b = roll ? .5f - .5f * (float) Math.cos(spin + PI) * (1 - (float) Math.pow(1 - Math.min(1, spin), 2)) - .5f : 0, shut = smooth(span(t, 98, 102));
		if (air) {
			a = .5f - .5f * (float) Math.cos((t - 45) / 21f * TAU * 2);
			b = 0;
		}
		BalisongDrawer.draw(p, new Matrix4f(m).mul(knifeAt(t)).scale(end), finish, PI * Math.max(1 - open, Math.max(a, shut)), PI * Math.max(1 - open, Math.max(Math.max(0, b), shut)), .8f, fine);
	}

	// ---- 펜 --------------------------------------------------------------------

	/** 서명의 u(0~1) 지점. */
	public static Vector3f sign(float u) {
		if (u < .76f) {
			float k = u / .76f, a = k * TAU * 3.25f;
			return v(-.98f + 1.45f * k - .17f * (float) Math.sin(a), 1.58f + .08f * k + (.34f - .16f * k) * (float) Math.sin(a + 1.1f), 1.12f);
		}
		float k = (u - .76f) / .24f;
		return v(.52f - 1.55f * k, 1.14f - .09f * (float) Math.sin(k * PI) + .06f * k, 1.12f);
	}

	public static float written(float t) {
		return smooth(span(t, 74, 103));
	}

	private static void pen(Painter p, Matrix4f m, float t, int mod, boolean fine) {
		float end = 1 - smooth(span(t, 114, 120)), reach = PenMesh.TIP[Math.max(0, Math.min(2, mod))];
		if (end < .02f) {
			return;
		}
		ShowPlan plan = ShowPlan.PEN;
		Vector3f r = palm(plan, t, false), l = palm(plan, t, true);
		// 손등을 타고 도는 회전: 손 둘레를 돌며 제 몸도 돈다
		float a = t * .62f;
		Matrix4f around = new Matrix4f().translate(new Vector3f(r).add((float) Math.cos(a) * .10f, .10f + .05f * (float) Math.sin(a), .05f)).rotateX(-.35f).rotateZ(a).scale(.105f);
		// 팔에서 팔로: 오른손 → 어깨 → 왼손 → 되돌아온다
		float run = span(t, 42, 68), k = .5f - .5f * (float) Math.cos(run * TAU);
		Vector3f chest = v(0, 1.52f, .20f), roll = k < .5f ? new Vector3f(r).lerp(chest, k * 2) : new Vector3f(chest).lerp(l, k * 2 - 1);
		Matrix4f over = new Matrix4f().translate(roll.add(0, .13f + .04f * Math.abs((float) Math.sin(t * .8f)), .02f)).rotateX(-.3f).rotateZ(-t * .75f).scale(.105f);
		// 쓰기: 펜촉이 획을 따라간다
		Vector3f tip = sign(written(t)).lerp(v(.18f, 1.34f, 1.12f), smooth(span(t, 103, 106)));
// 펜대는 손바닥에서 획을 향해 뻗는다
		Vector3f aim = new Vector3f(tip).sub(r).normalize();
		Matrix4f write = new Matrix4f().translate(tip).rotate(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), aim)).scale(.120f).translate(0, -reach, 0);
		Matrix4f at = blend(new Matrix4f().translate(new Vector3f(r).add(0, .06f, .04f)).rotateX(-.5f).scale(.105f), around, smooth(span(t, 6, 12)));
		at = blend(at, over, smooth(span(t, 38, 42)));
		at = blend(at, write, smooth(span(t, 69, 74)));
		at = blend(at, new Matrix4f().translate(new Vector3f(r).add(0, .06f, .04f)).rotateX(-.5f).scale(.105f), smooth(span(t, 107, 110)));
		PenDrawer.draw(p, new Matrix4f(m).mul(at).scale(end), mod, .9f, fine);
	}
}
