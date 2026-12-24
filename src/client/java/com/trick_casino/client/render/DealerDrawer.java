package com.trick_casino.client.render;

import static com.trick_casino.client.render.Figure.*;
import static com.trick_casino.client.render.Sculpt.*;
import static com.trick_casino.client.render.SoldierDrawer.rad;

import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.flipping_balisong.client.render.BalisongDrawer;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.Painter;
import com.trick_casino.boss.DealerMove;
import com.trick_chip.client.render.ChipDrawer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 보스 딜러. 줄무늬 조끼와 꼬리 긴 옷, 도자기 가면, 초록 챙. 키 2.6 블록. */
public final class DealerDrawer {
	private static final float HIP = 1.26f, CHEST = 2.00f, THIGH = .62f, SHIN = .57f, ARM = .43f, FORE = .40f;
	/** 손에 든 것. */
	public static final int DECK = 0, CHIPS = 1, KNIFE = 2, CUBE = 3, EMPTY = 4;
	private static final CardMesh CARDS = new CardMesh();
	private static final float[] REST = rest();
	private static final Key[][] MOVES = moves();
	private static Sculpt torso, head, bare, cracks, upper, lower, palm, open, fist, thigh, shin, shoe, tail;

	private DealerDrawer() {
	}

	private static float[] rest() {
		float[] p = new float[SIZE];
		p[RX] = .34f;
		p[RY] = -.36f;
		p[RZ] = -.42f;
		p[LX] = -.24f;
		p[LY] = -.44f;
		p[LZ] = .30f;
		p[RG] = .75f;
		p[LG] = .6f;
		p[FRX] = .13f;
		p[FLX] = -.13f;
		p[FRZ] = -.08f;
		p[FLZ] = .10f;
		p[TILT] = 4;
		return p;
	}

