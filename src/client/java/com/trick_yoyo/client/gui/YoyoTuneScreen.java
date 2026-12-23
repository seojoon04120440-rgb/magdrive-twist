package com.trick_yoyo.client.gui;

import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.gui.Shapes2D;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.TrickYoyoClient;
import com.trick_yoyo.client.fx.YoyoFx;
import com.trick_yoyo.client.render.YoyoDrawer;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.registry.ModSounds;
import net.minecraft.client.MinecraftClient;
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
 * 정비대. 왼쪽의 요요는 드래그로 돌려 보고 클릭하면 분해된다. 베어링에 마우스를 올리면 갈아 끼우듯 벌어져 속이 보인다.
 * 1~4 = 마감, B 또는 휠 = 베어링.
 */
public final class YoyoTuneScreen extends Screen {
	private static final int WIDTH = 360, HEIGHT = 206, STAGE = 176, COLUMN = 188;
	private static final int INK = 0xFFE8EDF4, DIM = 0xFF8D97A6;
	/** 막대: 되돌아오는 빠르기, 슬립 피해, 슬립 시간, 바인드. 베어링마다 0~1. */
	private static final float[][] BARS = {{0.95f, 0.50f, 0.42f, 0.35f}, {0.78f, 0.80f, 0.95f, 0.90f}};
	private static final String[] BAR_NAMES = {"speed", "sleep", "time", "bind"};

	private final YoyoData data;
	private int left, top;
	private float open, explode, yaw = -38, pitch = 20, yawSpeed = 16, angle, spin = 0.4f, flash;
	private final float[] bars = new float[4], lift = new float[4];
	private boolean apart, dragging, dragged;
	private long lastFrame = Util.getMeasuringTimeMs();

