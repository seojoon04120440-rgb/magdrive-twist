package com.trick_yoyo.client.hud;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.gui.Shapes2D;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.client.fx.YoyoFx;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;

/** 조준점 오른쪽의 회전계. 왼쪽 모멘텀 호와 짝을 이룬다. */
public final class YoyoHud {
	private static int denied;

	private YoyoHud() {
	}

	public static void denied() {
		denied = 12;
	}

	public static void tick() {
		denied = Math.max(0, denied - 1);
	}

	public static void render(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.options.hudHidden || player.isSpectator() || client.currentScreen != null || !TrickYoyoItem.isHeld(player)) {
			return;
		}
		YoyoData d = YoyoData.read(player.getMainHandStack());
		ClientYoyo yoyo = ClientYoyo.of(player);
		float now = ClientCube.now(), pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.38f), w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight(), rpm = yoyo.rpm();
		float cx = w / 2f, cy = client.options.getPerspective().isFirstPerson() ? h / 2f : h - 74f;
		int color = 0xFF000000 | YoyoFx.color(d.finish);
		Shapes2D.begin(context);
		// 위에서 아래로 찬다. 열두 눈금 = 750 rpm 씩, 위쪽 셋은 붉은 구간
		Shapes2D.arc(context, cx, cy, 22f, 24.4f, 48f, 132f, denied > 0 && denied / 3 % 2 == 0 ? 0xC0FF3A3A : 0x70101318);
		if (rpm > 0.01f) {
			Shapes2D.arc(context, cx, cy, 22.4f, 24f, 132f - 84f * rpm, 132f, (deg, outer) -> Shapes2D.blend(color, 0xFFFFFFFF, MathHelper.clamp((132f - deg) / 84f * 0.6f, 0f, 1f)));
			float needle = 132f - 84f * rpm + (yoyo.out() ? 0.8f * MathHelper.sin(now * 3.1f) : 0f);
			Shapes2D.arc(context, cx, cy, 20.5f, 26.5f, needle - 1f, needle + 1f, 0xFFFFFFFF);
		}
		for (int i = 1; i < 12; i++) {
			Shapes2D.arc(context, cx, cy, i % 4 == 0 ? 21f : 22.6f, 24.8f, 132f - 7f * i - 0.45f, 132f - 7f * i + 0.45f, i >= 10 ? 0xC0FF5A48 : 0x90101318);
		}
		float bx = w / 2f + 97f + (player.getMainArm() == Arm.LEFT && !player.getOffHandStack().isEmpty() ? 29f : 0f), by = h - 21f;
		String name = Text.translatable("yoyo.trick_yoyo.bearing." + d.bearing).getString();
		Shapes2D.panel(context, bx, by, 14f + client.textRenderer.getWidth(name), 19f, 3f, 0xA0181B21, 0xA00D0F13);
		Shapes2D.panel(context, bx + 4f, by + 4f, 3f, 11f, 1f, color, Shapes2D.light(color, 0.7f));
		Shapes2D.end();
		context.drawText(client.textRenderer, name, Math.round(bx + 10), Math.round(by + 6), 0xFFE4EAF2, false);
		if (rpm > 0.02f) {
			String text = String.format("%,d", Math.round(rpm * YoyoConfig.MAX_RPM / 50f) * 50);
			context.drawText(client.textRenderer, text, Math.round(cx + 29), Math.round(cy - 4), Shapes2D.alpha(0xE4EAF2, 0.55f + 0.45f * Math.min(1f, rpm * 3f)), true);
		}
		if (ClientMomentum.momentum >= 100 && !yoyo.starring() && Math.abs(now - ClientMomentum.crossoverAt) > 42f) {
			String text = "[" + MagDriveTwistClient.cfopKeyText() + "] STRING STAR";
			context.drawText(client.textRenderer, text, Math.round(cx - client.textRenderer.getWidth(text) / 2f), Math.round(cy + 26), Shapes2D.blend(color, 0xFFFFFFFF, pulse), true);
		}
	}
}
