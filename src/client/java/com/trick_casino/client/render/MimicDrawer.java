package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.smooth;
import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 잭팟 미믹: 슬롯머신이 놋쇠 다리 넷으로 일어서고, 단추 아래가 이빨 달린 입으로 벌어진다. */
public final class MimicDrawer {
	private static Sculpt body, reel, lever, jaw, teeth, thigh, shin, tongue;

	private MimicDrawer() {
	}

	/** 릴 셋과 손잡이. reels = 앞에 보이는 그림 번호 (소수면 넘어가는 중) */
	public static void reels(Painter painter, Matrix4f m, float[] reels, float pull, boolean fine) {
		if (reel == null) {
			reel = Decor.reel();
			lever = Decor.lever();
		}
		for (int i = 0; i < 3; i++) {
			reel.draw(painter, new Matrix4f(m).translate(.24f - i * .24f, 1.36f, .06f).rotateX((float) Math.toRadians(-reels[i] * 60)), fine, 0xFFFFFF, 0, 0);
		}
		lever.draw(painter, new Matrix4f(m).translate(-.46f, 1.22f, .10f).rotateZ((float) Math.PI).scale(1, -1, -1).rotateX((float) Math.toRadians(-12 + 78 * pull)), fine, 0xFFFFFF, 0, 0);
	}

	private static void build() {
		body = new Sculpt();
		Decor.slot(body);
		body.done();
		// 아래턱: 금 쟁반에 이빨
		jaw = new Sculpt().move(0, 0, -.20f).box(BRASS, .40f, .05f, .24f, .03f).reset().move(0, .055f, -.20f).box(VELVET, .34f, .012f, .19f, .008f).done();
		teeth = new Sculpt();
		for (int i = 0; i < 7; i++) {
			teeth.reset().move(-.33f + i * .11f, 0, 0).loft(IVORY, 8, 2f, new float[] {0, .050f, .032f}, new float[] {.07f, .036f, .024f}, new float[] {.14f, 0, 0});
		}
		teeth.done();
		thigh = new Sculpt().loft(BRASS, 12, 2f, new float[] {-.46f, .040f, .040f}, new float[] {-.22f, .058f, .058f}, new float[] {0, .070f, .070f}, new float[] {.05f, .04f, .04f}, new float[] {.06f, 0, 0}).loft(LACQUER, 12, 2f, new float[] {-.28f, .058f, .058f}, new float[] {-.27f, .072f, .072f}, new float[] {-.20f, .072f, .072f}, new float[] {-.19f, .058f, .058f}).done();
		shin = new Sculpt().ball(BRASS, .066f, .066f, .066f, 12, false).loft(BRASS, 12, 2f, new float[] {-.62f, 0, 0}, new float[] {-.60f, .022f, .022f}, new float[] {-.35f, .034f, .034f}, new float[] {0, .046f, .046f}).done();
		tongue = new Sculpt().tube(VELVET, 10, .10f, .05f, false, new float[] {0, 0, .05f}, new float[] {0, .05f, -.20f}, new float[] {0, -.02f, -.42f}, new float[] {0, -.16f, -.54f}).done();
	}

