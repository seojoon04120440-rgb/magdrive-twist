package com.trick_casino.client.render;

import static com.trick_casino.client.render.Sculpt.*;

/** 카지노 건축과 가구의 모양. 원점 = 블록 바닥 한가운데, 앞 = z-, 단위 = 블록. 한 번 빚어 청크에 구워 넣는다. */
public final class Decor {
	/** 한 블록보다 큰 것들이 있어서 이름으로 찾는다. */
	public static final String[] NAMES = {"column_base", "column", "column_top", "pilaster", "wainscot", "cornice", "sconce", "chandelier", "ceiling_lamp", "marquee", "slot_machine", "poker_table", "stool", "armchair", "sofa", "bar", "bottle_shelf", "rope_post", "planter", "cashier", "vault_door", "chip_pile", "gold_pile", "curtain",
			"spade_statue", "sunburst", "grand_door", "fallen_chandelier", "rubble", "piano", "railing", "gears", "lattice", "sign_safe", "sign_risk", "fish_tank", "lift_panel", "train_seat", "train_window", "luggage", "coal_pile", "ghost_lamp", "display_stand", "girder", "truss", "conveyor", "pipe", "robot_arm", "hook", "factory_lamp", "cube_crate", "control_desk", "press", "assembler", "theatre_seat", "footlight", "spotlight", "hanging_puppet", "prop_tree", "prop_cloud", "opera_box", "bunting", "balloons", "battle_ring", "stage_box", "ring_curb"};

	private Decor() {
	}

	private static float[] r(float y, float radius) {
		return new float[] {y, radius, radius};
	}

	private static float[] r(float y, float x, float z) {
		return new float[] {y, x, z};
	}

	private static Sculpt fluted(Sculpt s, float y0, float y1, float radius, int cell, int flutes) {
		// 세로 홈이 팬 기둥 몸
		s.loft(cell, flutes * 2, 2f, r(y0, radius * .955f), r(y1, radius * .955f));
		for (int i = 0; i < flutes; i++) {
			s.reset().turn(0, 360f * i / flutes, 0).move(0, 0, -radius * .955f).loft(cell, 5, 2f, -100, 100, false, r(y0, radius * .125f), r(y1, radius * .125f));
		}
		return s.reset();
	}

