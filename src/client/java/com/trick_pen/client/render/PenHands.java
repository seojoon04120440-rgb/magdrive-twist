package com.trick_pen.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.magdrive_twist.client.render.Fingers;
import com.magdrive_twist.client.render.HandDrawer;
import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.render.ChipHands;
import com.trick_pen.client.anim.Spin;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 펜을 돌리는 손. 손끝은 펜이 지금 걸쳐 있는 자리를 따라가고, 펜이 스쳐 지나가는 손가락은 튕기듯 비켜 준다. */
public final class PenHands {
	public static final float UNIT = ChipHands.UNIT;
	/** 작은 화면에서도 읽히도록 굵기만 조금 키운다. 길이는 실물 비율 그대로다. */
	private static final float THICK = 1.2f;
	private static final HandDrawer HANDS = new HandDrawer();

	private PenHands() {
	}

	/** 손 좌표계 → 펜 좌표계(인치). side = 오른손 1, 왼손 -1. 왼손은 펜까지 거울처럼 뒤집힌다. */
	public static Matrix4f pen(Spin.Pen p, float side) {
		return new Matrix4f().translate(0, p.h, 0).mul(new Matrix4f(0, 0, 1, 0, -side, 0, 0, 0, 0, -side, 0, 0, 0, 0, 0, 1)).translate(p.x, p.y, 0).rotateZ((float) Math.toRadians(p.phi)).rotateX((float) Math.toRadians(p.elev)).translate(-Spin.offset(p), 0, 0).rotateY((float) Math.toRadians(p.roll)).scale(Spin.INCH * THICK, Spin.INCH, Spin.INCH * THICK).translate(0, -p.along, 0);
	}

	public static void draw(Painter painter, Matrix4f view, CardPose pose, Spin.Pen p, int lead, int mod, float glow, boolean slim, boolean showHands) {
		float unit = UNIT * pose.get(CardPose.SCALE), side = lead == 0 ? 1 : -1;
		Matrix4f base = new Matrix4f(view).scale(unit), frame = ChipHands.frame(pose, lead == 0 ? CardPose.RX : CardPose.LX, unit);
		pen(painter, new Matrix4f(base).mul(frame), p, side, mod, glow, true);
		if (showHands) {
			hand(painter, base, frame, p, lead, slim);
		}
	}

	public static void pen(Painter painter, Matrix4f hand, Spin.Pen p, float side, int mod, float glow, boolean fine) {
		PenDrawer.draw(painter, new Matrix4f(hand).mul(pen(p, side)), mod, glow, fine);
	}

	/** 손가락 모양마다의 손끝 자리 (오른손 기준). c = 지금 펜이 걸친 점. */
	private static float[] tip(int style, int finger, Vector3f c) {
		return switch (style) {
			case Spin.HOLD -> switch (finger) {
				case Fingers.INDEX -> new float[] {c.x - 0.02f, c.y + 0.22f, c.z - 0.18f};
				case Fingers.MIDDLE -> new float[] {c.x + 0.30f, c.y + 0.20f, c.z - 0.02f};
				case Fingers.RING -> new float[] {0.30f, -0.56f, -1.58f};
				case Fingers.PINKY -> new float[] {0.74f, -0.48f, -1.42f};
				default -> new float[] {c.x - 0.06f, c.y - 0.22f, c.z + 0.14f};
			};
			case Spin.THUMB -> switch (finger) {
				// 엄지가 축이 되고 나머지는 펜이 지나갈 길을 비켜 살짝 굽힌다
				case Fingers.THUMB -> new float[] {c.x, c.y + 0.04f, c.z - 0.16f};
				case Fingers.INDEX -> new float[] {-0.42f, -0.22f, -2.10f};
				case Fingers.MIDDLE -> new float[] {-0.02f, -0.44f, -1.98f};
				case Fingers.RING -> new float[] {0.36f, -0.52f, -1.80f};
				default -> new float[] {0.78f, -0.46f, -1.54f};
			};
			case Spin.SLOT12 -> switch (finger) {
				case Fingers.INDEX -> new float[] {c.x - 0.16f, c.y - 0.12f, c.z - 0.34f};
				case Fingers.MIDDLE -> new float[] {c.x + 0.20f, c.y + 0.22f, c.z - 0.42f};
				case Fingers.RING -> new float[] {0.32f, -0.34f, -2.02f};
				case Fingers.PINKY -> new float[] {0.80f, -0.38f, -1.66f};
				default -> new float[] {-1.02f, -0.44f, -1.36f};
			};
			case Spin.SLOT23 -> switch (finger) {
				case Fingers.INDEX -> new float[] {-0.66f, 0.02f, -2.24f};
				case Fingers.MIDDLE -> new float[] {c.x - 0.18f, c.y - 0.12f, c.z - 0.34f};
				case Fingers.RING -> new float[] {c.x + 0.24f, c.y + 0.22f, c.z - 0.28f};
				case Fingers.PINKY -> new float[] {0.82f, -0.34f, -1.70f};
				default -> new float[] {-1.10f, -0.40f, -1.30f};
			};
			case Spin.FIST -> finger == Fingers.THUMB ? new float[] {-0.52f, c.y - 0.42f, c.z - 0.42f} : new float[] {-0.60f + 0.40f * finger, c.y - 0.36f, c.z + 0.10f + 0.03f * finger};
			default -> switch (finger) {
				case Fingers.INDEX -> new float[] {-0.92f, 0.04f, -2.42f};
				case Fingers.MIDDLE -> new float[] {-0.24f, 0.10f, -2.56f};
				case Fingers.RING -> new float[] {0.44f, 0.04f, -2.40f};
				case Fingers.PINKY -> new float[] {1.06f, -0.08f, -1.98f};
				default -> new float[] {-1.56f, -0.24f, -1.42f};
			};
		};
	}