	/** @param step 지금 쓰는 릴 (3 = 다 썼다) */
	public static void draw(Painter painter, Matrix4f m, int action, float time, float walk, float pace, float age, int[] stop, int step, boolean ground, boolean fine) {
		if (body == null) {
			build();
		}
		float up = .52f, lean = 4 * pace, roll = 5 * (float) Math.sin(walk) * pace, open = .18f + .08f * (float) Math.sin(age * .12f), pull = 0, spread = 1f, twist = 0;
		float[] reels = {stop[0], stop[1], stop[2]};
		switch (action) {
			case 1 -> { // 깨어남: 들썩이다 벌떡 일어선다
				up = .52f * smooth((time - 12) / 8f);
				open = smooth((time - 16) / 6f) * (time < 30 ? 1.1f : .4f);
				roll = time < 14 ? 7 * (float) Math.sin(time * 1.7f) * smooth(time / 6f) : 0;
				lean = -14 * smooth((time - 16) / 5f) * smooth((34 - time) / 5f);
			}
			case 2 -> { // 릴 돌리기
				pull = time < 7 ? time / 7f : Math.max(0, 1 - (time - 7) / 8f);
				for (int i = 0; i < 3; i++) {
					float end = 16 + i * 7;
					reels[i] = stop[i] + Math.max(0, end - time) * .55f;
				}
				roll = 2.5f * (float) Math.sin(time * 2.1f);
			}
			case 3 -> { // 동전 뱉기
				open = .9f + .25f * (float) Math.sin(time * 1.6f);
				lean = -8 + 5 * (float) Math.sin(time * 1.6f);
			}
			case 4 -> {
				lean = -18 * smooth(time / 8f) * smooth((38 - time) / 8f);
				open = .6f;
				up += .08f * smooth(time / 8f);
			}
			case 5 -> { // 뛰어 덮치기
				float crouch = smooth(time / 6f) * smooth((10 - time) / 3f);
				up -= .32f * crouch;
				lean = ground ? 0 : 16;
				open = ground ? .3f : 1.1f;
				spread = ground ? 1f : 1.25f;
				if (time > 29) {
					up -= .30f * smooth((time - 29) / 2f) * smooth((40 - time) / 8f);
				}
			}
			case 6 -> {
				open = 1.1f * smooth(time / 8f) * smooth((26 - time) / 6f);
				lean = 10 * smooth(time / 8f);
			}
			case 7 -> { // 물어뜯기 돌진
				lean = time < 21 ? -12 * smooth(time / 10f) : 26 * smooth((34 - time) / 8f);
				open = 1.2f * smooth(time / 12f) * smooth((34 - time) / 6f);
			}
			case 8 -> { // 해골: 부들부들 떨다 터진다
				if (time < 34) {
					roll = 9 * smooth(time / 20f) * (float) Math.sin(time * 3.1f);
					up += .10f * smooth(time / 30f);
					open = .5f + .5f * (float) Math.abs(Math.sin(time * 1.3f));
				} else {
					up = .52f - .44f * smooth((time - 34) / 5f) * smooth((70 - time) / 8f);
					roll = 12 * smooth((time - 34) / 5f) * smooth((70 - time) / 8f);
					open = .7f;
				}
			}
			case 9 -> { // 지침: 주저앉아 혀를 내민다
				float down = smooth(time / 8f) * smooth((56 - time) / 8f);
				up -= .42f * down;
				lean = 9 * down + 3 * (float) Math.sin(time * .5f) * down;
				open = .75f * down + .18f;
			}
			default -> {
			}
		}
		up += .03f * Math.abs((float) Math.sin(walk)) * pace;
		Matrix4f b = new Matrix4f(m).translate(0, up, 0).rotateY((float) Math.toRadians(twist)).rotateX((float) Math.toRadians(-lean)).rotateZ((float) Math.toRadians(roll));
		body.draw(painter, b, fine, 0xFFFFFF, 0, 0);
		reels(painter, b, reels, pull, fine);
		// 입: 쟁반 자리에서 아래로 벌어진다
		Matrix4f hinge = new Matrix4f(b).translate(0, .20f, -.24f).rotateX((float) Math.toRadians(-8 - 36 * open));
		jaw.draw(painter, hinge, fine, 0xFFFFFF, 0, 0);
		teeth.draw(painter, new Matrix4f(hinge).translate(0, .04f, -.40f), fine, 0xFFFFFF, 0, 0);
		teeth.draw(painter, new Matrix4f(b).translate(0, .27f + .02f * open, -.40f).rotateX((float) Math.PI), fine, 0xFFFFFF, 0, 0);
		if (open > .45f) {
			tongue.draw(painter, new Matrix4f(hinge).translate(0, .09f, .02f).rotateX(.25f * (float) Math.sin(age * .3f)).scale(1, 1, Math.min(1.1f, open)), fine, 0xFFFFFF, 0, 0);
		}
		Matrix4f back = new Matrix4f(m).invert().mul(b);
		for (int i = 0; i < 4; i++) {
			float sx = i % 2 == 0 ? 1 : -1, sz = i < 2 ? -1 : 1, phase = walk * 1.4f + (i == 0 || i == 3 ? 0 : (float) Math.PI);
			Vector3f hip = back.transformPosition(new Vector3f(sx * .38f, .12f, sz * .26f));
			Vector3f foot = new Vector3f(sx * .66f * spread, .02f + (ground ? .20f * Math.max(0, (float) Math.cos(phase)) * pace : -.15f), sz * .52f * spread - .24f * (float) Math.sin(phase) * pace);
			Matrix4f[] leg = limb(hip, foot, new Vector3f(sx * .8f, 1.6f, sz * .5f), .46f, .60f);
			thigh.draw(painter, new Matrix4f(m).mul(leg[0]), fine, 0xFFFFFF, 0, 0);
			shin.draw(painter, new Matrix4f(m).mul(leg[1]), fine, 0xFFFFFF, 0, 0);
		}
	}
}
