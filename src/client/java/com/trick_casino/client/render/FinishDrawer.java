package com.trick_casino.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_casino.finish.FinishPlan;
import com.trick_chip.client.render.ChipDrawer;
import com.trick_pen.client.render.PenDrawer;
import com.trick_pen.client.render.PenMesh;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 피니시에 나오는 물건들. 원점 = 보스의 발밑, z- 쪽에 플레이어가 서 있다. 단위 = 블록.
 * 시간은 FinishPlan 의 틱이고, 빛은 FinisherFx 가 같은 함수로 자리를 물어 그린다.
 */
public final class FinishDrawer {
	private static final CardMesh CARDS = new CardMesh();
	private static final float TAU = (float) Math.PI * 2;
	/** 플레이어의 오른손 근처. */
	public static final Vector3f HAND = new Vector3f(-.42f, 1.15f, -2.55f);

	private FinishDrawer() {
	}

	private static float smooth(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	private static float out(float t) {
		t = 1 - Math.max(0, Math.min(1, t));
		return 1 - t * t * t;
	}

	/** 타격마다 1 로 튀었다가 잦아드는 값. */
	public static float beat(FinishPlan plan, float t) {
		float best = 0;
		for (int hit : plan.hits) {
			if (t >= hit && t < hit + 5) {
				best = Math.max(best, 1 - (t - hit) / 5f);
			}
		}
		return best;
	}

	/** @param h 보스의 키, skin 무기의 무늬 번호 */
	public static void draw(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int skin, boolean fine) {
		switch (plan) {
			case CUBE -> cube(p, m, plan, t, h);
			case CARD -> cards(p, m, plan, t, h, skin);
			case CHIP -> chips(p, m, plan, t, h, skin);
			case YOYO -> yoyo(p, m, plan, t, h, skin, fine);
			case BALISONG -> knives(p, m, plan, t, h, skin);
			case PEN -> pen(p, m, plan, t, h, skin, fine);
		}
	}

	private static void cube(Painter p, Matrix4f m, FinishPlan plan, float t, float h) {
		float size = (h + .75f) / 3f, in = out(t / 10f), solve = smooth((t - 9) / 30f), gone = Math.max(0, (t - plan.last) / (plan.total - plan.last));
		if (gone >= 1) {
			return;
		}
		CubeLook look = new CubeLook().progress(SolveScript.LENGTH * solve);
		look.explode = 4.2f * (1 - in) + 7f * out(gone);
		look.glow = Math.min(1, .25f + .5f * beat(plan, t) + .8f * smooth((t - 38) / 8f));
		float squeeze = 1 - .07f * beat(plan, t) + .06f * smooth((t - 40) / 7f), shiver = t > 40 && t < plan.last ? .03f * (float) Math.sin(t * 5.1f) : 0;
		float spin = (1 - in) * 2.6f + .5f * solve + smooth((t - 38) / 10f) * TAU * .5f + gone * .6f;
		CubeDrawer.draw(p, new Matrix4f(m).translate(shiver, h * .5f + .06f * (float) Math.sin(t * .2f), 0).rotateY(spin + .35f).rotateX(.30f * smooth((t - 36) / 8f)).scale(size * (.45f + .55f * in) * squeeze * (1 - gone * gone)), look);
	}

	/** 카드 i 의 자리. */
	public static Vector3f card(FinishPlan plan, float t, float h, int i) {
		int ring = i % 3, group = i % plan.hits.length;
		float angle = i * TAU / 52 * 3 + (ring == 1 ? -1 : 1) * t * .17f + ring, r = 2.3f - .35f * smooth(t / 40f), flip = 1;
		for (int k = 0; k < plan.hits.length; k++) {
			if (group == k) {
				flip = 1 - 2 * smooth((t - plan.hits[k] + 3) / 6f);
			}
		}
		Vector3f at = new Vector3f((float) Math.cos(angle) * r * flip, h * (.24f + .27f * ring) + .16f * (float) Math.sin(angle * 2 + t * .1f), (float) Math.sin(angle) * r * flip);
		// 마지막에는 공 모양으로 둘러싸고 멈칫했다가 한꺼번에 꽂힌다
		float y = 1 - 2 * (i + .5f) / 52, rr = (float) Math.sqrt(1 - y * y), a = i * 2.39996f, shell = 2.7f - 2.25f * out((t - plan.last + 2) / 3f) + 5.5f * out((t - plan.last - 3) / 10f);
		at.lerp(new Vector3f((float) Math.cos(a) * rr * shell, h * .5f + y * shell * .8f, (float) Math.sin(a) * rr * shell), smooth((t - 37) / 6f));
		return new Vector3f(HAND).lerp(at, smooth((t - i * .15f) / 7f));
	}

	private static void cards(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int skin) {
		CARDS.reset();
		float end = 1 - smooth((t - plan.last - 5) / 8f);
		if (end <= .02f) {
			return;
		}
		for (int i = 0; i < 52; i++) {
			if (t < i * .15f) {
				continue;
			}
			Vector3f at = card(plan, t, h, i), next = card(plan, t + .5f, h, i), dir = new Vector3f(next).sub(at);
			Matrix4f c = new Matrix4f().translate(at);
			float ready = smooth((t - 37) / 6f);
			if (dir.lengthSquared() > 1e-5f && ready < .5f) {
				// 날아가는 쪽으로 눕혀서 칼날처럼 가른다
				dir.normalize();
				c.rotateY((float) Math.atan2(dir.x, dir.z)).rotateX((float) Math.PI / 2 - (float) Math.asin(dir.y)).rotateY(i % 2 == 0 ? .5f : -.6f);
			} else {
				Vector3f in = new Vector3f(0, h * .5f, 0).sub(at).normalize();
				c.rotateY((float) Math.atan2(in.x, in.z)).rotateX((float) Math.PI / 2 - (float) Math.asin(in.y));
			}
			CARDS.card(c.scale(.25f * end), i, skin, .10f, false, 1f);
		}
		DeckDrawer.flush(p, m, CARDS, skin, false, .45f + .5f * beat(plan, t));
	}

	private static void chips(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int skin) {
		float gone = smooth((t - plan.last - 4) / 9f);
		for (int level = 0; level < plan.hits.length; level++) {
			float hit = plan.hits[level], k = (t - hit + 8) / 8f;
			if (k <= 0 || gone >= 1) {
				continue;
			}
			// 멀리서 떠올라 → 조여들며 부딪힌다. 끝에는 짓눌려 사방으로 튄다
			float burst = out((t - plan.last) / 9f), r = 3.6f - 2.45f * smooth(k) * Math.min(1, k) + .08f * beat(plan, t) + 3.2f * burst, y = .10f + level * h * .235f - burst * level * h * .16f, size = .40f * (1 - gone) * Math.min(1, k * 2);
			for (int i = 0; i < 9; i++) {
				float a = i * TAU / 9 + level * .35f + (level % 2 == 0 ? 1 : -1) * (t - hit) * (t < hit ? .16f : .05f);
				for (int s = 0; s < 3; s++) {
					ChipDrawer.draw(p, new Matrix4f(m).translate((float) Math.cos(a) * r, y + s * .235f * size + burst * .5f * (float) Math.sin(i * 7 + s), (float) Math.sin(a) * r).rotateY(-a).rotateX((float) Math.PI / 2 + burst * (3 + i)).rotateZ(s * .9f + i).scale(size), (skin + level + s) % 6, false, .35f + .5f * beat(plan, t));
				}
			}
		}
		float fall = (t - 31) / (plan.last - 31f);
		if (fall > 0 && gone < 1) {
			// 하늘에서 뒤집히며 내려오는 칩 하나
			float drop = Math.min(1, fall), y = h * .5f + .3f + 13 * (1 - drop * drop) - (h * .5f + .12f) * smooth((t - plan.last) / 2.5f), squash = t > plan.last && t < plan.last + 5 ? .82f + .036f * (t - plan.last) : 1;
			ChipDrawer.draw(p, new Matrix4f(m).translate(0, y, 0).rotateY(.4f + (1 - drop) * 2).rotateX((float) Math.PI / 2 + (1 - drop) * TAU * 1.5f).scale(2.7f * (1 - gone), 2.7f * (1 - gone), 2.7f * (1 - gone) * squash), skin, true, .5f);
		}
	}

	/** 감긴 줄의 u(0~1) 지점. pull = 조여진 정도 */
	private static Vector3f coil(float u, float h, float pull) {
		float a = u * TAU * 6 - 1.6f, r = (.95f - .42f * pull) * (1 - .18f * (float) Math.sin(u * 9));
		return new Vector3f((float) Math.sin(a) * r, .22f + u * (h - .55f), -(float) Math.cos(a) * r);
	}

	private static float wound(FinishPlan plan, float t) {
		return Math.max(0, Math.min(1, (t - 6) / 30f));
	}

	/** 요요의 자리. */
	public static Vector3f yoyo(FinishPlan plan, float t, float h) {
		if (t < 6) {
			return new Vector3f(HAND).lerp(coil(0, h, 0), smooth(t / 6f));
		}
		float back = smooth((t - plan.last) / 7f);
		Vector3f at = coil(wound(plan, t), h, smooth((t - plan.last + 3) / 3f));
		at.y += .5f * smooth((t - 36) / 7f);
		return at.lerp(HAND, back);
	}

	private static void yoyo(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int finish, boolean fine) {
		float pull = smooth((t - plan.last + 3) / 3f), u = wound(plan, t), free = smooth((t - plan.last) / 5f);
		List<Vector3f> line = new ArrayList<>();
		line.add(new Vector3f(HAND));
		if (t >= 6 && t < plan.last + 5) {
			int steps = Math.max(2, Math.round(u * 120));
			for (int i = 0; i <= steps; i++) {
				line.add(coil(u * i / steps, h, pull).lerp(HAND, free));
			}
		}
		line.add(yoyo(plan, t, h));
		YoyoDrawer.string(p, m, line, .022f, finish, fine, .4f + .6f * Math.max(pull, beat(plan, t)));
		Vector3f at = yoyo(plan, t, h), next = yoyo(plan, t + .4f, h), dir = new Vector3f(next).sub(at);
		YoyoDrawer.Look look = new YoyoDrawer.Look();
		look.finish = finish;
		look.angle = t * 1.9f;
		look.rpm = .8f;
		look.glow = .7f;
		look.fine = fine;
		YoyoDrawer.draw(p, new Matrix4f(m).translate(at).rotateY(dir.lengthSquared() < 1e-6f ? 0 : (float) Math.atan2(dir.x, dir.z) + (float) Math.PI / 2).rotateX(.25f).scale(.34f), look);
	}

	/** 칼이 지나가는 길 i 의 방향과 중심. 길은 중심에서 양쪽으로 3.4 블록. */
	public static Vector3f[] cut(FinishPlan plan, int i, float h) {
		float a = i * 1.963f + .5f, tilt = .35f * (float) Math.sin(i * 2.3f);
		Vector3f dir = new Vector3f((float) Math.cos(a), (float) Math.sin(a) * .85f, tilt).normalize();
		return new Vector3f[] {new Vector3f(.12f * (float) Math.sin(i * 5), h * (.42f + .05f * (i % 4)), -.1f * (i % 3)), dir};
	}

	private static void knives(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int finish) {
		for (int i = 0; i < plan.hits.length; i++) {
			float k = (t - plan.hits[i] + 2) / 4f;
			if (k <= 0 || k >= 1) {
				continue;
			}
			Vector3f[] cut = cut(plan, i, h);
			for (int ghost = 0; ghost < 3; ghost++) {
				float at = (smooth(k - ghost * .10f) * 2 - 1) * 3.4f, fade = 1 - .3f * ghost;
				Matrix4f knife = new Matrix4f(m).translate(new Vector3f(cut[0]).fma(at, cut[1])).rotate(new org.joml.Quaternionf().rotationTo(new Vector3f(0, 1, 0), cut[1])).rotateY((float) Math.PI / 2 + i).translate(0, -.5f, 0);
				BalisongDrawer.draw(p, knife.scale(.20f * fade), finish, 0, 0, 1f, true);
			}
		}
	}

	/** 서명의 u(0~1) 지점: 고리 넷을 휘갈기고, 되돌아오며 밑줄을 긋는다. */
	public static Vector3f sign(float u, float h) {
		float mid = h * .52f;
		if (u < .74f) {
			float k = u / .74f, a = k * TAU * 4.25f;
			return new Vector3f(1.9f - 3.6f * k - .34f * (float) Math.sin(a), mid + .15f + .30f * k + (.78f - .42f * k) * (float) Math.sin(a + 1.2f) * (1 - .25f * (float) Math.sin(k * 9)), -1.25f + .12f * (float) Math.sin(a * .5f));
		}
		float k = (u - .74f) / .26f;
		return new Vector3f(-1.9f + 4.1f * k, mid - .95f + .42f * (float) Math.sin(k * Math.PI) * (1 - k) - .25f * k, -1.25f - .2f * k);
	}

	/** 지금까지 쓴 만큼. */
	public static float written(FinishPlan plan, float t) {
		return smooth((t - 5) / 33f);
	}

	private static void pen(Painter p, Matrix4f m, FinishPlan plan, float t, float h, int mod, boolean fine) {
		float u = written(plan, t), in = smooth(t / 5f), leave = smooth((t - 39) / 6f), scale = .34f * (.4f + .6f * in) * (1 - smooth((t - plan.last) / 4f));
		if (scale <= .01f) {
			return;
		}
		Vector3f tip = new Vector3f(HAND).lerp(sign(u, h), in);
		// 다 쓰면 펜을 뒤로 뺐다가 서명 한가운데를 찌른다
		float stab = smooth((t - plan.last + 3) / 3f);
		tip.lerp(new Vector3f(0, h * .55f, -2.9f), leave).lerp(new Vector3f(0, h * .5f, -.3f), stab);
		Matrix4f pen = new Matrix4f(m).translate(tip).rotateY(.45f * (1 - leave)).rotateX((float) Math.PI * (.62f - .12f * leave)).rotateZ(.35f * (1 - leave) + (float) Math.sin(t * .9f) * .12f * (1 - leave)).scale(scale).translate(0, -PenMesh.TIP[Math.max(0, Math.min(2, mod))], 0);
		PenDrawer.draw(p, pen, mod, 1f, fine);
	}
}