	private static Key[][] moves() {
		Key[][] m = new Key[DealerMove.values().length][];
		m[DealerMove.BOW.ordinal()] = new Key[] {new Key(0, of(REST, NOD, -20f), false), new Key(16, of(REST, RX, .82f, RY, .16f, RZ, -.16f, RG, 0f, LX, -.82f, LY, .16f, LZ, -.16f, LG, 0f, NOD, 12f, LEAN, -6f), false), new Key(30, of(REST, LEAN, 48f, RX, -.04f, RY, -.38f, RZ, -.34f, RG, .1f, LX, -.70f, LY, .20f, LZ, .30f, LG, 0f, FLZ, .42f, FRZ, -.14f, Y, -.10f, NOD, -10f), false),
				new Key(46, of(REST, LEAN, 50f, RX, -.04f, RY, -.38f, RZ, -.34f, RG, .1f, LX, -.70f, LY, .22f, LZ, .32f, LG, 0f, FLZ, .42f, FRZ, -.14f, Y, -.10f, NOD, -10f), false), new Key(60, of(REST, LEAN, -4f, TILT, 16f, NOD, 6f), false), new Key(70, REST, false)};
		m[DealerMove.FAN.ordinal()] = new Key[] {new Key(0, REST, false), new Key(12, of(REST, TWIST, 56f, LEAN, 6f, RX, -.42f, RY, .06f, RZ, -.40f, LX, -.56f, LY, -.20f, LZ, .22f, FRZ, -.30f, FLZ, .26f, Y, -.05f, YAW, 10f), false), new Key(20, of(REST, TWIST, 62f, LEAN, 8f, RX, -.46f, RY, .08f, RZ, -.36f, LX, -.58f, LY, -.20f, LZ, .24f, FRZ, -.32f, FLZ, .28f, Y, -.07f, YAW, 12f), false),
				new Key(24, of(REST, TWIST, -44f, LEAN, 10f, RX, .80f, RY, .04f, RZ, -.20f, RG, 0f, LX, -.40f, LY, -.40f, LZ, .10f, FRZ, -.36f, FLZ, .34f, Y, -.10f, TILT, -8f), true), new Key(32, of(REST, TWIST, -40f, LEAN, 8f, RX, .80f, RY, .00f, RZ, -.16f, RG, 0f, LX, -.40f, LY, -.42f, LZ, .10f, FRZ, -.34f, FLZ, .32f, Y, -.08f, TILT, -8f), false), new Key(44, REST, false)};
		m[DealerMove.RAIN.ordinal()] = new Key[] {new Key(0, REST, false), new Key(14, of(REST, LEAN, -14f, RX, .40f, RY, .74f, RZ, -.10f, RG, 0f, LX, -.40f, LY, .74f, LZ, -.10f, LG, 0f, NOD, 18f, Y, .04f), false), new Key(24, of(REST, LEAN, -18f, RX, .46f, RY, .76f, RZ, -.02f, RG, 0f, LX, -.46f, LY, .76f, LZ, -.02f, LG, 0f, NOD, 22f, Y, .08f), false),
				new Key(28, of(REST, LEAN, 18f, RX, .44f, RY, -.50f, RZ, -.50f, RG, 1f, LX, -.44f, LY, -.50f, LZ, -.50f, LG, 1f, NOD, -8f, Y, -.10f, FRZ, -.20f, FLZ, .16f), true), new Key(48, of(REST, LEAN, 16f, RX, .44f, RY, -.52f, RZ, -.46f, RG, 1f, LX, -.44f, LY, -.52f, LZ, -.46f, LG, 1f, NOD, -6f, Y, -.09f, FRZ, -.20f, FLZ, .16f), false), new Key(62, REST, false)};
		m[DealerMove.VANISH.ordinal()] = new Key[] {new Key(0, REST, false), new Key(7, of(REST, TWIST, 100f, LEAN, 14f, RX, -.30f, RY, -.06f, RZ, -.40f, LX, .20f, LY, -.10f, LZ, -.42f, Y, -.12f), false), new Key(14, of(REST, TWIST, -30f, RX, .70f, RY, .10f, RZ, -.20f, RG, 0f, LX, -.70f, LY, .10f, LZ, -.20f, LG, 0f), true), new Key(22, REST, false)};
		m[DealerMove.DROP.ordinal()] = new Key[] {new Key(0, REST, false), new Key(12, of(REST, LEAN, -10f, RX, .20f, RY, .78f, RZ, -.12f, RG, 0f, LX, -.36f, LY, -.42f, LZ, -.06f, NOD, 20f), false), new Key(29, of(REST, LEAN, -14f, RX, .22f, RY, .80f, RZ, -.06f, RG, 0f, LX, -.36f, LY, -.42f, LZ, -.04f, NOD, 24f, Y, .05f), false),
				new Key(33, of(REST, LEAN, 24f, RX, .24f, RY, -.40f, RZ, -.66f, RG, 0f, LX, -.60f, LY, -.10f, LZ, .24f, NOD, -10f, Y, -.12f, FRZ, -.28f, FLZ, .28f), true), new Key(48, of(REST, LEAN, 22f, RX, .24f, RY, -.42f, RZ, -.62f, RG, 0f, LX, -.60f, LY, -.12f, LZ, .22f, NOD, -8f, Y, -.10f, FRZ, -.28f, FLZ, .28f), false), new Key(62, REST, false)};
		m[DealerMove.ROLL.ordinal()] = new Key[] {new Key(0, REST, false), new Key(12, of(REST, TWIST, -48f, LEAN, 16f, RX, .52f, RY, -.50f, RZ, .42f, RG, .6f, LX, -.34f, LY, -.20f, LZ, -.46f, LG, .1f, FRZ, .24f, FLZ, -.30f, Y, -.18f), false), new Key(23, of(REST, TWIST, -54f, LEAN, 18f, RX, .54f, RY, -.46f, RZ, .50f, RG, .6f, LX, -.34f, LY, -.18f, LZ, -.48f, LG, .1f, FRZ, .26f, FLZ, -.32f, Y, -.20f), false),
				new Key(27, of(REST, TWIST, 40f, LEAN, 34f, RX, .16f, RY, -.36f, RZ, -.70f, RG, 0f, LX, -.62f, LY, .00f, LZ, .24f, LG, .1f, FRZ, .38f, FLZ, -.42f, Y, -.24f, Z, -.14f), true), new Key(42, of(REST, TWIST, 36f, LEAN, 30f, RX, .16f, RY, -.34f, RZ, -.68f, RG, 0f, LX, -.60f, LY, -.04f, LZ, .22f, LG, .1f, FRZ, .36f, FLZ, -.40f, Y, -.22f, Z, -.12f), false), new Key(58, REST, false)};
		m[DealerMove.CALL.ordinal()] = new Key[] {new Key(0, REST, false), new Key(12, of(REST, LEAN, -4f, RX, .34f, RY, .42f, RZ, -.34f, RG, .7f, LX, -.36f, LY, -.42f, LZ, -.04f, TILT, 14f), false), new Key(20, of(REST, LEAN, -6f, RX, .34f, RY, .46f, RZ, -.32f, RG, .7f, LX, -.36f, LY, -.42f, LZ, -.04f, TILT, 16f), false), new Key(23, of(REST, LEAN, 4f, RX, .40f, RY, .38f, RZ, -.40f, RG, 1f, LX, -.36f, LY, -.42f, LZ, -.04f, TILT, 12f, NOD, -8f), true), new Key(34, of(REST, RX, .40f, RY, .36f, RZ, -.40f, RG, 1f, LX, -.36f, LY, -.42f, LZ, -.04f, TILT, 12f), false), new Key(46, REST, false)};
		m[DealerMove.DASH.ordinal()] = new Key[] {new Key(0, REST, false), new Key(11, of(REST, TWIST, 60f, LEAN, 26f, RX, -.40f, RY, -.24f, RZ, -.24f, RG, 1f, LX, -.40f, LY, -.10f, LZ, .36f, FRZ, -.42f, FLZ, .44f, Y, -.26f), false), new Key(15, of(REST, TWIST, 66f, LEAN, 28f, RX, -.42f, RY, -.22f, RZ, -.20f, RG, 1f, LX, -.40f, LY, -.10f, LZ, .38f, FRZ, -.44f, FLZ, .46f, Y, -.28f), false),
				new Key(19, of(REST, TWIST, -56f, LEAN, 32f, RX, .74f, RY, .08f, RZ, -.24f, RG, 1f, LX, -.50f, LY, -.30f, LZ, .20f, FRZ, -.46f, FLZ, .50f, Y, -.24f), true), new Key(25, of(REST, TWIST, -50f, LEAN, 26f, RX, .74f, RY, .04f, RZ, -.18f, RG, 1f, LX, -.50f, LY, -.32f, LZ, .18f, FRZ, -.40f, FLZ, .44f, Y, -.20f), false), new Key(32, REST, false)};
		m[DealerMove.SPIN.ordinal()] = new Key[] {new Key(0, REST, false), new Key(16, of(REST, RX, .14f, RY, .10f, RZ, -.56f, RG, 0f, LX, -.14f, LY, .10f, LZ, -.56f, LG, 0f, NOD, -4f), false), new Key(28, of(REST, LEAN, -10f, RX, .30f, RY, .66f, RZ, -.30f, RG, 0f, LX, -.30f, LY, .66f, LZ, -.30f, LG, 0f, NOD, 18f, Y, .22f), false),
				new Key(98, of(REST, LEAN, -10f, RX, .30f, RY, .70f, RZ, -.28f, RG, 0f, LX, -.30f, LY, .70f, LZ, -.28f, LG, 0f, NOD, 18f, Y, .28f), false), new Key(112, REST, false)};
		m[DealerMove.SLASH.ordinal()] = new Key[] {new Key(0, REST, false), new Key(9, of(REST, TWIST, -50f, LEAN, -4f, RX, .74f, RY, .30f, RZ, .20f, LX, -.30f, LY, -.20f, LZ, -.40f), false), new Key(12, of(REST, TWIST, -54f, LEAN, -6f, RX, .74f, RY, .34f, RZ, .24f, LX, -.30f, LY, -.20f, LZ, -.40f), false), new Key(15, of(REST, TWIST, 54f, LEAN, 18f, RX, -.44f, RY, -.26f, RZ, -.40f, LX, -.50f, LY, -.30f, LZ, .24f, FRZ, -.36f, FLZ, .28f, Y, -.10f), true), new Key(20, of(REST, TWIST, 48f, LEAN, 14f, RX, -.42f, RY, -.28f, RZ, -.40f, LX, -.50f, LY, -.30f, LZ, .24f, FRZ, -.32f, FLZ, .24f, Y, -.08f), false), new Key(30, REST, false)};
		m[DealerMove.SHIFT.ordinal()] = new Key[] {new Key(0, of(REST, LEAN, 20f, NOD, -20f), false), new Key(14, of(REST, LEAN, 34f, RX, .10f, RY, -.10f, RZ, -.40f, RG, 1f, LX, -.10f, LY, -.10f, LZ, -.40f, LG, 1f, NOD, -24f, Y, -.20f, FRZ, -.20f, FLZ, .20f), false), new Key(28, of(REST, LEAN, 36f, RX, .08f, RY, -.10f, RZ, -.40f, RG, 1f, LX, -.08f, LY, -.10f, LZ, -.40f, LG, 1f, NOD, -26f, Y, -.24f, FRZ, -.20f, FLZ, .20f), false),
				new Key(32, of(REST, LEAN, -20f, RX, .80f, RY, .30f, RZ, -.02f, RG, 0f, LX, -.80f, LY, .30f, LZ, -.02f, LG, 0f, NOD, 26f, Y, .24f), true), new Key(50, of(REST, LEAN, -16f, RX, .80f, RY, .26f, RZ, -.04f, RG, 0f, LX, -.80f, LY, .26f, LZ, -.04f, LG, 0f, NOD, 20f, Y, .20f), false), new Key(62, REST, false)};
		float[] knee = of(REST, LEAN, 30f, Y, -.60f, RX, .36f, RY, -.74f, RZ, -.28f, RG, .3f, LX, -.30f, LY, -.40f, LZ, -.34f, LG, .4f, NOD, -26f, FRZ, .46f, FRY, .02f, FLZ, -.30f, TILT, -10f);
		m[DealerMove.STAGGER.ordinal()] = new Key[] {new Key(0, REST, false), new Key(4, of(REST, LEAN, -24f, RX, .60f, RY, .10f, RZ, .20f, LX, -.60f, LY, .16f, LZ, .16f, NOD, 24f), true), new Key(14, knee, false), new Key(40, of(knee, LEAN, 34f, NOD, -30f), false), new Key(68, knee, false), new Key(84, REST, false)};
		// 피니시에 붙잡힘: 무릎 꿇은 채 맞을 때마다 튀고, 끝에는 뒤로 젖혀진다
		float[] jolt = of(knee, LEAN, -14f, NOD, 28f, RX, .70f, RY, .20f, RZ, .10f, RG, 0f, LX, -.70f, LY, .16f, LZ, .10f, LG, 0f, Y, -.50f);
		m[DealerMove.CAUGHT.ordinal()] = new Key[] {new Key(0, knee, false), new Key(10, of(knee, LEAN, 10f, RX, .30f, RY, -.20f, RZ, -.30f, LX, -.30f, LY, -.20f, LZ, -.30f, NOD, 6f), false), new Key(14, jolt, true), new Key(18, of(knee, LEAN, 16f, NOD, -6f), false), new Key(20, jolt, true), new Key(24, of(knee, LEAN, 20f, NOD, -10f, TILT, 14f), false), new Key(26, jolt, true), new Key(30, of(knee, LEAN, 14f, NOD, -4f), false), new Key(33, jolt, true), new Key(43, of(knee, LEAN, 36f, NOD, -30f), false),
				new Key(47, of(jolt, LEAN, -34f, Y, -.40f, NOD, 36f), true), new Key(56, of(jolt, LEAN, -26f, Y, -.52f, NOD, 30f), false), new Key(66, knee, false)};
		// 가면을 벗는다: 두 손으로 얼굴을 감싸고 떨다가 팔을 활짝 벌리며 떠오른다
		m[DealerMove.UNMASK.ordinal()] = new Key[] {new Key(0, knee, false), new Key(16, of(knee, LEAN, 40f, RX, .10f, RY, .06f, RZ, -.34f, RG, .2f, LX, -.10f, LY, .06f, LZ, -.34f, LG, .2f, NOD, -24f), false), new Key(30, of(knee, LEAN, 44f, RX, .08f, RY, .05f, RZ, -.36f, RG, .4f, LX, -.08f, LY, .05f, LZ, -.36f, LG, .4f, NOD, -28f, TILT, 14f), false), new Key(42, of(knee, LEAN, 46f, RX, .08f, RY, .05f, RZ, -.36f, RG, 1f, LX, -.08f, LY, .05f, LZ, -.36f, LG, 1f, NOD, -30f, TILT, -14f), false),
				new Key(47, of(REST, LEAN, -26f, RX, .84f, RY, .34f, RZ, .04f, RG, 0f, LX, -.84f, LY, .34f, LZ, .04f, LG, 0f, NOD, 34f, Y, .42f, FRY, .10f, FLY, .16f), true), new Key(76, of(REST, LEAN, -16f, RX, .80f, RY, .22f, RZ, .0f, RG, 0f, LX, -.80f, LY, .22f, LZ, .0f, LG, 0f, NOD, 12f, Y, .46f, FRY, .12f, FLY, .18f), false), new Key(92, REST, false)};
		m[DealerMove.HANDS.ordinal()] = new Key[] {new Key(0, REST, false), new Key(8, of(REST, LEAN, -10f, RX, .30f, RY, .60f, RZ, -.40f, RG, 0f, LX, -.40f, LY, -.10f, LZ, -.40f, LG, 0f, NOD, 8f, Y, .16f), false), new Key(22, of(REST, LEAN, 14f, RX, .30f, RY, -.30f, RZ, -.60f, RG, 1f, LX, -.30f, LY, .60f, LZ, -.40f, LG, 0f, Y, .06f), true), new Key(36, of(REST, LEAN, 12f, RX, .30f, RY, .60f, RZ, -.40f, RG, 0f, LX, -.30f, LY, -.30f, LZ, -.60f, LG, 1f, Y, .06f), true), new Key(50, of(REST, LEAN, 14f, RX, .30f, RY, -.30f, RZ, -.60f, RG, 1f, LX, -.30f, LY, .60f, LZ, -.40f, LG, 0f, Y, .06f), true),
				new Key(66, of(REST, LEAN, -18f, RX, .34f, RY, .74f, RZ, -.14f, RG, 0f, LX, -.34f, LY, .74f, LZ, -.14f, LG, 0f, NOD, 16f, Y, .26f), false), new Key(82, of(REST, LEAN, 28f, RX, .30f, RY, -.46f, RZ, -.56f, RG, 1f, LX, -.30f, LY, -.46f, LZ, -.56f, LG, 1f, NOD, -10f, Y, -.12f), true), new Key(96, REST, false)};
		m[DealerMove.TABLE.ordinal()] = new Key[] {new Key(0, REST, false), new Key(12, of(REST, TWIST, -60f, LEAN, 14f, RX, -.30f, RY, -.10f, RZ, -.50f, RG, 0f, LX, -.60f, LY, .10f, LZ, .10f, LG, 0f), false), new Key(20, of(REST, TWIST, 60f, LEAN, 6f, RX, .80f, RY, .10f, RZ, -.10f, RG, 0f, LX, -.50f, LY, .20f, LZ, -.40f, LG, 0f, Y, .20f), true), new Key(60, of(REST, LEAN, -8f, RX, .60f, RY, .30f, RZ, -.36f, RG, 0f, LX, -.60f, LY, .30f, LZ, -.36f, LG, 0f, Y, .34f, NOD, 6f), false), new Key(108, of(REST, LEAN, -14f, RX, .66f, RY, .46f, RZ, -.30f, RG, 0f, LX, -.66f, LY, .46f, LZ, -.30f, LG, 0f, Y, .40f, NOD, 14f), false), new Key(118, of(REST, LEAN, 20f, RX, .40f, RY, -.40f, RZ, -.50f, RG, 1f, LX, -.40f, LY, -.40f, LZ, -.50f, LG, 1f, Y, -.06f), true), new Key(132, REST, false)};
		m[DealerMove.WIRE.ordinal()] = new Key[] {new Key(0, REST, false), new Key(10, of(REST, TWIST, 50f, RX, -.40f, RY, .20f, RZ, -.40f, RG, 1f, LX, .30f, LY, .20f, LZ, -.40f, LG, 1f), false), new Key(16, of(REST, LEAN, -4f, RX, .84f, RY, .20f, RZ, -.06f, RG, 1f, LX, -.84f, LY, .20f, LZ, -.06f, LG, 1f, Y, .10f), true), new Key(34, of(REST, TWIST, -50f, RX, -.30f, RY, .20f, RZ, -.40f, RG, 1f, LX, .40f, LY, .20f, LZ, -.40f, LG, 1f), false), new Key(40, of(REST, LEAN, -4f, RX, .84f, RY, .30f, RZ, -.06f, RG, 1f, LX, -.84f, LY, .30f, LZ, -.06f, LG, 1f, Y, .14f), true), new Key(68, of(REST, LEAN, 6f, RX, .70f, RY, -.10f, RZ, -.30f, RG, 1f, LX, -.70f, LY, -.10f, LZ, -.30f, LG, 1f), false), new Key(84, REST, false)};
		m[DealerMove.FALL.ordinal()] = new Key[] {new Key(0, REST, false), new Key(6, of(REST, LEAN, -26f, RX, .66f, RY, .20f, RZ, .20f, RG, 0f, LX, -.66f, LY, .20f, LZ, .20f, LG, 0f, NOD, 30f), true), new Key(24, knee, false), new Key(44, of(knee, LEAN, 54f, NOD, -30f, Y, -.70f), false)};
		return m;
	}

