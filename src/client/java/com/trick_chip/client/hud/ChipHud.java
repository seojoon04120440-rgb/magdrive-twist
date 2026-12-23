package com.trick_chip.client.hud;

import com.cardistry_deck.client.fx.CardFx;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.gui.Shapes2D;
import com.trick_chip.ChipConfig;
import com.trick_chip.client.ClientChip;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.item.ChipData;
import com.trick_chip.item.TrickChipItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;

/** 조준점 아래의 칩 세 개 = 지금 던질 수 있는 수. 핫바 옆 = 따라간 덱 스킨. */
public final class ChipHud {
	private static int denied;

	private ChipHud() {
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
		if (player == null || client.options.hudHidden || player.isSpectator() || client.currentScreen != null) {
			return;
		}
		boolean main = TrickChipItem.isHeld(player), off = TrickChipItem.inOffHand(player);
		if (!main && !off) {
			return;
		}
		int skin = ChipData.skin(main ? player.getMainHandStack() : player.getOffHandStack()), color = 0xFF000000 | CardFx.color(skin);
		float now = ClientCube.now(), pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.38f), w = context.getScaledWindowWidth(), h = context.getScaledWindowHeight();
		int out = client.world.getEntitiesByClass(TrickChipEntity.class, player.getBoundingBox().expand(48), e -> e.ownerId() == player.getId()).size(), left = Math.max(0, ChipConfig.MAX_CHIPS - out);
		// 왼손에 들었을 때는 다른 무기의 표시를 비켜 오른쪽에 작게 놓는다
		float cx = w / 2f, cy = client.options.getPerspective().isFirstPerson() ? h / 2f : h - 74f;
		Shapes2D.begin(context);
		for (int i = 0; i < ChipConfig.MAX_CHIPS; i++) {
			float x = main ? cx + (i - 1) * 9f : cx + 31f, y = main ? cy + 18f : cy + (i - 1) * 9f, r = 3.6f;
			boolean ready = i < left;
			Shapes2D.arc(context, x, y, 0, r + 0.6f, 0, 360, denied > 0 && denied / 3 % 2 == 0 ? 0xD0FF3A3A : 0x90101318);
			if (ready) {
				Shapes2D.arc(context, x, y, 0, r, 0, 360, color);
				for (int k = 0; k < 6; k++) {
					Shapes2D.arc(context, x, y, r - 1.3f, r, k * 60f - 11f, k * 60f + 11f, 0xFFFFF3D0);
				}
				Shapes2D.arc(context, x, y, 0, 1.5f, 0, 360, Shapes2D.light(color, 0.6f));
			} else {
				Shapes2D.arc(context, x, y, r - 0.9f, r, 0, 360, 0x60FFFFFF);
			}
		}
		if (main) {
			float bx = w / 2f + 97f + (player.getMainArm() == Arm.LEFT && !player.getOffHandStack().isEmpty() ? 29f : 0f), by = h - 21f;
			String name = net.minecraft.text.Text.translatable("deck.cardistry_deck.back." + skin).getString();
			Shapes2D.panel(context, bx, by, 14f + client.textRenderer.getWidth(name), 19f, 3f, 0xA0181B21, 0xA00D0F13);
			Shapes2D.panel(context, bx + 4f, by + 4f, 3f, 11f, 1f, color, Shapes2D.light(color, 0.7f));
			Shapes2D.end();
			context.drawText(client.textRenderer, name, Math.round(bx + 10), Math.round(by + 6), 0xFFE8E2D4, false);
			// 연계 표시와 겹치지 않게 그동안은 숨긴다
			if (ClientMomentum.momentum >= 100 && Math.abs(now - ClientMomentum.crossoverAt) > 42f && !ClientChip.of(player).goingAllIn()) {
				String text = "[" + MagDriveTwistClient.cfopKeyText() + "] ALL-IN";
				context.drawText(client.textRenderer, text, Math.round(cx - client.textRenderer.getWidth(text) / 2f), Math.round(cy + 26), Shapes2D.blend(color, 0xFFFFFFFF, pulse), true);
			}
		} else {
			Shapes2D.end();
		}
	}
}
