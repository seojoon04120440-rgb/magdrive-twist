package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;

/** 조커 카드: 상아 판 위에 방울 모자를 쓴 가면이 돋아 있다. 가운데가 원점, 높이 약 1.75, 앞 = z-. */
public final class JokerDrawer {
	private static Sculpt card, mask, eyes;

	private JokerDrawer() {
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	/** 방울 달린 모자를 쓴 웃는 가면. 턱이 y=-.42, 모자 끝이 y=.62 쯤. */
	static Sculpt mask() {
		Sculpt s = new Sculpt();
		s.move(0, -.10f, 0).loft(PORCELAIN, 28, 2.1f, r(-.34f, 0, 0), r(-.32f, .07f, .06f), r(-.22f, .17f, .12f), r(-.04f, .235f, .155f), r(.14f, .245f, .16f), r(.26f, .20f, .14f), r(.30f, 0, 0));
		// 코와 광대, 눈썹
		s.reset().move(0, -.09f, -.165f).ball(LACQUER, .045f, .045f, .045f, 12, false);
		for (int k = -1; k <= 1; k += 2) {
			s.reset().move(k * .135f, -.17f, -.115f).ball(VELVET, .042f, .036f, .02f, 10, false);
			s.reset().tube(PATENT, 6, .013f, .006f, false, new float[] {k * .055f, .085f, -.158f}, new float[] {k * .11f, .125f, -.150f}, new float[] {k * .185f, .085f, -.115f});
			// 눈 아래로 흐르는 마름모
			s.reset().move(k * .105f, -.035f, -.150f).turn(0, k * -14, 0).plate(k < 0 ? VELVET : PATENT, suit(1), .055f, .008f);
		}
		// 귀까지 찢어진 웃음
		s.reset().tube(VELVET, 7, .012f, .012f, false, new float[] {-.175f, -.175f, -.105f}, new float[] {-.10f, -.265f, -.135f}, new float[] {0, -.295f, -.135f}, new float[] {.10f, -.265f, -.135f}, new float[] {.175f, -.175f, -.105f});
		// 세 갈래 모자와 방울
		s.reset().loft(GOLD, 28, 2f, r(.115f, .225f, .145f), r(.125f, .262f, .185f), r(.185f, .262f, .185f), r(.195f, .23f, .15f));
		float[][][] horns = {{{-.13f, .18f, 0}, {-.30f, .40f, -.01f}, {-.50f, .42f, -.03f}, {-.60f, .24f, -.05f}}, {{0, .18f, 0}, {.02f, .44f, 0}, {-.02f, .62f, -.05f}, {.06f, .72f, -.10f}}, {{.13f, .18f, 0}, {.30f, .40f, -.01f}, {.50f, .42f, -.03f}, {.60f, .24f, -.05f}}};
		int[] cloth = {VELVET, PATENT, VELVET};
		for (int i = 0; i < 3; i++) {
			s.reset().tube(cloth[i], 14, .135f, .035f, false, horns[i]);
			float[] tip = horns[i][3];
			s.reset().move(tip[0], tip[1] - .02f, tip[2]).ball(GOLD, .055f, .055f, .055f, 14, false).reset().move(tip[0], tip[1] - .02f, tip[2]).loft(BRASS, 14, 2f, r(-.006f, .058f, .058f), r(.006f, .058f, .058f));
		}
		// 톱니 옷깃
		for (int i = 0; i < 9; i++) {
			float a = (i - 4) * 21;
			s.reset().move(0, -.40f, .02f).turn(0, a, 0).turn(-38, 0, 0).tube(i % 2 == 0 ? VELVET : PATENT, 7, .055f, .012f, false, new float[] {0, 0, -.06f}, new float[] {0, -.03f, -.16f}, new float[] {0, -.10f, -.26f});
		}
		return s.done();
	}

	private static void build() {
		card = new Sculpt();
		card.box(IVORY, .625f, .875f, .018f, .017f);
		for (int k = -1; k <= 1; k += 2) {
			card.reset().move(k * .575f, 0, -.018f).box(GOLD, .012f, .80f, .008f, .005f).reset().move(0, k * .825f, -.018f).box(GOLD, .55f, .012f, .008f, .005f);
			card.reset().move(k * .47f, k * .69f, -.024f).turn(0, 0, k > 0 ? 0 : 180).plate(VELVET, suit(2), .10f, .010f);
			card.reset().move(-k * .47f, k * .69f, -.024f).turn(0, 0, k > 0 ? 0 : 180).plate(PATENT, suit(0), .10f, .010f);
		}
		card.reset().move(0, 0, .020f).box(VELVET, .59f, .84f, .004f, .003f);
		card.reset().move(0, 0, .026f).turn(0, 180, 0).plate(GOLD, suit(0), .42f, .010f);
		card.done();
		mask = mask();
		eyes = new Sculpt();
		for (int k = -1; k <= 1; k += 2) {
			eyes.reset().tube(NEON_RED, 6, .014f, .010f, true, new float[] {k * .045f, .015f, -.158f}, new float[] {k * .10f, .045f, -.158f}, new float[] {k * .165f, .035f, -.128f});
		}
		eyes.done();
	}

	public static void card(Painter p, Matrix4f m, float power, boolean fine) {
		if (card == null) {
			build();
		}
		card.draw(p, m, fine, 0xFFFFFF, 0, 0);
		Matrix4f face = new Matrix4f(m).translate(0, -.04f, -.12f).scale(.84f);
		mask.draw(p, face, fine, 0xFFFFFF, 0, 0);
		eyes.draw(p, face, fine, 0xFFFFFF, 0xFFFFFF, power);
	}

	/** 가면만. */
	public static void face(Painter p, Matrix4f m, float power, boolean fine) {
		if (card == null) {
			build();
		}
		mask.draw(p, m, fine, 0xFFFFFF, 0, 0);
		eyes.draw(p, m, fine, 0xFFFFFF, 0xFFFFFF, power);
	}
}
