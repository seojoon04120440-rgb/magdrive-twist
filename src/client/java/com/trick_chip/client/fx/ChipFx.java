package com.trick_chip.client.fx;

import com.cardistry_deck.client.fx.CardFx;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.ClientChip;
import com.trick_chip.client.render.ChipDrawer;
import com.trick_chip.network.ModPackets.Fx;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 칩 월드 효과. 요요의 효과(YoyoFx)도 여기의 빛과 불꽃 도구를 함께 쓴다. 튀어 다니는 것은 언제나 진짜 칩이고, 빛은 지나간 길에만 남는다. */
public final class ChipFx {
	public static final int GOLD = 0xFFC640;
	private static final int WHITE = 0xFFF8E4;
	private static final Random RANDOM = Random.create();
	private static final List<Effect> EFFECTS = new ArrayList<>();
	private static final List<Flight> FLIGHTS = new ArrayList<>();
	private static final List<Spark> SPARKS = new ArrayList<>();

	private ChipFx() {
	}

	public interface Drawing {
		void draw(Glow g, Vec3d camera, float age);
	}

	private record Effect(float born, float life, Drawing drawing) {
	}

	/** 한 점에서 다른 점으로 날아가는 칩. 지나간 길의 빛이 잠깐 남는다. */
	private record Flight(float born, float ticks, Vec3d from, Vec3d to, int skin, float size, float bow, float spin) {
		Vec3d at(float t) {
			Vec3d line = to.subtract(from), side = new Vec3d(-line.z, 0, line.x);
			side = side.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : side.normalize();
			double arch = Math.sin(Math.PI * t) * bow;
			return from.add(line.multiply(t)).add(side.multiply(arch)).add(0, Math.abs(arch) * 0.5, 0);
		}
	}

	private static final class Spark {
		Vec3d pos, prev, velocity;
		int color, age, life;
		float width;
	}

	public static void clear() {
		EFFECTS.clear();
		FLIGHTS.clear();
		SPARKS.clear();
	}

	public static void add(float life, Drawing drawing) {
		if (EFFECTS.size() < 140) {
			EFFECTS.add(new Effect(ClientCube.now(), life, drawing));
		}
	}

	private static void fly(Vec3d from, Vec3d to, float ticks, int skin, float size, float bow) {
		if (FLIGHTS.size() < 90) {
			FLIGHTS.add(new Flight(ClientCube.now(), Math.max(0.6f, ticks), from, to, skin, size, bow, RANDOM.nextFloat() * 6f));
		}
	}

	public static void sparks(Vec3d at, int count, float speed, int color) {
		for (int i = 0; i < count && SPARKS.size() < 500; i++) {
			double y = 1 - 2 * RANDOM.nextDouble(), r = Math.sqrt(1 - y * y), turn = RANDOM.nextDouble() * Math.PI * 2;
			Spark s = new Spark();
			s.pos = s.prev = at;
			s.velocity = new Vec3d(Math.cos(turn) * r, y * 0.8 + 0.25, Math.sin(turn) * r).multiply(speed * (0.4 + 0.8 * RANDOM.nextDouble()));
			s.color = i % 3 == 0 ? WHITE : color;
			s.life = 5 + RANDOM.nextInt(7);
			s.width = 0.018f + 0.016f * RANDOM.nextFloat();
			SPARKS.add(s);
		}
	}

	// ---- 신호 -------------------------------------------------------------