	private static void hand(Painter painter, Matrix4f base, Matrix4f frame, Spin.Pen p, int hand, boolean slim) {
		float side = hand == 0 ? 1 : -1, width = (slim ? 3f : 4f) * 0.40f, fist = p.style[Spin.FIST];
		Vector3f contact = new Vector3f(-p.y, p.h, p.x);
		Vector3f end = frame.transformPosition(new Vector3f(0, -0.15f, 0.15f)), away = frame.transformDirection(new Vector3f(0, 0, 1)), across = frame.transformDirection(new Vector3f(0, 1, 0)), wide = frame.transformDirection(new Vector3f(1, 0, 0));
		HANDS.begin();
		HANDS.forearm(end, away, wide, across, width, hand, slim, false);
		HANDS.forearm(end, away, wide, across, width, hand, slim, true);
		double turn = Math.toRadians(p.phi);
		for (int i = 0; i < 5; i++) {
			Vector3f t = new Vector3f();
			for (int s = 0; s < Spin.STYLES; s++) {
				if (p.style[s] > 0.001f) {
					float[] at = tip(s, i, contact);
					t.add(at[0] * p.style[s], at[1] * p.style[s], at[2] * p.style[s]);
				}
			}
			// 펜이 도는 박자에 맞춰 쉬는 손가락이 물결친다
			float free = p.style[Spin.THUMB] * (i == Fingers.THUMB ? 0.35f : 1f) + (p.style[Spin.SLOT12] + p.style[Spin.SLOT23]) * 0.55f;
			t.y += 0.15f * free * (float) Math.sin(turn - i * 0.9);
			t.z += 0.08f * free * (float) Math.cos(turn - i * 0.9);
			t.x *= side;
			frame.transformPosition(t);
			if (i == Fingers.THUMB) {
				HANDS.finger(frame.transformPosition(new Vector3f(-side * 0.62f * width / 1.6f, -0.46f, 0.30f)), t, frame.transformDirection(new Vector3f(-side, 0.15f, -0.35f)), 1.10f, 0.98f, 0.250f, i, hand, slim);
			} else {
				boolean pinky = i == Fingers.PINKY;
				HANDS.finger(frame.transformPosition(new Vector3f(side * (-0.62f + i * 0.415f) * width / 1.6f, -0.10f, 0.08f)), t, frame.transformDirection(new Vector3f(0, 1f - 0.55f * fist, -0.15f - 1.1f * fist)), pinky ? 1.12f : 1.30f, pinky ? 0.92f : 1.12f, pinky ? 0.188f : 0.215f, i, hand, slim);
			}
		}
		HANDS.end(painter, base);
	}
}
