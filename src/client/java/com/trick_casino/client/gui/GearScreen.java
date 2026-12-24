package com.trick_casino.client.gui;

import com.magdrive_twist.client.gui.Shapes2D;
import com.trick_casino.gear.Affix;
import com.trick_casino.gear.GearData;
import com.trick_casino.gear.GearScreenHandler;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** 장갑과 손목 밴드를 끼는 화면. 왼쪽에 내 모습, 오른쪽에 옵션을 모두 더한 값. */
public class GearScreen extends HandledScreen<GearScreenHandler> {
	private static final int SIDE = 142, GOLD = 0xFFE8C878, INK = 0xFFF2EAD8, DIM = 0xFF9DB3A2;
	private float mouseX, mouseY;

	public GearScreen(GearScreenHandler handler, PlayerInventory inventory, Text title) {
		super(handler, inventory, title);
		backgroundWidth = 176;
		backgroundHeight = GearScreenHandler.INVENTORY_Y + 82;
		playerInventoryTitleY = GearScreenHandler.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		// 오른쪽 옵션 판까지 합쳐서 가운데에 둔다
		x = Math.max(4, (width - backgroundWidth - SIDE - 6) / 2);
	}

	@Override
	public void render(DrawContext context, int mx, int my, float delta) {
		mouseX = mx;
		mouseY = my;
		renderBackground(context);
		super.render(context, mx, my, delta);
		drawMouseoverTooltip(context, mx, my);
	}

	@Override
	protected void drawBackground(DrawContext context, float delta, int mx, int my) {
		Shapes2D.begin(context);
		plate(context, x, y, backgroundWidth, backgroundHeight);
		plate(context, x + backgroundWidth + 6, y, SIDE, backgroundHeight);
		Shapes2D.panel(context, x + 14, y + 18, 56, 74, 5, 0xFF0A2A1B, 0xFF061A11);
		for (Slot slot : handler.slots) {
			boolean gear = slot.id < 2;
			if (gear) {
				Shapes2D.panel(context, x + slot.x - 3, y + slot.y - 3, 22, 22, 5, GOLD, 0xFF9A7430);
			}
			if (!gear) {
				Shapes2D.panel(context, x + slot.x - 0.5f, y + slot.y - 0.5f, 17, 17, 3, 0xFF2F8A60, 0xFF3FA474);
			}
			Shapes2D.panel(context, x + slot.x, y + slot.y, 16, 16, 2.5f, 0xFF06180F, 0xFF0B2A1B);
		}
		Shapes2D.end();
		if (client != null && client.player != null) {
			InventoryScreen.drawEntity(context, x + 42, y + 86, 32, x + 42 - mouseX, y + 40 - mouseY, client.player);
		}
	}

	private static void plate(DrawContext context, float x, float y, float w, float h) {
		Shapes2D.panel(context, x - 2, y - 2, w + 4, h + 4, 9, 0xFFB98A3C, 0xFF6E4A1C);
		Shapes2D.panel(context, x, y, w, h, 7, 0xFF175C3C, 0xFF0C3A26);
	}

	@Override
	protected void drawForeground(DrawContext context, int mx, int my) {
		context.drawText(textRenderer, title, 14, 6, GOLD, false);
		context.drawText(textRenderer, playerInventoryTitle, 8, playerInventoryTitleY, DIM, false);
		int[] totals = new int[Affix.values().length];
		for (int slot = 0; slot < 2; slot++) {
			ItemStack stack = handler.getSlot(slot).getStack();
			int ty = slot == 0 ? GearScreenHandler.GLOVES_Y : GearScreenHandler.BAND_Y;
			if (stack.isEmpty()) {
				context.drawText(textRenderer, Text.translatable("screen.trick_casino.empty." + slot), 104, ty + 4, DIM, false);
				continue;
			}
			GearData data = GearData.read(stack);
			context.drawText(textRenderer, data.rarity().label(), 104, ty, INK, false);
			context.drawText(textRenderer, Text.translatable("screen.trick_casino.count", data.options().size()), 104, ty + 10, DIM, false);
			for (GearData.Option option : data.options()) {
				totals[option.affix().ordinal()] += option.value();
			}
		}
		int left = backgroundWidth + 6 + 10, line = 24;
		context.drawText(textRenderer, Text.translatable("screen.trick_casino.total"), left, 8, GOLD, false);
		for (Affix affix : Affix.values()) {
			if (totals[affix.ordinal()] > 0) {
				context.drawText(textRenderer, affix.line(totals[affix.ordinal()]), left, line, INK, false);
				line += 13;
			}
		}
		for (int slot = 0; slot < 2; slot++) {
			ItemStack stack = handler.getSlot(slot).getStack();
			if (!stack.isEmpty() && GearData.read(stack).rarity().ordinal() == 3) {
				line += 3;
				for (var text : textRenderer.wrapLines(Text.translatable("tooltip.trick_casino.unique." + slot), SIDE - 18)) {
					context.drawText(textRenderer, text, left, line, 0xFFFFC94A, false);
					line += 10;
				}
			}
		}
		if (line == 24) {
			for (var text : textRenderer.wrapLines(Text.translatable("screen.trick_casino.none"), SIDE - 18)) {
				context.drawText(textRenderer, text, left, line, DIM, false);
				line += 11;
			}
		}
	}
}
