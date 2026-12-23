package com.magdrive_twist.client.hud;

import com.cardistry_deck.registry.ModItems;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.gui.Shapes2D;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.ChipConfig;
import com.trick_chip.entity.TrickChipEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

/** 네 무기 공용: 조준점 왼쪽의 모멘텀 호, 떠 있는 칩의 스윗스팟 고리, 핫바 위의 연계 표시. */
public final class MomentumHud {
	private static final int GOLD = 0xFFFFC94A;
	private static final int[] COLORS = {0xFFFFFFFF, 0xFF35C8FF, 0xFFFF5A48, 0xFFFFC94A, 0xFF7CF5D0};
	private static final float SHOW = 42f;
	private static ItemStack[] icons;

	private MomentumHud() {
	}

	public static void render(DrawContext context, float tickDelta) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.options.hudHidden || player.isSpectator() || client.currentScreen != null) {
			return;
		}
		Weapon held = Weapon.of(player.getMainHandStack());
		if (held == Weapon.NONE) {
			return;
		}
		boolean first = client.options.getPerspective().isFirstPerson();
		float cx = context.getScaledWindowWidth() / 2f, cy = first ? context.getScaledWindowHeight() / 2f : context.getScaledWindowHeight() - 74f, now = ClientCube.now(), pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.38f);
		float value = ClientMomentum.shown() / 100f;
		boolean full = ClientMomentum.momentum >= 100;
		int color = COLORS[held.ordinal()];

		Shapes2D.begin(context);
		// 왼쪽 호: 아래에서 위로 찬다. 눈금 셋은 25, 50, 75
		Shapes2D.arc(context, cx, cy, 22f, 24.4f, 228f, 312f, 0x70101318);
		if (value > 0.01f) {
			Shapes2D.arc(context, cx, cy, 22.4f, 24f, 228f, 228f + 84f * value, (d, outer) -> Shapes2D.blend(Shapes2D.light(color, 0.75f), full ? Shapes2D.blend(GOLD, 0xFFFFFFFF, pulse) : 0xFFFFFFFF, full ? 0.7f : (d - 228f) / 84f * 0.55f));
		}
		for (int i = 1; i < 4; i++) {
			Shapes2D.arc(context, cx, cy, 21.4f, 25f, 228f + 21f * i - 0.8f, 228f + 21f * i + 0.8f, 0x90101318);
		}
		if (ClientMomentum.pulseTicks > 0) {
			// 큐브 펄스가 남아 있는 동안: 지금 칩을 던지면 연계된다
			Shapes2D.arc(context, cx, cy, 26f, 27f, 270f - 1.4f * ClientMomentum.pulseTicks, 270f + 1.4f * ClientMomentum.pulseTicks, 0xD07CF5FF);
		}
		timing(context, client, player, cx, first ? cy : context.getScaledWindowHeight() / 2f, tickDelta);
		Shapes2D.end();
		tag(context, client, now);
	}

	/** 밖에서 조여 오는 고리가 멈추는 순간부터 스윗스팟이다. 금색 호가 남은 시간을 보여 준다. */
	private static void timing(DrawContext context, MinecraftClient client, ClientPlayerEntity player, float cx, float cy, float tickDelta) {
		TrickChipEntity chip = null;
		for (TrickChipEntity other : client.world.getEntitiesByClass(TrickChipEntity.class, player.getBoundingBox().expand(32), e -> e.ownerId() == player.getId() && e.state() == TrickChipEntity.AIR)) {
			if (chip == null || other.age > chip.age) {
				chip = other;
			}
		}
		if (chip == null) {
			return;
		}
		int from = chip.wide() ? ChipConfig.WIDE_FROM : ChipConfig.SWEET_FROM, to = chip.wide() ? ChipConfig.WIDE_TO : ChipConfig.SWEET_TO;
		float age = chip.age + tickDelta, radius = 30f;
		if (age < from) {
			float t = age / from, r = radius + 16f * (1 - t);
			Shapes2D.arc(context, cx, cy, r, r + 0.9f, 0, 360, Shapes2D.alpha(0xFFFFFF, 0.15f + 0.45f * t));
			Shapes2D.arc(context, cx, cy, radius, radius + 0.7f, 0, 360, Shapes2D.alpha(0xFFC94A, 0.35f));
		} else if (age <= to) {
			float left = 1f - (age - from) / (to - from);
			Shapes2D.arc(context, cx, cy, radius - 0.3f, radius + 1.5f, 0, 360f * left, GOLD);
			for (int i = 0; i < 4; i++) {
				Shapes2D.arc(context, cx, cy, radius - 2.5f, radius + 4f, 90f * i - 1.6f, 90f * i + 1.6f, 0xFFFFF3C8);
			}
		} else {
			Shapes2D.arc(context, cx, cy, radius, radius + 0.7f, 0, 360, Shapes2D.alpha(0xFF6A5A, MathHelper.clamp(0.4f - (age - to) * 0.05f, 0f, 1f)));
		}
	}

	private static void tag(DrawContext context, MinecraftClient client, float now) {
		Crossover kind = ClientMomentum.crossover;
		float age = now - ClientMomentum.crossoverAt;
		if (kind == null || age < 0f || age > SHOW) {
			return;
		}
		if (icons == null) {
			icons = new ItemStack[] {ItemStack.EMPTY, new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE), new ItemStack(ModItems.CARDISTRY_DECK), new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP), new ItemStack(com.trick_yoyo.registry.ModItems.TRICK_YOYO)};
		}
		float fade = Math.min(1f, (SHOW - age) / 8f), pop = 1f + 0.35f * Math.max(0f, 1f - age / 4f), cx = context.getScaledWindowWidth() / 2f, y = context.getScaledWindowHeight() - 84f;
		Shapes2D.begin(context);
		// 양옆으로 뻗는 금빛 줄
		float reach = 24f + 40f * MathHelper.clamp(age / 5f, 0f, 1f);
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 0; i < 8; i++) {
				float a = 26f + (reach - 26f) * i / 8f, b = 26f + (reach - 26f) * (i + 1) / 8f;
				if (b > a) {
					Shapes2D.panel(context, cx + side * (side > 0 ? a : b), y + 17.4f, b - a, 1.2f - 0.12f * i, 0.2f, Shapes2D.alpha(0xFFC94A, fade * (1f - i / 8f)), Shapes2D.alpha(0xFFC94A, fade * (1f - i / 8f)));
				}
			}
		}
		Shapes2D.end();
		if (fade > 0.06f) {
			String label = kind.label();
			context.getMatrices().push();
			context.getMatrices().translate(cx, y, 0);
			context.getMatrices().scale(pop, pop, 1f);
			context.drawText(client.textRenderer, label, Math.round(-client.textRenderer.getWidth(label) / 2f), 0, Shapes2D.alpha(age < 5f ? 0xFFFFFF : 0xFFE9B0, fade), true);
			context.getMatrices().pop();
			float x = cx;
			icon(context, held(client, kind.from), x - 20f, y + 11f, 0.9f * Math.min(1f, fade * 2f));
			context.drawText(client.textRenderer, "\u2192", Math.round(cx - 3), Math.round(y + 14), Shapes2D.alpha(0xFFC94A, fade), true);
			icon(context, held(client, kind.to), x + 6f, y + 11f, 0.9f * pop * Math.min(1f, fade * 2f));
		}
	}

	/** 가진 무기의 지금 모습(스킨)을 그대로 보여 준다. */
	private static ItemStack held(MinecraftClient client, Weapon weapon) {
		for (int i = 0; i < client.player.getInventory().size(); i++) {
			ItemStack stack = client.player.getInventory().getStack(i);
			if (Weapon.of(stack) == weapon) {
				return stack;
			}
		}
		return icons[weapon.ordinal()];
	}

	private static void icon(DrawContext context, ItemStack stack, float x, float y, float scale) {
		context.getMatrices().push();
		context.getMatrices().translate(x + 7f, y + 7f, 0);
		context.getMatrices().scale(scale, scale, scale);
		context.drawItem(stack, -8, -8);
		context.getMatrices().pop();
	}
}
