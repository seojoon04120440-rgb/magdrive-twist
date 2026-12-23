package com.magdrive_twist.client.hud;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.gui.Shapes2D;
import com.magdrive_twist.cube.CfopTimeline;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/** 조준점 아래의 네 칸 호 = CFOP 네 단계 충전. 궁극기 중에는 스피드솔빙 타이머가 뜬다. */
public final class CubeHud {
	private static final int[] STAGES = {0xFFF2F6FF, 0xFF2A9BFF, 0xFFFFD21E, 0xFFFF5A3C};
	private static final String[] NAMES = {"CROSS", "F2L", "OLL", "PLL"};
	private static float shown;
	private static int denied;
	/** 타이머: 0 = 없음, 1 = 도는 중, 2 = 멈춤 */
	private static int timer;
	private static float finishedAt;
	private static boolean lookAheadRun;
	/** 컷인: 지금 단계와 그 단계가 시작된 시각. */
	private static int cutStage;
	private static float cutAt = -1000f;

	private CubeHud() {
	}

	public static void denied() {
		denied = 12;
	}

	public static void solveStarted() {
		timer = 1;
		MinecraftClient client = MinecraftClient.getInstance();
		lookAheadRun = client.player != null && ClientCube.of(client.player).hasLookAhead();
	}

	public static void solveFinished() {
		timer = 2;
		finishedAt = ClientCube.now();
	}

	public static void solveCancelled() {
		timer = 0;
	}

	public static void clear() {
		timer = 0;
		shown = 0;
		denied = 0;
	}

	public static void tick(ClientPlayerEntity player) {
		denied = Math.max(0, denied - 1);
		if (MagDriveCubeItem.isHeld(player)) {
			shown = MathHelper.lerp(0.35f, shown, ClientCube.of(player).data.cfopCharge);
		} else {
			shown = 0;
			timer = 0;
		}
	}

