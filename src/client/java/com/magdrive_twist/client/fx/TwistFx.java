package com.magdrive_twist.client.fx;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.hud.CubeHud;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.CubeMesh;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.client.render.Painter;
import com.magdrive_twist.cube.CfopTimeline;
import com.magdrive_twist.cube.CubeState;
import com.magdrive_twist.cube.SolveScript;
import com.magdrive_twist.item.TuningStats;
import com.magdrive_twist.network.ModPackets.Fx;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 월드 효과 전부. 서버가 보낸 fx 패킷과 내 입력이 모두 play() 로 들어온다. */
public final class TwistFx {
	private static final int WHITE = 0xEAF4FF, HOT = 0xFFF3D0, YELLOW = 0xFFD21E, CYAN = CubeMesh.SOUTH, PINK = CubeMesh.NORTH, VIOLET = 0xB48CFF, MINT = 0x7CF5D0;
	private static final int[] FACES = {0xFFD21E, 0xF2F6FF, 0x19D070, 0x2A78FF, 0xFF7A1E, 0xFF3048};
	/** 큐브 공간의 반변 길이 (블록). */
	private static final float ARENA = 5f;
	private static final Random RANDOM = Random.create();

	private static final List<Effect> EFFECTS = new ArrayList<>();
	private static final List<Spark> SPARKS = new ArrayList<>();
	private static final List<Shard> SHARDS = new ArrayList<>();
	/** 자석에 고정된 몹 → {고정된 시각, 풀리는 시각}. */
	private static final Map<Integer, float[]> HELD = new HashMap<>();

	private TwistFx() {
	}

	private interface Drawing {
		/** @param age 태어난 뒤 흐른 틱 */
		void draw(Glow g, Vec3d camera, float age);
	}

	private record Effect(float born, float life, Drawing drawing) {
	}

	private static final class Spark {
		Vec3d pos, prev, velocity;
		int color, age, life;
		float width, gravity;
	}

	/** 폭발할 때 날아가는 진짜 큐브 조각. */
	private static final class Shard {
		int piece, age, life;
		Vec3d pos, prev, velocity;
		float size, spin, ax, ay, az;
	}

	public static void clear() {
		EFFECTS.clear();
		SPARKS.clear();
		SHARDS.clear();
		HELD.clear();
	}

	private static void add(float life, Drawing drawing) {
		if (EFFECTS.size() < 160) {
			EFFECTS.add(new Effect(ClientCube.now(), life, drawing));
		}
	}

	// ---- 신호 ------------------------------------------------------------

