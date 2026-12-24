package com.trick_casino.client.render;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_chip.client.render.ChipDrawer;
import com.trick_pen.client.render.PenDrawer;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 진열대 위의 무기. 원점 = 블록 바닥 가운데, 단위 = 블록. 사람 없이 저 혼자 묘기를 부린다. */
public final class StandDrawer {
	private static final CardMesh CARDS = new CardMesh();
	private static final float TAU = (float) Math.PI * 2, PI = (float) Math.PI, MID = 1.62f;

	private StandDrawer() {
	}

	private static float smooth(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	/** 주기 안에서 a~b 동안 0 → 1, c~d 동안 1 → 0. */
	private static float gate(float t, float a, float b, float c, float d) {
		return smooth((t - a) / (b - a)) * (1 - smooth((t - c) / (d - c)));
	}

	/** @param weapon 무기 번호 1~6 (Weapon 순서), t = 틱 */
	public static void draw(Painter p, Matrix4f m, int weapon, int skin, float t, boolean fine) {
		float bob = .03f * (float) Math.sin(t * .06f);
		switch (weapon) {
			case 1 -> {
				// 맞추고 → 흩어졌다가 → 다시 섞인다
				float c = t % 320, burst = gate(c, 214, 236, 262, 284), solve = c < 210 ? smooth(c / 205f) : c < 250 ? 1 : 0;
				CubeLook look = new CubeLook().progress(SolveScript.LENGTH * solve);
				look.explode = burst * 1.15f;
				look.glow = .25f + .75f * burst;
				look.highDetail = fine;
				CubeDrawer.draw(p, new Matrix4f(m).translate(0, MID + bob, 0).rotateX(.42f).rotateY(t * .022f + burst * 2).scale(.165f * (1 - .25f * burst)), look);
			}
			case 2 -> {
				// 나선 → 부채 → 나선
				float c = t % 260, fan = gate(c, 110, 140, 215, 245);
				CARDS.reset();
				for (int i = 0; i < 40; i++) {
					float u = i / 39f, a = u * TAU * 2.2f + t * .045f, y = (u - .5f) * .95f;
					Matrix4f helix = new Matrix4f().translate((float) Math.cos(a) * .36f, MID + bob + y, (float) Math.sin(a) * .36f).rotateY(-a - PI / 2).rotateX(.35f).scale(.155f);
					float spread = (u - .5f) * 5.0f;
					Matrix4f open = new Matrix4f().rotateY(t * .02f).translate(0, MID - .12f + bob, 0).rotateZ(-spread).translate(0, .30f, (u - .5f) * .03f).scale(.185f);
					float k = smooth(fan * 1.6f - u * .6f);
					CARDS.card(k <= 0 ? helix : k >= 1 ? open : mix(helix, open, k), i, skin, 0, false, 1f);
				}
				DeckDrawer.flush(p, m, CARDS, skin, false, .25f + .25f * fan);
			}
			case 3 -> {
				// 두 더미 사이를 줄지어 뛰는 칩
				for (int side = -1; side <= 1; side += 2) {
					for (int i = 0; i < 5; i++) {
						ChipDrawer.draw(p, new Matrix4f(m).translate(side * .24f, 1.085f + i * .046f, 0).rotateX(PI / 2).rotateZ(i * 1.3f + side).scale(.20f), (skin + i) % 6, fine, .15f);
					}
				}
				for (int i = 0; i < 6; i++) {
					float u = (t * .017f + i / 6f) % 1f, a = u * TAU;
					ChipDrawer.draw(p, new Matrix4f(m).rotateY(t * .012f).translate((float) Math.sin(a) * .34f, MID + .14f - (float) Math.cos(a) * .40f, 0).rotateY(.5f + a).rotateX(a * 2).scale(.185f), (skin + i) % 6, fine, .35f);
				}
			}
			case 4 -> {
				// 줄 끝에서 그네를 타다가 한 바퀴 크게 돈다
				float c = t % 240, loop = c > 150 ? smooth((c - 150) / 60f) * TAU * 2 : 0, a = .75f * (float) Math.sin(t * .11f) * (1 - gate(c, 140, 155, 205, 225)) + loop;
				Vector3f pin = new Vector3f(0, 2.02f, 0), at = new Vector3f((float) Math.sin(a) * .44f, 2.02f - (float) Math.cos(a) * .44f, 0);
				Matrix4f turn = new Matrix4f(m).rotateY(t * .01f);
				List<Vector3f> line = new ArrayList<>(List.of(pin, new Vector3f(pin).lerp(at, .5f), at));
				YoyoDrawer.string(p, turn, line, .009f, skin, fine, .6f);
				YoyoDrawer.Look look = new YoyoDrawer.Look();
				look.finish = skin;
				look.angle = t * 1.4f;
				look.rpm = .9f;
				look.glow = .5f;
				look.fine = fine;
				YoyoDrawer.draw(p, turn.translate(at).scale(.20f), look);
			}
			case 5 -> {
				// 접었다 펴며 돌고, 가끔 크게 뒤집힌다
				float c = t % 180, flip = smooth((c - 110) / 34f) * TAU * 2, roll = t * .16f, open = .5f + .5f * (float) Math.cos(roll), other = .5f + .5f * (float) Math.cos(roll + PI * .8f), still = gate(c, 104, 112, 150, 164);
				BalisongDrawer.draw(p, new Matrix4f(m).translate(0, MID + .02f + bob + .10f * gate(c, 108, 126, 128, 146), 0).rotateY(t * .03f).rotateZ(.35f + flip).translate(0, -.02f, 0).scale(.125f), skin, PI * open * (1 - still), PI * other * (1 - still) * .92f, .7f, fine);
			}
			case 6 -> {
				// 손가락 사이를 도는 것처럼 축이 흔들리며 돈다
				float a = t * .30f, slow = .5f + .5f * (float) Math.sin(t * .02f);
				PenDrawer.draw(p, new Matrix4f(m).translate(.05f * (float) Math.cos(a), MID + bob + .05f * (float) Math.sin(a), 0).rotateY(t * .02f).rotateX(.45f * (float) Math.sin(a * .5f) * slow).rotateZ(-a).scale(.115f), skin, .9f, fine);
			}
			default -> {
			}
		}
	}

	private static Matrix4f mix(Matrix4f a, Matrix4f b, float k) {
		Vector3f p = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), k);
		var q = a.getUnnormalizedRotation(new org.joml.Quaternionf()).normalize().slerp(b.getUnnormalizedRotation(new org.joml.Quaternionf()).normalize(), k);
		return new Matrix4f().translate(p).rotate(q).scale(a.getScale(new Vector3f()).x * (1 - k) + b.getScale(new Vector3f()).x * k);
	}
}