	/** 단계마다 평소에 드는 것 (0 카드, 1 칩, 2 발리송). 큐브 기술에서는 큐브. */
	public static int held(int move) {
		return switch (DealerMove.byId(move)) {
			case FAN, RAIN, VANISH, BOW -> DECK;
			case DROP, ROLL, CALL -> CHIPS;
			case DASH, SLASH -> KNIFE;
			case SPIN -> CUBE;
			case HANDS, TABLE, WIRE, UNMASK, CAUGHT -> EMPTY;
			default -> EMPTY;
		};
	}

	public static float[] pose(float walk, float pace, int move, float time, float age) {
		float s = (float) Math.sin(walk), c = (float) Math.cos(walk), breath = (float) Math.sin(age * .07f);
		float[] p = of(REST, FRZ, -.08f * (1 - pace) - .34f * s * pace, FLZ, .10f * (1 - pace) + .34f * s * pace, FRY, .15f * Math.max(0, c) * pace, FLY, .15f * Math.max(0, -c) * pace, Y, -.02f + .03f * Math.abs(s) * pace + .010f * breath, TWIST, 7f * s * pace, LEAN, 6f * pace, RY, -.36f + .02f * breath, TILT, 4 + 5 * (float) Math.sin(age * .021f), NOD, 2 * breath);
		Key[] keys = move <= 0 || move >= MOVES.length ? null : MOVES[move];
		if (keys == null) {
			return p;
		}
		float end = DealerMove.byId(move).total;
		return mix(p, sample(keys, time), Math.min(smooth(time / 4f + (move == DealerMove.BOW.ordinal() ? 1 : 0)), move == DealerMove.FALL.ordinal() ? 1 : smooth((end - time) / 6f)));
	}

