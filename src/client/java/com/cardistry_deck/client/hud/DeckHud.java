package com.cardistry_deck.client.hud;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.CardistryDeckClient;
import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.gui.Shapes2D;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** 조준점 아래의 작은 부채 열 장 = 궁극기 충전. 오른쪽 호 = 쏟은 양. 핫바 옆 = 지금 뒷면과 텐션. */
public final class DeckHud {
	private static final Identifier BACK = CardistryDeckMod.id("textures/entity/cards_back_far.png");
	/** cards_back_far.png 의 크기: 뒷면 하나 104 × 145.5. */
	private static final int TEX_W = 624, TEX_H = 157;
	private static float shown, spring;
	private static int denied, flash;

	private DeckHud() {
	}

	public static void denied() {
		denied = 12;
	}

	public static void ready() {
		flash = 14;
	}

	public static void clear() {
		shown = spring = 0;
		denied = flash = 0;
	}

	public static void tick(ClientPlayerEntity player) {
		denied = Math.max(0, denied - 1);
		flash = Math.max(0, flash - 1);
		boolean held = CardistryDeckItem.isHeld(player);
		DeckData d = ClientDeck.of(player).data;
		shown = held ? MathHelper.lerp(0.35f, shown, d.flourishCharge) : 0f;
		spring = held ? MathHelper.lerp(0.5f, spring, d.isSpringing ? d.springCharge() : 0f) : 0f;
	}

	public static void render(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.options.hudHidden || player.isSpectator() || !CardistryDeckItem.isHeld(player) || CardistryDeckClient.isCustomizing(player)) {
			return;
		}
		ClientDeck deck = ClientDeck.of(player);
		DeckData d = deck.data;
		float now = ClientCube.now(), cx = context.getScaledWindowWidth() / 2f, cy = client.options.getPerspective().isFirstPerson() ? context.getScaledWindowHeight() / 2f : context.getScaledWindowHeight() - 74f;
		float pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.38f);
		boolean full = d.flourishCharge >= 100 && !deck.flourishing();
		int main = 0xFF000000 | CardFx.color(d.backDesign);

		// 부채: 왼쪽부터 한 장씩 켜진다
		for (int i = 0; i < 10; i++) {
			float fill = MathHelper.clamp(shown / 10f - i, 0f, 1f), angle = (4.5f - i) * 11.5f, lift = full ? 1.2f * MathHelper.sin(now * 0.38f - i * 0.5f) : fill * 0.6f;
			context.getMatrices().push();
			context.getMatrices().translate(cx, cy, 0);
			context.getMatrices().multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(angle));
			context.getMatrices().translate(0, 17f + lift, 0);
			Shapes2D.begin(context);
			int edge = denied > 0 && denied / 3 % 2 == 0 ? 0xD0FF3A3A : 0xA0101318;
			Shapes2D.panel(context, -1.9f, -2.7f, 3.8f, 5.4f, 0.8f, edge, edge);
			if (fill > 0.02f) {
				int color = full ? Shapes2D.blend(main, 0xFFFFFFFF, 0.55f * pulse) : flash > 0 ? 0xFFFFFFFF : main;
				Shapes2D.panel(context, -1.4f, -2.2f, 2.8f, 4.4f * fill, 0.5f, Shapes2D.light(color, 1.15f), color);
			}
			Shapes2D.end();
			context.getMatrices().pop();
		}

		Shapes2D.begin(context);
		// 콤보: 다음에 나갈 단계
		for (int i = 0; i < 3; i++) {
			boolean next = d.comboStep == i;
			float s = next ? 1.5f : 1f, x = cx + (i - 1) * 5f, y = cy + 9.5f;
			Shapes2D.panel(context, x - s * 0.8f, y - s * 1.1f, s * 1.6f, s * 2.2f, 0.4f, next ? 0xFFFFFFFF : 0x90788290, next ? 0xFFDDE4F0 : 0x90788290);
		}
		if (spring > 0.01f) {
			// 가득 차면 하얗게 깜빡인다
			boolean max = d.springCharge() >= 1f;
			Shapes2D.arc(context, cx, cy, 12f, 14.6f, 48f, 132f, 0x80101318);
			Shapes2D.arc(context, cx, cy, 12.4f, 14.2f, 132f - 84f * spring, 132f, max ? Shapes2D.blend(main, 0xFFFFFFFF, pulse) : main);
		}
		// 핫바 오른쪽 배지
		float bx = context.getScaledWindowWidth() / 2f + 97f, by = context.getScaledWindowHeight() - 21f;
		if (player.getMainArm() == net.minecraft.util.Arm.LEFT && !player.getOffHandStack().isEmpty()) {
			bx += 29f; // 왼손잡이는 보조 손 칸이 오른쪽에 있다
		}
		Shapes2D.panel(context, bx, by, 34f, 19f, 3f, 0xA0181B21, 0xA00D0F13);
		for (int i = 0; i < DeckConfig.TENSION_MAX; i++) {
			float h = 3f + i * 1.7f;
			Shapes2D.panel(context, bx + 16f + i * 3.2f, by + 15f - h, 2.1f, h, 0.5f, i < d.springTension ? main : 0x70505860, i < d.springTension ? Shapes2D.light(main, 0.75f) : 0x70505860);
		}
		Shapes2D.end();
		RenderSystem.enableBlend();
		context.drawTexture(BACK, Math.round(bx + 3), Math.round(by + 2), 11, 15, d.backDesign * 104, 0, 104, 145, TEX_W, TEX_H);
		RenderSystem.disableBlend();
		if (full) {
			String text = "[" + CardistryDeckClient.ultimateKeyText() + "] SYBIL";
			context.drawText(client.textRenderer, text, Math.round(cx - client.textRenderer.getWidth(text) / 2f), Math.round(cy - 22), Shapes2D.blend(main, 0xFFFFFFFF, pulse), true);
		}
	}
}
