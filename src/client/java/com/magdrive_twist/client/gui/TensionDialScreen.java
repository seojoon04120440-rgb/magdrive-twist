package com.magdrive_twist.client.gui;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.cube.SolveScript;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.magdrive_twist.item.TuningStats;
import com.magdrive_twist.registry.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/**
 * 72단 톱니 다이얼. 바깥 톱니 = 텐션 12단, 안쪽 톱니 = 트래블 6단, 가운데 = 지금 큐브(로드에 마우스를 올리면 분해되어 자석이 보인다).
 * 휠, 클릭, 드래그로 조절하고 바꿀 때마다 서버로 보낸다.
 */
public final class TensionDialScreen extends Screen {
	private static final int WIDTH = 392, HEIGHT = 214;
	private static final int INK = 0xFFE8EDF4, DIM = 0xFF8D97A6, FAINT = 0xFF566070, CYAN = 0xFF35C8FF, PINK = 0xFFFF4D6A, GOLD = 0xFFFFC83A;
	private static final float OUTER_TIP = 92, OUTER_ROOT = 85, OUTER_IN = 66, INNER_TIP = 63, INNER_ROOT = 57, INNER_IN = 42;
	private static final int NONE = 0, TENSION = 1, TRAVEL = 2;
	/** 오른쪽 열의 왼쪽 끝, 이름표 너비, 조작 칸 너비. */
	private static final int COLUMN = 208, LABEL = 58, CONTROL = 118;

	/** 원클릭 프리셋: 텐션, 트래블, 코너, 엣지, 루브. */
	private static final int[][] PRESETS = {{2, 6, TwistConfig.CORNER_LIGHT, 0, TwistConfig.LUBE_DRY}, {6, 4, TwistConfig.CORNER_MEDIUM, 1, TwistConfig.LUBE_SILK}, {12, 2, TwistConfig.CORNER_STRONG, 1, TwistConfig.LUBE_DRY}};
	private static final String[] PRESET_NAMES = {"speed", "balanced", "heavy"};
	private static final int[] PRESET_COLORS = {0xFF35C8FF, 0xFFB08CFF, 0xFFFF6A4A};

	private final CubeData data;
	/** 화면을 열 때의 수치. 막대에 옅은 눈금으로 남겨 비교하게 한다. */
	private final TuningStats before;
	private int left, top;
	private float tensionAngle, travelAngle, tensionSpeed, travelSpeed;
	private float dragAngle, dragRest;
	private float explode, cubeYaw = 35, cubePitch = 26, open;
	private final float[] bars = new float[7];
	private float shownDps, flash;
	private long lastFrame = Util.getMeasuringTimeMs(), lastChange;