	// ---- 빚기 ------------------------------------------------------------------

	private static float[] r(float y, float x, float z, float cz, float gap) {
		return new float[] {y, x, z, cz, 0, gap};
	}

	private static void build() {
		// 원점 = 골반
		torso = new Sculpt()
				.loft(CLOTH, 32, 2.3f, r(-.10f, .10f, .09f, 0, 0), r(-.08f, .165f, .125f, 0, 0), r(0, .178f, .130f, 0, 0), r(.08f, .160f, .115f, 0, 0))
				.loft(SHIRT, 36, 2.3f, r(.04f, .148f, .104f, 0, 0), r(.20f, .150f, .108f, -.004f, 0), r(.42f, .195f, .124f, 0, 0), r(.58f, .222f, .124f, .008f, 0), r(.68f, .220f, .112f, .014f, 0), r(.75f, .170f, .092f, .016f, 0), r(.80f, .085f, .072f, .012f, 0), r(.84f, .066f, .062f, .008f, 0), r(.88f, .05f, .05f, .006f, 0))
				.coat(VEST, 44, 2.3f, r(.02f, .164f, .120f, 0, 9), r(.06f, .162f, .119f, 0, 4), r(.18f, .160f, .120f, -.004f, 1.2f), r(.32f, .184f, .132f, -.004f, 1.2f), r(.40f, .200f, .137f, -.001f, 5), r(.50f, .218f, .138f, .004f, 13), r(.60f, .232f, .134f, .008f, 24), r(.70f, .222f, .118f, .014f, 42), r(.755f, .176f, .098f, .016f, 64))
				// 옷깃을 따라 도는 금 파이핑
				.tube(GOLD, 8, .007f, .007f, false, new float[] {.012f, .04f, -.124f}, new float[] {.006f, .32f, -.140f}, new float[] {.050f, .50f, -.136f}, new float[] {.098f, .60f, -.126f}, new float[] {.146f, .70f, -.084f}, new float[] {.158f, .762f, -.030f}).tube(GOLD, 8, .007f, .007f, false, new float[] {-.012f, .04f, -.124f}, new float[] {-.006f, .32f, -.140f}, new float[] {-.050f, .50f, -.136f}, new float[] {-.098f, .60f, -.126f}, new float[] {-.146f, .70f, -.084f}, new float[] {-.158f, .762f, -.030f})
				// 깃과 나비넥타이
				.coat(SHIRT, 28, 2f, r(.795f, .076f, .070f, .010f, 14), r(.80f, .084f, .078f, .010f, 14), r(.875f, .076f, .070f, .008f, 26), r(.87f, .068f, .062f, .008f, 26));
		for (int i = 0; i < 4; i++) {
			torso.reset().move(0, .10f + i * .075f, -.133f - i * .0035f).ball(GOLD, .0125f, .0125f, .008f, 12, false);
		}
		float[][] wing = {{0, .10f}, {.32f, .42f}, {.95f, .62f}, {1.08f, 0}, {.95f, -.62f}, {.32f, -.42f}, {0, -.10f}};
		float[][] other = new float[wing.length][];
		for (int i = 0; i < wing.length; i++) {
			other[i] = new float[] {-wing[i][0], wing[i][1]};
		}
		torso.reset().move(0, .80f, -.082f).turn(-14, 0, 0).plate(VELVET, wing, .092f, .017f).plate(VELVET, other, .092f, .017f).ball(VELVET, .024f, .026f, .022f, 14, false);
		// 회중시계 줄과 주머니의 카드 손수건
		torso.reset().tube(GOLD, 6, .0065f, .0065f, false, new float[] {.004f, .175f, -.132f}, new float[] {.05f, .125f, -.131f}, new float[] {.095f, .13f, -.118f}, new float[] {.125f, .185f, -.094f}).move(-.118f, .49f, -.128f).turn(6, 22, 8).plate(SHIRT, new float[][] {{-.5f, 0}, {-.3f, .9f}, {0, .45f}, {.25f, 1.1f}, {.5f, 0}}, .05f, .008f).done();

		head = new Sculpt()
				.loft(HAIR, 32, 2f, r(-.10f, .085f, .080f, .040f, 0), r(-.05f, .120f, .115f, .038f, 0), r(.04f, .148f, .150f, .026f, 0), r(.13f, .150f, .156f, .018f, 0), r(.20f, .120f, .128f, .016f, 0), r(.243f, .062f, .07f, .014f, 0), r(.255f, 0, 0, .014f, 0))
				// 가면
				.loft(PORCELAIN, 40, 2.1f, -104, 104, false, r(-.235f, 0, 0, -.075f, 0), r(-.228f, .034f, .032f, -.080f, 0), r(-.195f, .068f, .076f, -.056f, 0), r(-.14f, .101f, .122f, -.028f, 0), r(-.06f, .131f, .157f, -.008f, 0), r(.03f, .149f, .170f, 0, 0), r(.10f, .152f, .168f, .002f, 0), r(.15f, .146f, .158f, .004f, 0))
				.move(0, -.030f, -.1755f).face(16, 2, .150f, .178f, .150f, .172f)
				// 코
				.reset().tube(PORCELAIN, 10, .008f, .017f, false, new float[] {0, .055f, -.166f}, new float[] {0, .005f, -.180f}, new float[] {0, -.040f, -.196f}, new float[] {0, -.056f, -.182f})
				// 챙 띠와 초록 챙
				.loft(PATENT, 36, 2.1f, r(.118f, .152f, .172f, .003f, 0), r(.120f, .161f, .181f, .003f, 0), r(.168f, .157f, .176f, .004f, 0), r(.170f, .146f, .165f, .004f, 0))
				.loft(GOLD, 36, 2.1f, r(.138f, .160f, .180f, .003f, 0), r(.139f, .1645f, .1845f, .003f, 0), r(.149f, .1635f, .1835f, .004f, 0), r(.150f, .158f, .178f, .004f, 0))
				.loft(VISOR, 36, 2f, -86, 86, false, r(.132f, .155f, .172f, .0f, 0), r(.112f, .205f, .275f, -.006f, 0), r(.090f, .228f, .325f, -.010f, 0), r(.087f, .231f, .331f, -.010f, 0), r(.092f, .231f, .331f, -.010f, 0), r(.118f, .205f, .275f, -.006f, 0), r(.140f, .155f, .172f, .0f, 0))
				// 뒤로 묶은 머리와 붉은 리본
				.tube(HAIR, 12, .040f, .008f, false, new float[] {0, .02f, .16f}, new float[] {0, -.03f, .215f}, new float[] {0, -.13f, .245f}, new float[] {.01f, -.22f, .250f}, new float[] {.02f, -.29f, .285f}).reset().move(0, .0f, .19f).ball(VELVET, .045f, .022f, .030f, 14, false)
				.reset().move(-.0535f, .0405f, -.1755f).turn(0, -18, 0).plateLit(suit(0), .0135f, .003f).reset().move(.0535f, .0405f, -.1755f).turn(0, 18, 0).plateLit(suit(2), .0125f, .003f).done();

		// 맨얼굴: 텅 빈 어둠에 무늬 두 개가 눈처럼 타고, 찢어진 입이 웃는다. 가면은 한 조각만 남았다
		bare = new Sculpt()
				.loft(PATENT, 36, 2.1f, r(-.225f, 0, 0, -.05f, 0), r(-.215f, .040f, .045f, -.05f, 0), r(-.15f, .088f, .105f, -.024f, 0), r(-.06f, .120f, .142f, -.006f, 0), r(.05f, .138f, .156f, .004f, 0), r(.14f, .132f, .148f, .010f, 0), r(.21f, .092f, .104f, .012f, 0), r(.245f, 0, 0, .012f, 0))
				.loft(PORCELAIN, 28, 2.1f, 8, 104, false, r(-.10f, .118f, .143f, -.016f, 0), r(-.02f, .142f, .166f, -.002f, 0), r(.06f, .152f, .172f, .002f, 0), r(.15f, .147f, .160f, .004f, 0), r(.205f, .108f, .120f, .008f, 0));
		for (int i = 0; i < 9; i++) {
			// 묶였던 머리가 불길처럼 위로 솟는다
			float a = (i - 4) * .42f, x = (float) Math.sin(a), z = (float) Math.cos(a), up = .34f + .09f * (float) Math.cos(a * 1.4f) + .05f * (i % 2);
			bare.reset().tube(HAIR, 10, .046f, .004f, false, new float[] {x * .10f, .12f, .03f + z * .07f}, new float[] {x * .15f, .25f, .07f + z * .10f}, new float[] {x * .13f, up, .12f + z * .13f}, new float[] {x * .20f, up + .15f, .11f + z * .20f});
		}
		bare.reset().move(-.056f, .034f, -.152f).turn(4, 14, -8).plateLit(suit(0), .034f, .006f).reset().move(.060f, .036f, -.176f).turn(4, -16, 8).plateLit(suit(1), .030f, .006f);
		float[][] grin = new float[26][];
		for (int i = 0; i < 13; i++) {
			// 위아래로 들쭉날쭉한 이
			float x = -1 + i / 6f, y = .55f * x * x;
			grin[i] = new float[] {x, y + (i % 2 == 0 ? .10f : -.06f)};
			grin[25 - i] = new float[] {x, y - (i == 0 || i == 12 ? .02f : i % 2 == 0 ? .30f : .16f)};
		}
		bare.reset().move(0, -.105f, -.148f).turn(-14, 0, 0).plateLit(grin, .088f, .005f).done();
		// 가면에 간 금
		cracks = new Sculpt().tube(EYE, 5, .0038f, .0026f, true, new float[] {-.062f, .118f, -.166f}, new float[] {-.046f, .070f, -.176f}, new float[] {-.070f, .022f, -.166f}, new float[] {-.040f, -.030f, -.170f}, new float[] {-.058f, -.090f, -.148f})
				.tube(EYE, 5, .0032f, .0018f, true, new float[] {-.046f, .070f, -.177f}, new float[] {-.006f, .086f, -.182f}, new float[] {.030f, .066f, -.178f}, new float[] {.062f, .098f, -.166f})
				.tube(EYE, 5, .0032f, .0018f, true, new float[] {-.040f, -.030f, -.171f}, new float[] {.012f, -.052f, -.168f}, new float[] {.040f, -.100f, -.146f}).done();

		upper = new Sculpt().loft(SHIRT, 22, 2f, r(-ARM - .02f, .052f, .052f, 0, 0), r(-ARM + .05f, .062f, .062f, 0, 0), r(-.26f, .066f, .066f, 0, 0), r(-.12f, .080f, .080f, 0, 0), r(-.02f, .086f, .084f, 0, 0), r(.05f, .062f, .062f, 0, 0), r(.075f, 0, 0, 0, 0))
				.loft(VELVET, 22, 2f, r(-.232f, .064f, .064f, 0, 0), r(-.228f, .075f, .075f, 0, 0), r(-.196f, .076f, .076f, 0, 0), r(-.192f, .066f, .066f, 0, 0)).loft(GOLD, 22, 2f, r(-.217f, .074f, .074f, 0, 0), r(-.216f, .078f, .078f, 0, 0), r(-.208f, .078f, .078f, 0, 0), r(-.207f, .074f, .074f, 0, 0)).done();
		lower = new Sculpt().loft(SHIRT, 22, 2f, r(-.33f, .044f, .044f, 0, 0), r(-.22f, .057f, .057f, 0, 0), r(-.10f, .062f, .062f, 0, 0), r(0, .057f, .057f, 0, 0), r(.04f, .03f, .03f, 0, 0), r(.045f, 0, 0, 0, 0))
				// 접어 올린 소매 끝과 금 단추
				.loft(SHIRT, 24, 2f, r(-.375f, .046f, .046f, 0, 0), r(-.376f, .058f, .058f, 0, 0), r(-.300f, .063f, .063f, 0, 0), r(-.298f, .050f, .050f, 0, 0)).move(0, -.338f, -.061f).ball(GOLD, .011f, .011f, .008f, 10, false).done();
		palm = new Sculpt().loft(GLOVE, 24, 2.3f, r(.045f, .034f, .034f, 0, 0), r(.04f, .046f, .044f, 0, 0), r(.0f, .040f, .034f, 0, 0), r(-.04f, .048f, .030f, 0, 0), r(-.085f, .052f, .027f, 0, 0), r(-.105f, .044f, .020f, 0, 0), r(-.112f, 0, 0, 0, 0)).done();
		open = new Sculpt();
		fist = new Sculpt();
		for (int i = 0; i < 4; i++) {
			float x = -.037f + i * .0247f, l = new float[] {.082f, .096f, .100f, .090f}[i], out = (i - 1.5f) * .012f;
			open.tube(GLOVE, 10, .0150f, .0100f, false, new float[] {x, -.095f, 0}, new float[] {x + out * .5f, -.095f - l * .5f, -.008f}, new float[] {x + out, -.095f - l, -.026f}).move(x + out, -.095f - l, -.026f).ball(GLOVE, .0102f, .0110f, .0102f, 10, false).reset();
			fist.tube(GLOVE, 10, .0155f, .0130f, false, new float[] {x, -.090f, -.004f}, new float[] {x, -.128f, -.030f}, new float[] {x * .95f, -.112f, -.064f}, new float[] {x * .9f, -.078f, -.060f}).move(x * .9f, -.078f, -.060f).ball(GLOVE, .0130f, .0130f, .0130f, 10, false).reset();
		}
		open.tube(GLOVE, 10, .0175f, .0115f, false, new float[] {-.036f, -.030f, -.008f}, new float[] {-.068f, -.062f, -.026f}, new float[] {-.082f, -.106f, -.040f}).move(-.082f, -.106f, -.040f).ball(GLOVE, .0117f, .012f, .0117f, 10, false).reset().done();
		fist.tube(GLOVE, 10, .0175f, .0125f, false, new float[] {-.036f, -.030f, -.010f}, new float[] {-.056f, -.064f, -.050f}, new float[] {-.012f, -.084f, -.082f}).move(-.012f, -.084f, -.082f).ball(GLOVE, .0127f, .0127f, .0127f, 10, false).reset().done();

		thigh = new Sculpt().loft(CLOTH, 24, 2.2f, r(-THIGH - .01f, .064f, .066f, 0, 0), r(-.45f, .073f, .076f, 0, 0), r(-.22f, .092f, .096f, 0, 0), r(-.06f, .106f, .114f, 0, 0), r(.03f, .09f, .10f, 0, 0), r(.08f, 0, 0, 0, 0))
				// 옆선의 새틴 줄
				.tube(PATENT, 6, .011f, .009f, false, new float[] {.098f, -.02f, 0}, new float[] {.086f, -.25f, 0}, new float[] {.064f, -.60f, 0}).tube(PATENT, 6, .011f, .009f, false, new float[] {-.098f, -.02f, 0}, new float[] {-.086f, -.25f, 0}, new float[] {-.064f, -.60f, 0}).done();
		shin = new Sculpt().loft(CLOTH, 24, 2.2f, r(-SHIN + .03f, .070f, .080f, .004f, 0), r(-SHIN + .032f, .076f, .086f, .004f, 0), r(-.36f, .066f, .072f, .004f, 0), r(-.14f, .070f, .078f, .008f, 0), r(0, .066f, .068f, 0, 0), r(.05f, .04f, .04f, 0, 0), r(.06f, 0, 0, 0, 0)).tube(PATENT, 6, .009f, .009f, false, new float[] {.066f, 0, 0}, new float[] {.066f, -.25f, .004f}, new float[] {.074f, -.53f, .004f}).tube(PATENT, 6, .009f, .009f, false, new float[] {-.066f, 0, 0}, new float[] {-.066f, -.25f, .004f}, new float[] {-.074f, -.53f, .004f}).done();
		shoe = new Sculpt().loft(PATENT, 28, 2.2f, r(-.07f, 0, 0, -.06f, 0), r(-.07f, .056f, .150f, -.068f, 0), r(-.052f, .060f, .156f, -.070f, 0), r(-.040f, .052f, .148f, -.066f, 0), r(-.005f, .050f, .112f, -.036f, 0), r(.03f, .046f, .066f, -.002f, 0), r(.07f, .044f, .050f, .004f, 0), r(.075f, 0, 0, .004f, 0)).loft(SHIRT, 28, 2.2f, -180, 180, false, r(-.012f, .0515f, .070f, .002f, 0), r(.02f, .0490f, .060f, .002f, 0), r(.066f, .0465f, .054f, .004f, 0)).done();
		// 꼬리 긴 옷자락. 뒤에서 두 갈래로 갈라진다. 원점 = 허리 뒤
		tail = new Sculpt();
		for (int s = -1; s <= 1; s += 2) {
			float[][] cloth = {{s * .008f, .02f}, {s * .175f, .04f}, {s * .205f, -.20f}, {s * .200f, -.42f}, {s * .150f, -.66f}, {s * .070f, -.80f}, {s * .025f, -.62f}, {s * .010f, -.30f}};
			tail.plate(VEST, cloth, 1f, .010f).move(0, 0, -.004f).plate(VELVET, shrink(cloth), 1f, .010f).move(0, 0, .004f);
			tail.move(s * .055f, .015f, .012f).ball(GOLD, .014f, .014f, .009f, 12, false).reset();
		}
		tail.done();
	}

