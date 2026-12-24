package com.trick_casino.client.gui;

import com.magdrive_twist.client.gui.Shapes2D;
import com.trick_casino.boss.Stake;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoSounds;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** 초대장에 판돈을 거는 화면: 초록 천 위의 카드 다섯 장. 누르면 뒤집혀 걸린다. */
public class StakeScreen extends Screen {
	private static final int W = 62, H = 104, GAP = 8, GOLD = 0xFFE8C878, INK = 0xFFF2EAD8, DIM = 0xFF9DB3A2;
	private final float[] lift = new float[Stake.values().length];
	private int mask;

	public StakeScreen(int mask) {
		super(Text.translatable("screen.trick_casino.stakes"));
		this.mask = mask;
	}

	private int left(int i) {
		int n = Stake.values().length;
		return width / 2 - (n * W + (n - 1) * GAP) / 2 + i * (W + GAP);
	}

	private int top() {
		return height / 2 - H / 2 - 2;
	}

	private int at(double x, double y) {
		for (int i = 0; i < lift.length; i++) {
			if (x >= left(i) && x < left(i) + W && y >= top() - 8 && y < top() + H) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void render(DrawContext context, int mx, int my, float delta) {
		renderBackground(context);
		int n = lift.length, over = at(mx, my), x0 = left(0) - 18, w = n * W + (n - 1) * GAP + 36, y0 = top() - 44, h = H + 92, count = Integer.bitCount(mask);
		Shapes2D.begin(context);
		Shapes2D.panel(context, x0 - 3, y0 - 3, w + 6, h + 6, 12, 0xFFB98A3C, 0xFF6E4A1C);
		Shapes2D.panel(context, x0, y0, w, h, 10, 0xFF175C3C, 0xFF0C3A26);
		for (int i = 0; i < n; i++) {
			boolean on = Stake.values()[i].in(mask);
			lift[i] = MathHelper.lerp(Math.min(1, delta * .35f), lift[i], (on ? 8 : 0) + (over == i ? 3 : 0));
			float x = left(i), y = top() - lift[i];
			Shapes2D.panel(context, x + 2, y + 4 + lift[i] * .4f, W, H, 7, 0x60000000, 0x60000000);
			Shapes2D.panel(context, x, y, W, H, 7, on ? 0xFFFFE9B0 : 0xFF3A3640, on ? 0xFFC8943A : 0xFF17151B);
			Shapes2D.panel(context, x + 3, y + 3, W - 6, H - 6, 5, on ? 0xFF8E1422 : 0xFF201D26, on ? 0xFF4C0810 : 0xFF100F14);
			emblem(context, i, x + W / 2f, y + 28, on);
		}
		// 걸린 만큼 쌓이는 칩
		for (int i = 0; i < count; i++) {
			Shapes2D.arc(context, x0 + w - 26, y0 + h - 14 - i * 3.2f, 0, 9, 0, 360, i % 2 == 0 ? 0xFFB81624 : 0xFF17151B);
			Shapes2D.arc(context, x0 + w - 26, y0 + h - 15 - i * 3.2f, 6.2f, 7.4f, 0, 360, 0xFFE8C878);
		}
		Shapes2D.end();
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y0 + 9, GOLD);
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.trick_casino.stakes.sub"), width / 2, y0 + 22, DIM);
		for (int i = 0; i < n; i++) {
			String key = "stake.trick_casino." + Stake.values()[i].name().toLowerCase(Locale.ROOT);
			int y = Math.round(top() - lift[i]);
			context.drawCenteredTextWithShadow(textRenderer, Text.translatable(key), left(i) + W / 2, y + 50, Stake.values()[i].in(mask) ? GOLD : INK);
			int line = y + 63;
			context.getMatrices().push();
			context.getMatrices().translate(left(i) + W / 2f, line, 0);
			context.getMatrices().scale(.75f, .75f, 1);
			for (var text : textRenderer.wrapLines(Text.translatable(key + ".desc"), Math.round((W - 10) / .75f))) {
				context.drawText(textRenderer, text, -textRenderer.getWidth(text) / 2, 0, DIM, false);
				context.getMatrices().translate(0, 10, 0);
			}
			context.getMatrices().pop();
		}
		context.drawCenteredTextWithShadow(textRenderer, count == 0 ? Text.translatable("screen.trick_casino.stakes.none") : Text.translatable("screen.trick_casino.stakes.count", count), width / 2, y0 + h - 20, count == 0 ? DIM : GOLD);
		super.render(context, mx, my, delta);
	}

	/** 카드마다 작은 그림. */
	private static void emblem(DrawContext context, int i, float x, float y, boolean on) {
		int c = on ? 0xFFFFD98A : 0xFF8E8798, d = on ? 0xFFB81624 : 0xFF4A4552;
		switch (i) {
			case 0 -> { // 빠른 손: 시계
				Shapes2D.arc(context, x, y, 11, 13.5f, 0, 360, c);
				Shapes2D.arc(context, x, y, 0, 9.5f, 0, 110, d);
				Shapes2D.panel(context, x - .8f, y - 9, 1.6f, 9.5f, .7f, c, c);
				Shapes2D.panel(context, x, y - .8f, 7, 1.6f, .7f, c, c);
			}
			case 1 -> { // 유리 잔
				Shapes2D.arc(context, x, y - 5, 0, 10, 90, 270, c);
				Shapes2D.panel(context, x - 1, y + 4, 2, 7, .6f, c, c);
				Shapes2D.panel(context, x - 6, y + 10.5f, 12, 2.2f, 1, c, c);
				Shapes2D.arc(context, x, y - 5, 0, 7.5f, 100, 260, d);
			}
			case 2 -> { // 구경꾼: 머리 셋
				for (int k = -1; k <= 1; k++) {
					float px = x + k * 9, py = y + (k == 0 ? -1 : 2);
					Shapes2D.arc(context, px, py - 5, 0, 4.2f, 0, 360, k == 0 ? c : d);
					Shapes2D.arc(context, px, py + 8, 0, 7, -90, 90, k == 0 ? c : d);
				}
			}
			case 3 -> { // 포커페이스
				Shapes2D.arc(context, x, y, 0, 13, 0, 360, c);
				Shapes2D.arc(context, x - 4.6f, y - 3, 0, 1.9f, 0, 360, 0xFF17151B);
				Shapes2D.arc(context, x + 4.6f, y - 3, 0, 1.9f, 0, 360, 0xFF17151B);
				Shapes2D.panel(context, x - 5.5f, y + 4.5f, 11, 1.8f, .8f, 0xFF17151B, 0xFF17151B);
			}
			default -> { // 금주: 물방울에 금지선
				Shapes2D.arc(context, x, y + 2, 0, 8, 0, 360, c);
				Shapes2D.arc(context, x, y - 11, 0, 11, 152, 208, c);
				Shapes2D.arc(context, x, y, 12, 14, 0, 360, d);
			}
		}
	}

	@Override
	public boolean mouseClicked(double x, double y, int button) {
		int i = at(x, y);
		if (i < 0) {
			return super.mouseClicked(x, y, button);
		}
		mask ^= 1 << i;
		client.getSoundManager().play(PositionedSoundInstance.master(CasinoSounds.CHIP_LAND, Stake.values()[i].in(mask) ? 1.1f : .8f));
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(mask);
		ClientPlayNetworking.send(CasinoPackets.STAKES, buf);
		return true;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}
}