	public static void play(Fx fx, int ownerId, Vec3d pos, float yaw, float pitch, float a, float b, List<Vec3d> points) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		if (world == null) {
			return;
		}
		Entity owner = world.getEntityById(ownerId);
		AbstractClientPlayerEntity player = owner instanceof AbstractClientPlayerEntity p ? p : null;
		boolean self = client.player != null && ownerId == client.player.getId();
		ClientCube cube = ClientCube.byId(ownerId);
		boolean silk = cube.silk();
		switch (fx) {
			case SWING -> {
				int combo = MathHelper.clamp(Math.round(a), 0, 2);
				TuningStats stats = TuningStats.of(cube.data);
				cube.swing(player, combo, b, stats.windup(combo));
				slash(owner, pos, yaw, pitch, combo, stats, silk);
			}
			case HIT -> {
				cube.hitstop(a * 0.9f);
				int combo = Math.round(b);
				for (Vec3d point : points) {
					lock(point, combo == 2 ? 1.25f : 0.9f);
					sparks(point, silk ? 6 : 18, silk ? 0.18f : 0.50f, silk ? RANDOM.nextBoolean() ? VIOLET : MINT : HOT);
				}
				if (self) {
					ScreenShake.add(0.12f + 0.09f * a + (combo == 2 ? 0.25f : 0f));
				}
			}
			case PULL -> {
				for (Vec3d point : points) {
					field(pos, point, 8f, 0.7f);
				}
			}
			case PULSE -> {
				for (int i = 0; i < 3; i++) {
					ringWave(pos.add(0, (i - 1) * 0.55, 0), 0.3f, a, 7f + i, i == 1 ? WHITE : CYAN, i == 1 ? 0.9f : 0.55f);
				}
				for (int i = 0; i < 14; i++) {
					double t = Math.PI * 2 * i / 14;
					spark(pos, new Vec3d(Math.cos(t) * 0.5, 0.05, Math.sin(t) * 0.5), CYAN, 8, 0.03f, 0f);
				}
			}
			case BIND -> {
				Vec3d middle = Vec3d.ZERO;
				for (Vec3d point : points) {
					middle = middle.add(point.multiply(1.0 / points.size()));
				}
				for (Vec3d point : points) {
					field(point, middle, 12f, 0.35f);
				}
			}
			case CHAIN -> {
				for (int i = 0; i + 1 < points.size(); i++) {
					silkArc(points.get(i), points.get(i + 1), 14f + i * 2);
					lock(points.get(i + 1), 0.7f);
				}
			}
			case LOOK_AHEAD -> {
				if (owner != null) {
					follow(owner, 14f, (g, at, age) -> {
						float t = age / 14f;
						for (int i = 0; i < 2; i++) {
							float r = MathHelper.lerp(ease(t), 1.6f + i * 0.5f, 0.45f);
							g.ring(at.add(0, 0.9f + i * 0.25f, 0, new Vector3f()), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), r - 0.10f, r, i == 0 ? YELLOW : WHITE, 0f, 0.8f * (1 - t), 40);
						}
					});
				}
			}
			case CHARGED -> {
				if (owner != null) {
					follow(owner, 22f, (g, at, age) -> {
						float t = age / 22f;
						for (int i = 0; i < 12; i++) {
							double turn = Math.PI * 2 * i / 12 + age * 0.16;
							float y = 0.2f + 1.8f * ease(t);
							tileFacing(g, Glow.polar(at.add(0, y, 0, new Vector3f()), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), turn, 0.95f), turn, 0.17f, FACES[i % 6], 0.95f * (1 - t * t), 0.25f * (1 - t));
						}
					});
				}
			}
			case CFOP_START -> {
				cube.solve(a > 0.5f);
				arena(ownerId, pos, yaw, a > 0.5f);
				if (self) {
					CubeHud.solveStarted();
					ScreenShake.add(0.35f);
				}
			}
			case CFOP_CROSS -> {
				crossBeams(pos, yaw);
				for (Vec3d point : points) {
					lock(point, 1f);
					sparks(point, 8, 0.3f, WHITE);
				}
				shakeNear(client, pos, 0.4f);
			}
			case CFOP_PAIR -> {
				for (int i = 0; i + 1 < points.size(); i += 2) {
					field(points.get(i), points.get(i + 1), 7f, 1f);
				}
				for (Vec3d point : points) {
					lock(point, 1.1f);
					sparks(point, 9, 0.36f, FACES[2 + Math.floorMod(Math.round(a), 4)]);
				}
				shakeNear(client, pos, 0.28f);
			}
			case CFOP_RING -> pierceRing(pos, a);
			case CFOP_PERMUTE -> {
				for (int i = 0; i + 1 < points.size(); i += 2) {
					arcSwap(points.get(i), points.get(i + 1), FACES[i / 2 % 6]);
				}
				shakeNear(client, pos, 0.4f);
			}
			case CFOP_BURST -> {
				burst(world, pos, a > 0.5f);
				for (int i = 0; i < 3; i++) {
					ringWave(pos.add(0, 0.15 + i * 0.7, 0), 0.6f, TwistConfig.CFOP_RADIUS * (1.15f - 0.2f * i), 9f + i * 2, i == 1 ? WHITE : FACES[i * 2], 0.95f - 0.2f * i);
				}
				for (Vec3d point : points) {
					lock(point, 1.7f);
					sparks(point, 14, 0.55f, HOT);
				}
				if (self) {
					CubeHud.solveFinished();
				}
				shakeNear(client, pos, 1.35f);
			}
			case ANCHOR -> {
				anchors(pos, points, a, b);
				shakeNear(client, pos, 0.4f);
			}
			case CFOP_CANCEL -> {
				cube.cancelSolve();
				if (self) {
					CubeHud.solveCancelled();
				}
			}
		}
	}

	private static void shakeNear(MinecraftClient client, Vec3d pos, float strength) {
		if (client.player != null) {
			ScreenShake.add((float) (strength * MathHelper.clamp(1.4 - client.player.getPos().distanceTo(pos) * 0.06, 0, 1)));
		}
	}

	public static void locked(int[] ids, int ticks) {
		float now = ClientCube.now();
		for (int id : ids) {
			float[] old = HELD.get(id);
			HELD.put(id, new float[] {old == null ? now : old[0], Math.max(now + ticks, old == null ? 0f : old[1])});
		}
	}

	/** 고정 표시: 발밑과 허리에서 서로 반대로 도는 두 극의 사각 틀. 풀리기 직전에 깜박인다. */
	private static void drawHeld(Glow g, Vec3d camera, float now, float delta) {
		ClientWorld world = MinecraftClient.getInstance().world;
		if (world == null) {
			return;
		}
		HELD.forEach((id, time) -> {
			Entity entity = world.getEntityById(id);
			if (entity == null || !entity.isAlive() || now > time[1]) {
				return;
			}
			float in = ease((now - time[0]) / 4f), left = time[1] - now;
			float alpha = in * (left < 7f ? 0.35f + 0.35f * MathHelper.sin(now * 2.4f) : 0.7f), half = (entity.getWidth() * 0.62f + 0.18f) * (1.7f - 0.7f * in);
			for (int i = 0; i < 2; i++) {
				double turn = now * (i == 0 ? 0.07 : -0.07) + Math.PI / 4 * i;
				Vector3f c = relative(entity.getLerpedPos(delta).add(0, i == 0 ? 0.06 : entity.getHeight() * 0.42, 0), camera);
				Vector3f u = new Vector3f((float) Math.cos(turn) * half, 0, (float) Math.sin(turn) * half), v = new Vector3f(-(float) Math.sin(turn) * half, 0, (float) Math.cos(turn) * half);
				g.tile(c, u, v, i == 0 ? CYAN : PINK, alpha, i == 0 ? alpha * 0.18f : 0f);
			}
		});
	}

	// ---- 효과 만들기 -------------------------------------------------------

	private interface Following {
		void draw(Glow g, Vector3f at, float age);
	}

	/** 주인을 따라다니는 효과. at = 카메라 기준 발밑 위치. */
	private static void follow(Entity owner, float life, Following drawing) {
		add(life, (g, camera, age) -> {
			if (!owner.isRemoved()) {
				drawing.draw(g, relative(owner.getLerpedPos(MinecraftClient.getInstance().getTickDelta()), camera), age);
			}
		});
	}

	/** CARD → CUBE: 카드가 있던 자리마다 두 극의 말뚝이 서고, 자기장이 가운데로 조여 든다. */
	private static void anchors(Vec3d center, List<Vec3d> points, float ticks, float radius) {
		add(ticks + 4f, (g, camera, age) -> {
			float in = ease(age / 4f), out = MathHelper.clamp((ticks + 4f - age) / 5f, 0f, 1f), alpha = in * out;
			Vector3f c = relative(center.add(0, 0.08, 0), camera), x = new Vector3f(1, 0, 0), z = new Vector3f(0, 0, 1);
			for (int i = 0; i < 3; i++) {
				float t = (age * 0.09f + i / 3f) % 1f, r = radius * (1 - t);
				g.ring(c, x, z, r, r + 0.22f, i == 1 ? PINK : CYAN, 0.7f * alpha * t, 0f, 56);
			}
			for (int i = 0; i < points.size(); i++) {
				Vector3f foot = relative(points.get(i).add(0, 0.03, 0), camera), top = new Vector3f(foot).add(0, 1.5f * in, 0), middle = new Vector3f(foot).lerp(top, 0.5f);
				double turn = age * 0.12 + i;
				Vector3f u = new Vector3f((float) Math.cos(turn) * 0.34f, 0, (float) Math.sin(turn) * 0.34f), v = new Vector3f(-(float) Math.sin(turn) * 0.34f, 0, (float) Math.cos(turn) * 0.34f);
				g.tile(foot, u, v, PINK, alpha, alpha * 0.4f);
				g.tile(top, u, v, CYAN, alpha, alpha * 0.4f);
				g.ribbon(foot, middle, 0.07f, PINK, 0.9f * alpha, 0.6f * alpha);
				g.ribbon(middle, top, 0.07f, CYAN, 0.6f * alpha, 0.9f * alpha);
				// 가운데로 휘어 드는 자기력선
				Vector3f last = top;
				for (int k = 1; k <= 8; k++) {
					float t = k / 8f;
					Vector3f p = new Vector3f(top).lerp(new Vector3f(c).add(0, 0.6f, 0), t).add(0, 0.7f * (float) Math.sin(Math.PI * t), 0);
					float flow = 0.35f + 0.65f * MathHelper.clamp(1f - Math.abs((age * 0.16f + i * 0.2f) % 1f - t) * 4f, 0f, 1f);
					g.ribbon(last, p, 0.05f, k % 2 == 0 ? WHITE : CYAN, 0.7f * flow * alpha, 0.7f * flow * alpha);
					last = p;
				}
			}
		});
	}

	/** 스티커 타일 세 줄로 된 베기 궤적. */
	private static void slash(Entity owner, Vec3d pos, float yaw, float pitch, int combo, TuningStats stats, boolean silk) {
		float wind = stats.windup(combo), tail = silk ? 11f : 6f, life = wind + tail + 1f;
		float range = stats.range() + 0.3f, half = MathHelper.clamp(stats.halfArc() + 8f, 42f, 150f);
		float tilt = (float) Math.toRadians(combo == 0 ? 30 : combo == 1 ? -7 : 0);
		int seed = RANDOM.nextInt(6);
		add(life, (g, camera, age) -> {
			Vec3d base = owner != null && !owner.isRemoved() ? owner.getLerpedPos(MinecraftClient.getInstance().getTickDelta()) : pos;
			Vector3f at = relative(base.add(0, 1.12, 0), camera);
			Vector3f f = direction(yaw, pitch * 0.85f), r = direction(yaw + 90, 0), u = r.cross(f, new Vector3f()).normalize();
			float head = ease(MathHelper.clamp((age - wind * 0.40f) / (wind * 0.95f), 0f, 1f)), fade = MathHelper.clamp((age - wind) / tail, 0f, 1f);
			if (combo < 2) {
				Vector3f side = new Vector3f(r).mul((float) Math.cos(tilt)).fma(-(float) Math.sin(tilt), u);
				fan(g, at, f, side, combo == 0 ? half : -half, combo == 0 ? -half : half, range, head, fade, silk, seed);
			} else {
				// 내려찍는 세로 궤적 + 착지와 함께 퍼지는 수평 고리
				fan(g, new Vector3f(at).fma(0.2f, u), f, u, 112, -34, range, head, fade, silk, seed);
				float burst = MathHelper.clamp((age - wind * 0.95f) / (tail + 1f), 0f, 1f);
				if (burst > 0f) {
					Vector3f low = relative(base.add(0, 0.35, 0), camera);
					fan(g, low, direction(yaw, 0), r, 180, -180, MathHelper.lerp(ease(burst), 1f, range), 1f, burst, silk, seed + 2);
				}
			}
		});
	}

	/** 부채꼴 타일. from → to 로 머리가 달리고 fade 만큼 꼬리부터 사라진다. */
	private static void fan(Glow g, Vector3f at, Vector3f f, Vector3f side, float from, float to, float range, float head, float fade, boolean silk, int seed) {
		float span = Math.abs(to - from);
		int columns = Math.max(6, Math.round(span / 9f));
		float cell = range * 0.145f, inner = range - cell * 3.1f;
		Vector3f lastIn = null, lastOut = null;
		float lastAlpha = 0f;
		for (int j = 0; j < columns; j++) {
			float k = (j + 0.5f) / columns;
			if (k > head) {
				break;
			}
			// 머리 쪽일수록 밝고, 사라질 때는 꼬리부터
			float fresh = 1f - (head - k) * (silk ? 0.55f : 0.9f);
			float alpha = MathHelper.clamp(fresh, 0f, 1f) * MathHelper.clamp(1.35f - fade * 1.35f - (1f - k) * fade * 0.8f, 0f, 1f);
			double t = Math.toRadians(MathHelper.lerp(k, from, to));
			Vector3f radial = new Vector3f(f).mul((float) Math.cos(t)).fma((float) Math.sin(t), side), along = new Vector3f(f).mul(-(float) Math.sin(t)).fma((float) Math.cos(t), side);
			if (alpha > 0.01f) {
				for (int row = 0; row < 3; row++) {
					float radius = inner + cell * (row + 0.5f) * 1.03f;
					float half = Math.min(cell * 0.47f, radius * (float) Math.toRadians(span / columns) * 0.46f);
					Vector3f c = new Vector3f(at).fma(radius, radial);
					int color = FACES[Math.floorMod(seed + row * 2 + j * (row + 1), 6)];
					g.tile(c, new Vector3f(along).mul(half * (1f - fade * 0.45f)), new Vector3f(radial).mul(cell * 0.46f * (1f - fade * 0.45f)), color, alpha * 0.95f, alpha * (silk ? 0.20f : 0.42f));
				}
			}
			// 바깥 날: 드라이는 하얗게 달아오른 선, 실크는 안쪽까지 번지는 넓은 띠
			Vector3f out = new Vector3f(at).fma(range + 0.06f, radial), in = new Vector3f(at).fma(silk ? inner - cell : range - 0.10f, radial);
			if (lastOut != null) {
				int color = silk ? j % 2 == 0 ? VIOLET : MINT : HOT;
				float peak = silk ? 0.42f : 0.95f;
				g.quad(lastIn, lastOut, out, in, color, 0f, lastAlpha * peak, alpha * peak, 0f);
				if (!silk) {
					g.quad(lastOut, new Vector3f(lastOut).fma(0.10f, radial), new Vector3f(out).fma(0.10f, radial), out, color, lastAlpha * peak, 0f, 0f, alpha * peak);
				}
			}
			lastIn = in;
			lastOut = out;
			lastAlpha = alpha;
		}
	}

	/** 맞은 순간: 두 극의 사각 틀이 양쪽에서 날아와 딱 맞물린다. */
	private static void lock(Vec3d point, float size) {
		add(8f, (g, camera, age) -> {
			Vector3f c = relative(point, camera), n = new Vector3f(c).normalize(), r = n.cross(new Vector3f(0, 1, 0), new Vector3f());
			if (r.lengthSquared() < 1.0e-4f) {
				r.set(1, 0, 0);
			}
			r.normalize();
			Vector3f u = r.cross(n, new Vector3f());
			float close = ease(Math.min(1f, age / 2.6f)), fade = MathHelper.clamp((age - 2.6f) / 5.4f, 0f, 1f);
			for (int s = -1; s <= 1; s += 2) {
				float gap = (1f - close) * 1.5f * size, half = (0.62f - 0.24f * close + 0.30f * fade) * size;
				double roll = Math.toRadians(45 + 90 * (1 - close) * s);
				Vector3f a = new Vector3f(r).mul((float) Math.cos(roll)).fma((float) Math.sin(roll), u).mul(half), b = new Vector3f(r).mul(-(float) Math.sin(roll)).fma((float) Math.cos(roll), u).mul(half);
				g.tile(new Vector3f(c).fma(gap * s, r), a, b, s < 0 ? PINK : CYAN, (0.35f + 0.65f * close) * (1f - fade), 0.10f * (1f - fade));
			}
			if (age > 2f && age < 5f) {
				float flash = 1f - (age - 2f) / 3f;
				g.ring(c, r, u, 0f, 0.55f * size, WHITE, flash * 0.8f, 0f, 20);
			}
		});
	}

	/** 자기력선 다발. 붉은 극에서 푸른 극으로 흐른다. */
	private static void field(Vec3d from, Vec3d to, float life, float strength) {
		add(life, (g, camera, age) -> {
			Vector3f a = relative(from, camera), b = relative(to, camera), dir = new Vector3f(b).sub(a);
			float length = dir.length();
			if (length < 0.05f) {
				return;
			}
			dir.div(length);
			Vector3f p = Math.abs(dir.y) < 0.9f ? new Vector3f(0, 1, 0).cross(dir).normalize() : new Vector3f(1, 0, 0).cross(dir).normalize(), q = dir.cross(p, new Vector3f());
			float t = age / life, tight = 1f - 0.75f * ease(t), alpha = (1f - t * t) * strength;
			for (int line = 0; line < 6; line++) {
				double turn = Math.PI * 2 * line / 6 + age * 0.05;
				Vector3f bulge = new Vector3f(p).mul((float) Math.cos(turn)).fma((float) Math.sin(turn), q).mul(Math.min(1.1f, length * 0.28f) * tight);
				Vector3f last = null;
				float lastAlpha = 0f;
				for (int i = 0; i <= 12; i++) {
					float k = i / 12f;
					Vector3f at = new Vector3f(a).fma(length * k, dir).fma((float) Math.sin(k * Math.PI), bulge);
					// 선을 따라 흐르는 밝은 마디
					float wave = 0.35f + 0.65f * MathHelper.clamp((float) Math.sin((k * 2.2f - age * 0.32f + line * 0.17f) * Math.PI * 2), 0f, 1f);
					if (last != null) {
						g.ribbon(last, at, 0.035f, mix(PINK, CYAN, k), lastAlpha, wave * alpha);
					}
					last = at;
					lastAlpha = wave * alpha;
				}
			}
		});
	}

	private static void silkArc(Vec3d from, Vec3d to, float life) {
		add(life, (g, camera, age) -> {
			float t = age / life, head = ease(Math.min(1f, age / 4f));
			Vector3f a = relative(from, camera), b = relative(to, camera), last = null;
			float lift = 0.35f + (float) from.distanceTo(to) * 0.12f;
			for (int i = 0; i <= 16; i++) {
				float k = i / 16f;
				if (k > head) {
					break;
				}
				Vector3f at = new Vector3f(a).lerp(b, k).add(0, (float) Math.sin(k * Math.PI) * lift, 0);
				if (last != null) {
					g.ribbon(last, at, 0.16f * (1f - t * 0.7f), i % 4 < 2 ? VIOLET : MINT, 0.6f * (1f - t), 0.6f * (1f - t));
					g.ribbon(last, at, 0.045f, WHITE, 0.9f * (1f - t), 0.9f * (1f - t));
				}
				last = at;
			}
		});
	}

	private static void ringWave(Vec3d pos, float from, float to, float life, int color, float strength) {
		add(life, (g, camera, age) -> {
			float t = age / life, r = MathHelper.lerp(ease(t), from, to), width = 0.55f * (1f - t) + 0.08f;
			Vector3f c = relative(pos, camera), x = new Vector3f(1, 0, 0), z = new Vector3f(0, 0, 1);
			g.ring(c, x, z, Math.max(0f, r - width), r, color, 0f, strength * (1f - t), 56);
			g.ring(c, x, z, r, r + width * 0.25f, color, strength * (1f - t), 0f, 56);
		});
	}

	// ---- 궁극기 -----------------------------------------------------------

	/** 전장을 감싸는 거대 큐브. 손에 든 큐브와 똑같은 상태를 그리므로 층이 함께 돌고 함께 맞춰진다. */
	private static void arena(int ownerId, Vec3d pos, float yaw, boolean lookAhead) {
		float half = ARENA * (lookAhead ? 1.2f : 1f), life = CfopTimeline.TOTAL + 9f;
		add(life, (g, camera, age) -> {
			ClientCube cube = ClientCube.byId(ownerId);
			if (age < CfopTimeline.TOTAL && !cube.solving()) {
				return;
			}
			boolean done = age >= CfopTimeline.TOTAL;
			float appear = ease(Math.min(1f, age / 3.5f)), after = MathHelper.clamp((age - CfopTimeline.TOTAL) / 9f, 0f, 1f);
			CubeLook look = new CubeLook().progress(done ? SolveScript.LENGTH : CfopTimeline.solveProgress(age)).resolve();
			CubeState state = SolveScript.state((int) Math.floor(look.progress + 1.0e-4f));
			float cell = half * 2f / 3f, explode = 0.10f + (1f - appear) * 1.4f + ease(after) * 1.7f;
			Matrix4f base = new Matrix4f().translate(relative(pos.add(0, half + 0.06, 0), camera)).rotateY((float) (Math.PI - Math.toRadians(yaw))).scale(cell);
			Matrix4f turn = new Matrix4f(base).rotate((float) Math.toRadians(look.degrees), look.axis == 0 ? 1 : 0, look.axis == 1 ? 1 : 0, look.axis == 2 ? 1 : 0);
			float flash = done ? 1f - after : 0f;
			for (int i = 0; i < CubeState.PIECES; i++) {
				int[] p = state.position(i), m = state.rotation(i), home = CubeState.HOME[i];
				Matrix4f at = p[look.axis] == look.layer ? turn : base;
				boolean moving = at == turn && look.frac > 0f && look.frac < 1f;
				// 이미 맞춰진 조각이 더 밝다: 바닥 십자 → 두 층 → 윗면 순서로 불이 들어온다
				float strength = (state.solved(i) ? 0.85f : moving ? 0.55f : 0.26f) * appear * (1f - after) + flash * 0.5f;
				for (int axis = 0; axis < 3; axis++) {
					if (home[axis] == 0) {
						continue;
					}
					// 처음 면의 방향이 지금 어디를 보는지
					int nx = m[axis] * home[axis], ny = m[3 + axis] * home[axis], nz = m[6 + axis] * home[axis];
					Vector3f c = new Vector3f(p[0] * (1 + explode * 0.4f) + nx * (0.5f + explode * 0.12f), p[1] * (1 + explode * 0.4f) + ny * (0.5f + explode * 0.12f), p[2] * (1 + explode * 0.4f) + nz * (0.5f + explode * 0.12f));
					Vector3f u = nx != 0 ? new Vector3f(0, 0.47f, 0) : new Vector3f(0.47f, 0, 0), v = nz != 0 ? new Vector3f(0, 0.47f, 0) : new Vector3f(0, 0, 0.47f);
					at.transformPosition(c);
					at.transformDirection(u);
					at.transformDirection(v);
					int face = axis == 1 ? (home[1] > 0 ? 0 : 1) : axis == 2 ? (home[2] > 0 ? 2 : 3) : home[0] > 0 ? 4 : 5;
					g.tile(c, u, v, FACES[face], strength, strength * (ny < 0 ? 0.26f : 0.10f));
				}
			}
		});
	}

	private static void crossBeams(Vec3d pos, float yaw) {
		add(14f, (g, camera, age) -> {
			float t = age / 14f, reach = TwistConfig.CFOP_RADIUS * ease(Math.min(1f, age / 3f)), alpha = 1f - t * t;
			Vector3f c = relative(pos.add(0, 0.12, 0), camera), up = new Vector3f(0, 1, 0);
			for (int i = 0; i < 4; i++) {
				Vector3f d = direction(yaw + 90 * i, 0), s = direction(yaw + 90 * i + 90, 0), end = new Vector3f(c).fma(reach, d);
				float w = 0.55f * (1f - t * 0.6f);
				g.quad(new Vector3f(c).fma(-w, s), new Vector3f(end).fma(-w, s), end, c, WHITE, 0f, 0f, alpha * 0.5f, alpha);
				g.quad(c, end, new Vector3f(end).fma(w, s), new Vector3f(c).fma(w, s), WHITE, alpha, alpha * 0.5f, 0f, 0f);
				g.quad(c, end, new Vector3f(end).fma(0.7f * (1 - t), up), new Vector3f(c).fma(1.5f * (1 - t), up), CYAN, alpha * 0.28f, alpha * 0.10f, 0f, 0f);
			}
		});
	}

	/** 노란 고리가 위에서 좁혀 내려와 꿰뚫는다. */
	private static void pierceRing(Vec3d pos, float radius) {
		float fall = CfopTimeline.RING_HIT - CfopTimeline.START[CfopTimeline.OLL];
		add(fall + 9f, (g, camera, age) -> {
			float drop = MathHelper.clamp(age / fall, 0f, 1f), after = MathHelper.clamp((age - fall) / 9f, 0f, 1f);
			float r = MathHelper.lerp(drop * drop, radius, radius * 0.42f) + after * radius * 0.7f, y = MathHelper.lerp(drop * drop * drop, 8.5f, 0.35f);
			Vector3f c = relative(pos.add(0, y, 0), camera), x = new Vector3f(1, 0, 0), z = new Vector3f(0, 0, 1);
			float alpha = Math.min(1f, age / 1.5f) * (1f - after);
			g.ring(c, x, z, r - 0.5f, r, YELLOW, 0f, alpha, 64);
			g.ring(c, x, z, r, r + 0.22f, HOT, alpha, 0f, 64);
			for (int i = 0; i < 24; i++) {
				double t = Math.PI * 2 * i / 24 + age * 0.22;
				Vector3f p = Glow.polar(c, x, z, t, r);
				tileFacing(g, p, t, 0.34f, YELLOW, alpha, alpha * 0.4f);
				// 떨어지는 꼬리
				g.ribbon(p, new Vector3f(p).add(0, 2.6f * (1f - after), 0), 0.10f, YELLOW, alpha * 0.55f, 0f);
			}
		});
	}

	private static void arcSwap(Vec3d from, Vec3d to, int color) {
		add(9f, (g, camera, age) -> {
			float t = age / 9f;
			Vector3f a = relative(from, camera), b = relative(to, camera), last = null, side = new Vector3f(b).sub(a).cross(0, 1, 0).mul(0.22f);
			for (int i = 0; i <= 14; i++) {
				float k = i / 14f;
				Vector3f at = new Vector3f(a).lerp(b, k).fma((float) Math.sin(k * Math.PI), side);
				if (last != null) {
					g.ribbon(last, at, 0.14f * (1f - t), color, (1f - t) * (0.3f + 0.7f * k), (1f - t) * (0.3f + 0.7f * k));
				}
				last = at;
			}
			g.ring(b, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), 0.3f + t, 0.55f + t, color, 0f, 1f - t, 28);
		});
	}

	private static void burst(ClientWorld world, Vec3d pos, boolean lookAhead) {
		float radius = TwistConfig.CFOP_RADIUS * (lookAhead ? 1.2f : 1f);
		Vec3d core = pos.add(0, 1.1, 0);
		for (int i = 0; i < 4; i++) {
			ringWave(pos.add(0, 0.12 + i * 0.9, 0), 0.4f, radius + 1f - i * 1.6f, 12f - i, FACES[i == 0 ? 1 : i + 1], i == 0 ? 1f : 0.6f);
		}
		add(9f, (g, camera, age) -> {
			float t = age / 9f;
			Vector3f c = relative(core, camera), n = new Vector3f(c).normalize(), r = n.cross(new Vector3f(0, 1, 0), new Vector3f()).normalize(), u = r.cross(n, new Vector3f());
			g.ring(c, r, u, 0f, MathHelper.lerp(ease(t), 1.2f, 4.6f), WHITE, 0.75f * (1f - t) * (1f - t), 0f, 36);
			for (int i = 0; i < 18; i++) {
				double a = Math.PI * 2 * i / 18 + i * 0.7;
				float from = 1f + 3f * ease(t), to = from + 2.4f * (1f - t);
				g.ribbon(Glow.polar(c, r, u, a, from), Glow.polar(c, r, u, a, to), 0.07f, FACES[i % 6], 0f, 1f - t);
			}
		});
		for (int i = 0; i < CubeState.PIECES; i++) {
			int[] h = CubeState.HOME[i];
			Shard s = new Shard();
			s.piece = i;
			s.pos = s.prev = core.add(h[0] * 1.15, h[1] * 0.75 + 0.15, h[2] * 1.15);
			double power = 0.42 + RANDOM.nextDouble() * 0.20;
			s.velocity = new Vec3d(h[0], h[1] * 0.5 + 0.75, h[2]).normalize().multiply(power);
			s.size = 0.27f + RANDOM.nextFloat() * 0.09f;
			s.life = 24 + RANDOM.nextInt(10);
			s.spin = 14 + RANDOM.nextFloat() * 22;
			Vector3f axis = new Vector3f(RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() + 0.1f).normalize();
			s.ax = axis.x;
			s.ay = axis.y;
			s.az = axis.z;
			SHARDS.add(s);
		}
		for (int i = 0; i < 70; i++) {
			double a = RANDOM.nextDouble() * Math.PI * 2, v = 0.35 + RANDOM.nextDouble() * 0.6;
			spark(core, new Vec3d(Math.cos(a) * v, RANDOM.nextDouble() * 0.5, Math.sin(a) * v), FACES[RANDOM.nextInt(6)], 14 + RANDOM.nextInt(10), 0.05f, 0.035f);
		}
		for (int i = 0; i < 24; i++) {
			double a = Math.PI * 2 * i / 24;
			world.addParticle(ParticleTypes.CLOUD, pos.x + Math.cos(a), pos.y + 0.1, pos.z + Math.sin(a), Math.cos(a) * 0.42, 0.02, Math.sin(a) * 0.42);
		}
	}

	// ---- 불꽃 --------------------------------------------------------------

	private static void sparks(Vec3d at, int count, float speed, int color) {
		for (int i = 0; i < count; i++) {
			spark(at, new Vec3d(RANDOM.nextGaussian() * speed * 0.6, RANDOM.nextDouble() * speed * 0.8, RANDOM.nextGaussian() * speed * 0.6), i % 4 == 0 ? FACES[RANDOM.nextInt(6)] : color, 6 + RANDOM.nextInt(8), 0.028f, 0.045f);
		}
	}

	private static void spark(Vec3d at, Vec3d velocity, int color, int life, float width, float gravity) {
		if (SPARKS.size() > 500) {
			return;
		}
		Spark s = new Spark();
		s.pos = s.prev = at;
		s.velocity = velocity;
		s.color = color;
		s.life = life;
		s.width = width;
		s.gravity = gravity;
		SPARKS.add(s);
	}

	public static void tick(ClientWorld world) {
		float now = ClientCube.now();
		HELD.entrySet().removeIf(e -> now > e.getValue()[1] || now < e.getValue()[0] - 2 || world.getEntityById(e.getKey()) == null);
		EFFECTS.removeIf(e -> now - e.born > e.life + 1 || now < e.born - 2);
		SPARKS.removeIf(s -> {
			s.prev = s.pos;
			s.pos = s.pos.add(s.velocity);
			s.velocity = s.velocity.multiply(0.90).add(0, -s.gravity, 0);
			return ++s.age >= s.life;
		});
		SHARDS.removeIf(s -> {
			s.prev = s.pos;
			Vec3d next = s.pos.add(s.velocity);
			if (!world.getBlockState(BlockPos.ofFloored(next.x, next.y - s.size * 0.4, next.z)).getCollisionShape(world, BlockPos.ofFloored(next)).isEmpty()) {
				// 바닥에 튕긴다
				s.velocity = new Vec3d(s.velocity.x * 0.6, Math.abs(s.velocity.y) * 0.42, s.velocity.z * 0.6);
				s.spin *= 0.6f;
			} else {
				s.pos = next;
			}
			s.velocity = s.velocity.multiply(0.965).add(0, -0.052, 0);
			return ++s.age >= s.life;
		});
	}

	// ---- 그리기 ------------------------------------------------------------

	public static void render(WorldRenderContext context) {
		if (HELD.isEmpty() && EFFECTS.isEmpty() && SPARKS.isEmpty() && SHARDS.isEmpty()) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		float delta = context.tickDelta(), now = ClientCube.now();
		if (!SHARDS.isEmpty()) {
			for (Shard s : SHARDS) {
				Vec3d p = s.prev.lerp(s.pos, delta);
				float age = s.age + delta, shrink = MathHelper.clamp((s.life - age) / 8f, 0f, 1f);
				Vector3f at = relative(p, camera);
				if (at.length() < 1.5f) {
					continue; // 1인칭에서 눈앞을 가리지 않게
				}
				Matrix4f m = new Matrix4f(view).translate(at).rotate((float) Math.toRadians(age * s.spin), s.ax, s.ay, s.az).scale(s.size * shrink);
				int[] h = CubeState.HOME[s.piece];
				m.translate(-h[0], -h[1], -h[2]);
				int light = context.world() == null ? LightmapTextureManager.MAX_LIGHT_COORDINATE : WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(p));
				GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null);
				painter.draw(CubeMesh.LOW.shell[s.piece], m, Painter.Texture.CUBE, 0xFFFFFF, 0f);
				painter.draw(CubeMesh.LOW.inner[s.piece], m, Painter.Texture.CUBE, 0xFFFFFF, 0f);
				painter.draw(CubeMesh.LOW.glow[s.piece], m, Painter.Texture.CUBE, 0xFFFFFF, 1f);
			}
			consumers.draw();
		}
		draw(new Glow(consumers.getBuffer(FxLayers.COLOR), view, true), camera, now, delta);
		consumers.draw(FxLayers.COLOR);
		draw(new Glow(consumers.getBuffer(FxLayers.GLOW), view, false), camera, now, delta);
		consumers.draw(FxLayers.GLOW);
	}

	private static void draw(Glow g, Vec3d camera, float now, float delta) {
		drawHeld(g, camera, now, delta);
		for (Effect e : List.copyOf(EFFECTS)) {
			float age = now - e.born;
			if (age >= 0 && age <= e.life) {
				e.drawing.draw(g, camera, age);
			}
		}
		for (Spark s : SPARKS) {
			float t = (s.age + delta) / s.life;
			Vector3f a = relative(s.prev.lerp(s.pos, delta), camera), b = relative(s.prev.lerp(s.pos, delta).subtract(s.velocity.multiply(1.6)), camera);
			g.ribbon(a, b, s.width * (1f - t * 0.6f), s.color, 1f - t, 0f);
		}
	}

	// ---- 도구 --------------------------------------------------------------

	private static Vector3f relative(Vec3d p, Vec3d camera) {
		return new Vector3f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z));
	}

	private static Vector3f direction(float yaw, float pitch) {
		Vec3d d = Vec3d.fromPolar(pitch, yaw);
		return new Vector3f((float) d.x, (float) d.y, (float) d.z);
	}

	/** 수직축 둘레에 바깥을 보고 선 타일. */
	private static void tileFacing(Glow g, Vector3f c, double turn, float half, int color, float edge, float fill) {
		g.tile(c, new Vector3f(-(float) Math.sin(turn) * half, 0, (float) Math.cos(turn) * half), new Vector3f(0, half, 0), color, edge, fill);
	}

	private static float ease(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return 1f - (1f - t) * (1f - t) * (1f - t);
	}

	private static int mix(int a, int b, float t) {
		int r = Math.round(MathHelper.lerp(t, a >> 16 & 255, b >> 16 & 255)), gr = Math.round(MathHelper.lerp(t, a >> 8 & 255, b >> 8 & 255)), bl = Math.round(MathHelper.lerp(t, a & 255, b & 255));
		return r << 16 | gr << 8 | bl;
	}
}