	public static void play(Fx fx, int ownerId, int skin, Vec3d pos, float a, float b, List<Vec3d> points) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		Entity owner = client.world.getEntityById(ownerId);
		AbstractClientPlayerEntity player = owner instanceof AbstractClientPlayerEntity p ? p : null;
		boolean self = client.player != null && ownerId == client.player.getId();
		ClientChip chip = ClientChip.byId(ownerId);
		int color = CardFx.color(skin);
		switch (fx) {
			case SNAP -> {
				chip.snap(player, MathHelper.clamp(Math.round(a), 0, 2), b);
				if (player != null) {
					rimSparks(player);
				}
			}
			case HIT -> {
				int combo = Math.round(a);
				for (int i = 0; i < Math.min(points.size(), 7); i++) {
					fly(pos, points.get(i), 1.5f, skin, 0.15f, (i % 2 == 0 ? 0.25f : -0.25f) * (combo == 2 ? 1.6f : 0.6f));
				}
				if (b < 0.5f) {
					for (Vec3d point : points) {
						impact(point, color, combo == 2 ? 1.1f : 0.8f);
					}
					chip.hitstop(combo == 2 ? 1.3f : 0.6f);
					if (self) {
						ScreenShake.add(combo == 2 ? 0.45f : 0.18f);
					}
				}
			}
			case TOSS -> chip.toss(player);
			case RECALL -> chip.recall(player);
			case STRIKE -> {
				boolean sweet = b > 0.5f;
				flash(pos, color, sweet ? 1.5f + 0.25f * a : 1f);
				sparks(pos, 10 + Math.round(a * 8), 0.30f + 0.05f * a, sweet ? GOLD : color);
				near(client, pos, sweet ? 0.55f : 0.25f);
			}
			case HOP -> {
				if (!points.isEmpty()) {
					float bow = (RANDOM.nextFloat() - 0.5f) * (b > 3f ? 1.6f : 0.7f);
					fly(pos, points.get(0), a, skin, 0.20f, bow);
				}
			}
			case HOP_HIT -> {
				for (Vec3d point : points) {
					impact(point, color, 0.9f + 0.1f * a);
					sparks(point, 7, 0.26f, GOLD);
				}
				near(client, pos, 0.16f + 0.05f * a);
			}
			case SHOCK -> {
				wave(pos, color, a);
				sparks(pos, 18, 0.42f, GOLD);
				near(client, pos, 0.5f);
			}
			case DOMINO -> {
				wave(pos.add(0, 0.1, 0), color, a);
				sparks(pos.add(0, 0.2, 0), 9, 0.34f, GOLD);
				CardFx.puff(pos.add(0, 0.2, 0), skin, 5);
				near(client, pos, 0.3f);
			}
			case CATCH -> {
				chip.caught();
				if (!self || !client.options.getPerspective().isFirstPerson()) {
					sparks(pos, 6, 0.14f, GOLD);
				}
			}
			case ALL_IN -> {
				chip.allIn();
				if (owner != null) {
					allIn(owner, skin);
				}
				if (self) {
					ScreenShake.add(0.4f);
				}
			}
		}
	}

	private static void near(MinecraftClient client, Vec3d pos, float strength) {
		if (client.player != null) {
			ScreenShake.add(strength * MathHelper.clamp(1.4f - (float) client.player.getPos().distanceTo(pos) / 14f, 0f, 1f));
		}
	}

	/** 손가락 위에서 칩 옆면이 긁히며 튀는 불꽃. */
	public static void rimSparks(AbstractClientPlayerEntity player) {
		Vec3d look = player.getRotationVec(1f), flat = Vec3d.fromPolar(0, player.getYaw());
		Vec3d at = player.getEyePos().add(look.multiply(0.75)).add(-flat.z * 0.22, -0.26, flat.x * 0.22);
		for (int i = 0; i < 9; i++) {
			Spark s = new Spark();
			s.pos = s.prev = at;
			s.velocity = look.multiply(0.10 + 0.14 * RANDOM.nextDouble()).add((RANDOM.nextDouble() - 0.5) * 0.12, 0.02 + 0.10 * RANDOM.nextDouble(), (RANDOM.nextDouble() - 0.5) * 0.12);
			s.color = i % 3 == 0 ? WHITE : GOLD;
			s.life = 4 + RANDOM.nextInt(4);
			s.width = 0.007f;
			SPARKS.add(s);
		}
	}

	/** 정점에 들어선 순간: 고리가 밖에서 조여 들어와 스윗스팟을 알린다. */
	public static void apex(Vec3d pos) {
		add(6f, (g, camera, age) -> {
			float t = age / 6f;
			star(g, relative(pos.add(0, 0.15, 0), camera), 1.25f - 0.75f * ease(t), 0.4f * t, 0.9f * (1 - t), 4);
		});
		sparks(pos.add(0, 0.15, 0), 6, 0.10f, GOLD);
	}

	/** 무기 연계 성공: 두 색의 고리와 큰 별. */
	public static void crossover(Vec3d pos, int first, int second) {
		add(14f, (g, camera, age) -> {
			float t = age / 14f, open = ease(t);
			Vector3f c = relative(pos, camera);
			// 손 앞에서 일어난 연계는 화면을 덮지 않게 작게
			float size = MathHelper.clamp(c.length() / 3f, 0.28f, 1f);
			star(g, c, (0.5f + 1.5f * open) * size, 0.8f * t, 1f - t, 8);
			Vector3f[] axes = facing(c);
			g.ring(c, axes[0], axes[1], 1.1f * open * size, 1.35f * open * size, first, 0f, 0.8f * (1 - t), 40);
			g.ring(c, axes[0], axes[1], 1.6f * open * size, 2.0f * open * size, second, 0f, 0.8f * (1 - t), 40);
		});
		sparks(pos, 26, 0.45f, GOLD);
	}

	/** 바퀴가 긁고 지나가며 뒤로 뿌리는 불꽃. */
	public static void grind(Vec3d at, Vec3d dir, int count) {
		for (int i = 0; i < count && SPARKS.size() < 500; i++) {
			Spark s = new Spark();
			s.pos = s.prev = at;
			s.velocity = dir.multiply(0.10 + 0.22 * RANDOM.nextDouble()).add((RANDOM.nextDouble() - 0.5) * 0.12, 0.06 + 0.16 * RANDOM.nextDouble(), (RANDOM.nextDouble() - 0.5) * 0.12);
			s.color = i % 4 == 0 ? WHITE : i % 2 == 0 ? 0xFFB347 : 0xFF7A2E;
			s.life = 5 + RANDOM.nextInt(8);
			s.width = 0.014f;
			SPARKS.add(s);
		}
	}

	public static void flash(Vec3d pos, int color, float size) {
		add(8f, (g, camera, age) -> {
			float t = age / 8f;
			Vector3f c = relative(pos, camera);
			float fade = (1 - t) * (1 - t) * near(c);
			star(g, c, 0.30f + 0.65f * size * ease(t), 0.3f * t, fade, 4);
			Vector3f[] axes = facing(c);
			g.ring(c, axes[0], axes[1], 0.55f * size * ease(t), 0.85f * size * ease(t), color, 0f, 0.8f * fade, 36);
			for (int i = 0; i < 8; i++) {
				double angle = Math.PI / 4 * i + 0.4;
				g.ribbon(Glow.polar(c, axes[0], axes[1], angle, 0.15f), Glow.polar(c, axes[0], axes[1], angle, size * (i % 2 == 0 ? 1.15f : 0.7f) * ease(t)), 0.05f * (1 - t), WHITE, fade, 0f);
			}
		});
	}

	public static void impact(Vec3d pos, int color, float size) {
		float turn = RANDOM.nextFloat() * 3f;
		add(6f, (g, camera, age) -> {
			float t = age / 6f, fade = 1 - t;
			Vector3f c = relative(pos, camera), away = new Vector3f(c).normalize();
			c.fma(-0.45f, away);
			Vector3f[] axes = facing(c);
			g.ring(c, axes[0], axes[1], 0.30f * size * ease(t), 0.46f * size * ease(t), color, 0f, 0.85f * fade, 28);
			for (int i = 0; i < 4; i++) {
				double angle = turn + Math.PI / 2 * i;
				g.ribbon(Glow.polar(c, axes[0], axes[1], angle, 0.06f), Glow.polar(c, axes[0], axes[1], angle, 0.62f * size * (i % 2 == 0 ? 1f : 0.55f)), 0.045f * fade, WHITE, fade, 0f);
			}
		});
	}

	public static void wave(Vec3d pos, int color, float radius) {
		add(9f, (g, camera, age) -> {
			float t = age / 9f, r = radius * ease(t), fade = 1 - t;
			Vector3f c = relative(pos, camera), x = new Vector3f(1, 0, 0), z = new Vector3f(0, 0, 1);
			g.ring(c, x, z, r * 0.66f, r, color, 0f, 0.6f * fade, 48);
			g.ring(c, x, z, r * 0.94f, r, GOLD, 0.1f * fade, 0.9f * fade, 48);
			g.ring(new Vector3f(c).add(0, 0.5f * t, 0), x, z, r * 0.50f, r * 0.58f, WHITE, 0f, 0.6f * fade, 40);
		});
	}

	/** 올인: 몸을 감고 오르는 칩 탑과 바닥의 판. */
	private static void allIn(Entity owner, int skin) {
		int color = CardFx.color(skin);
		add(22f, (g, camera, age) -> {
			if (owner.isRemoved()) {
				return;
			}
			float t = age / 22f, fade = Math.min(1f, age / 3f) * (1 - t);
			Vector3f c = relative(owner.getLerpedPos(MinecraftClient.getInstance().getTickDelta()).add(0, 0.06, 0), camera), x = new Vector3f((float) Math.cos(age * 0.08f), 0, (float) Math.sin(age * 0.08f)), z = new Vector3f(-x.z, 0, x.x);
			float r = 2.2f * ease(age / 6f);
			g.ring(c, x, z, r * 0.92f, r, GOLD, 0.1f * fade, 0.9f * fade, 56);
			g.ring(c, x, z, r * 0.58f, r * 0.62f, GOLD, 0.6f * fade, 0.6f * fade, 48);
			for (int i = 0; i < 8; i++) {
				double angle = Math.PI / 4 * i;
				for (int k = -2; k <= 2; k++) {
					g.ribbon(Glow.polar(c, x, z, angle + k * 0.05, r * 0.68f), Glow.polar(c, x, z, angle + k * 0.05, r * 0.90f), 0.05f, color, 0.55f * fade, 0.55f * fade);
				}
			}
		});
		for (int i = 0; i < 20; i++) {
			double turn = i * 0.62, radius = 0.95;
			Vec3d base = owner.getPos();
			Vec3d from = base.add(Math.cos(turn) * radius, 0.1, Math.sin(turn) * radius), to = base.add(Math.cos(turn + 2.4) * radius * 0.7, 2.6 + 0.03 * i, Math.sin(turn + 2.4) * radius * 0.7);
			FLIGHTS.add(new Flight(ClientCube.now() + i * 0.32f, 9f, from, to, skin, 0.11f, 0.5f, i));
		}
	}

	/** 카메라를 보는 고리와 뾰족한 별. points = 별의 수. */
	public static void star(Glow g, Vector3f c, float radius, float turn, float alpha, int points) {
		alpha *= near(c);
		if (alpha <= 0.01f) {
			return;
		}
		Vector3f[] axes = facing(c);
		g.ring(c, axes[0], axes[1], radius * 0.93f, radius, GOLD, 0.15f * alpha, alpha, 40);
		g.ring(c, axes[0], axes[1], radius, radius * 1.22f, GOLD, 0.45f * alpha, 0f, 40);
		for (int i = 0; i < points; i++) {
			double angle = turn + Math.PI * 2 * i / points;
			Vector3f at = Glow.polar(c, axes[0], axes[1], angle, radius);
			for (int k = 0; k < 4; k++) {
				double spike = angle + Math.PI / 2 * k;
				g.ribbon(at, Glow.polar(at, axes[0], axes[1], spike, radius * (k % 2 == 0 ? 0.42f : 0.20f)), radius * 0.055f, WHITE, alpha, 0f);
			}
		}
	}

	/** 눈앞에서 터진 빛이 화면을 덮지 않게 가까울수록 옅게. */
	public static float near(Vector3f c) {
		return MathHelper.clamp((c.length() - 0.7f) / 2.3f, 0f, 1f);
	}

	public static Vector3f[] facing(Vector3f c) {
		Vector3f away = new Vector3f(c).normalize(), side = away.cross(new Vector3f(0, 1, 0), new Vector3f());
		if (side.lengthSquared() < 1e-4f) {
			side.set(1, 0, 0);
		}
		side.normalize();
		return new Vector3f[] {side, side.cross(away, new Vector3f()).normalize()};
	}

	// ---- 진행과 그리기 ---------------------------------------------------------

	public static void tick() {
		float now = ClientCube.now();
		EFFECTS.removeIf(e -> now - e.born > e.life || now < e.born - 100f);
		FLIGHTS.removeIf(f -> now - f.born > f.ticks + 7f || now < f.born - 100f);
		SPARKS.removeIf(s -> ++s.age >= s.life);
		for (Spark s : SPARKS) {
			s.prev = s.pos;
			s.pos = s.pos.add(s.velocity);
			s.velocity = s.velocity.multiply(0.86).add(0, -0.012, 0);
		}
	}

	public static void render(WorldRenderContext context) {
		if (EFFECTS.isEmpty() && FLIGHTS.isEmpty() && SPARKS.isEmpty() || context.world() == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		float now = ClientCube.now(), delta = context.tickDelta();
		for (Flight f : FLIGHTS) {
			float t = (now - f.born) / f.ticks;
			if (t < 0f || t > 1f) {
				continue;
			}
			Vec3d at = f.at(t);
			Vector3f p = relative(at, camera);
			if (p.length() < 0.9f) {
				continue; // 1인칭에서 눈앞을 가리지 않게
			}
			int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at));
			Matrix4f m = new Matrix4f(view).translate(p).rotateY(f.spin).rotateX((now - f.born) * 2.2f + f.spin).rotateZ(now * 0.3f).scale(f.size);
			ChipDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), m, f.skin, p.length() < 3f, 0.6f);
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), view, pass == 0);
			g.rich = true;
			for (Flight f : FLIGHTS) {
				path(g, f, camera, now);
			}
			for (Effect e : EFFECTS) {
				float age = now - e.born;
				if (age >= 0f && age <= e.life) {
					e.drawing.draw(g, camera, age);
				}
			}
			for (Spark s : SPARKS) {
				Vector3f head = relative(s.prev.lerp(s.pos, delta), camera);
				float fade = 1f - (s.age + delta) / s.life;
				if (fade > 0f && head.length() > 0.25f) {
					g.ribbon(head, new Vector3f(head).sub(s.velocity.multiply(1.6).toVector3f()), s.width, s.color, fade, 0f);
				}
			}
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	private static void path(Glow g, Flight f, Vec3d camera, float now) {
		float age = now - f.born, head = MathHelper.clamp(age / f.ticks, 0f, 1f), fade = MathHelper.clamp(1f - (age - f.ticks) / 7f, 0f, 1f);
		if (age <= 0f) {
			return;
		}
		int color = CardFx.color(f.skin), steps = 9;
		Vector3f last = relative(f.at(0), camera);
		for (int i = 1; i <= steps; i++) {
			float t = head * i / steps, k = i / (float) steps, k0 = (i - 1f) / steps;
			Vector3f p = relative(f.at(t), camera);
			if (last.length() > 0.8f) {
				g.ribbon(last, p, f.size * 0.42f * fade, color, 0.65f * k0 * fade, 0.65f * k * fade);
				g.ribbon(last, p, f.size * 0.12f * fade, GOLD, (0.3f + 0.7f * k0) * fade, (0.3f + 0.7f * k) * fade);
			}
			last = p;
		}
	}

	public static Vector3f relative(Vec3d p, Vec3d camera) {
		return new Vector3f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z));
	}

	public static float ease(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return 1f - (1f - t) * (1f - t) * (1f - t);
	}
}