	private static float[][] shrink(float[][] in) {
		float[][] out = new float[in.length][];
		for (int i = 0; i < in.length; i++) {
			out[i] = new float[] {in[i][0] * .9f + (in[i][0] > 0 ? .009f : -.009f), in[i][1] * .94f - .02f};
		}
		return out;
	}

	// ---- 그리기 -----------------------------------------------------------------

	/**
	 * @param held 손에 든 것
	 * @param time 큐브와 발리송이 도는 시간
	 * @param power 눈빛 0~1. 판이 오를수록 밝다
	 */
	public static void draw(Painter painter, Matrix4f base, float[] p, int held, float look, float nod, float time, float power, boolean fine, int tint) {
		draw(painter, base, p, held, look, nod, time, power, fine, tint, 0);
	}

	/** 맨얼굴의 눈빛. */
	public static final int VIOLET = 0xB05CFF;

	/** 떠 있는 두 손의 자리 (딜러 기준). side = 1 오른쪽, -1 왼쪽. */
	private static Matrix4f floating(Matrix4f base, int side, float time, float lift) {
		return new Matrix4f(base).translate(side * (1.25f + .08f * (float) Math.sin(time * .06f + side)), 1.75f + .14f * (float) Math.sin(time * .08f + side * 1.3f) + lift, .10f - .25f * lift).rotateY(rad(side * 24)).rotateZ(rad(side * -14)).rotateX(rad(150 + 10 * (float) Math.sin(time * .07f)));
	}