	public static void render(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.options.hudHidden || player.isSpectator() || !MagDriveCubeItem.isHeld(player) || MagDriveScreens.isTuning(client)) {
			return;
		}
		ClientCube cube = ClientCube.of(player);
		CubeData d = cube.data;
		// 3인칭에서는 캐릭터를 가리지 않게 핫바 위로 내린다
		float cx = context.getScaledWindowWidth() / 2f, cy = client.options.getPerspective().isFirstPerson() ? context.getScaledWindowHeight() / 2f : context.getScaledWindowHeight() - 72f, now = ClientCube.now();
		boolean solving = timer == 1 && cube.solvingNow();
		float solveTick = cube.solveTicks();
		boolean full = d.cfopCharge >= 100 && !solving;
		float pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.35f);

		Shapes2D.begin(context);
		// 아래쪽 호 네 칸. 왼쪽(Cross)부터 찬다
		float radius = 15f, start = 236f, span = 27f, gap = 3f;
		for (int i = 0; i < 4; i++) {
			float from = start - i * (span + gap), fill = MathHelper.clamp(shown / 25f - i, 0f, 1f);
			int color = STAGES[i];
			float lit = full ? 0.75f + 0.25f * pulse : 0.9f;
			if (solving) {
				int stage = CfopTimeline.stageAt(solveTick);
				float end = CfopTimeline.START[i + 2 > 5 ? 5 : i + 2];
				fill = 1f;
				lit = stage == i + 1 ? 1f : stage > i + 1 ? 0.95f : 0.18f;
				if (stage == i + 1) {
					Shapes2D.arc(context, cx, cy, radius + 3.6f, radius + 5f, from, from - span * MathHelper.clamp(1f - (end - solveTick) / (end - CfopTimeline.START[i + 1]), 0f, 1f), color);
				}
			}
			Shapes2D.arc(context, cx, cy, radius, radius + 2.6f, from, from - span, denied > 0 && denied / 3 % 2 == 0 ? 0xB0FF3A3A : 0x80101318);
			if (fill > 0.01f) {
				Shapes2D.arc(context, cx, cy, radius + 0.4f, radius + 2.2f, from, from - span * fill, Shapes2D.alpha(color, lit));
			}
		}
		// 콤보: 다음에 나갈 단계의 타일이 밝다
		for (int i = 0; i < 3 && !solving; i++) {
			boolean next = d.twistCombo == i;
			float s = next ? 1.7f : 1.2f, x = cx + (i - 1) * 5f, y = cy + 10.5f;
			Shapes2D.panel(context, x - s, y - s, s * 2, s * 2, 0.6f, next ? 0xFFFFFFFF : 0x90788290, next ? 0xFFD5E2F0 : 0x90788290);
		}
		// 룩어헤드: 조준점을 감싸는 노란 고리가 차오른다
		float look = d.lookAheadBonus ? 1f : player.isUsingItem() && player.getActiveItem().getItem() instanceof MagDriveCubeItem ? MathHelper.clamp((player.getItemUseTime() + tickDelta) / TwistConfig.LOOK_AHEAD_HOLD, 0f, 1f) : 0f;
		if (look > 0f && !solving) {
			Shapes2D.arc(context, cx, cy, 8.4f, 9.6f, 0, 360f * look, Shapes2D.alpha(0xFFD21E, d.lookAheadBonus ? 0.65f + 0.35f * pulse : 0.7f));
		}
		Shapes2D.end();

		if (full && timer == 0) {
			label(context, client, MagDriveScreens.cfopKeyName(), cx, cy - 22, Shapes2D.blend(0xFFFFC83A, 0xFFFFFFFF, pulse), 1f);
		}
		if (solving) {
			cutIn(context, client, cx, context.getScaledWindowHeight() / 2f, now, solveTick);
		} else {
			cutStage = 0;
		}
		badge(context, client, player, d);
		if (timer != 0) {
			timer(context, client, cube, cx, context.getScaledWindowHeight() / 2f, now, solving, solveTick);
		}
	}

	private static void timer(DrawContext context, MinecraftClient client, ClientCube cube, float cx, float cy, float now, boolean solving, float solveTick) {
		float since = timer == 2 ? now - finishedAt : 0f;
		if (since > 46f || since < 0f) {
			timer = 0;
			return;
		}
		float seconds = timer == 2 ? CfopTimeline.TOTAL / 20f : Math.min(CfopTimeline.TOTAL, solveTick) / 20f;
		float alpha = timer == 2 ? MathHelper.clamp((46f - since) / 12f, 0f, 1f) : 1f;
		if (alpha < 0.05f) {
			return;
		}
		float pop = timer == 2 ? 1f + 0.55f * Math.max(0f, 1f - since / 5f) : 1f;
		int color = timer == 2 ? Shapes2D.blend(0xFFFFFFFF, 0xFF7CFFA0, Math.min(1f, since / 4f)) : 0xFFFFFFFF;
		label(context, client, String.format("%.2f", seconds), cx, cy - 46, Shapes2D.alpha(color, alpha), 2f * pop);
		String name = timer == 2 ? (lookAheadRun ? "SOLVED  +LOOK-AHEAD" : "SOLVED") : NAMES[CfopTimeline.stageAt(solveTick) - 1];
		int nameColor = timer == 2 ? 0xFF7CFFA0 : STAGES[CfopTimeline.stageAt(solveTick) - 1];
		label(context, client, name, cx, cy - 26, Shapes2D.alpha(nameColor, alpha), 1f);
	}

	/** C → F → O → P 가 도장처럼 찍히는 컷인. 새 글자는 크게 들어와 제자리에 박힌다. */
	private static void cutIn(DrawContext context, MinecraftClient client, float cx, float cy, float now, float solveTick) {
		int stage = CfopTimeline.stageAt(solveTick);
		if (stage != cutStage) {
			cutStage = stage;
			cutAt = now;
		}
		float slam = MathHelper.clamp((now - cutAt) / 2.2f, 0f, 1f), y = cy - 78f;
		for (int i = 0; i < 4; i++) {
			if (i >= stage) {
				continue;
			}
			boolean fresh = i == stage - 1;
			float x = cx + (i - 1.5f) * 25f, scale = fresh ? 2.6f - 1.6f * slam * slam : 1f, alpha = fresh ? 0.35f + 0.65f * slam : 0.75f;
			context.getMatrices().push();
			context.getMatrices().translate(x, y, 0);
			context.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(fresh ? -16f * (1f - slam) - 4f : -4f));
			context.getMatrices().scale(scale, scale, 1f);
			Shapes2D.begin(context);
			if (fresh) {
				// 글자 뒤로 번지는 빛
				Shapes2D.arc(context, 0, 0, 9f, 9f + 9f * slam, 0, 360, Shapes2D.alpha(STAGES[i], 0.45f * (1f - slam)));
			}
			Shapes2D.panel(context, -10.5f, -10.5f, 21f, 21f, 4f, Shapes2D.alpha(0x0C0E12, alpha), Shapes2D.alpha(0x0C0E12, alpha));
			Shapes2D.panel(context, -9.2f, -9.2f, 18.4f, 18.4f, 3f, Shapes2D.alpha(STAGES[i], alpha), Shapes2D.alpha(Shapes2D.light(0xFF000000 | STAGES[i], 0.78f), alpha));
			Shapes2D.end();
			context.getMatrices().scale(1.6f, 1.6f, 1f);
			String letter = "CFOP".substring(i, i + 1);
			context.drawText(client.textRenderer, letter, Math.round(-client.textRenderer.getWidth(letter) / 2f), -4, Shapes2D.alpha(0x12151A, Math.max(0.1f, alpha)), false);
			context.getMatrices().pop();
		}
	}

	/** 핫바 오른쪽: 지금 텐션, 트래블, 루브. */
	private static void badge(DrawContext context, MinecraftClient client, ClientPlayerEntity player, CubeData d) {
		float x = context.getScaledWindowWidth() / 2f + 97f + (player.getMainArm() == net.minecraft.util.Arm.LEFT && !player.getOffHandStack().isEmpty() ? 29f : 0f), y = context.getScaledWindowHeight() - 21f;
		String gear = "T" + d.tensionGear + " \u00b7 V" + d.travelGear;
		boolean silk = d.lubeMode == TwistConfig.LUBE_SILK;
		Shapes2D.begin(context);
		Shapes2D.panel(context, x, y, 16f + client.textRenderer.getWidth(gear), 19f, 3f, 0xA0181B21, 0xA00D0F13);
		Shapes2D.panel(context, x + 4f, y + 4f, 3f, 11f, 1f, silk ? 0xFFB48CFF : 0xFFFFB84A, silk ? 0xFF7CF5D0 : 0xFFFF7A2E);
		Shapes2D.end();
		context.drawText(client.textRenderer, gear, Math.round(x + 11), Math.round(y + 6), 0xFFE4EAF2, false);
	}

	private static void label(DrawContext context, MinecraftClient client, String text, float x, float y, int color, float scale) {
		context.getMatrices().push();
		context.getMatrices().translate(x, y, 0);
		context.getMatrices().scale(scale, scale, 1);
		context.drawText(client.textRenderer, text, Math.round(-client.textRenderer.getWidth(text) / 2f), 0, color, true);
		context.getMatrices().pop();
	}
}
