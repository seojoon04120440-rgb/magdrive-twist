package com.cardistry_deck.client.gui;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.CardistryDeckClient;
import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.client.gui.Shapes2D;
import com.magdrive_twist.client.render.GamePainter;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * 덱 고르기. 위에는 진짜 3D 덱 네 벌, 아래에는 텐션만큼 휘는 카드 스프링 조절대가 있다.
 * 클릭, 휠, 숫자 키, 드래그로 고르고 바꿀 때마다 바로 서버로 보낸다.
 */
public final class DeckCustomScreen extends Screen {
	private static final int WIDTH = 392, HEIGHT = 216, CARD_TOP = 26, SLOT = 63, FIRST = 7;
	private static final int INK = 0xFFF2EBDD, DIM = 0xFF9C958A, FAINT = 0xFF5D5850, GOLD = 0xFFE9BE5C;
	private static final CardMesh MESH = new CardMesh();

	private final DeckData data;
	private int left, top;
	private final float[] lift = new float[DeckConfig.SKINS], turn = new float[DeckConfig.SKINS];
	private float bend, open, wobble, wobbleSpeed;
	private boolean dragging;
	private long lastFrame = Util.getMeasuringTimeMs(), lastChange;

	public DeckCustomScreen(DeckData data) {
		super(Text.translatable("deck.cardistry_deck.title"));
		this.data = data;
		bend = data.springTension;
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		play(ModSounds.CARD_SHUFFLE, 1.05f, 0.6f);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void tick() {
		if (client == null || client.player == null || !client.player.isAlive() || !CardistryDeckItem.isHeld(client.player)) {
			close();
		}
	}

	/** 서버가 확정한 값. 방금 만진 값이 오가는 중이면 덮어쓰지 않는다. */
	public void synced(DeckData server) {
		if (Util.getMeasuringTimeMs() - lastChange > 400) {
			data.backDesign = server.backDesign;
			data.springTension = server.springTension;
		}
	}

	private void changed(SoundEvent sound, float pitch) {
		lastChange = Util.getMeasuringTimeMs();
		play(sound, pitch, 0.7f);
		CardistryDeckClient.sendSettings(data);
	}

	private void setBack(int back) {
		if (back != data.backDesign) {
			data.backDesign = back;
			changed(ModSounds.CARD_FAN, 0.95f + 0.07f * back);
		}
	}

	private void setTension(int tension) {
		tension = MathHelper.clamp(tension, DeckConfig.TENSION_MIN, DeckConfig.TENSION_MAX);
		if (tension != data.springTension) {
			data.springTension = tension;
			wobbleSpeed = 9f;
			changed(ModSounds.CARD_SNAP, 0.80f + 0.11f * tension);
		}
	}

	private void play(SoundEvent sound, float pitch, float volume) {
		if (client != null) {
			client.getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
		}
	}

	// ---- 조작 --------------------------------------------------------------

	private int slotAt(double mx, double my) {
		int slot = (int) Math.floor((mx - left - FIRST) / SLOT);
		return my > top + CARD_TOP - 4 && my < top + 134 && slot >= 0 && slot < DeckConfig.SKINS && mx >= left + FIRST ? slot : -1;
	}

	private boolean onRail(double mx, double my) {
		return mx > left + 10 && mx < left + 192 && my > top + 146 && my < top + HEIGHT - 4;
	}

	private float notch(int tension) {
		return left + 28 + (tension - 1) * 36;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		int slot = slotAt(mx, my);
		if (slot >= 0) {
			setBack(slot);
			return true;
		}
		if (onRail(mx, my)) {
			dragging = true;
			setTension(Math.round((float) (mx - left - 28) / 36f) + 1);
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragging) {
			setTension(Math.round((float) (mx - left - 28) / 36f) + 1);
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragging = false;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount) {
		setTension(data.springTension + (amount > 0 ? 1 : -1));
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (CardistryDeckClient.isCustomKey(key, scan)) {
			close();
			return true;
		}
		if (key >= '1' && key <= '6') {
			setBack(key - '1');
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	// ---- 그리기 -------------------------------------------------------------

	@Override
	public void render(DrawContext context, int mx, int my, float delta) {
		long time = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (time - lastFrame) / 1000f), clock = (time % 1000000) / 1000f;
		lastFrame = time;
		animate(dt, mx, my);
		context.fillGradient(0, 0, width, height, 0xB0080706, 0xD0080706);
		context.getMatrices().push();
		float grow = 0.94f + 0.06f * open;
		context.getMatrices().translate(width / 2f, height / 2f, 0);
		context.getMatrices().scale(grow, grow, 1);
		context.getMatrices().translate(-width / 2f, -height / 2f, 0);

		int accent = 0xFF000000 | CardFx.color(data.backDesign);
		Shapes2D.begin(context);
		Shapes2D.panel(context, left - 1.5f, top - 1.5f, WIDTH + 3, HEIGHT + 3, 10, 0xFFC79A3F, 0xFF6A4B17);
		Shapes2D.panel(context, left, top, WIDTH, HEIGHT, 9, 0xFF1B2A22, 0xFF0E1712);
		Shapes2D.panel(context, left + 4, top + 140, WIDTH - 8, 0.8f, 0.3f, 0x60E9BE5C, 0x60E9BE5C);
		for (int i = 0; i < DeckConfig.SKINS; i++) {
			// 덱이 놓이는 자리. 고른 덱은 금빛 테두리로 밝힌다
			float x = left + FIRST + i * SLOT + 2.5f, w = SLOT - 5;
			boolean on = i == data.backDesign;
			if (on || lift[i] > 0.05f) {
				int glow = Shapes2D.alpha(on ? GOLD : 0xFFFFFF, on ? 0.95f : 0.25f * lift[i]);
				Shapes2D.panel(context, x - 1, top + CARD_TOP - 3, w + 2, 108, 6, glow, Shapes2D.alpha(on ? GOLD : 0xFFFFFF, on ? 0.35f : 0.05f));
			}
			Shapes2D.panel(context, x, top + CARD_TOP - 2, w, 106, 5, on ? 0xFF2A4034 : 0xFF17251D, on ? 0xFF16241C : 0xFF101A14);
		}
		rail(context, accent);
		Shapes2D.end();

		decks(context, clock);
		spring(context, clock);
		labels(context, mx, my, accent);
		context.getMatrices().pop();
	}

	private void animate(float dt, int mx, int my) {
		open += (1 - open) * (1 - (float) Math.exp(-14 * dt));
		int hover = slotAt(mx, my);
		for (int i = 0; i < DeckConfig.SKINS; i++) {
			float want = i == data.backDesign ? 1f : i == hover ? 0.55f : 0f;
			lift[i] += (want - lift[i]) * (1 - (float) Math.exp(-11 * dt));
			turn[i] += (i == hover ? (float) (mx - (left + FIRST + (i + 0.5) * SLOT)) / SLOT * 1.5f - turn[i] : -turn[i]) * (1 - (float) Math.exp(-9 * dt));
		}
		bend += (data.springTension - bend) * (1 - (float) Math.exp(-13 * dt));
		// 튕긴 카드가 파르르 떨다 멎는다
		int steps = Math.max(1, Math.round(dt / 0.004f));
		for (int i = 0; i < steps; i++) {
			wobbleSpeed += (-wobble * 900f - wobbleSpeed * 11f) * dt / steps;
			wobble += wobbleSpeed * dt / steps;
		}
	}

	private void rail(DrawContext context, int accent) {
		float y = top + 204;
		Shapes2D.panel(context, notch(1) - 6, y - 1.5f, 156, 3, 1.5f, 0xFF0A100C, 0xFF26352C);
		Shapes2D.panel(context, notch(1) - 6, y - 1.5f, (bend - 1) * 36 + 6, 3, 1.5f, accent, Shapes2D.light(accent, 0.7f));
		for (int i = 1; i <= DeckConfig.TENSION_MAX; i++) {
			boolean on = i <= data.springTension;
			Shapes2D.panel(context, notch(i) - 1.8f, y - 1.8f, 3.6f, 3.6f, 1.8f, on ? 0xFFFFFFFF : FAINT, on ? 0xFFE8E0D0 : FAINT);
		}
		float x = notch(1) + (bend - 1) * 36;
		Shapes2D.panel(context, x - 4.4f, y - 6.2f, 8.8f, 12.4f, 1.8f, 0xFF20160A, 0xFF20160A);
		Shapes2D.panel(context, x - 3.6f, y - 5.4f, 7.2f, 10.8f, 1.4f, 0xFFFFF6E0, 0xFFE6D3A6);
		Shapes2D.panel(context, x - 1.6f, y - 1.6f, 3.2f, 3.2f, 1.6f, accent, accent);
	}

	private GamePainter painter(DrawContext context) {
		return new GamePainter(context.getVertexConsumers(), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, null, true);
	}

	/** 덱 여섯 벌. 고른 덱은 부채를 펴고, 마우스를 올리면 따라 기운다. */
	private void decks(DrawContext context, float clock) {
		context.draw();
		DiffuseLighting.enableGuiDepthLighting();
		for (int i = 0; i < DeckConfig.SKINS; i++) {
			context.getMatrices().push();
			context.getMatrices().translate(left + FIRST + (i + 0.5f) * SLOT, top + CARD_TOP + 45 - lift[i] * 1f, 150);
			float size = 13.0f + 0.8f * lift[i];
			context.getMatrices().scale(size, -size, size);
			boolean on = i == data.backDesign;
			float fan = 10f * smooth(MathHelper.clamp((lift[i] - 0.6f) / 0.4f, 0, 1));
			Matrix4f m = new Matrix4f(context.getMatrices().peek().getPositionMatrix()).rotateX(-0.20f).rotateY(turn[i] + (on ? 0.30f * (float) Math.sin(clock * 1.1f) : -0.25f));
			MESH.reset();
			for (int k = 0; k < 4 && fan > 0.5f; k++) {
				MESH.card(new Matrix4f().translate(0, -0.2f, -0.50f - k * 0.06f).translate(0, -1.5f, 0).rotateZ((float) Math.toRadians(-fan * (k - 1.5f) * 0.9f)).translate(0, 1.5f + 0.42f * fan / 10f, 0).rotateY((float) Math.PI), new int[] {0, 12, 37, 50}[k], i, 0f, true, 0.95f);
			}
			MESH.packet(new Matrix4f().translate(0, -0.15f, 0), 52, 12, i, 0f, 0.06f, true);
			DeckDrawer.flush(painter(context), m, MESH, i, false, 0f);
			context.draw();
			context.getMatrices().pop();
		}
	}

	/** 양 끝을 잡고 휜 카드 묶음. 텐션이 높을수록 많이 휘고, 바꾸면 떨린다. */
	private void spring(DrawContext context, float clock) {
		context.getMatrices().push();
		context.getMatrices().translate(notch(3), top + 184, 150);
		context.getMatrices().scale(15.5f, -15.5f, 15.5f);
		Matrix4f m = new Matrix4f(context.getMatrices().peek().getPositionMatrix()).rotateX(0.55f).rotateZ((float) Math.PI / 2);
		MESH.reset();
		float curve = -(0.02f + 0.085f * bend) + wobble * 0.10f;
		for (int i = 0; i < 9; i++) {
			MESH.card(new Matrix4f().translate(0, 0, -0.10f * i + 0.4f), i * 4, data.backDesign, curve * (1f - 0.05f * i), true, 1f - 0.04f * i);
		}
		DeckDrawer.flush(painter(context), m, MESH, data.backDesign, false, 0f);
		context.draw();
		context.getMatrices().pop();
	}

	private void labels(DrawContext context, int mx, int my, int accent) {
		context.getMatrices().push();
		context.getMatrices().translate(0, 0, 320);
		text(context, title, left + 12, top + 9, GOLD);
		Text keys = Text.translatable("deck.cardistry_deck.hint");
		text(context, keys, left + WIDTH - 12 - textRenderer.getWidth(keys), top + 9, FAINT);
		for (int i = 0; i < DeckConfig.SKINS; i++) {
			Text name = Text.translatable("deck.cardistry_deck.back." + i);
			text(context, name, left + FIRST + (i + 0.5f) * SLOT - textRenderer.getWidth(name) / 2f, top + CARD_TOP + 92, i == data.backDesign ? INK : DIM);
		}
		Text tension = Text.translatable("deck.cardistry_deck.tension", data.springTension);
		text(context, tension, left + 14, top + 146, INK);
		float x = left + 206;
		int hover = slotAt(mx, my), back = hover >= 0 ? hover : data.backDesign;
		text(context, Text.translatable("deck.cardistry_deck.back." + back), x, top + 146, 0xFF000000 | CardFx.color(back));
		float y = top + 158;
		for (OrderedText line : textRenderer.wrapLines(Text.translatable("deck.cardistry_deck.back." + back + ".desc"), WIDTH - 216)) {
			context.drawText(textRenderer, line, Math.round(x), Math.round(y), DIM, false);
			y += 10;
		}
		int t = data.springTension;
		text(context, Text.translatable("deck.cardistry_deck.stat.rate", String.format("%.0f", DeckConfig.cardRate(t))), x, top + 190, INK);
		text(context, Text.translatable("deck.cardistry_deck.stat.damage", String.format("%.1f", DeckConfig.cardDamage(t))), x + 78, top + 190, INK);
		text(context, Text.translatable("deck.cardistry_deck.spread." + (t <= 2 ? "wide" : t == 3 ? "even" : "tight")), x, top + 201, DIM);
		context.getMatrices().pop();
	}

	private void text(DrawContext context, Text text, float x, float y, int color) {
		context.drawText(textRenderer, text, Math.round(x), Math.round(y), color, false);
	}

	private static float smooth(float t) {
		return t * t * (3 - 2 * t);
	}
}