	/** 큰 장갑 한 짝. 손끝이 아래, 손바닥이 z-. 바닥에 내리꽂히는 손도 이것이다. */
	public static void glove(Painter painter, Matrix4f m, boolean closed, float power, boolean fine) {
		if (torso == null) {
			build();
		}
		palm.draw(painter, m, fine, 0xD8C8F0, 0, 0);
		(closed ? fist : open).draw(painter, m, fine, 0xD8C8F0, 0, 0);
	}

	/** @param face 0 가면, 1 금이 간 가면, 2 맨얼굴 (룰렛 후광과 떠 있는 두 손이 함께 나온다) */
	public static void draw(Painter painter, Matrix4f base, float[] p, int held, float look, float nod, float time, float power, boolean fine, int tint, int face) {
		if (torso == null) {
			build();
		}
		int eyes = face == 2 ? VIOLET : held == KNIFE || held == CUBE ? 0xFF3B2A : held == CHIPS ? 0xFFC23A : 0x7FE0FF;
		Matrix4f body = new Matrix4f(base).translate(0, p[Y] + HIP, p[Z]).rotateY(rad(-p[TWIST])).rotateX(rad(-p[LEAN])).rotateZ(rad(p[ROLL]));
		// 골반은 몸통보다 덜 숙인다
		torso.draw(painter, body, fine, tint, 0, 0);
		Matrix4f neck = new Matrix4f(body).translate(0, .93f + .15f, -.012f).rotateY(rad(p[TWIST] * .85f - look - p[YAW])).rotateX(rad(-nod - p[NOD] + p[LEAN] * .45f)).rotateZ(rad(p[TILT]));
		(face == 2 ? bare : head).draw(painter, neck, fine, tint, eyes, face == 2 ? 1.1f : power);
		if (face == 1) {
			cracks.draw(painter, neck, fine, tint, VIOLET, .8f + .2f * (float) Math.sin(time * .3f));
		}
		if (face == 2) {
			// 등 뒤에 떠서 도는 룰렛 후광
			LandmarkDrawer.draw(painter, new Matrix4f(body).translate(0, 1.02f, .46f).scale(.21f), LandmarkDrawer.WHEEL, time * 1.6f, fine);
			for (int side = -1; side <= 1; side += 2) {
				glove(painter, floating(base, side, time, p[side > 0 ? RG : LG] < .15f ? .35f : 0).scale(2.7f), p[side > 0 ? RG : LG] > .8f, power, fine);
			}
		}
		float sway = 6 * (float) Math.sin(time * .08f);
		Matrix4f skirt = new Matrix4f(body).translate(0, .10f, .142f + .0011f * Math.max(0, p[LEAN])).rotateX(rad(p[LEAN] * .72f - 7 - Math.abs(p[TWIST]) * .10f + sway * .3f)).rotateZ(rad(p[TWIST] * .10f + sway * .4f));
		tail.draw(painter, skirt, fine, tint, 0, 0);
		Matrix4f back = new Matrix4f(base).invert().mul(body);
		for (int side = 0; side < 2; side++) {
			float sx = side == 0 ? 1 : -1;
			int f = side == 0 ? FRX : FLX, h = side == 0 ? RX : LX;
			Vector3f hip = back.transformPosition(new Vector3f(sx * .092f, -.03f, 0)), ankle = new Vector3f(p[f], .07f + p[f + 1], p[f + 2]);
			boolean kneel = p[Y] < -.45f && p[f + 2] > .3f;
			Matrix4f[] leg = limb(hip, kneel ? ankle.add(0, .06f, .12f) : ankle, new Vector3f(sx * .16f, kneel ? -.6f : 0, -1), THIGH, SHIN);
			thigh.draw(painter, new Matrix4f(base).mul(leg[0]), fine, tint, 0, 0);
			shin.draw(painter, new Matrix4f(base).mul(leg[1]), fine, tint, 0, 0);
			shoe.draw(painter, new Matrix4f(base).mul(leg[2]).rotateY(rad(-sx * 10)).rotateX(rad(kneel ? -62 : -Math.min(30, p[f + 1] * 200))), fine, tint, 0, 0);
			Matrix4f[] arm = limb(new Vector3f(sx * .245f, CHEST - HIP - .04f, .01f), new Vector3f(p[h], CHEST - HIP + p[h + 1], p[h + 2]), new Vector3f(sx * .75f, -.75f, .45f), ARM, FORE);
			upper.draw(painter, new Matrix4f(body).mul(arm[0]), fine, tint, 0, 0);
			lower.draw(painter, new Matrix4f(body).mul(arm[1]), fine, tint, 0, 0);
			float grip = p[side == 0 ? RG : LG];
			// 손목을 조금 꺾고, 왼손은 거울처럼 엄지가 안쪽에 오게 돌린다
			Matrix4f hand = new Matrix4f(body).mul(arm[1]).translate(0, -FORE, 0).rotateY(rad(sx * 62 + p[side == 0 ? RT : LT])).rotateX(rad(-12 - 10 * (1 - grip)));
			palm.draw(painter, hand, fine, tint, 0, 0);
			(grip > .5f ? fist : open).draw(painter, side == 0 ? hand : new Matrix4f(hand).rotateY((float) Math.PI).rotateY((float) Math.PI), fine, tint, 0, 0);
			hold(painter, body, hand, side, held, time, power, fine);
		}
		if (held == CUBE) {
			CubeLook cube = new CubeLook().progress((time * .02f) % 1f);
			cube.glow = power;
			CubeDrawer.draw(painter, new Matrix4f(body).translate(0, 1.72f + .04f * (float) Math.sin(time * .1f), -.42f).rotateY(time * .12f).rotateX(.5f).scale(.17f), cube);
		}
	}

