package com.flipping_balisong.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.flipping_balisong.client.anim.Flip;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.client.render.HandDrawer;
import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.render.ChipHands;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 칼을 든 손. 손가락은 정해진 모양이 아니라 그 순간 잡고 있는 핸들의 자리로 따라간다. */
public final class BalisongHands {
	/** 손 단위 1 = 몇 블록. 칩과 같은 손 크기라 칼도 실물 비율로 보인다. */
	public static final float UNIT = ChipHands.UNIT;
	private static final HandDrawer HANDS = new HandDrawer();

	private BalisongHands() {
	}

	/** 손 좌표계 → 칼날 좌표계(인치). side = 오른손 1, 왼손 -1. 왼손은 칼까지 거울처럼 뒤집힌다. */
	public static Matrix4f knife(Flip.Knife k, float side) {
		return new Matrix4f().translate(0, k.h, 0).mul(new Matrix4f(0, 0, 1, 0, -side, 0, 0, 0, 0, -side, 0, 0, 0, 0, 0, 1)).translate(k.x, k.y, 0).rotateZ((float) Math.toRadians(k.phi)).scale(Flip.INCH);
	}

	public static void draw(Painter painter, Matrix4f view, CardPose pose, Flip.Knife k, int lead, int finish, float glow, boolean slim, boolean showHands) {
		float unit = UNIT * pose.get(CardPose.SCALE), side = lead == 0 ? 1 : -1;
		Matrix4f base = new Matrix4f(view).scale(unit), frame = ChipHands.frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit);
		blade(painter, new Matrix4f(base).mul(frame), k, side, finish, glow, true);
		if (showHands) {
			hand(painter, base, frame, k, lead, slim);
		}
	}

	public static void blade(Painter painter, Matrix4f hand, Flip.Knife k, float side, int finish, float glow, boolean fine) {
		BalisongDrawer.draw(painter, new Matrix4f(hand).mul(knife(k, side)), finish, (float) Math.toRadians(k.a), (float) Math.toRadians(k.b), glow, fine);
	}

	/** 손가락 모양마다의 손끝 자리 (오른손 기준). c = 지금 잡은 점. */
	private static void tip(Vector3f to, int style, int finger, Vector3f c, float w) {
		float[] p = switch (style) {
			case Flip.FIST -> finger == Fingers.THUMB ? new float[] {-0.50f, c.y - 0.46f, c.z - 0.42f} : new float[] {-0.60f + 0.40f * finger, c.y - 0.42f, c.z + 0.12f + 0.03f * finger};
			case Flip.PINCH -> switch (finger) {
				case Fingers.INDEX -> new float[] {c.x - 0.02f, c.y + 0.26f, c.z - 0.06f};
				case Fingers.MIDDLE -> new float[] {c.x + 0.36f, c.y + 0.30f, c.z + 0.06f};
				case Fingers.RING -> new float[] {0.30f, -0.62f, -1.48f};
				case Fingers.PINKY -> new float[] {0.76f, -0.52f, -1.36f};
				default -> new float[] {c.x - 0.04f, c.y - 0.24f, c.z + 0.12f};
			};
			case Flip.INDEX -> switch (finger) {
				case Fingers.INDEX -> new float[] {c.x, c.y - 0.34f, c.z};
				case Fingers.MIDDLE -> new float[] {-0.10f, -0.72f, -1.34f};
				case Fingers.RING -> new float[] {0.28f, -0.92f, -1.08f};
				case Fingers.PINKY -> new float[] {0.68f, -0.86f, -0.90f};
				default -> new float[] {-0.98f, -0.58f, -1.52f};
			};
			default -> switch (finger) {
				case Fingers.THUMB -> new float[] {c.x, c.y - 0.30f, c.z + 0.05f};
				case Fingers.INDEX -> new float[] {-0.70f, 0.10f, -2.30f};
				case Fingers.MIDDLE -> new float[] {-0.18f, 0.02f, -2.40f};
				case Fingers.RING -> new float[] {0.32f, -0.10f, -2.24f};
				default -> new float[] {0.82f, -0.20f, -1.86f};
			};
		};
		to.add(p[0] * w, p[1] * w, p[2] * w);
	}

	private static void hand(Painter painter, Matrix4f base, Matrix4f frame, Flip.Knife k, int hand, boolean slim) {
		Vector3f grip = new Vector3f(-k.gripY, k.h, k.gripX);
		Vector3f[] tips = new Vector3f[5];
		float fist = k.style[Flip.FIST];
		for (int i = 0; i < 5; i++) {
			tips[i] = new Vector3f();
			for (int s = 0; s < Flip.STYLES; s++) {
				if (k.style[s] > 0.001f) {
					tip(tips[i], s, i, grip, k.style[s]);
				}
			}
		}
		fingers(painter, base, frame, tips, hand, slim, fist);
	}

	private static void fingers(Painter painter, Matrix4f base, Matrix4f frame, Vector3f[] tips, int hand, boolean slim, float fist) {
		float side = hand == 0 ? 1 : -1, width = (slim ? 3f : 4f) * 0.40f;
		Vector3f end = frame.transformPosition(new Vector3f(0, -0.15f, 0.15f)), away = frame.transformDirection(new Vector3f(0, 0, 1)), across = frame.transformDirection(new Vector3f(0, 1, 0)), wide = frame.transformDirection(new Vector3f(1, 0, 0));
		HANDS.begin();
		HANDS.forearm(end, away, wide, across, width, hand, slim, false);
		HANDS.forearm(end, away, wide, across, width, hand, slim, true);
		for (int i = 0; i < 5; i++) {
			Vector3f t = tips[i];
			t.x *= side;
			frame.transformPosition(t);
			if (i == Fingers.THUMB) {
				Vector3f root = frame.transformPosition(new Vector3f(-side * 0.62f * width / 1.6f, -0.46f, 0.30f));
				HANDS.finger(root, t, frame.transformDirection(new Vector3f(-side, 0.15f, -0.35f)), 1.10f, 0.98f, 0.250f, i, hand, slim);
			} else {
				Vector3f root = frame.transformPosition(new Vector3f(side * (-0.62f + i * 0.415f) * width / 1.6f, -0.10f, 0.08f));
				boolean pinky = i == Fingers.PINKY;
				HANDS.finger(root, t, frame.transformDirection(new Vector3f(0, 1f - 0.55f * fist, -0.15f - 1.1f * fist)), pinky ? 1.12f : 1.30f, pinky ? 0.92f : 1.12f, pinky ? 0.188f : 0.215f, i, hand, slim);
			}
		}
		HANDS.end(painter, base);
	}
}