	public static Sculpt build(String name) {
		Sculpt s = new Sculpt().lean();
		switch (name) {
			case "column_base" -> {
				s.move(0, .10f, 0).box(DARK, .49f, .10f, .49f, .02f).reset().loft(BRASS, 28, 2f, r(.20f, .47f), r(.24f, .485f), r(.29f, .47f), r(.31f, .44f), r(.35f, .44f), r(.38f, .455f), r(.42f, .44f), r(.44f, .41f));
				fluted(s, .43f, 1f, .40f, MARBLE, 14);
			}
			case "column" -> fluted(s, 0, 1, .40f, MARBLE, 14);
			case "column_top" -> {
				fluted(s, 0, .34f, .40f, MARBLE, 14);
				s.loft(BRASS, 20, 2f, r(.30f, .40f), r(.31f, .435f), r(.35f, .435f), r(.36f, .41f));
				// 부채꼴로 벌어지는 금 기둥머리
				s.loft(LACQUER, 20, 3f, r(.36f, .38f), r(.60f, .42f), r(.86f, .485f));
				for (int i = 0; i < 12; i++) {
					s.reset().turn(0, i * 30, 0).move(0, .36f, -.40f).turn(14, 0, 0).tube(BRASS, 4, .030f, .012f, false, new float[] {0, 0, 0}, new float[] {0, .22f, -.01f}, new float[] {0, .46f, -.05f});
				}
				s.reset().move(0, .93f, 0).box(BRASS, .50f, .07f, .50f, .02f);
			}
			case "pilaster" -> {
				s.move(0, .5f, .44f).box(DARK, .30f, .501f, .10f, .015f);
				for (int i = -1; i <= 1; i++) {
					s.reset().move(i * .17f, 0, .345f).loft(BRASS, 6, 2f, -95, 95, false, r(0, .050f), r(1, .050f));
				}
			}
			case "wainscot" -> {
				s.move(0, .5f, .47f).box(WOOD, .501f, .501f, .055f, .008f).reset().move(0, .06f, .42f).box(DARK, .501f, .06f, .05f, .012f).reset().move(0, .955f, .41f).box(BRASS, .501f, .030f, .055f, .014f);
				// 솟은 판과 금 테
				s.reset().move(0, .52f, .405f).box(WOOD, .32f, .28f, .022f, .018f);
				frame(s, 0, .52f, .398f, .385f, .345f, .012f);
				s.reset().move(0, .52f, .380f).plate(BRASS, suit(2), .075f, .012f);
			}
			case "cornice" -> {
				s.move(0, .93f, .30f).box(BRASS, .501f, .035f, .20f, .015f).reset().move(0, .80f, .37f).box(MARBLE, .501f, .095f, .13f, .03f).reset().move(0, .66f, .43f).box(BRASS, .501f, .030f, .07f, .014f);
				for (int i = 0; i < 4; i++) {
					s.reset().move(-.375f + i * .25f, .795f, .235f).plate(BRASS, new float[][] {{-1, .8f}, {1, .8f}, {0, -1}}, .075f, .012f);
				}
			}
			case "sconce" -> {
				s.move(0, .40f, .47f).plate(BRASS, new float[][] {{-.6f, 1.2f}, {.6f, 1.2f}, {.35f, -1f}, {0, -1.6f}, {-.35f, -1f}}, .16f, .03f);
				// 위로 펼쳐진 부채 등
				for (int i = -2; i <= 2; i++) {
					s.reset().move(i * .055f, .42f, .40f).turn(16, 0, i * 13).plateAs(OPAL, new float[][] {{-.5f, 0}, {.5f, 0}, {.85f, 1.9f - Math.abs(i) * .16f}, {0, 2.2f - Math.abs(i) * .16f}, {-.85f, 1.9f - Math.abs(i) * .16f}}, .115f, .012f);
				}
				s.reset().move(0, .41f, .39f).box(BRASS, .17f, .030f, .05f, .012f).reset().move(0, .33f, .40f).ball(BRASS, .05f, .05f, .05f, 12, false);
			}
			case "chandelier" -> {
				s.loft(BRASS, 12, 2f, r(.50f, .025f), r(1.01f, .025f)).loft(BRASS, 18, 2f, r(.94f, .03f), r(.96f, .13f), r(1.0f, .15f));
				s.loft(BRASS, 20, 2f, r(-.22f, 0), r(-.20f, .04f), r(-.12f, .06f), r(-.05f, .15f), r(.05f, .19f), r(.12f, .12f), r(.30f, .06f), r(.38f, .10f), r(.46f, .06f), r(.52f, .03f));
				for (int tier = 0; tier < 2; tier++) {
					int n = tier == 0 ? 12 : 6;
					float reach = tier == 0 ? 1.15f : .62f, y = tier == 0 ? 0 : .34f;
					for (int i = 0; i < n; i++) {
						s.reset().turn(0, 360f * i / n + tier * 30, 0).tube(BRASS, 7, .024f, .018f, false, new float[] {0, y, -.12f}, new float[] {0, y - .20f, -reach * .5f}, new float[] {0, y - .10f, -reach * .9f}, new float[] {0, y + .06f, -reach});
						s.move(0, y + .06f, -reach).loft(BRASS, 12, 2f, r(-.01f, .02f), r(.0f, .075f), r(.02f, .085f), r(.022f, .03f)).loft(OPAL, 12, 2f, r(.02f, .055f), r(.07f, .085f), r(.15f, .085f), r(.21f, .045f), r(.24f, 0));
						// 물방울 수정
						s.move(0, -.09f, 0).loft(CLEAR, 6, 2f, r(-.12f, 0), r(-.07f, .032f), r(.02f, .010f), r(.07f, .004f));
					}
				}
				for (int k = 0; k < 3; k++) {
					s.reset().loft(CLEAR, 24, 2f, r(-.10f - k * .10f, .40f - k * .13f), r(-.02f - k * .10f, .44f - k * .13f), r(-.02f - k * .10f, .40f - k * .13f), r(-.10f - k * .10f, .36f - k * .13f), r(-.10f - k * .10f, .40f - k * .13f));
				}
				s.reset().loft(BRASS, 40, 2f, r(-.115f, 1.13f), r(-.115f, 1.17f), r(-.085f, 1.17f), r(-.085f, 1.13f), r(-.115f, 1.13f));
			}
			case "ceiling_lamp" -> {
				s.loft(OPAL, 24, 2f, r(.66f, 0), r(.67f, .14f), r(.72f, .28f), r(.80f, .37f), r(.90f, .40f)).loft(BRASS, 24, 2f, r(.86f, .39f), r(.87f, .44f), r(.93f, .46f), r(1.0f, .44f)).move(0, .645f, 0).ball(BRASS, .045f, .045f, .045f, 12, false);
				for (int i = 0; i < 6; i++) {
					s.reset().turn(0, i * 60, 0).tube(BRASS, 5, .012f, .012f, false, new float[] {0, .655f, -.02f}, new float[] {0, .69f, -.25f}, new float[] {0, .88f, -.42f});
				}
			}
			case "marquee" -> {
				s.move(0, .5f, .40f).box(LACQUER, .501f, .40f, .10f, .01f).reset().move(0, .94f, .36f).box(BRASS, .501f, .05f, .15f, .02f).reset().move(0, .06f, .36f).box(BRASS, .501f, .05f, .15f, .02f);
				for (int row = 0; row < 2; row++) {
					for (int i = 0; i < 4; i++) {
						s.reset().move(-.375f + i * .25f, .32f + row * .36f, .305f).turn(-90, 0, 0).loft(BRASS, 8, 2f, r(0, .085f), r(.02f, .075f)).loft(LAMPS + (i + row * 2) % 4, 8, 2f, r(.015f, .055f), r(.055f, .070f), r(.112f, 0));
					}
				}
			}
			case "slot_machine" -> slot(s);
			case "poker_table" -> {
				// 받침 둘, 타원 상판, 가죽 테, 초록 천, 칩과 카드
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .72f, 0, 0).loft(WOOD, 20, 2f, r(0, .34f, .34f), r(.05f, .34f, .34f), r(.09f, .20f, .20f), r(.20f, .11f, .11f), r(.40f, .13f, .13f), r(.62f, .26f, .26f)).loft(BRASS, 20, 2f, r(.17f, .13f), r(.18f, .16f), r(.22f, .16f), r(.23f, .12f));
				}
				s.reset().loft(WOOD, 44, 2.6f, r(.60f, .9f, .4f), r(.66f, 1.34f, .84f), r(.74f, 1.40f, .90f)).loft(LEATHER, 48, 2.6f, r(.72f, 1.38f, .88f), r(.76f, 1.44f, .94f), r(.81f, 1.43f, .93f), r(.835f, 1.35f, .85f), r(.82f, 1.27f, .77f), r(.79f, 1.25f, .75f)).loft(BRASS, 44, 2.6f, r(.785f, 1.262f, .762f), r(.80f, 1.258f, .758f), r(.80f, 1.225f, .725f), r(.79f, 1.22f, .72f)).loft(FELT, 44, 2.6f, r(.79f, 1.255f, .755f), r(.791f, .6f, .36f), r(.791f, 0, 0));
				int seed = 0;
				for (float[] c : new float[][] {{-.85f, .38f, 5}, {-.68f, .42f, 3}, {.7f, -.40f, 6}, {.88f, -.32f, 2}, {.15f, .10f, 4}, {.32f, .02f, 7}, {.05f, -.12f, 2}}) {
					for (int k = 0; k < c[2]; k++) {
						s.reset().move(c[0] + .006f * ((seed * 7) % 5 - 2), .795f + k * .022f, c[1] + .006f * ((seed * 3) % 5 - 2)).loft(new int[] {VELVET, LACQUER, STEEL, BRASS}[seed++ % 4], 12, 2f, r(0, .070f), r(.018f, .072f), r(.020f, .066f), r(.020f, 0));
					}
				}
				for (float[] c : new float[][] {{-.35f, .45f, 12}, {-.22f, .43f, -9}, {.30f, -.45f, 6}, {.44f, -.44f, -14}, {-.55f, -.30f, 40}}) {
					s.reset().move(c[0], .796f, c[1]).turn(-90, c[2], 0).decal(SHIRT, 1, .075f, .105f, 0, false).move(0, 0, -.001f).plate(c[2] > 0 ? VELVET : LACQUER, suit(c[2] > 0 ? 1 : 0), .035f, .001f);
				}
			}
			case "stool" -> {
				s.loft(BRASS, 24, 2f, r(0, 0), r(0, .27f), r(.03f, .28f), r(.06f, .20f), r(.09f, .06f), r(.50f, .045f), r(.54f, .10f)).loft(BRASS, 24, 2f, r(.24f, .17f), r(.25f, .19f), r(.27f, .19f), r(.28f, .17f)).loft(BRASS, 28, 2f, r(.54f, .26f), r(.55f, .30f), r(.59f, .30f), r(.60f, .27f)).loft(TUFT, 28, 2f, r(.58f, .27f), r(.62f, .30f), r(.68f, .30f), r(.73f, .25f), r(.745f, .12f), r(.75f, 0));
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90 + 45, 0).tube(BRASS, 5, .012f, .012f, false, new float[] {0, .26f, -.04f}, new float[] {0, .26f, -.18f});
				}
			}
			case "armchair" -> seat(s, .46f, 1);
			case "sofa" -> seat(s, .98f, 2);
			case "bar" -> {
				s.move(0, .5f, .10f).box(WOOD, .501f, .46f, .30f, .01f).reset().move(0, 1.02f, .02f).box(DARK, .501f, .045f, .46f, .025f).reset().move(0, .965f, -.22f).box(BRASS, .501f, .018f, .035f, .012f).reset().move(0, .05f, -.16f).box(LACQUER, .501f, .05f, .05f, .01f);
				for (int i = -1; i <= 1; i++) {
					s.reset().move(i * .333f, 0, -.20f).loft(TUFT, 12, 2.4f, -100, 100, false, r(.14f, .155f, .05f), r(.90f, .155f, .05f));
				}
				for (int i = -1; i <= 1; i += 2) {
					s.reset().move(i * .1665f, .52f, -.23f).box(BRASS, .012f, .39f, .015f, .008f);
				}
				s.reset().move(0, .16f, -.36f).turn(0, 0, 90).loft(BRASS, 10, 2f, r(-.501f, .026f), r(.501f, .026f)).reset().tube(BRASS, 6, .016f, .016f, false, new float[] {0, .06f, -.2f}, new float[] {0, .10f, -.32f}, new float[] {0, .16f, -.36f});
			}
			case "bottle_shelf" -> {
				s.move(0, 1f, .46f).box(LACQUER, .501f, 1.0f, .04f, .005f).reset().move(0, 1f, .418f).decal(STAINED, 4, .47f, .94f, 0, false);
				for (int x = -1; x <= 1; x += 2) {
					s.reset().move(x * .475f, 1f, .30f).box(BRASS, .025f, 1f, .15f, .01f);
				}
				s.reset().move(0, 1.97f, .30f).box(BRASS, .501f, .03f, .17f, .012f);
				for (int row = 0; row < 4; row++) {
					float y = .04f + row * .48f;
					s.reset().move(0, y, .28f).box(row == 0 ? WOOD : CHROME, .46f, .018f, .14f, .006f);
					for (int i = 0; i < 6; i++) {
						int k = (row * 5 + i * 7) % 9;
						if (k == 4) {
							continue;
						}
						float w = .050f + .008f * (k % 3), h = .24f + .035f * (k % 4);
						s.reset().move(-.375f + i * .15f, y + .018f, .27f + .02f * (k % 2)).loft(new int[] {GREEN, AMBER, CLEAR, LACQUER, AMBER, GREEN, VELVET, CLEAR, AMBER}[k], 10, k % 2 == 0 ? 2f : 3.5f, r(0, 0), r(0, w), r(h * .55f, w), r(h * .70f, w * .4f), r(h * .95f, w * .33f)).loft(k % 3 == 0 ? BRASS : LACQUER, 8, 2f, r(h * .92f, w * .40f), r(h * 1.06f, w * .40f), r(h * 1.07f, 0)).loft(SHIRT, 8, k % 2 == 0 ? 2f : 3.5f, -60, 60, false, r(h * .12f, w * 1.03f), r(h * .42f, w * 1.03f));
					}
				}
			}
			case "display_stand" -> {
				s.move(0, .05f, 0).box(DARK, .44f, .05f, .44f, .02f).reset().move(0, .125f, 0).box(BRASS, .40f, .025f, .40f, .012f).reset().move(0, .175f, 0).box(LACQUER, .37f, .03f, .37f, .012f);
				s.reset().loft(BRASS, 24, 2f, r(.20f, .30f), r(.215f, .33f), r(.25f, .31f), r(.27f, .25f));
				fluted(s, .26f, .84f, .245f, MARBLE, 12);
				s.loft(BRASS, 24, 2f, r(.82f, .24f), r(.835f, .28f), r(.86f, .28f), r(.88f, .30f));
				s.loft(DARK, 32, 2f, r(.875f, .28f), r(.93f, .42f), r(1.00f, .44f), r(1.035f, .43f), r(1.035f, 0)).loft(BRASS, 32, 2f, r(.955f, .432f), r(.96f, .452f), r(.985f, .452f), r(.99f, .436f));
				// 위판: 붉은 벨벳과 둘레를 도는 빛
				s.loft(VELVET, 32, 2f, r(1.034f, .35f), r(1.05f, .33f), r(1.055f, 0)).loft(OPAL, 32, 2f, 0, 360, true, r(1.034f, .405f), r(1.05f, .395f), r(1.05f, .37f), r(1.034f, .36f));
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90, 0).move(0, .55f, -.262f).plate(BRASS, suit(i), .11f, .014f);
				}
			}
			case "girder" -> {
				// H 형강 기둥: 리벳 줄과 양쪽 날개
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(0, .5f, k * .20f).box(STEEL, .24f, .501f, .035f, .010f);
					for (int i = 0; i < 4; i++) {
						for (int j = -1; j <= 1; j += 2) {
							s.reset().move(j * .17f, .12f + i * .25f, k * .240f).ball(STEEL, .024f, .024f, .014f, 6, false);
						}
					}
				}
				s.reset().move(0, .5f, 0).box(DARK, .035f, .501f, .19f, .006f);
			}
			case "truss" -> {
				// 천장을 가로지르는 트러스 (x 방향)
				for (int k = 0; k < 2; k++) {
					s.reset().move(0, .08f + k * .84f, 0).box(STEEL, .501f, .055f, .09f, .012f);
				}
				for (int k = -1; k <= 1; k += 2) {
					s.reset().tube(STEEL, 6, .036f, .036f, false, new float[] {k * .5f, .10f, 0}, new float[] {0, .90f, 0});
					s.reset().move(k * .25f, .50f, -.045f).ball(BRASS, .035f, .035f, .02f, 8, false);
				}
			}
			case "conveyor" -> {
				// 고무 띠와 굴림대 (z 방향)
				s.move(0, .58f, 0).box(PATENT, .36f, .035f, .501f, .008f).reset().move(0, .40f, 0).box(PATENT, .36f, .025f, .501f, .008f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .42f, .52f, 0).box(STEEL, .05f, .12f, .501f, .012f).reset().move(k * .38f, .20f, 0).box(DARK, .05f, .20f, .06f, .010f).reset().move(k * .475f, .54f, 0).box(BRASS, .008f, .03f, .45f, .004f);
				}
				for (int i = -1; i <= 1; i++) {
					s.reset().move(0, .49f, i * .33f).turn(0, 0, 90).loft(CHROME, 12, 2f, r(-.37f, .055f), r(.37f, .055f));
				}
			}
			case "pipe" -> {
				s.loft(BRASS, 18, 2f, r(0, .17f), r(1, .17f)).loft(STEEL, 18, 2f, r(.40f, .17f), r(.40f, .225f), r(.60f, .225f), r(.60f, .17f));
				for (int i = 0; i < 6; i++) {
					s.reset().turn(0, i * 60, 0).move(0, .5f, -.225f).box(BRASS, .022f, .06f, .014f, .006f);
				}
			}
			case "robot_arm" -> {
				// 바닥에 박힌 조립 팔. 집게에 큐브 조각 하나
				s.loft(DARK, 26, 2f, r(0, .42f), r(.10f, .42f), r(.14f, .34f), r(.34f, .30f), r(.38f, .22f)).loft(BRASS, 26, 2f, r(.105f, .40f), r(.11f, .435f), r(.135f, .435f), r(.14f, .36f));
				s.reset().move(0, .52f, 0).turn(0, 0, 90).loft(AMBER, 20, 2f, r(-.20f, .19f), r(.20f, .19f));
				s.reset().tube(STEEL, 12, .13f, .10f, false, new float[] {0, .52f, 0}, new float[] {0, 1.10f, .26f}, new float[] {0, 1.62f, .20f}).move(0, 1.62f, .20f).turn(0, 0, 90).loft(AMBER, 18, 2f, r(-.15f, .15f), r(.15f, .15f));
				s.reset().tube(STEEL, 12, .10f, .07f, false, new float[] {0, 1.62f, .20f}, new float[] {0, 1.86f, -.22f}, new float[] {0, 1.72f, -.66f}).tube(BRASS, 6, .022f, .022f, false, new float[] {.10f, .70f, .12f}, new float[] {.13f, 1.30f, .34f}, new float[] {.10f, 1.72f, .06f});
				s.reset().move(0, 1.70f, -.68f).box(BRASS, .13f, .05f, .10f, .02f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().tube(CHROME, 8, .034f, .022f, false, new float[] {k * .10f, 1.68f, -.68f}, new float[] {k * .20f, 1.52f, -.68f}, new float[] {k * .15f, 1.36f, -.68f});
				}
				s.reset().move(0, 1.40f, -.68f).turn(0, 24, 0);
				sticker(s, .13f);
			}
			case "hook" -> {
				s.loft(DARK, 14, 2f, r(.90f, .10f), r(1f, .12f));
				for (int i = 0; i < 6; i++) {
					s.reset().move(0, .92f - i * .105f, 0).turn(0, i * 90, 0).tube(STEEL, 6, .016f, .016f, false, new float[] {-.03f, .05f, 0}, new float[] {.03f, .03f, 0}, new float[] {.03f, -.05f, 0}, new float[] {-.03f, -.06f, 0}, new float[] {-.03f, .05f, 0});
				}
				s.reset().move(0, .28f, 0).box(BRASS, .07f, .07f, .05f, .02f).reset().tube(STEEL, 10, .040f, .020f, false, new float[] {0, .24f, 0}, new float[] {.10f, .10f, 0}, new float[] {.02f, -.04f, 0}, new float[] {-.12f, .02f, 0}, new float[] {-.12f, .10f, 0});
			}
			case "factory_lamp" -> s.loft(DARK, 10, 2f, r(.62f, .022f), r(1f, .022f)).loft(LACQUER, 26, 2f, r(.30f, .40f), r(.34f, .40f), r(.50f, .22f), r(.62f, .10f), r(.66f, 0)).loft(BRASS, 26, 2f, r(.285f, .385f), r(.29f, .415f), r(.31f, .415f), r(.315f, .39f)).loft(OPAL, 18, 2f, 0, 360, true, r(.20f, 0), r(.22f, .11f), r(.32f, .17f), r(.36f, .15f));
			case "cube_crate" -> {
				s.move(0, .04f, 0).box(WOOD, .46f, .04f, .46f, .010f);
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90, 0).move(0, .28f, -.44f).box(WOOD, .46f, .11f, .025f, .008f).move(0, .28f, 0).box(WOOD, .46f, .10f, .025f, .008f).reset().turn(0, i * 90 + 45, 0).move(0, .36f, -.60f).box(DARK, .05f, .36f, .05f, .010f);
				}
				int[] at = {-2, -2, 1, -2, 2, 1, -1, 2, 2, 2, 0, 0, -2, 0};
				for (int i = 0; i < 7; i++) {
					s.reset().move(at[i * 2] * .12f, .62f + .09f * (i % 3), at[i * 2 + 1] * .12f).turn(i * 23, i * 47, i * 31);
					sticker(s, .13f);
				}
			}
			case "control_desk" -> {
				s.move(0, .40f, .10f).box(DARK, .47f, .40f, .30f, .03f).reset().move(0, .86f, .02f).turn(-32, 0, 0).box(STEEL, .47f, .05f, .30f, .02f);
				for (int i = 0; i < 4; i++) {
					s.reset().move(-.33f + i * .22f, .93f, -.06f).turn(-32, 0, 0).loft(BRASS, 14, 2f, r(0, .06f), r(.03f, .06f), r(.035f, .05f)).loft(i % 2 == 0 ? NEON_RED : NEON_GOLD, 12, 2f, 0, 360, true, r(.03f, .042f), r(.06f, .03f), r(.065f, 0));
				}
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .22f, 1.02f, .16f).turn(-32, 0, 0).loft(BRASS, 18, 2f, r(0, .12f), r(.04f, .12f), r(.045f, .10f)).loft(IVORY, 16, 2f, r(.042f, .10f), r(.044f, 0)).move(.02f, .05f, .02f).turn(0, k * 40, 0).box(LACQUER, .008f, .004f, .07f, .002f);
				}
				s.reset().tube(CHROME, 7, .02f, .02f, false, new float[] {.40f, .84f, -.10f}, new float[] {.42f, 1.10f, -.16f}).move(.42f, 1.12f, -.165f).ball(VELVET, .05f, .05f, .05f, 10, false);
			}
			case "press" -> {
				// 스티커 찍는 프레스 (키 3)
				s.move(0, .22f, 0).box(DARK, .62f, .22f, .48f, .03f).reset().move(0, .48f, 0).box(STEEL, .46f, .05f, .40f, .02f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .54f, 1.45f, 0).loft(CHROME, 16, 2f, r(-1.05f, .075f), r(1.05f, .075f)).loft(BRASS, 16, 2f, r(-1.05f, .12f), r(-.95f, .12f)).loft(BRASS, 16, 2f, r(.95f, .12f), r(1.05f, .12f));
				}
				s.reset().move(0, 2.62f, 0).box(DARK, .70f, .26f, .46f, .05f).reset().move(0, 2.92f, 0).loft(BRASS, 20, 2f, r(0, .24f), r(.12f, .22f), r(.16f, 0));
				s.reset().move(0, 1.95f, 0).loft(CHROME, 20, 2f, r(-.50f, .14f), r(.45f, .14f)).reset().move(0, 1.34f, 0).box(BRASS, .46f, .12f, .40f, .03f);
				s.reset().move(0, .66f, 0).turn(0, 20, 0);
				sticker(s, .15f);
				s.reset().move(0, 2.62f, -.47f).plate(BRASS, suit(1), .16f, .02f);
			}
			case "assembler" -> {
				// 조립대: 네 기둥 사이에 떠 있는 빈 틀. 불안정한 코어를 끼우면 골렘이 깨어난다
				s.loft(DARK, 8, 6f, new float[] {0, .48f, .48f}, new float[] {.16f, .48f, .48f}, new float[] {.20f, .42f, .42f}, new float[] {.20f, 0, 0}).loft(BRASS, 32, 2f, r(.195f, .36f), r(.23f, .34f), r(.23f, .28f), r(.20f, .27f)).loft(NEON_BLUE, 28, 2f, 0, 360, true, r(.205f, .265f), r(.215f, .26f), r(.215f, 0));
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90 + 45, 0).tube(STEEL, 8, .050f, .030f, false, new float[] {0, .18f, -.56f}, new float[] {0, .66f, -.62f}, new float[] {0, 1.12f, -.42f}).move(0, 1.14f, -.41f).ball(NEON_BLUE, .055f, .055f, .055f, 10, true).reset().turn(0, i * 90 + 45, 0).move(0, .62f, -.60f).box(BRASS, .07f, .05f, .05f, .015f);
				}
			}
			case "theatre_seat" -> {
				s.move(0, .40f, -.02f).box(TUFT, .36f, .09f, .32f, .05f).reset().move(0, .80f, .30f).turn(-8, 0, 0).box(TUFT, .37f, .42f, .07f, .05f).reset().move(0, 1.22f, .24f).turn(-8, 0, 0).box(WOOD, .39f, .035f, .085f, .02f).reset().move(0, 1.27f, .23f).plate(BRASS, suit(1), .07f, .02f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .43f, .30f, .06f).box(BRASS, .035f, .30f, .20f, .015f).reset().move(k * .43f, .62f, .02f).box(WOOD, .050f, .030f, .27f, .018f);
				}
			}
			case "footlight" -> {
				s.move(0, .06f, .10f).box(BRASS, .501f, .06f, .14f, .02f);
				for (int i = -1; i <= 1; i++) {
					s.reset().move(i * .333f, .10f, .06f).turn(-50, 0, 0).loft(BRASS, 16, 2f, r(0, .06f), r(.10f, .13f), r(.12f, .13f), r(.10f, .11f)).ball(BULB, .085f, .085f, .085f, 12, true);
				}
			}
			case "spotlight" -> {
				s.loft(DARK, 10, 2f, r(.80f, .05f), r(1f, .05f)).move(0, .80f, 0).box(DARK, .20f, .025f, .04f, .01f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .19f, .64f, 0).box(DARK, .015f, .17f, .035f, .008f);
				}
				s.reset().move(0, .50f, 0).turn(-128, 0, 0).loft(PATENT, 20, 2f, r(-.24f, 0), r(-.22f, .12f), r(.02f, .15f), r(.20f, .19f), r(.24f, .19f)).loft(BRASS, 20, 2f, r(.20f, .19f), r(.205f, .205f), r(.24f, .205f), r(.245f, .17f)).loft(OPAL, 18, 2f, 0, 360, true, r(.20f, .175f), r(.215f, 0));
			}
			case "hanging_puppet" -> {
				// 줄에 걸려 늘어진 인형
				s.move(0, .97f, 0).box(WOOD, .20f, .018f, .02f, .006f).reset().move(0, .97f, 0).box(WOOD, .02f, .018f, .16f, .006f);
				float[][] to = {{-.17f, .36f}, {.19f, .52f}, {0, .62f}};
				for (int i = 0; i < 3; i++) {
					s.reset().tube(IVORY, 4, .006f, .006f, false, new float[] {(i - 1) * .16f, .96f, 0}, new float[] {to[i][0], to[i][1], 0});
				}
				s.reset().move(0, .50f, -.01f).turn(24, 14, 10).ball(WOOD, .10f, .11f, .10f, 16, false).loft(VELVET, 14, 2f, r(.06f, .10f), r(.20f, .03f), r(.24f, 0)).move(-.035f, .02f, -.09f).ball(PATENT, .018f, .022f, .012f, 8, false).move(.07f, 0, 0).ball(PATENT, .018f, .022f, .012f, 8, false);
				s.reset().loft(VELVET, 16, 2.2f, r(.06f, .15f), r(.20f, .09f), r(.38f, .12f), r(.42f, .05f)).loft(GOLD, 16, 2.2f, r(.19f, .092f), r(.195f, .102f), r(.225f, .102f), r(.23f, .092f));
				s.reset().tube(WOOD, 7, .028f, .022f, false, new float[] {-.12f, .37f, 0}, new float[] {-.20f, .28f, -.02f}, new float[] {-.17f, .34f, -.05f}).tube(WOOD, 7, .028f, .022f, false, new float[] {.12f, .37f, 0}, new float[] {.22f, .42f, -.02f}, new float[] {.20f, .53f, -.02f}).tube(WOOD, 7, .032f, .024f, false, new float[] {-.05f, .08f, 0}, new float[] {-.07f, -.10f, -.04f}, new float[] {-.05f, -.28f, .02f}).tube(WOOD, 7, .032f, .024f, false, new float[] {.05f, .08f, 0}, new float[] {.08f, -.08f, -.06f}, new float[] {.09f, -.26f, -.02f});
			}
			case "prop_tree" -> {
				// 합판으로 오려 만든 나무 (키 3)
				float[][] crown = new float[36][];
				for (int i = 0; i < 36; i++) {
					double a = i * Math.PI / 18;
					float w = 1 + .14f * (float) Math.sin(a * 6);
					crown[i] = new float[] {(float) Math.sin(a) * w, (float) Math.cos(a) * w * 1.15f};
				}
				s.move(0, .75f, 0).box(WOOD, .11f, .75f, .03f, .01f).reset().move(0, 2.0f, 0).plate(LEAF, crown, .82f, .035f).reset().move(-.12f, 2.1f, -.055f).plate(GREEN, crown, .55f, .012f).reset().move(0, .05f, .16f).box(WOOD, .30f, .04f, .22f, .01f);
				for (int i = 0; i < 5; i++) {
					s.reset().move(-.45f + i * .23f, 1.75f + .36f * (i * 2 % 3), -.075f).plate(VELVET, suit(1), .09f, .012f);
				}
			}
			case "prop_cloud" -> {
				float[][] puff = {{-1f, -.3f}, {-1.05f, 0}, {-.8f, .22f}, {-.55f, .22f}, {-.45f, .5f}, {-.1f, .62f}, {.2f, .48f}, {.35f, .3f}, {.65f, .36f}, {.95f, .18f}, {1.05f, -.08f}, {.95f, -.3f}};
				float[][] back = new float[puff.length][];
				for (int i = 0; i < puff.length; i++) {
					back[i] = new float[] {-puff[i][0], puff[i][1]};
				}
				s.move(0, .5f, 0).plate(SHIRT, back, .72f, .03f).reset().move(.12f, .44f, -.045f).plate(PORCELAIN, puff, .46f, .012f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().tube(IVORY, 4, .008f, .008f, false, new float[] {k * .4f, .7f, 0}, new float[] {k * .4f, 2f, 0});
				}
			}
			case "opera_box" -> {
				// 특별석의 배부른 앞판
				s.loft(LACQUER, 16, 2f, -90, 90, false, new float[] {0, .50f, .14f, .34f}, new float[] {.18f, .501f, .40f, .34f}, new float[] {.55f, .501f, .52f, .34f}, new float[] {.86f, .501f, .44f, .34f}, new float[] {.92f, .501f, .48f, .34f});
				s.loft(BRASS, 16, 2f, -90, 90, false, new float[] {.86f, .501f, .45f, .34f}, new float[] {.88f, .501f, .52f, .34f}, new float[] {.97f, .501f, .52f, .34f}, new float[] {1.0f, .501f, .42f, .34f});
				s.reset().move(0, .56f, -.19f).plate(BRASS, suit(2), .16f, .02f).reset().tube(BRASS, 6, .022f, .022f, false, new float[] {-.42f, .74f, .06f}, new float[] {-.26f, .46f, -.10f}, new float[] {0, .30f, -.17f}, new float[] {.26f, .46f, -.10f}, new float[] {.42f, .74f, .06f});
			}
			case "bunting" -> {
				s.tube(IVORY, 5, .012f, .012f, false, new float[] {-.5f, .92f, 0}, new float[] {0, .76f, 0}, new float[] {.5f, .92f, 0});
				float[][] flag = {{-1, 1}, {1, 1}, {0, -1.3f}};
				for (int i = 0; i < 4; i++) {
					float x = -.375f + i * .25f;
					s.reset().move(x, .66f + .12f * Math.abs(x) * 1.6f, 0).plate(i % 2 == 0 ? VELVET : SHIRT, flag, .11f, .010f);
				}
			}
			case "balloons" -> {
				int[] skins = {VELVET, GOLD, PATENT, GREEN, SHIRT};
				float[][] at = {{0, 1.75f, 0}, {.24f, 1.52f, .08f}, {-.24f, 1.56f, .04f}, {.10f, 1.40f, -.20f}, {-.12f, 1.36f, .20f}};
				for (int i = 0; i < 5; i++) {
					s.reset().move(at[i][0], at[i][1], at[i][2]).loft(skins[i], 18, 2f, r(-.21f, .02f), r(-.16f, .07f), r(-.04f, .15f), r(.08f, .165f), r(.17f, .11f), r(.20f, 0));
					s.reset().tube(IVORY, 4, .006f, .006f, false, new float[] {at[i][0], at[i][1] - .20f, at[i][2]}, new float[] {at[i][0] * .4f, .8f, at[i][2] * .4f}, new float[] {0, .16f, 0});
				}
				s.reset().loft(GOLD, 16, 2f, r(0, .10f), r(.08f, .11f), r(.16f, .06f), r(.17f, 0));
			}
			case "battle_ring" -> {
				// 여덟모 받침, 붉은 기둥, 앞에 달린 황동 종
				s.loft(DARK, 8, 2f, r(0, .50f), r(.12f, .50f), r(.16f, .44f), r(.24f, .42f), r(.26f, 0)).loft(BRASS, 8, 2f, r(.12f, .505f), r(.125f, .52f), r(.15f, .52f), r(.155f, .46f));
				s.loft(TUFT, 24, 2f, r(.24f, .17f), r(.30f, .20f), r(.92f, .20f), r(.98f, .16f)).loft(BRASS, 24, 2f, r(.97f, .16f), r(1.0f, .22f), r(1.06f, .22f), r(1.10f, .12f), r(1.30f, .07f), r(1.52f, .06f), r(1.55f, 0));
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90, 0).move(0, .20f, -.425f).plate(GOLD, suit(i), .075f, .02f);
				}
				s.reset().tube(BRASS, 8, .030f, .030f, false, new float[] {0, .90f, -.14f}, new float[] {0, 1.02f, -.30f}, new float[] {0, .96f, -.38f}).move(0, .74f, -.38f).loft(GOLD, 28, 2f, r(0, .17f), r(.02f, .175f), r(.05f, .145f), r(.13f, .115f), r(.19f, .07f), r(.21f, 0)).move(0, -.01f, 0).ball(DARK, .035f, .045f, .035f, 12, false);
			}
			case "stage_box" -> {
				// 인형극 상자: 막이 열린 작은 무대. 입장권을 넣으면 인형술사가 나온다
				s.move(0, .34f, 0).box(WOOD, .46f, .34f, .40f, .03f).reset().move(0, .70f, 0).box(BRASS, .49f, .03f, .43f, .012f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .42f, 1.12f, 0).box(LACQUER, .05f, .40f, .34f, .015f).reset().move(k * .42f, 1.12f, -.35f).loft(BRASS, 12, 2f, r(-.40f, .05f), r(-.38f, .045f), r(.38f, .045f), r(.40f, .05f));
					s.reset().move(k * .28f, 1.10f, -.26f).loft(VELVET, 12, 3f, new float[] {-.36f, .09f, .05f}, new float[] {-.05f, .06f, .04f}, new float[] {.36f, .13f, .05f});
				}
				s.reset().move(0, 1.56f, 0).box(LACQUER, .50f, .07f, .40f, .02f).reset().move(0, 1.70f, -.30f).loft(BRASS, 24, 2f, new float[] {-.08f, .40f, .06f}, new float[] {.02f, .34f, .05f}, new float[] {.14f, .14f, .04f}, new float[] {.18f, 0, 0}).reset().move(0, 1.68f, -.37f).plate(VELVET, suit(0), .09f, .015f);
				s.reset().move(0, 1.12f, .30f).box(PATENT, .40f, .40f, .02f, .008f).reset().move(0, .78f, -.38f).box(BULB, .30f, .02f, .02f, .006f);
				for (int i = 0; i < 4; i++) {
					s.reset().move(-.24f + i * .16f, .36f, -.41f).plate(BRASS, suit(i), .055f, .012f);
				}
			}
			case "ring_curb" -> {
				s.move(0, .20f, 0).box(VELVET, .501f, .20f, .26f, .05f).reset().move(0, .42f, 0).box(BRASS, .501f, .030f, .29f, .02f);
				for (int i = -1; i <= 1; i += 2) {
					s.reset().move(i * .25f, .21f, -.262f).plate(i < 0 ? GOLD : SHIRT, new float[][] {{0, 1}, {.29f, .29f}, {1, 0}, {.29f, -.29f}, {0, -1}, {-.29f, -.29f}, {-1, 0}, {-.29f, .29f}}, .13f, .014f);
				}
			}
			case "rope_post" -> {
				post(s);
				s.reset().tube(VELVET, 10, .036f, .036f, false, new float[] {.06f, .86f, 0}, new float[] {.45f, .62f, 0}, new float[] {1.0f, .50f, 0}, new float[] {1.55f, .62f, 0}, new float[] {1.94f, .86f, 0}).move(.07f, .86f, 0).ball(BRASS, .05f, .05f, .05f, 10, false).reset().move(1.93f, .86f, 0).ball(BRASS, .05f, .05f, .05f, 10, false);
			}
			case "planter" -> {
				s.loft(BRASS, 20, 2f, r(0, 0), r(0, .30f), r(.05f, .32f), r(.10f, .28f)).loft(DARK, 20, 2f, r(.08f, .28f), r(.35f, .36f), r(.58f, .40f)).loft(BRASS, 20, 2f, r(.55f, .40f), r(.57f, .43f), r(.64f, .43f), r(.65f, .36f), r(.60f, .34f)).loft(SOIL, 20, 2f, r(.60f, .37f), r(.61f, 0));
				s.reset().tube(LEATHER, 9, .06f, .035f, false, new float[] {0, .58f, 0}, new float[] {.05f, 1.0f, .02f}, new float[] {-.02f, 1.5f, -.02f});
				for (int i = 0; i < 11; i++) {
					float a = i * 137.5f, len = .78f + .12f * (i % 3), up = i % 3 == 0 ? .42f : .20f;
					frond(s.reset().move(-.02f, 1.48f + .02f * (i % 3), -.02f).turn(0, a, 0), len, up);
				}
			}
			case "cashier" -> {
				s.move(0, .5f, .02f).box(WOOD, .501f, .5f, .28f, .01f).reset().move(0, 1.02f, -.06f).box(DARK, .501f, .045f, .42f, .02f);
				frame(s, 0, .5f, -.27f, .40f, .36f, .016f);
				s.reset().move(0, .5f, -.28f).plate(BRASS, suit(3), .12f, .014f);
				for (int x = -1; x <= 1; x += 2) {
					s.reset().move(x * .47f, 1.55f, .02f).box(BRASS, .035f, .5f, .05f, .012f);
				}
				for (int i = -3; i <= 3; i++) {
					s.reset().move(i * .12f, 0, .02f).loft(BRASS, 6, 2f, r(Math.abs(i) < 2 ? 1.34f : 1.05f, .014f), r(1.80f, .014f));
				}
				s.reset().tube(BRASS, 6, .018f, .018f, false, new float[] {-.24f, 1.05f, .02f}, new float[] {-.24f, 1.24f, .02f}, new float[] {0, 1.36f, .02f}, new float[] {.24f, 1.24f, .02f}, new float[] {.24f, 1.05f, .02f});
				s.reset().move(0, 1.90f, .02f).box(WOOD, .501f, .12f, .08f, .02f).move(0, 0, -.085f).plate(BRASS, suit(2), .07f, .012f);
			}
			case "vault_door" -> vault(s);
			case "chip_pile" -> {
				int seed = 3;
				for (int i = 0; i < 9; i++) {
					float a = i * 137.5f * (float) Math.PI / 180f, d = .12f * (float) Math.sqrt(i);
					int n = 9 - i + (i * 5) % 4;
					for (int k = 0; k < n; k++) {
						s.reset().move((float) Math.cos(a) * d + .008f * ((seed * 7) % 5 - 2), k * .040f, (float) Math.sin(a) * d + .008f * ((seed * 3) % 5 - 2)).loft(new int[] {VELVET, LACQUER, SHIRT, BRASS, FELT}[(seed++ * 3 + i) % 5], 14, 2f, r(0, .10f), r(.004f, .105f), r(.034f, .105f), r(.038f, .098f), r(.038f, 0));
					}
				}
				for (int i = 0; i < 7; i++) {
					s.reset().move(-.38f + (i * 29 % 77) / 100f, .01f, .30f - (i * 41 % 67) / 100f).turn(i * 7, i * 50, i * 5).loft(i % 2 == 0 ? VELVET : BRASS, 14, 2f, r(0, .10f), r(.034f, .105f), r(.038f, 0));
				}
			}
			case "gold_pile" -> {
				for (int layer = 0; layer < 3; layer++) {
					for (int i = 0; i < 4 - layer; i++) {
						for (int k = 0; k < 2; k++) {
							s.reset().move((i - (3 - layer) / 2f) * .24f, .055f + layer * .105f, (k - .5f) * .44f).turn(0, (i * 7 + k * 5 + layer * 3) % 9 - 4, 0).loft(BRASS, 4, 9f, r(-.05f, 0, 0), r(-.05f, .115f, .21f), r(.05f, .085f, .18f), r(.05f, 0, 0));
						}
					}
				}
			}
			case "curtain" -> {
				for (int i = 0; i < 4; i++) {
					s.reset().move(-.375f + i * .25f, 0, .36f).loft(VELVET, 8, 2f, -110, 110, false, r(-.001f, .135f, .11f), r(1.001f, .135f, .11f));
				}
			}
			case "spade_statue" -> {
				s.move(0, .20f, 0).box(DARK, .46f, .20f, .46f, .02f).reset().move(0, .44f, 0).box(BRASS, .40f, .045f, .40f, .02f).reset().move(0, .80f, 0).box(MARBLE, .32f, .33f, .32f, .02f).reset().move(0, 1.16f, 0).box(BRASS, .38f, .04f, .38f, .02f);
				s.reset().move(0, .82f, -.325f).plate(BRASS, suit(1), .14f, .012f).reset().move(0, 2.02f, 0).plate(LACQUER, suit(0), .80f, .16f).plate(BRASS, suit(0), .62f, .185f).plate(LACQUER, suit(0), .48f, .205f);
				s.reset().loft(BRASS, 16, 2f, r(1.18f, .26f), r(1.22f, .24f), r(1.30f, .10f), r(1.42f, .08f));
			}
			case "sunburst" -> {
				// 문 위의 햇살 장식: 폭 5, 높이 2
				for (int i = 0; i <= 12; i++) {
					float a = -90 + 15 * i, len = i % 2 == 0 ? 2.35f : 1.85f;
					s.reset().move(0, .02f, .40f).turn(0, 0, a).plate(i % 2 == 0 ? BRASS : LACQUER, new float[][] {{-.035f, .55f}, {.035f, .55f}, {.17f, len}, {0, len + .14f}, {-.17f, len}}, 1f, i % 2 == 0 ? .055f : .035f);
				}
				s.reset().move(0, 0, .40f);
				arc(s, .55f, .10f, .10f, BRASS);
				arc(s, .36f, .05f, .12f, BULB);
				s.reset().move(0, .12f, .30f).plate(BRASS, suit(0), .24f, .05f);
			}
			case "grand_door" -> {
				// 활짝 열린 문 한 짝: 높이 4
				s.move(.44f, 2f, -.05f).box(LACQUER, .06f, 2f, .46f, .02f);
				for (int side = -1; side <= 1; side += 2) {
					for (int k = 0; k < 3; k++) {
						s.reset().move(.44f + side * .062f, .75f + k * 1.25f, -.05f).turn(0, 90, 0);
						s.plate(BRASS, new float[][] {{-.36f, -.52f}, {.36f, -.52f}, {.36f, .52f}, {-.36f, .52f}}, 1f, .010f).plate(k == 1 ? AMBER : GREEN, new float[][] {{-.30f, -.46f}, {.30f, -.46f}, {.30f, .46f}, {-.30f, .46f}}, 1f, .016f).plate(BRASS, suit((k + side + 4) % 4), .20f, .024f);
					}
					s.reset().move(.44f + side * .10f, 2f, -.40f).loft(BRASS, 10, 2f, r(-.35f, .022f), r(.35f, .022f));
				}
			}
			case "fallen_chandelier" -> {
				s.move(0, .28f, 0).turn(24, 30, 16).loft(BRASS, 16, 2f, r(-.22f, 0), r(-.12f, .06f), r(-.05f, .15f), r(.05f, .19f), r(.12f, .12f), r(.30f, .06f), r(.38f, .10f), r(.60f, .03f));
				for (int i = 0; i < 9; i++) {
					s.reset().move(0, .28f, 0).turn(24, 30, 16).turn(0, i * 40, 0).tube(BRASS, 6, .024f, .018f, false, new float[] {0, 0, -.12f}, new float[] {.02f * (i % 3), -.16f, -.5f}, new float[] {.05f * (i % 3 - 1), -.06f + .03f * (i % 4), -.95f});
				}
				for (int i = 0; i < 16; i++) {
					float a = i * 2.4f, d = .35f + .055f * i;
					s.reset().move((float) Math.cos(a) * d, .02f, (float) Math.sin(a) * d).turn(i * 31, i * 47, i * 13).plate(i % 3 == 0 ? OPAL : CLEAR, new float[][] {{-1, -.6f}, {.9f, -.8f}, {.3f, 1f}}, .06f + .02f * (i % 3), .008f);
				}
			}
			case "lattice" -> {
				// 접이식 승강기 문: 마름모로 엇갈린 황동 살
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .47f, .5f, 0).box(BRASS, .032f, .501f, .055f, .010f);
				}
				for (int i = 0; i < 3; i++) {
					for (int k = -1; k <= 1; k += 2) {
						float x = -.312f + i * .312f;
						s.reset().tube(BRASS, 4, .017f, .017f, false, new float[] {x - .156f, 0, k * .016f}, new float[] {x + (k > 0 ? .156f : -.156f), .5f, k * .016f}, new float[] {x - .156f, 1, k * .016f});
						s.reset().tube(BRASS, 4, .017f, .017f, false, new float[] {x + .156f, 0, k * .016f}, new float[] {x + (k > 0 ? -.156f : .156f), .5f, k * .016f}, new float[] {x + .156f, 1, k * .016f});
					}
				}
				for (int i = 0; i < 4; i++) {
					s.reset().move(-.468f + i * .312f, .5f, -.03f).ball(BRASS, .034f, .034f, .020f, 8, false);
				}
			}
			case "sign_safe", "sign_risk" -> {
				boolean risk = name.equals("sign_risk");
				int lit = risk ? NEON_RED : GREEN;
				s.move(0, .52f, .42f).box(DARK, 1.25f, .50f, .07f, .06f);
				frame(s, 0, .52f, .34f, 1.18f, .44f, .030f);
				s.reset().move(risk ? 0 : 0, .54f, .33f).plateAs(lit, suit(risk ? 2 : 1), .33f, .020f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .62f, .53f, .33f).plateAs(lit, suit(risk ? 2 : 1), .19f, .016f).reset().move(k * .95f, .53f, .33f).plateAs(lit, suit(risk ? 2 : 1), .11f, .014f);
				}
				for (int k = -1; k <= 1; k += 2) {
					s.reset().tube(lit, 6, .020f, .020f, true, new float[] {-1.08f, .53f + k * .36f, .33f}, new float[] {0, .53f + k * .39f, .33f}, new float[] {1.08f, .53f + k * .36f, .33f});
				}
			}
			case "fish_tank" -> {
				s.move(0, .13f, .06f).box(WOOD, .501f, .13f, .44f, .02f).reset().move(0, .28f, .06f).box(BRASS, .501f, .025f, .45f, .01f).reset().move(0, 1.93f, .06f).box(BRASS, .501f, .07f, .45f, .02f);
				// 뒤쪽은 짙은 물, 앞은 유리
				s.reset().move(0, 1.08f, .42f).box(NEON_BLUE, .50f, .79f, .02f, .004f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .488f, 1.08f, -.37f).box(BRASS, .014f, .80f, .014f, .004f);
				}
				s.reset().move(0, 1.80f, .06f).box(NEON_BLUE, .49f, .012f, .40f, .004f);
				s.reset().loft(SOIL, 12, 4f, r(.30f, .49f, .38f), r(.36f, .47f, .36f), r(.38f, 0, 0));
				for (int i = 0; i < 4; i++) {
					// 물풀
					float x = -.36f + i * .24f, z = .10f + .16f * (i % 2);
					s.reset().tube(LEAF, 5, .030f, .006f, false, new float[] {x, .34f, z}, new float[] {x + .06f, .62f, z - .03f}, new float[] {x - .05f, .92f + .12f * (i % 3), z}, new float[] {x + .03f, 1.18f + .16f * (i % 3), z - .02f});
				}
				float[][] fish = {{-.22f, 1.25f, -.05f, 1, NEON_GOLD}, {.20f, .95f, .05f, -1, NEON_RED}, {.05f, 1.55f, .12f, 1, OPAL}};
				for (float[] f : fish) {
					s.reset().move(f[0], f[1], f[2]).loft((int) f[4], 10, 2f, r(-.055f, 0, 0), r(-.03f, .10f, .022f), r(0, .13f, .030f), r(.03f, .10f, .022f), r(.055f, 0, 0));
					s.reset().move(f[0] - f[3] * .15f, f[1], f[2]).plateAs((int) f[4], new float[][] {{f[3] * .5f, 0}, {-f[3] * .8f, .8f}, {-f[3] * .4f, 0}, {-f[3] * .8f, -.8f}}, .085f, .008f);
				}
				for (int i = 0; i < 5; i++) {
					s.reset().move(.30f + .03f * (i % 2), .7f + i * .22f, -.12f).ball(CLEAR, .022f, .022f, .022f, 6, false);
				}
			}
			case "lift_panel" -> {
				s.move(0, .53f, .44f).box(BRASS, .25f, .40f, .06f, .03f).reset().move(0, .53f, .385f).box(DARK, .19f, .33f, .015f, .012f);
				s.reset().move(0, .66f, .365f).plateAs(OPAL, new float[][] {{-1, -.75f}, {1, -.75f}, {0, 1}}, .085f, .012f).reset().move(0, .40f, .365f).plateAs(AMBER, new float[][] {{-1, .75f}, {0, -1}, {1, .75f}}, .085f, .012f);
				frame2(s, 0, .53f, .37f, .17f, .30f);
			}
			case "train_seat" -> {
				s.move(0, .24f, .03f).box(WOOD, .49f, .20f, .40f, .03f).reset().move(0, .47f, .0f).box(TUFT, .485f, .085f, .42f, .07f);
				s.reset().move(0, .95f, .36f).turn(-6, 0, 0).box(TUFT, .485f, .44f, .085f, .07f).reset().move(0, 1.42f, .41f).turn(-6, 0, 0).box(BRASS, .49f, .035f, .055f, .02f);
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .455f, .70f, .02f).box(WOOD, .045f, .035f, .38f, .02f).move(0, -.13f, -.32f).box(BRASS, .020f, .12f, .020f, .006f);
				}
			}
			case "train_window" -> {
				for (int k = -1; k <= 1; k += 2) {
					s.reset().move(k * .47f, .5f, .42f).box(WOOD, .032f, .501f, .08f, .012f).reset().move(k * .425f, .5f, .40f).box(BRASS, .014f, .47f, .05f, .005f);
					s.reset().move(0, .5f + k * .47f, .42f).box(WOOD, .501f, .032f, .08f, .012f).reset().move(0, .5f + k * .43f, .40f).box(BRASS, .43f, .012f, .05f, .005f);
				}
				// 위쪽에 묶인 커튼 자락
				s.reset().move(-.40f, .80f, .33f).turn(0, 0, 14).box(TUFT, .065f, .19f, .030f, .025f).reset().move(.40f, .80f, .33f).turn(0, 0, -14).box(TUFT, .065f, .19f, .030f, .025f);
			}
			case "luggage" -> {
				float[][] bags = {{0, .19f, 0, .40f, .18f, .27f, 0}, {-.04f, .52f, .02f, .33f, .14f, .22f, 9}, {.06f, .75f, .0f, .22f, .085f, .17f, -14}};
				int[] skins = {LEATHER, WOOD, VELVET};
				for (int i = 0; i < 3; i++) {
					float[] b = bags[i];
					s.reset().move(b[0], b[1], b[2]).turn(0, b[6], 0).box(skins[i], b[3], b[4], b[5], .04f).box(BRASS, b[3] + .006f, .014f, b[5] + .006f, .004f);
					for (int k = -1; k <= 1; k += 2) {
						s.reset().move(b[0], b[1], b[2]).turn(0, b[6], 0).move(k * b[3] * .55f, 0, 0).box(DARK, .028f, b[4] + .008f, b[5] + .008f, .006f);
					}
					s.reset().move(b[0], b[1], b[2]).turn(0, b[6], 0).tube(DARK, 5, .016f, .016f, false, new float[] {-.09f, b[4] * .2f, -b[5] - .01f}, new float[] {-.07f, b[4] * .2f, -b[5] - .06f}, new float[] {.07f, b[4] * .2f, -b[5] - .06f}, new float[] {.09f, b[4] * .2f, -b[5] - .01f});
				}
			}
			case "coal_pile" -> {
				java.util.Random random = new java.util.Random(5);
				for (int i = 0; i < 34; i++) {
					float a = random.nextFloat() * 6.28f, d = (float) Math.sqrt(random.nextFloat()) * .42f, y = .06f + (.46f - d) * .95f * random.nextFloat();
					s.reset().move((float) Math.cos(a) * d, y, (float) Math.sin(a) * d).turn(random.nextInt(90), random.nextInt(90), random.nextInt(90)).box(i % 9 == 0 ? AMBER : PATENT, .07f + .05f * random.nextFloat(), .06f + .04f * random.nextFloat(), .08f, .025f);
				}
			}
			case "ghost_lamp" -> {
				// 천장에 매달린 차장의 등
				s.tube(BRASS, 5, .016f, .016f, false, new float[] {0, 1.0f, 0}, new float[] {0, .80f, 0});
				s.loft(BRASS, 12, 2f, r(.80f, 0), r(.79f, .05f), r(.70f, .15f), r(.66f, .17f), r(.655f, 0)).loft(GREEN, 12, 2f, r(.655f, .11f), r(.55f, .145f), r(.42f, .145f), r(.33f, .10f)).loft(BRASS, 12, 2f, r(.34f, 0), r(.335f, .15f), r(.28f, .16f), r(.25f, .08f), r(.22f, 0));
				for (int i = 0; i < 4; i++) {
					s.reset().turn(0, i * 90, 0).tube(BRASS, 4, .011f, .011f, false, new float[] {0, .67f, -.15f}, new float[] {0, .50f, -.165f}, new float[] {0, .32f, -.14f});
				}
			}
			case "rubble" -> {
				for (int i = 0; i < 11; i++) {
					float a = i * 2.4f, d = .10f * (float) Math.sqrt(i * 2.2f), k = .17f - .010f * i;
					s.reset().move((float) Math.cos(a) * d, k * .6f, (float) Math.sin(a) * d).turn(i * 37, i * 53, i * 29).box(i % 4 == 0 ? BRASS : i % 3 == 0 ? DARK : MARBLE, k, k * .7f, k * .85f, .02f);
				}
				for (int i = 0; i < 5; i++) {
					s.reset().move(-.4f + i * .2f, .012f, .35f - (i * 3 % 5) * .17f).turn(-90, i * 40, 0).decal(SHIRT, 1, .09f, .125f, 0, false).move(0, 0, -.001f).plate(i % 2 == 0 ? VELVET : LACQUER, suit(i % 4), .042f, .001f);
				}
			}
			case "piano" -> piano(s);
			case "railing" -> {
				s.move(0, 1.0f, .42f).box(BRASS, .501f, .035f, .055f, .02f).reset().move(0, .06f, .42f).box(BRASS, .501f, .025f, .04f, .012f);
				for (int i = -1; i <= 1; i += 2) {
					s.reset().move(i * .25f, .53f, .42f);
					frame2(s, i * .25f, .53f, .42f, .20f, .40f);
					s.reset().move(i * .25f, .53f, .42f).plate(BRASS, suit(i < 0 ? 0 : 2), .11f, .02f);
				}
			}
			case "gears" -> {
				// 벽 속의 톱니 장치 (Create 가 없을 때의 장식)
				gear(s.reset().move(-.12f, .56f, .40f), .36f, 14, BRASS);
				gear(s.reset().move(.33f, .20f, .37f), .20f, 9, CHROME);
				gear(s.reset().move(.30f, .84f, .43f), .17f, 8, BRASS);
			}
			default -> throw new IllegalArgumentException(name);
		}
		return s.done();
	}

	// ---- 되풀이되는 조각 -----------------------------------------------------------

	/** 큐브 조각 하나: 검은 몸에 여섯 색 딱지. */
	private static void sticker(Sculpt s, float half) {
		s.box(PATENT, half, half, half, half * .22f);
		int[] skins = {LEAF, IVORY, VELVET, SHIRT, GOLD, GREEN};
		for (int i = 0; i < 6; i++) {
			float x = i == 4 ? 90 : i == 5 ? -90 : 0, y = i < 4 ? i * 90 : 0;
			s.turn(x, y, 0).move(0, 0, -half * .98f).box(skins[i], half * .74f, half * .74f, half * .06f, half * .05f).move(0, 0, half * .98f).turn(0, -y, 0).turn(-x, 0, 0);
		}
	}

	private static void frame(Sculpt s, float x, float y, float z, float w, float h, float t) {
		for (int k = -1; k <= 1; k += 2) {
			s.reset().move(x, y + k * h, z).box(BRASS, w + t, t, t, t * .5f).reset().move(x + k * w, y, z).box(BRASS, t, h, t, t * .5f);
		}
	}

	private static void frame2(Sculpt s, float x, float y, float z, float w, float h) {
		s.reset().tube(BRASS, 4, .017f, .017f, false, new float[] {x - w, y - h, z}, new float[] {x - w * .3f, y - h * .2f, z}, new float[] {x - w, y + h * .5f, z}, new float[] {x, y + h, z});
		s.reset().tube(BRASS, 4, .017f, .017f, false, new float[] {x + w, y - h, z}, new float[] {x + w * .3f, y - h * .2f, z}, new float[] {x + w, y + h * .5f, z}, new float[] {x, y + h, z});
	}

	private static void arc(Sculpt s, float radius, float thick, float deep, int cell) {
		float[][] p = new float[9][];
		for (int i = 0; i < 9; i++) {
			double a = Math.PI * i / 8;
			p[i] = new float[] {(float) Math.cos(a) * radius, (float) Math.sin(a) * radius, -deep * .5f};
		}
		s.tube(cell, 8, thick * .6f, thick * .6f, cell == BULB, p);
	}

	private static void post(Sculpt s) {
		s.loft(BRASS, 20, 2f, r(0, 0), r(0, .19f), r(.03f, .20f), r(.06f, .12f), r(.09f, .04f), r(.84f, .032f), r(.86f, .055f), r(.92f, .055f), r(.94f, .03f)).move(0, 1.0f, 0).ball(BRASS, .065f, .065f, .065f, 14, false);
	}

	private static void seat(Sculpt s, float w, int cushions) {
		s.move(0, .16f, .02f).box(WOOD, w - .02f, .07f, .40f, .02f);
		for (int x = -1; x <= 1; x += 2) {
			for (int z = -1; z <= 1; z += 2) {
				s.reset().move(x * (w - .10f), 0, z * .32f).loft(BRASS, 8, 2f, r(0, .025f), r(.10f, .04f));
			}
			// 둥글게 말린 팔걸이
			s.reset().move(x * (w - .08f), .42f, .02f).box(TUFT, .085f, .24f, .41f, .05f).reset().move(x * (w - .08f), .66f, .02f).turn(-90, 0, 0).loft(TUFT, 16, 2f, r(-.42f, 0), r(-.42f, .105f), r(.40f, .105f), r(.40f, 0)).reset().move(x * (w - .08f), .66f, -.405f).turn(-90, 0, 0).loft(BRASS, 14, 2f, r(-.01f, .05f), r(.012f, .045f), r(.02f, 0));
		}
		float each = (w * 2 - .34f) / cushions;
		for (int i = 0; i < cushions; i++) {
			s.reset().move(-w + .17f + each * (i + .5f), .33f, -.05f).box(TUFT, each / 2 - .008f, .11f, .34f, .05f);
		}
		s.reset().move(0, .70f, .34f).turn(-9, 0, 0).box(TUFT, w - .05f, .40f, .10f, .07f).reset().move(0, 1.10f, .40f).box(BRASS, w - .08f, .022f, .045f, .014f);
	}

	private static void frond(Sculpt s, float length, float up) {
		s.plateLeaf(length, up);
	}

	private static void gear(Sculpt s, float radius, int teeth, int cell) {
		float[][] p = new float[teeth * 4][];
		for (int i = 0; i < teeth * 4; i++) {
			double a = Math.PI * 2 * (i - .5) / (teeth * 4);
			float k = i % 4 < 2 ? 1f : .82f;
			p[i] = new float[] {(float) Math.cos(a) * k, (float) Math.sin(a) * k};
		}
		s.plate(cell, p, radius, .045f).plate(LACQUER, circle(18), radius * .58f, .052f).plate(cell, circle(12), radius * .24f, .075f);
		for (int i = 0; i < 4; i++) {
			s.turn(0, 0, 45).plate(cell, new float[][] {{-.10f, -.62f}, {.10f, -.62f}, {.10f, .62f}, {-.10f, .62f}}, radius, .058f);
		}
	}

	static float[][] circle(int n) {
		float[][] p = new float[n][];
		for (int i = 0; i < n; i++) {
			p[i] = new float[] {(float) Math.cos(Math.PI * 2 * i / n), (float) Math.sin(Math.PI * 2 * i / n)};
		}
		return p;
	}

	/** 슬롯머신 몸. 릴 셋은 따로 그린다 (SlotDrawer). 높이 2. */
	static void slot(Sculpt s) {
		s.move(0, .07f, .02f).box(LACQUER, .46f, .07f, .40f, .02f).reset().move(0, .48f, .04f).box(VELVET, .43f, .36f, .36f, .05f);
		s.reset().move(0, .48f, -.325f).box(BRASS, .34f, .26f, .012f, .01f).reset().move(0, .48f, -.340f).decal(PAYTABLE, 1, .31f, .235f, 0, false);
		// 비스듬한 조작대와 단추
		s.reset().move(0, .93f, -.18f).turn(-24, 0, 0).box(DARK, .45f, .07f, .26f, .03f);
		for (int i = 0; i < 4; i++) {
			s.reset().move(-.27f + i * .18f, .985f, -.24f).turn(-24, 0, 0).loft(BRASS, 12, 2f, r(0, .055f), r(.03f, .055f), r(.032f, .04f)).loft(i == 3 ? NEON_RED : NEON_GOLD, 12, 2f, r(.02f, .038f), r(.045f, .038f), r(.052f, .02f), r(.053f, 0));
		}
		// 릴 창이 있는 몸통: 가운데가 뚫린 네 토막
		s.reset().move(0, 1.03f, .10f).box(VELVET, .43f, .10f, .30f, .03f).reset().move(0, 1.68f, .10f).box(VELVET, .43f, .10f, .30f, .03f).reset().move(0, 1.36f, .30f).box(LACQUER, .42f, .30f, .10f, .02f);
		for (int x = -1; x <= 1; x += 2) {
			s.reset().move(x * .385f, 1.36f, .10f).box(VELVET, .055f, .30f, .30f, .02f).reset().move(x * .128f, 1.36f, -.15f).box(BRASS, .014f, .235f, .03f, .008f);
		}
		frame(s, 0, 1.36f, -.205f, .345f, .235f, .022f);
		// 머리 간판: 전구 띠와 JACKPOT
		s.reset().move(0, 1.93f, .10f).box(BRASS, .46f, .17f, .20f, .06f).reset().move(0, 1.93f, -.104f).banner(.40f, .115f);
		for (int i = 0; i < 9; i++) {
			s.reset().move(-.40f + i * .10f, 2.12f, .0f).ball(LAMPS + i % 4, .030f, .030f, .030f, 6, false);
		}
		// 동전 접시
		s.reset().move(0, .17f, -.37f).box(CHROME, .24f, .025f, .09f, .015f).reset().move(0, .23f, -.445f).box(CHROME, .24f, .05f, .014f, .008f);
	}

	/** 당기는 손잡이. 원점 = 축. */
	static Sculpt lever() {
		return new Sculpt().move(.04f, 0, 0).turn(0, 0, -90).loft(BRASS, 14, 2f, r(-.05f, 0), r(-.05f, .075f), r(.05f, .075f), r(.06f, 0)).reset().tube(CHROME, 9, .024f, .020f, false, new float[] {.08f, .02f, 0}, new float[] {.10f, .22f, 0}, new float[] {.10f, .46f, 0}).move(.10f, .52f, 0).ball(VELVET, .075f, .075f, .075f, 16, false).done();
	}

	/** 릴 하나: 그림 여섯이 둘러진 원통. 축 = x, 반지름 .26 */
	static Sculpt reel() {
		Sculpt s = new Sculpt();
		for (int i = 0; i < 6; i++) {
			s.reset().turn(i * 60, 0, 0).move(0, 0, -.225f).turn(0, 0, 0).decalTall(REEL + i, .112f, .131f);
		}
		return s.done();
	}

	private static void vault(Sculpt s) {
		// 둥근 금고문: 지름 3, 활짝 열린 문짝이 왼쪽으로 젖혀져 있다. 뒤의 네모난 구멍은 네 귀의 판이 가린다
		for (int i = 0; i < 4; i++) {
			float[][] corner = new float[9][];
			corner[0] = new float[] {1.62f, 1.62f};
			corner[1] = new float[] {.0f, 1.62f};
			for (int k = 0; k <= 5; k++) {
				double a = Math.PI / 2 * (1 - k / 5.0);
				corner[k + 2] = new float[] {1.30f * (float) Math.cos(a), 1.30f * (float) Math.sin(a)};
			}
			corner[8] = new float[] {1.62f, .0f};
			s.reset().move(0, 1.5f, .44f).turn(0, 0, i * 90).plate(STEEL, corner, 1f, .05f);
		}
		ring(s.reset().move(0, 1.5f, .22f), 1.45f, 1.22f, .28f, CHROME, 40);
		ring(s.reset().move(0, 1.5f, .02f), 1.50f, 1.38f, .06f, BRASS, 40);
		for (int i = 0; i < 16; i++) {
			s.reset().move(0, 1.5f, -.07f).turn(0, 0, i * 22.5f).move(0, 1.30f, 0).turn(-90, 0, 0).loft(BRASS, 8, 2f, r(0, .045f), r(.03f, .045f), r(.045f, .02f), r(.046f, 0));
		}
		s.reset().move(-1.42f, 1.5f, -.13f).turn(0, 72, 0).move(1.22f, 0, 0);
		s.plate(CHROME, circle(40), 1.20f, .20f).move(0, 0, -.02f).plate(STEEL, circle(36), 1.02f, .22f).plate(BRASS, circle(30), .55f, .235f).plate(CHROME, circle(26), .42f, .25f);
		for (int i = 0; i < 5; i++) {
			s.turn(0, 0, 72).move(0, 0, -.30f).tube(BRASS, 8, .030f, .024f, false, new float[] {0, 0, 0}, new float[] {0, .20f, -.03f}, new float[] {0, .42f, 0}).move(0, .45f, 0).ball(BRASS, .055f, .055f, .055f, 10, false).move(0, -.45f, .30f);
		}
		s.move(0, 0, -.31f).ball(BRASS, .10f, .10f, .07f, 14, false);
	}

	private static void ring(Sculpt s, float outer, float inner, float half, int cell, int sides) {
		s.turn(-90, 0, 0).loft(cell, sides, 2f, r(-half, inner), r(-half, outer), r(half, outer), r(half, inner), r(-half, inner));
	}

	private static void piano(Sculpt s) {
		// 그랜드 피아노: 폭 1.7, 깊이 2.2, 뚜껑은 비스듬히 열렸다
		float[][] body = {{-.85f, -.62f}, {.85f, -.62f}, {.85f, .30f}, {.60f, .62f}, {.25f, .80f}, {.02f, 1.10f}, {-.20f, 1.42f}, {-.52f, 1.50f}, {-.85f, 1.30f}};
		float[][] flat = new float[body.length][];
		for (int i = 0; i < body.length; i++) {
			flat[i] = new float[] {body[i][0], -body[i][1]};
		}
		s.move(0, .82f, 0).turn(-90, 0, 0).plate(LACQUER, flat, 1f, .16f);
		s.reset().move(0, .985f, 0).turn(-90, 0, 0).plate(BRASS, flat, .86f, .012f);
		s.reset().move(-.84f, .98f, 0).turn(0, 0, 38).turn(-90, 0, 0).move(.84f, 0, 0).plate(LACQUER, flat, 1f, .022f);
		s.reset().move(0, .79f, -.80f).box(LACQUER, .85f, .09f, .20f, .02f).reset().move(0, .886f, -.80f).turn(-90, 0, 0).decal(KEYS, 1, .76f, .13f, 0, false).reset().move(0, 1.12f, -.52f).turn(14, 0, 0).box(LACQUER, .42f, .15f, .015f, .01f);
		for (float[] leg : new float[][] {{-.70f, -.70f}, {.70f, -.70f}, {-.45f, 1.05f}}) {
			s.reset().move(leg[0], 0, leg[1]).loft(BRASS, 10, 2f, r(0, .04f), r(.07f, .05f), r(.08f, .03f)).loft(LACQUER, 12, 2f, r(.08f, .045f), r(.30f, .06f), r(.60f, .095f), r(.68f, .10f));
		}
		s.reset().move(0, .10f, -.42f).box(BRASS, .10f, .018f, .10f, .01f);
	}
}