	public YoyoTuneScreen(YoyoData data) {
		super(Text.translatable("yoyo.trick_yoyo.title"));
		this.data = data;
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		play(ModSounds.YOYO_PART, 0.9f, 0.7f);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void tick() {
		if (client == null || client.player == null || !client.player.isAlive() || !TrickYoyoItem.isHeld(client.player)) {
			close();
		}
	}

	// ---- 조작 ---------------------------------------------------------------

	private float cx() {
		return left + STAGE / 2f + 4;
	}

	private float cy() {
		return top + 104;
	}

	private float bearingY(int i) {
		return top + 34 + i * 22;
	}

	private float finishX(int i) {
		return left + COLUMN + i * 41;
	}

	private float finishY() {
		return top + 94;
	}

	private int bearingAt(double mx, double my) {
		for (int i = 0; i < 2; i++) {
			if (mx >= left + COLUMN && mx <= left + WIDTH - 10 && my >= bearingY(i) && my <= bearingY(i) + 19) {
				return i;
			}
		}
		return -1;
	}

	private int finishAt(double mx, double my) {
		for (int i = 0; i < YoyoConfig.FINISHES; i++) {
			if (mx >= finishX(i) && mx <= finishX(i) + 38 && my >= finishY() && my <= finishY() + 34) {
				return i;
			}
		}
		return -1;
	}

	private boolean onStage(double mx, double my) {
		return mx >= left + 4 && mx <= left + STAGE && my >= top + 20 && my <= top + HEIGHT - 6;
	}

	private void bearing(int value) {
		if (value != data.bearing) {
			data.bearing = value;
			changed(1.0f + 0.15f * value);
		}
	}

	private void finish(int value) {
		if (value != data.finish) {
			data.finish = value;
			changed(1.25f + 0.08f * value);
		}
	}

	private void changed(float pitch) {
		flash = 1f;
		spin = 3.4f;
		play(ModSounds.YOYO_PART, pitch, 0.8f);
		TrickYoyoClient.sendTuning(data);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		int b = bearingAt(mx, my), f = finishAt(mx, my);
		if (b >= 0) {
			bearing(b);
			return true;
		}
		if (f >= 0) {
			finish(f);
			return true;
		}
		if (onStage(mx, my)) {
			dragging = true;
			dragged = false;
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragging) {
			dragged |= Math.abs(dx) + Math.abs(dy) > 0.5;
			yaw += (float) dx * 1.1f;
			pitch = MathHelper.clamp(pitch + (float) dy * 0.9f, -80, 80);
			yawSpeed = (float) dx * 14f;
			return true;
		}
		return super.mouseDragged(mx, my, button, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		if (dragging && !dragged) {
			apart = !apart;
			play(ModSounds.YOYO_PART, apart ? 0.85f : 1.1f, 0.8f);
		}
		dragging = false;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount) {
		bearing(amount > 0 ? YoyoConfig.RESPONSIVE : YoyoConfig.UNRESPONSIVE);
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (key >= '1' && key <= '4') {
			finish(key - '1');
			return true;
		}
		if (key == 'B') {
			bearing(1 - data.bearing);
			return true;
		}
		if (MagDriveTwistClient.isTuneKey(key, scan)) {
			close();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	// ---- 그리기 ---------------------------------------------------------------

	@Override
	public void render(DrawContext context, int mx, int my, float delta) {
		long time = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (time - lastFrame) / 1000f);
		lastFrame = time;
		int overBearing = bearingAt(mx, my), overFinish = finishAt(mx, my);
		animate(dt, overBearing, overFinish);
		int color = 0xFF000000 | YoyoFx.color(data.finish);

		context.fillGradient(0, 0, width, height, 0xB0080A0F, 0xD0080A0F);
		context.getMatrices().push();
		float grow = 0.94f + 0.06f * open;
		context.getMatrices().translate(width / 2f, height / 2f, 0);
		context.getMatrices().scale(grow, grow, 1);
		context.getMatrices().translate(-width / 2f, -height / 2f, 0);

		Shapes2D.begin(context);
		Shapes2D.panel(context, left - 1, top - 1, WIDTH + 2, HEIGHT + 2, 9, 0xFF3A4250, 0xFF1C2129);
		Shapes2D.panel(context, left, top, WIDTH, HEIGHT, 8, 0xFF1D2128, 0xFF12151A);
		// 회전계 눈금판: 72칸 가운데 돌고 있는 만큼 켜진다
		Shapes2D.arc(context, cx(), cy(), 0, 78, 0, 360, (d, o) -> o ? 0xFF11141A : 0xFF20262F);
		float lit = MathHelper.clamp(spin / 3.4f, 0.04f, 1f);
		for (int i = 0; i < 72; i++) {
			float d = -150 + i * 300 / 71f;
			boolean on = i / 71f <= lit;
			Shapes2D.arc(context, cx(), cy(), i % 6 == 0 ? 70f : 73f, 77f, d - 0.9f, d + 0.9f, on ? Shapes2D.blend(color, 0xFFFFFFFF, i / 71f * 0.5f) : 0xFF39414D);
		}
		for (int i = 0; i < 2; i++) {
			boolean on = data.bearing == i;
			Shapes2D.panel(context, left + COLUMN - 1, bearingY(i) - 1, WIDTH - COLUMN - 8, 21, 5, on ? color : overBearing == i ? 0xFF566172 : 0xFF323A46, on ? Shapes2D.light(color, 0.6f) : 0xFF262D37);
			Shapes2D.panel(context, left + COLUMN, bearingY(i), WIDTH - COLUMN - 10, 19, 4, on ? 0xFF242B36 : 0xFF14181E, on ? 0xFF1A2029 : 0xFF101318);
			// 줄이 닿는 면의 모양: 평평한 것과 오목한 것
			float bx = left + COLUMN + 11, by = bearingY(i) + 9.5f;
			Shapes2D.arc(context, bx, by, 0, 6.4f, 0, 360, i == 0 ? 0xFF9AA6B5 : 0xFFDCEBF6);
			Shapes2D.arc(context, bx, by, 0, 4.4f, 0, 360, 0xFF1A2029);
			for (int k = 0; k < 8; k++) {
				double a = k * Math.PI / 4 + angle * 0.4;
				Shapes2D.arc(context, bx + (float) Math.cos(a) * 3.4f, by + (float) Math.sin(a) * 3.4f, 0, 1.0f, 0, 360, i == 0 ? 0xFFB9C4D2 : 0xFFFFFFFF);
			}
			Shapes2D.arc(context, bx, by, 0, 1.7f, 0, 360, 0xFF7B8594);
		}
		for (int i = 0; i < YoyoConfig.FINISHES; i++) {
			boolean on = data.finish == i;
			int c = 0xFF000000 | YoyoFx.color(i);
			Shapes2D.panel(context, finishX(i) - 1, finishY() - 1, 40, 36, 5, on ? c : overFinish == i ? 0xFF566172 : 0xFF323A46, on ? Shapes2D.light(c, 0.6f) : 0xFF262D37);
			Shapes2D.panel(context, finishX(i), finishY(), 38, 34, 4, on ? 0xFF262D38 : 0xFF14181E, 0xFF101318);
		}
		for (int i = 0; i < 4; i++) {
			float y = barY(i) + 2.5f, x = left + COLUMN + 62, w = 94;
			Shapes2D.panel(context, x, y, w, 4, 2, 0xFF0B0D11, 0xFF0B0D11);
			Shapes2D.panel(context, x, y, Math.max(4, w * bars[i]), 4, 2, color, Shapes2D.light(color, 0.65f));
		}
		Shapes2D.end();

		yoyo(context, cx(), cy(), 42f / (1f + explode * 0.55f), data.finish, yaw, pitch, explode, angle, MathHelper.clamp(spin / 3.4f, 0f, 1f) * 0.8f);
		for (int i = 0; i < YoyoConfig.FINISHES; i++) {
			yoyo(context, finishX(i) + 19, finishY() + 17 - lift[i], 11.5f + 1.2f * lift[i], i, -42 + 25 * lift[i], 20, 0, data.finish == i ? angle : 0.6f, 0);
		}

		context.getMatrices().push();
		context.getMatrices().translate(0, 0, 300);
		text(context, title, left + 10, top + 8, INK);
		text(context, Text.translatable("yoyo.trick_yoyo.bearing"), left + COLUMN, top + 20, DIM);
		for (int i = 0; i < 2; i++) {
			text(context, Text.translatable("yoyo.trick_yoyo.bearing." + i), left + COLUMN + 23, bearingY(i) + 6, data.bearing == i ? 0xFFFFFFFF : overBearing == i ? INK : DIM);
		}
		text(context, Text.translatable("yoyo.trick_yoyo.finish"), left + COLUMN, top + 80, DIM);
		Text name = Text.translatable("yoyo.trick_yoyo.finish." + data.finish);
		text(context, name, left + WIDTH - 10 - textRenderer.getWidth(name), top + 80, color);
		for (int i = 0; i < 4; i++) {
			text(context, Text.translatable("yoyo.trick_yoyo.stat." + BAR_NAMES[i]), left + COLUMN, barY(i), DIM);
		}
		Text hint = Text.translatable(overBearing >= 0 ? "yoyo.trick_yoyo.bearing." + overBearing + ".desc" : "yoyo.trick_yoyo.hint");
		int y = top + HEIGHT + 4;
		for (OrderedText line : textRenderer.wrapLines(hint, WIDTH)) {
			context.drawText(textRenderer, line, Math.round((width - textRenderer.getWidth(line)) / 2f), Math.min(y, height - 10), 0xFFC4CDDA, false);
			y += 10;
		}
		context.getMatrices().pop();
		context.getMatrices().pop();
	}

	private float barY(int i) {
		return top + 140 + i * 15;
	}

	private void animate(float dt, int overBearing, int overFinish) {
		open += (1 - open) * (1 - (float) Math.exp(-14 * dt));
		float want = overBearing >= 0 ? 0.62f : apart ? 1f : 0f;
		explode += (want - explode) * (1 - (float) Math.exp(-8 * dt));
		if (!dragging) {
			yawSpeed += (16f - yawSpeed) * (1 - (float) Math.exp(-2 * dt));
			if (explode > 0.15f) {
				// 벌어지면 옆에서 보이는 각도로 돌아가 부품이 한 줄로 늘어선다
				float want2 = -62 + 6 * MathHelper.sin(lastFrame / 900f);
				yaw += MathHelper.wrapDegrees(want2 - yaw) * (1 - (float) Math.exp(-6 * dt));
				pitch += (16 - pitch) * (1 - (float) Math.exp(-6 * dt));
			} else {
				yaw += yawSpeed * dt;
			}
		}
		// 벌어지면 회전이 멎는다
		float idle = explode > 0.1f ? 0f : 0.5f;
		spin += (idle - spin) * (1 - (float) Math.exp((explode > 0.1f ? -6 : -1.3f) * dt));
		angle += spin * dt * 20f;
		flash = Math.max(0, flash - dt * 3f);
		for (int i = 0; i < 4; i++) {
			bars[i] += (BARS[data.bearing][i] - bars[i]) * (1 - (float) Math.exp(-10 * dt));
			lift[i] += ((overFinish == i ? 1f : 0f) - lift[i]) * (1 - (float) Math.exp(-14 * dt));
		}
	}

	private void yoyo(DrawContext context, float x, float y, float size, int finish, float yaw, float pitch, float apart, float angle, float rpm) {
		context.draw();
		context.getMatrices().push();
		context.getMatrices().translate(x, y, 160);
		context.getMatrices().scale(size, -size, size);
		Matrix4f m = new Matrix4f(context.getMatrices().peek().getPositionMatrix()).rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(yaw));
		DiffuseLighting.enableGuiDepthLighting();
		YoyoDrawer.Look look = new YoyoDrawer.Look();
		look.finish = finish;
		look.bearing = data.bearing;
		look.explode = apart < 0.005f ? 0f : apart;
		look.angle = angle;
		look.rpm = rpm;
		look.glow = 0.25f * flash;
		look.fine = size > 14;
		YoyoDrawer.draw(new GamePainter(context.getVertexConsumers(), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, null, true), m, look);
		context.draw();
		context.getMatrices().pop();
	}

	private void text(DrawContext context, Text text, float x, float y, int color) {
		context.drawText(textRenderer, text, Math.round(x), Math.round(y), color, false);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
	}
}