	private static void hold(Painter painter, Matrix4f body, Matrix4f hand, int side, int held, float time, float power, boolean fine) {
		if (held == DECK) {
			CARDS.reset();
			if (side == 0) {
				for (int i = 0; i < 7; i++) {
					CARDS.card(new Matrix4f().rotateZ(rad(36 - i * 12)).translate(0, .155f, i * .003f).scale(.062f), 12 + i * 13, 4, .08f, fine, 1f);
				}
				DeckDrawer.flush(painter, new Matrix4f(hand).translate(-.01f, -.10f, -.055f).rotateX(rad(172)).rotateY(rad(16)), CARDS, 4, !fine, .3f * power);
			} else {
				CARDS.packet(new Matrix4f().scale(.052f), 40, 25, 4, .02f, .1f, fine);
				DeckDrawer.flush(painter, new Matrix4f(hand).translate(-.01f, -.10f, -.052f).rotateX(rad(60)).rotateY(rad(80)), CARDS, 4, !fine, .3f * power);
			}
		} else if (held == CHIPS) {
			for (int i = 0; i < (side == 0 ? 1 : 6); i++) {
				ChipDrawer.draw(painter, new Matrix4f(hand).translate(-.01f, -.13f, -.075f).rotateX(rad(side == 0 ? 80 : 8)).translate(.003f * (i % 2), 0, -i * .0205f).rotateZ(i + (side == 0 ? time * .3f : 0)).scale(side == 0 ? .10f : .088f), side == 0 ? 3 : i % 3 + 2, fine, .5f * power);
			}
		} else if (held == KNIFE && side == 0) {
			BalisongDrawer.draw(painter, new Matrix4f(hand).translate(-.005f, -.095f, -.045f).rotateY(rad(90)).rotateX(rad(0)).rotateZ(rad(-90)).scale(.062f), 2, 0f, 0f, power, fine);
		}
	}
}