	public TensionDialScreen(CubeData data) {
		super(Text.translatable("tuning.magdrive_twist.title"));
		this.data = data;
		this.before = TuningStats.of(data);
		tensionAngle = tensionTarget();
		travelAngle = travelTarget();
		shownDps = before.dps();
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		play(ModSounds.TUNE_OPEN, 1f, 0.6f);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void tick() {
		if (client == null || client.player == null || !client.player.isAlive() || !MagDriveCubeItem.isHeld(client.player)) {
			close();
		}
	}

	/** 서버가 확정한 값. 방금 만진 값이 오가는 중이면 덮어쓰지 않는다. */
	public void synced(CubeData server) {
		data.cfopCharge = server.cfopCharge;
		if (Util.getMeasuringTimeMs() - lastChange > 400) {
			data.tensionGear = server.tensionGear;
			data.travelGear = server.travelGear;
			data.cornerRod = server.cornerRod;
			data.edgeRepulsion = server.edgeRepulsion;
			data.lubeMode = server.lubeMode;
		}
	}

	private float tensionTarget() {
		return -(data.tensionGear - 1) * 30f;
	}

	private float travelTarget() {
		return -(data.travelGear - 1) * 60f;
	}

	private float cx() {
		return left + 104;
	}

	private float cy() {
		return top + 110;
	}

	// ---- 조작 --------------------------------------------------------------

	private void changed(SoundEvent sound, float pitch) {
		lastChange = Util.getMeasuringTimeMs();
		flash = 1f;
		play(sound, pitch, 0.7f);
		MagDriveTwistClient.sendTuning(data);
	}

	private void setTension(int value) {
		value = MathHelper.clamp(value, TwistConfig.TENSION_MIN, TwistConfig.TENSION_MAX);
		if (value != data.tensionGear) {
			data.tensionGear = value;
			changed(ModSounds.GEAR_TICK, 1.18f - 0.035f * value);
		}
	}

	private void setTravel(int value) {
		value = MathHelper.clamp(value, TwistConfig.TRAVEL_MIN, TwistConfig.TRAVEL_MAX);
		if (value != data.travelGear) {
			data.travelGear = value;
			changed(ModSounds.GEAR_TICK, 1.15f + 0.05f * value);
		}
	}

	private int ringAt(double mx, double my) {
		double r = Math.hypot(mx - cx(), my - cy());
		return r <= OUTER_TIP + 4 && r > OUTER_IN - 1 ? TENSION : r <= OUTER_IN - 1 && r > INNER_IN ? TRAVEL : NONE;
	}

	private float angleAt(double mx, double my) {
		return (float) Math.toDegrees(Math.atan2(mx - cx(), -(my - cy())));
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double amount) {
		int step = amount > 0 ? 1 : -1;
		if (ringAt(mx, my) == TRAVEL || hasShiftDown()) {
			setTravel(data.travelGear + step);
		} else {
			setTension(data.tensionGear + step);
		}
		return true;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		int ring = ringAt(mx, my);
		if (ring != NONE) {
			dragAngle = angleAt(mx, my);
			dragRest = 0;
			// 숫자를 바로 누르면 그 단으로 간다
			float local = MathHelper.wrapDegrees(dragAngle - (ring == TENSION ? tensionAngle : travelAngle));
			if (ring == TENSION) {
				setTension(Math.floorMod(Math.round(local / 30f), 12) + 1);
			} else {
				setTravel(Math.floorMod(Math.round(local / 60f), 6) + 1);
			}
			dragStart = ring;
			return true;
		}
		int preset = presetAt(mx, my);
		if (preset >= 0) {
			if (preset != activePreset()) {
				int[] p = PRESETS[preset];
				data.tensionGear = p[0];
				data.travelGear = p[1];
				data.cornerRod = p[2];
				data.edgeRepulsion = p[3] == 1;
				data.lubeMode = p[4];
				changed(ModSounds.TUNE_OPEN, 1.2f - 0.14f * preset);
			}
			return true;
		}
		int row = rowAt(mx, my);
		if (row == 0) {
			int rod = MathHelper.clamp((int) ((mx - left - COLUMN - LABEL) / (CONTROL / 3f)), 0, 2);
			if (rod != data.cornerRod) {
				data.cornerRod = rod;
				changed(ModSounds.ROD_SWITCH, 0.9f + rod * 0.12f);
			}
			return true;
		}
		if (row == 1) {
			data.edgeRepulsion = !data.edgeRepulsion;
			changed(ModSounds.ROD_SWITCH, data.edgeRepulsion ? 1.25f : 0.8f);
			return true;
		}
		if (row == 2) {
			data.lubeMode = 1 - data.lubeMode;
			changed(ModSounds.LUBE, data.lubeMode == TwistConfig.LUBE_SILK ? 0.9f : 1.2f);
			return true;
		}
		return super.mouseClicked(mx, my, button);
	}

	private int dragStart = NONE;

	@Override
	public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
		if (dragStart == NONE) {
			if (Math.hypot(mx - cx(), my - cy()) < INNER_IN) {
				cubeYaw += (float) dx * 1.4f;
				cubePitch = MathHelper.clamp(cubePitch + (float) dy * 1.4f, -80, 80);
				return true;
			}
			return super.mouseDragged(mx, my, button, dx, dy);
		}
		float now = angleAt(mx, my);
		dragRest -= MathHelper.wrapDegrees(now - dragAngle);
		dragAngle = now;
		float notch = dragStart == TENSION ? 30f : 60f;
		while (Math.abs(dragRest) > notch * 0.6f) {
			int step = dragRest > 0 ? 1 : -1;
			dragRest -= step * notch;
			if (dragStart == TENSION) {
				setTension(data.tensionGear + step);
			} else {
				setTravel(data.travelGear + step);
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragStart = NONE;
		return super.mouseReleased(mx, my, button);
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		if (MagDriveTwistClient.isTuneKey(key, scan)) {
			close();
			return true;
		}
		return super.keyPressed(key, scan, modifiers);
	}

	/** 오른쪽 세 줄 중 어디에 마우스가 있는지. 0 코너 로드, 1 엣지, 2 루브. */
	private int rowAt(double mx, double my) {
		if (mx < left + COLUMN || mx > left + COLUMN + LABEL + CONTROL) {
			return -1;
		}
		for (int row = 0; row < 3; row++) {
			float y = rowY(row);
			if (my >= y - 1 && my <= y + 15) {
				return row;
			}
		}
		return -1;
	}

	private float rowY(int row) {
		return top + 23 + row * 18.5f;
	}

	/** 프리셋 단추 세 개의 자리. */
	private float presetY() {
		return top + 80;
	}

	private float presetX(int i) {
		return left + COLUMN + i * (LABEL + CONTROL + 2) / 3f;
	}

	private static float presetWidth() {
		return (LABEL + CONTROL + 2) / 3f - 4;
	}

	private int presetAt(double mx, double my) {
		for (int i = 0; i < PRESETS.length; i++) {
			if (mx >= presetX(i) && mx <= presetX(i) + presetWidth() && my >= presetY() && my <= presetY() + 13) {
				return i;
			}
		}
		return -1;
	}

	private int activePreset() {
		for (int i = 0; i < PRESETS.length; i++) {
			int[] p = PRESETS[i];
			if (data.tensionGear == p[0] && data.travelGear == p[1] && data.cornerRod == p[2] && data.edgeRepulsion == (p[3] == 1) && data.lubeMode == p[4]) {
				return i;
			}
		}
		return -1;
	}

	// ---- 그리기 ------------------------------------------------------------

	@Override
	public void render(DrawContext context, int mx, int my, float delta) {
		long time = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (time - lastFrame) / 1000f);
		lastFrame = time;
		animate(dt, mx, my);

		context.fillGradient(0, 0, width, height, 0xB0080A0F, 0xD0080A0F);
		TuningStats stats = TuningStats.of(data);
		context.getMatrices().push();
		float grow = 0.94f + 0.06f * open;
		context.getMatrices().translate(width / 2f, height / 2f, 0);
		context.getMatrices().scale(grow, grow, 1);
		context.getMatrices().translate(-width / 2f, -height / 2f, 0);

		Shapes2D.begin(context);
		Shapes2D.panel(context, left - 1, top - 1, WIDTH + 2, HEIGHT + 2, 9, 0xFF3A4250, 0xFF1C2129);
		Shapes2D.panel(context, left, top, WIDTH, HEIGHT, 8, 0xFF1D2128, 0xFF12151A);
		dial(context, mx, my);
		controls(context, mx, my);
		stats(context, stats);
		fan(context, stats);
		Shapes2D.end();

		cube(context);
		labels(context, stats, mx, my);
		context.getMatrices().pop();
	}

	private void animate(float dt, int mx, int my) {
		open += (1 - open) * (1 - (float) Math.exp(-14 * dt));
		// 톱니는 스프링으로 돈다: 살짝 지나쳤다가 단에 걸린다
		int steps = Math.max(1, Math.round(dt / 0.004f));
		float h = dt / steps;
		for (int i = 0; i < steps; i++) {
			tensionSpeed += (MathHelper.wrapDegrees(tensionTarget() - tensionAngle) * 420f - tensionSpeed * 24f) * h;
			tensionAngle += tensionSpeed * h;
			travelSpeed += (MathHelper.wrapDegrees(travelTarget() - travelAngle) * 420f - travelSpeed * 24f) * h;
			travelAngle += travelSpeed * h;
		}
		int row = rowAt(mx, my);
		float want = row == 0 || row == 1 ? 0.55f : Math.hypot(mx - cx(), my - cy()) < INNER_IN ? 0.22f : 0f;
		explode += (want - explode) * (1 - (float) Math.exp(-9 * dt));
		cubeYaw += dt * 14f;
		flash = Math.max(0, flash - dt * 3f);
		TuningStats s = TuningStats.of(data);
		float[] goal = fractions(s);
		for (int i = 0; i < bars.length; i++) {
			bars[i] += (goal[i] - bars[i]) * (1 - (float) Math.exp(-12 * dt));
		}
		shownDps += (s.dps() - shownDps) * (1 - (float) Math.exp(-12 * dt));
	}

	private static float[] fractions(TuningStats s) {
		return new float[] {s.damage() / 14.5f, s.attacksPerSecond() / 5f, s.pierce() / 0.5f, s.hitstop() / 3f, s.range() / 5f, s.halfArc() / 120f, s.lockTicks() / 45f};
	}

	/** 빗질한 금속: 각도에 따라 밝기가 두 번 오르내리는 결. */
	private static Shapes2D.Shade metal(int base, float turn, float lift) {
		return (d, outer) -> {
			double a = Math.toRadians(d);
			float k = 0.78f + 0.20f * (float) Math.cos(2 * a - 0.9) + 0.07f * (float) Math.cos(5 * a - Math.toRadians(turn) * 2) + lift;
			return Shapes2D.light(base, outer ? k * 1.12f : k * 0.86f);
		};
	}

	private void dial(DrawContext context, int mx, int my) {
		float x = cx(), y = cy();
		int hover = dragStart != NONE ? dragStart : ringAt(mx, my);
		// 맞물려 도는 작은 톱니 둘
		float pinion = -tensionAngle * 36f / 10f;
		for (int i = 0; i < 2; i++) {
			double a = Math.toRadians(i == 0 ? 132 : 228);
			float px = x + (float) Math.sin(a) * 110, py = y - (float) Math.cos(a) * 110;
			Shapes2D.gear(context, px, py, 5, 15, 21, 10, pinion + (i == 0 ? 6 : 24), metal(0xFF5D6673, pinion, 0));
			Shapes2D.arc(context, px, py, 0, 3.4f, 0, 360, 0xFF2A2F38);
		}
		Shapes2D.arc(context, x, y, 0, OUTER_TIP + 2.5f, 0, 360, 0xFF0C0E12);
		Shapes2D.gear(context, x, y, OUTER_IN, OUTER_ROOT, OUTER_TIP, 36, tensionAngle + 5, metal(0xFF7B8594, tensionAngle, hover == TENSION ? 0.16f : 0f));
		Shapes2D.gear(context, x, y, INNER_IN, INNER_ROOT, INNER_TIP, 24, travelAngle + 7.5f, metal(0xFF4C5563, travelAngle, hover == TRAVEL ? 0.18f : 0f));
		Shapes2D.arc(context, x, y, 0, INNER_IN - 1.5f, 0, 360, (d, o) -> o ? 0xFF161A20 : 0xFF262C36);

		// 지금 단까지 차오르는 빛
		Shapes2D.arc(context, x, y, OUTER_IN + 0.8f, OUTER_IN + 2.4f, 0, 30f * data.tensionGear, (d, o) -> Shapes2D.blend(CYAN, PINK, d / 360f));
		Shapes2D.arc(context, x, y, INNER_IN + 0.8f, INNER_IN + 2.2f, 0, 60f * data.travelGear, 0xFFFFC83A);
		// 72눈금
		for (int i = 0; i < 72; i++) {
			boolean on = i < data.gearIndex();
			float d = i * 5f;
			Shapes2D.arc(context, x, y, OUTER_TIP + 4f, OUTER_TIP + (i % 6 == 0 ? 8.5f : 6.5f), d - 0.7f, d + 0.7f, on ? Shapes2D.blend(CYAN, PINK, i / 72f) : 0xFF39414D);
		}
		// 맨 위 지시 바늘
		float py = y - OUTER_IN + 1 + flash * 1.5f;
		Shapes2D.triangle(context, x - 5, y - OUTER_TIP - 3, x, py - 14, x + 5, y - OUTER_TIP - 3, PINK);
		Shapes2D.arc(context, x, y, OUTER_IN + 3.4f, OUTER_ROOT - 1, -14, 14, Shapes2D.alpha(0xFFFFFF, 0.10f + 0.25f * flash));
		Shapes2D.arc(context, x, y, INNER_IN + 3f, INNER_ROOT - 1, -27, 27, Shapes2D.alpha(0xFFFFFF, 0.08f + 0.18f * flash));
	}

	private void controls(DrawContext context, int mx, int my) {
		int hover = rowAt(mx, my);
		float x = left + COLUMN + LABEL, third = CONTROL / 3f, half = CONTROL / 2f;
		for (int row = 0; row < 3; row++) {
			Shapes2D.panel(context, x - 1, rowY(row) - 1, CONTROL + 2, 18, 5, hover == row ? 0xFF566172 : 0xFF323A46, hover == row ? 0xFF434C5A : 0xFF262D37);
			Shapes2D.panel(context, x, rowY(row), CONTROL, 16, 4, 0xFF0E1116, 0xFF151920);
		}
		int active = activePreset(), over = presetAt(mx, my);
		for (int i = 0; i < PRESETS.length; i++) {
			boolean on = i == active;
			Shapes2D.panel(context, presetX(i) - 1, presetY() - 1, presetWidth() + 2, 15, 4.5f, on ? PRESET_COLORS[i] : over == i ? 0xFF667284 : 0xFF3A4350, on ? Shapes2D.light(PRESET_COLORS[i], 0.6f) : 0xFF2A313C);
			Shapes2D.panel(context, presetX(i), presetY(), presetWidth(), 13, 3.5f, on ? Shapes2D.light(PRESET_COLORS[i], 0.42f) : 0xFF1B2028, on ? Shapes2D.light(PRESET_COLORS[i], 0.26f) : 0xFF14181E);
		}
		// 코너 로드: 세 칸, 로드 굵기로 세기를 보여 준다
		Shapes2D.panel(context, x + data.cornerRod * third + 1, rowY(0) + 1, third - 2, 14, 3, 0xFF43506A, 0xFF2D3746);
		for (int i = 0; i < 3; i++) {
			float cx = x + i * third + 8, cy = rowY(0) + 8, w = 1.4f + i;
			Shapes2D.panel(context, cx - w, cy - 5, w * 2, 5, 0.8f, PINK, PINK);
			Shapes2D.panel(context, cx - w, cy, w * 2, 5, 0.8f, CYAN, CYAN);
		}
		// 엣지 반발
		Shapes2D.panel(context, x + CONTROL - 34, rowY(1) + 3, 30, 10, 5, data.edgeRepulsion ? 0xFF1A6E94 : 0xFF2A313C, data.edgeRepulsion ? 0xFF1F87B4 : 0xFF333B48);
		Shapes2D.panel(context, x + CONTROL - (data.edgeRepulsion ? 19 : 33), rowY(1) + 4, 14, 8, 4, 0xFFF2F6FB, 0xFFC5CEDA);
		// 루브
		boolean silk = data.lubeMode == TwistConfig.LUBE_SILK;
		Shapes2D.panel(context, x + (silk ? half : 0) + 1, rowY(2) + 1, half - 2, 14, 3, silk ? 0xFF1F6F92 : 0xFF9A6522, silk ? 0xFF175571 : 0xFF714A17);
	}

	private float barY(int i) {
		return top + 112 + i * 13f;
	}

	private void stats(DrawContext context, TuningStats s) {
		float x = left + COLUMN + 38, w = 42;
		float[] old = fractions(before);
		for (int i = 0; i < 7; i++) {
			float y = barY(i) + 2.5f;
			Shapes2D.panel(context, x, y, w, 4, 2, 0xFF0B0D11, 0xFF0B0D11);
			float f = MathHelper.clamp(bars[i], 0.03f, 1f);
			Shapes2D.panel(context, x, y, Math.max(4, w * f), 4, 2, i < 4 ? PINK : CYAN, i < 4 ? 0xFFC22B48 : 0xFF1E93C4);
			float mark = x + w * MathHelper.clamp(old[i], 0f, 1f);
			Shapes2D.panel(context, mark - 0.5f, y - 1, 1, 6, 0.4f, 0xC0FFFFFF, 0xC0FFFFFF);
		}
	}

	/** 위에서 내려다본 실제 판정: 부채꼴 = 타격, 바깥 옅은 부채꼴 = 자석 견인. 한 칸 = 1블록. */
	private void fan(DrawContext context, TuningStats s) {
		float x = left + COLUMN + 148, y = top + 158, unit = 3.7f;
		for (int i = 1; i <= 7; i++) {
			Shapes2D.arc(context, x, y, i * unit - 0.2f, i * unit + 0.2f, -180, 180, 0x18FFFFFF);
		}
		float arc = s.halfArc();
		Shapes2D.arc(context, x, y, 2, s.pullRange() * unit, -Math.min(180, arc + 15), Math.min(180, arc + 15), Shapes2D.alpha(CYAN, 0.16f));
		Shapes2D.arc(context, x, y, 2, s.range() * unit, -arc, arc, (d, o) -> Shapes2D.alpha(PINK, o ? 0.75f : 0.25f));
		if (s.precision() > 1.001f) {
			Shapes2D.arc(context, x, y, 2, s.range() * unit, -TwistConfig.PRECISION_ANGLE / 2, TwistConfig.PRECISION_ANGLE / 2, Shapes2D.alpha(GOLD, 0.8f));
		}
		Shapes2D.arc(context, x, y, 0, 2.2f, 0, 360, 0xFFFFFFFF);
	}

	private void cube(DrawContext context) {
		context.draw();
		context.getMatrices().push();
		context.getMatrices().translate(cx(), cy(), 160);
		float size = 15.5f / (1f + explode * 0.95f);
		context.getMatrices().scale(size, -size, size);
		Matrix4f m = new Matrix4f(context.getMatrices().peek().getPositionMatrix()).rotateX((float) Math.toRadians(cubePitch)).rotateY((float) Math.toRadians(cubeYaw));
		DiffuseLighting.enableGuiDepthLighting();
		CubeLook look = new CubeLook().progress(SolveScript.progressForCharge(data.cfopCharge));
		look.explode = explode < 0.01f ? 0f : explode;
		look.glow = Math.min(1f, explode * 2f);
		CubeDrawer.draw(new GamePainter(context.getVertexConsumers(), LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV, null, true), m, look);
		context.draw();
		context.getMatrices().pop();
	}

	private void labels(DrawContext context, TuningStats s, int mx, int my) {
		context.getMatrices().push();
		context.getMatrices().translate(0, 0, 300);
		// 한글은 정수 배율이 아니면 뭉개지므로 모두 원래 크기로 쓴다
		float x = left + COLUMN, control = x + LABEL;
		text(context, title, x, top + 8, INK);
		String gear = String.format("%02d / 72", data.gearIndex());
		text(context, Text.literal(gear), control + CONTROL - textRenderer.getWidth(gear), top + 8, GOLD);

		// 톱니 위의 숫자
		for (int i = 0; i < 12; i++) {
			ringNumber(context, i + 1, tensionAngle + i * 30f, (OUTER_IN + OUTER_ROOT) / 2f + 1, i + 1 == data.tensionGear, 0xFF14181E);
		}
		for (int i = 0; i < 6; i++) {
			ringNumber(context, i + 1, travelAngle + i * 60f, (INNER_IN + INNER_ROOT) / 2f + 1, i + 1 == data.travelGear, 0xFFAEB8C6);
		}
		text(context, Text.translatable("tuning.magdrive_twist.tension", data.tensionGear), left + 9, top + 8, CYAN);
		text(context, Text.translatable("tuning.magdrive_twist.travel", data.travelGear), left + 9, top + 19, GOLD);

		String[] rows = {"corner", "edge", "lube"};
		for (int i = 0; i < 3; i++) {
			text(context, Text.translatable("tuning.magdrive_twist." + rows[i]), x, rowY(i) + 4, DIM);
		}
		for (int i = 0; i < 3; i++) {
			text(context, Text.translatable("tuning.magdrive_twist.corner." + i), control + i * CONTROL / 3f + 14, rowY(0) + 4, i == data.cornerRod ? INK : FAINT);
		}
		text(context, Text.translatable("tuning.magdrive_twist.edge." + (data.edgeRepulsion ? "on" : "off")), control + 6, rowY(1) + 4, data.edgeRepulsion ? CYAN : INK);
		for (int i = 0; i < 2; i++) {
			Text name = Text.translatable("tuning.magdrive_twist.lube." + i);
			text(context, name, control + CONTROL * (0.25f + 0.5f * i) - textRenderer.getWidth(name) / 2f, rowY(2) + 4, i == data.lubeMode ? INK : FAINT);
		}

		for (int i = 0; i < PRESETS.length; i++) {
			Text name = Text.translatable("tuning.magdrive_twist.preset." + PRESET_NAMES[i]);
			text(context, name, presetX(i) + (presetWidth() - textRenderer.getWidth(name)) / 2f, presetY() + 3, i == activePreset() ? 0xFFFFFFFF : i == presetAt(mx, my) ? INK : DIM);
		}

		text(context, Text.translatable("tuning.magdrive_twist.dps"), x, top + 99, DIM);
		text(context, Text.literal(String.format("%.1f", shownDps)), control, top + 99, Shapes2D.blend(INK, GOLD, flash));
		float change = s.dps() - before.dps();
		if (Math.abs(change) > 0.05f) {
			text(context, Text.literal(String.format("%+.1f", change)), control + 34, top + 99, change > 0 ? 0xFF6BE38A : 0xFFFF7A7A);
		}
		String[] values = {String.format("%.1f", s.damage()), String.format("%.1f/s", s.attacksPerSecond()), Math.round(s.pierce() * 100) + "%", String.format("%.2fs", s.hitstop() / 20f), String.format("%.1fm", s.range()), Math.round(s.halfArc() * 2) + "\u00b0", String.format("%.1fs", s.lockTicks() / 20f)};
		String[] keys = {"damage", "speed", "pierce", "hitstop", "range", "arc", "lock"};
		for (int i = 0; i < 7; i++) {
			text(context, Text.translatable("tuning.magdrive_twist." + keys[i]), x, barY(i), DIM);
			text(context, Text.literal(values[i]), x + 84, barY(i), INK);
		}

		int row = rowAt(mx, my), ring = ringAt(mx, my);
		String hint = ring == TENSION ? "hint.tension" : ring == TRAVEL ? "hint.travel" : row == 0 ? "hint.corner" : row == 1 ? "hint.edge" : row == 2 ? "hint.lube" : presetAt(mx, my) >= 0 ? "hint.preset." + PRESET_NAMES[presetAt(mx, my)] : "hint.idle";
		Text line = Text.translatable("tuning.magdrive_twist." + hint);
		text(context, line, (width - textRenderer.getWidth(line)) / 2f, Math.min(top + HEIGHT + 4, height - 10), 0xFFC4CDDA);
		context.getMatrices().pop();
	}

	private void ringNumber(DrawContext context, int number, float degrees, float radius, boolean selected, int color) {
		float a = degrees * MathHelper.RADIANS_PER_DEGREE, x = cx() + MathHelper.sin(a) * radius, y = cy() - MathHelper.cos(a) * radius;
		String s = Integer.toString(number);
		float scale = selected ? 1.15f : 0.85f;
		context.getMatrices().push();
		context.getMatrices().translate(x, y, 0);
		context.getMatrices().scale(scale, scale, 1);
		context.drawText(textRenderer, s, Math.round(-textRenderer.getWidth(s) / 2f), -4, selected ? 0xFFFFFFFF : color, selected);
		context.getMatrices().pop();
	}

	private void text(DrawContext context, Text text, float x, float y, int color) {
		context.drawText(textRenderer, text, Math.round(x), Math.round(y), color, false);
	}

	private static void play(SoundEvent sound, float pitch, float volume) {
		MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
	}
}
