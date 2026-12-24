package com.trick_casino.client.fx;

import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.render.CubeDrawer;
import com.magdrive_twist.client.render.CubeLook;
import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.cube.SolveScript;
import com.trick_casino.boss.Mark;
import com.trick_casino.client.render.GearDrawer;
import com.trick_casino.client.render.PerformerDrawer;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import com.trick_chip.client.fx.ChipFx;
import com.trick_chip.client.render.ChipDrawer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 바닥 예고와 그 끝에 떨어지는 것들. 예고는 부드럽게 번지는 색면이고, 안쪽에서 차오르다 가장자리에 닿는 순간 맞는다. */
public final class CasinoFx {
	private static final int RED = 0xE8303A, GOLD = 0xFFB52E, VIOLET = 0xA64CFF, MINE = 0x4FD8FF, INK = 0x3FF0C6;
	private static final int[] STICKERS = {0xE02030, 0xFF8A1E, 0xFFD21E, 0x1FA14A, 0x1F62D8, 0xF4F4F4};
	/** 타로 카드마다의 빛 (Tarot 순서). */
	private static final int[] TAROT = {0xFFE04A, 0xC060FF, 0x9AA8C8, 0xFFB030, 0x5AC8E8, 0xD8F0E0, 0xFF6A2A, 0xFFD060};
	/** 떨어진 카드와 칩이 박혀 있는 시간. */
	private static final float STAY = 16f;
	private static final Random RANDOM = Random.create();
	private static final List<Live> MARKS = new ArrayList<>();
	private static final List<Chip> CHIPS = new ArrayList<>();
	private static final CardMesh CARDS = new CardMesh();

	private static final class Live {
		int id;
		Mark mark;
		float born;
		boolean landed;
	}

	private static final class Chip {
		Vec3d pos, prev, velocity;
		float turn, lastTurn, spin, size;
		int skin, age, life;
	}

	/** 조커가 남긴 깜짝 상자. */
	private record Surprise(Vec3d at, float yaw, float born, float fuse) {
	}

	private static final List<Surprise> BOXES = new ArrayList<>();

	private CasinoFx() {
	}

	public static void clear() {
		MARKS.clear();
		CHIPS.clear();
		BOXES.clear();
	}

	/** 크기 0 인 표시는 취소다. */
	public static void mark(int id, Mark mark) {
		if (mark.size() <= 0) {
			MARKS.removeIf(live -> live.id == id && !live.landed);
			return;
		}
		Live live = new Live();
		live.id = id;
		live.mark = mark;
		live.born = ClientCube.now();
		MARKS.add(live);
	}

	private static float near(Vec3d at, float range) {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null ? 0 : Math.max(0f, 1f - (float) client.player.getPos().distanceTo(at) / range);
	}

	public static void play(Fx fx, Vec3d at, float a, float b) {
		ClientWorld world = MinecraftClient.getInstance().world;
		if (world == null) {
			return;
		}
		switch (fx) {
			case CRIT -> {
				ChipFx.impact(at, 0xFF4A3A, 1.3f);
				ChipFx.sparks(at, 9, 0.34f, 0xFFD27A);
				world.playSound(at.x, at.y, at.z, CasinoSounds.CRIT, SoundCategory.PLAYERS, 0.8f, 0.95f + RANDOM.nextFloat() * 0.1f, false);
			}
			case FAN -> CardFx.puff(at, 2, 6);
			case CARDS -> CardFx.puff(at, MathHelper.clamp(Math.round(b), 0, 5), Math.round(a));
			case CHIPS -> spill(at, Math.round(a));
			case DICE -> {
				world.addParticle(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 0, 0, 0);
				for (int i = 0; i < 14; i++) {
					world.addParticle(i % 2 == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME, at.x, at.y, at.z, RANDOM.nextGaussian() * 0.12, 0.05 + RANDOM.nextFloat() * 0.18, RANDOM.nextGaussian() * 0.12);
				}
				ChipFx.sparks(at, 26, 0.55f, 0xFF6A3A);
				ChipFx.flash(at, 0xFF5A2A, 1.2f + 0.14f * a);
				ScreenShake.add(1.0f * near(at, 12));
			}
			case PHASE -> {
				int color = a >= 2.5f ? RED : GOLD;
				CardFx.puff(at.add(0, 1.4, 0), 4, 60);
				spill(at.add(0, 1.4, 0), a >= 1.5f ? 24 : 0);
				ChipFx.sparks(at.add(0, 1.6, 0), 40, 0.7f, color);
				bloom(at, 7.5f, color, 16f);
				ScreenShake.add(1.4f * near(at, 26));
			}
			case BREAK -> {
				ChipFx.sparks(at, 34, 0.5f, 0xFFF4E2);
				ChipFx.flash(at, 0xFFF4E2, 1.8f);
				CardFx.puff(at, 4, 18);
				ScreenShake.add(0.9f * near(at, 18));
			}
			case INVITE -> {
				CardFx.puff(at.add(0, 0.2, 0), 4, 22);
				ChipFx.sparks(at.add(0, 0.2, 0), 16, 0.3f, GOLD);
			}
			case REROLL -> ChipFx.sparks(at, 22, 0.32f, GearDrawer.GLOW[MathHelper.clamp(Math.round(a), 0, 3)]);
			case DASH -> streak(at, a, b);
			case SURPRISE -> {
				BOXES.add(new Surprise(at, a, ClientCube.now(), b));
				CardFx.puff(at.add(0, 1.2, 0), 4, 30);
				ChipFx.sparks(at.add(0, 1.0, 0), 18, 0.34f, 0x6CFF9A);
			}
			case STICKERS -> {
				for (int i = 0; i < 6; i++) {
					ChipFx.sparks(at, Math.max(1, Math.round(a / 5)), 0.3f, STICKERS[i]);
				}
				ChipFx.flash(at, 0x6FC8FF, 0.8f);
			}
			case TAROT -> {
				int color = TAROT[MathHelper.clamp(Math.round(a), 0, TAROT.length - 1)];
				ChipFx.impact(at, color, 0.8f + 0.35f * b);
				ChipFx.flash(at, color, 0.5f + 0.35f * b);
				ChipFx.sparks(at, 12, 0.36f, color);
				world.playSound(at.x, at.y, at.z, CasinoSounds.CRIT, SoundCategory.PLAYERS, 0.8f, 0.8f, false);
			}
			case GHOST -> {
				ChipFx.sparks(at, 18, 0.26f, 0x6FF0DC);
				ChipFx.flash(at, 0x5AE8DC, 1.1f);
				for (int i = 0; i < 8; i++) {
					world.addParticle(ParticleTypes.SOUL, at.x + RANDOM.nextGaussian() * 0.4, at.y + RANDOM.nextGaussian() * 0.5, at.z + RANDOM.nextGaussian() * 0.4, 0, 0.05, 0);
				}
			}
			case UNMASK -> {
				if (a < 0.5f) {
					ChipFx.sparks(at, 14, 0.24f, 0xE0C8FF);
				} else {
					ChipFx.sparks(at, 70, 0.8f, 0xF4EEFF);
					ChipFx.flash(at, VIOLET, 3f);
					CardFx.puff(at.add(0, -0.8, 0), 4, 60);
					bloom(at.add(0, -2.2, 0), 10f, VIOLET, 22f);
					ScreenShake.add(1.8f * near(at, 30));
				}
			}
			default -> KitFx.play(world, fx, at, a, b);
		}
	}

	/** 바닥에 번지는 빛. */
	static void bloom(Vec3d at, float radius, int color, float life) {
		ChipFx.add(life, (g, camera, age) -> {
			float t = age / life, r = radius * ChipFx.ease(t), fade = (1 - t) * (1 - t);
			disc(g, ChipFx.relative(at.add(0, 0.07, 0), camera), 0, 360, 0, r, color, 0.55f * fade, 0f);
		});
	}

	/** 돌진이 지나간 자리: 가는 칼빛 세 줄. */
	private static void streak(Vec3d at, float yaw, float length) {
		Vec3d dir = Vec3d.fromPolar(0, yaw), side = new Vec3d(-dir.z, 0, dir.x);
		for (int i = -1; i <= 1; i++) {
			Vec3d from = at.add(side.multiply(i * 0.55)).add(0, i * 0.35, 0), to = from.add(dir.multiply(length));
			float late = Math.abs(i) * 1.5f;
			ChipFx.add(10f, (g, camera, age) -> {
				float t = (age - late) / 8f;
				if (t < 0 || t > 1) {
					return;
				}
				Vector3f a = ChipFx.relative(from.lerp(to, Math.max(0, t * 1.6f - 0.6f)), camera), b = ChipFx.relative(from.lerp(to, Math.min(1, t * 2.4f)), camera);
				g.ribbon(a, b, 0.20f * (1 - t), RED, 0f, 0.9f * (1 - t));
				g.ribbon(a, b, 0.06f * (1 - t), 0xFFF2E6, 0f, 1f - t);
			});
		}
	}

	private static void spill(Vec3d at, int count) {
		for (int i = 0; i < count && CHIPS.size() < 160; i++) {
			Chip c = new Chip();
			c.pos = c.prev = at.add(RANDOM.nextGaussian() * 0.35, RANDOM.nextGaussian() * 0.5, RANDOM.nextGaussian() * 0.35);
			c.velocity = new Vec3d(RANDOM.nextGaussian() * 0.13, 0.12 + RANDOM.nextFloat() * 0.22, RANDOM.nextGaussian() * 0.13);
			c.turn = c.lastTurn = RANDOM.nextFloat() * 6;
			c.spin = 0.3f + RANDOM.nextFloat() * 0.5f;
			c.size = 0.13f + RANDOM.nextFloat() * 0.09f;
			c.skin = RANDOM.nextInt(6);
			c.life = 46 + RANDOM.nextInt(30);
			CHIPS.add(c);
		}
	}

	// ---- 진행 -------------------------------------------------------------------

	public static void tick(ClientWorld world) {
		float now = ClientCube.now();
		MARKS.removeIf(live -> now - live.born > live.mark.ticks() + STAY + 6 || now < live.born - 50);
		for (Live live : MARKS) {
			if (!live.landed && now - live.born >= live.mark.ticks()) {
				live.landed = true;
				land(world, live.mark);
			}
		}
		BOXES.removeIf(box -> now - box.born > box.fuse + 16 || now < box.born - 50);
		CHIPS.removeIf(c -> ++c.age > c.life);
		for (Chip c : CHIPS) {
			c.prev = c.pos;
			c.lastTurn = c.turn;
			c.velocity = c.velocity.multiply(0.98).add(0, -0.035, 0);
			Vec3d next = c.pos.add(c.velocity);
			BlockPos under = BlockPos.ofFloored(next);
			var shape = world.getBlockState(under).getCollisionShape(world, under);
			if (!shape.isEmpty() && next.y < under.getY() + shape.getMax(net.minecraft.util.math.Direction.Axis.Y) && c.velocity.y < 0) {
				// 납작하게 튀다가 눕는다
				c.velocity = new Vec3d(c.velocity.x * 0.6, Math.abs(c.velocity.y) < 0.09 ? 0 : -c.velocity.y * 0.38, c.velocity.z * 0.6);
				c.spin *= 0.55f;
				next = new Vec3d(next.x, under.getY() + shape.getMax(net.minecraft.util.math.Direction.Axis.Y) + 0.02, next.z);
				if (c.spin < 0.06f) {
					c.turn += MathHelper.wrapDegrees((float) Math.toDegrees(-c.turn) * 1f) * 0.004f;
				}
			}
			c.pos = next;
			c.turn += c.spin;
		}
	}

	private static void land(ClientWorld world, Mark m) {
		Vec3d at = m.at();
		switch (m.look()) {
			case CARD -> {
				ChipFx.sparks(at.add(0, 0.2, 0), 10, 0.32f, 0xFFD27A);
				ScreenShake.add(0.25f * near(at, 8));
			}
			case CHIP -> {
				dust(world, at, m.size(), 26);
				ChipFx.sparks(at.add(0, 0.3, 0), 24, 0.6f, GOLD);
				bloom(at, m.size() * 1.35f, GOLD, 9f);
				spill(at.add(0, 0.5, 0), 6);
				ScreenShake.add(1.3f * near(at, 16));
			}
			case METEOR -> {
				dust(world, at, m.size(), 20);
				for (int color : STICKERS) {
					ChipFx.sparks(at.add(0, 0.6, 0), 7, 0.6f, color);
				}
				bloom(at, m.size() * 1.4f, 0x4AA8FF, 10f);
				ScreenShake.add(1.2f * near(at, 16) * m.size() / 3.4f);
			}
			case TOWER -> {
				dust(world, at, m.size() * 0.8f, 8);
				ChipFx.sparks(at.add(0, 0.4, 0), 10, 0.42f, GOLD);
				ScreenShake.add(0.35f * near(at, 10));
			}
			case INK -> ScreenShake.add(0.5f * near(at, 12));
			case SLAM -> {
				dust(world, at, m.size(), 22);
				bloom(at, m.size() * 1.2f, 0xFF9A3A, 8f);
				ScreenShake.add(0.9f * near(at, 12));
			}
			case HAND -> {
				dust(world, at, m.size(), 24);
				bloom(at, m.size() * 1.4f, m.mine() ? MINE : VIOLET, 10f);
				ChipFx.sparks(at.add(0, 0.3, 0), 22, 0.55f, VIOLET);
				ScreenShake.add(1.2f * near(at, 14));
			}
			case GOLD, LUGGAGE -> {
				dust(world, at, m.size(), 14);
				ChipFx.sparks(at.add(0, 0.3, 0), 14, 0.45f, GOLD);
				ScreenShake.add(0.5f * near(at, 10));
			}
			case TRAIN -> {
				rise(m);
				ScreenShake.add(1.2f * near(at.add(Vec3d.fromPolar(0, m.yaw()).multiply(m.size() / 2)), 20));
			}
			case VOID -> {
				rise(m);
				ScreenShake.add(0.4f * near(at, 14));
			}
			case CUBE -> ScreenShake.add(0.5f * near(at, 14));
			case BLADE -> {
				if (m.shape() == Mark.Shape.CONE) {
					sweep(m);
				}
			}
			default -> {
			}
		}
	}

	/** 보랏빛 기운이 바닥에서 솟는다: 줄은 커튼처럼, 부채꼴은 불길처럼. */
	private static void rise(Mark m) {
		int color = m.mine() ? MINE : VIOLET;
		ChipFx.add(11f, (g, camera, age) -> {
			float t = age / 11f, up = 2.6f * ChipFx.ease(t * 1.7f), fade = (1 - t) * (1 - t);
			Vector3f c = ChipFx.relative(m.at().add(0, 0.06, 0), camera);
			if (m.shape() == Mark.Shape.LINE) {
				Vector3f f = dir(m.yaw());
				for (int i = 0; i < 11; i++) {
					Vector3f a = new Vector3f(c).fma(m.size() * i / 11f, f), b = new Vector3f(c).fma(m.size() * (i + 1) / 11f, f);
					float h = up * (0.7f + 0.3f * (float) Math.sin(i * 2.1 + age));
					g.quad(a, b, new Vector3f(b).add(0, h, 0), new Vector3f(a).add(0, h, 0), color, 0.75f * fade, 0.75f * fade, 0f, 0f);
				}
				return;
			}
			for (int i = 0; i < 7; i++) {
				for (int k = 0; k < 4; k++) {
					Vector3f base = new Vector3f(c).fma(m.size() * (0.2f + 0.24f * k), dir(m.yaw() + m.wide() * ((i + (k % 2) * 0.5f) / 3.5f - 1f) * 0.92f));
					float h = up * (0.5f + 0.5f * (float) Math.abs(Math.sin(i * 3.7 + k * 2.3)));
					g.ribbon(base, new Vector3f(base).add(0, h, 0), 0.30f + 0.12f * k, color, 0.8f * fade, 0f);
				}
			}
			disc(g, c, m.yaw() - m.wide(), m.yaw() + m.wide(), 0, m.size(), color, 0.35f * fade, 0.6f * fade);
		});
	}

	/** 부채꼴을 훑는 칼빛. */
	private static void sweep(Mark m) {
		ChipFx.add(8f, (g, camera, age) -> {
			float t = age / 8f, head = Math.min(1f, t * 2.2f), tail = Math.max(0f, t * 1.7f - 0.7f), fade = 1 - t;
			Vector3f c = ChipFx.relative(m.at().add(0, 1.1, 0), camera), last = null;
			for (int i = 0; i <= 16; i++) {
				float k = tail + (head - tail) * i / 16f;
				Vec3d dir = Vec3d.fromPolar(0, m.yaw() - m.wide() + 2 * m.wide() * k);
				Vector3f p = new Vector3f(c).add((float) dir.x * m.size() * 0.82f, 0.35f * (k - 0.5f), (float) dir.z * m.size() * 0.82f);
				if (last != null) {
					g.ribbon(last, p, 0.30f * fade, RED, 0.7f * fade * (i - 1) / 16f, 0.7f * fade * i / 16f);
					g.ribbon(last, p, 0.09f * fade, 0xFFF2E6, fade * (i - 1) / 16f, fade * i / 16f);
				}
				last = p;
			}
		});
	}

	private static void dust(ClientWorld world, Vec3d at, float radius, int count) {
		for (int i = 0; i < count; i++) {
			double a = Math.PI * 2 * i / count, r = radius * (0.5 + 0.5 * RANDOM.nextFloat());
			world.addParticle(ParticleTypes.POOF, at.x + Math.cos(a) * r, at.y + 0.1, at.z + Math.sin(a) * r, Math.cos(a) * 0.12, 0.04, Math.sin(a) * 0.12);
		}
	}

	// ---- 그리기 ------------------------------------------------------------------

	/** 원판·부채꼴의 면. from~to = 각도(도, yaw 기준), 안쪽 r0 의 밝기 a0 에서 바깥 r1 의 a1 로 */
	static void disc(Glow g, Vector3f c, float from, float to, float r0, float r1, int color, float a0, float a1) {
		int n = Math.max(6, Math.round((to - from) / 7.5f));
		for (int i = 0; i < n; i++) {
			Vector3f d0 = dir(from + (to - from) * i / n), d1 = dir(from + (to - from) * (i + 1) / n);
			g.flat(new Vector3f(c).fma(r0, d0), new Vector3f(c).fma(r1, d0), new Vector3f(c).fma(r1, d1), new Vector3f(c).fma(r0, d1), color, a0, a1, a1, a0);
		}
	}

	private static Vector3f dir(float yaw) {
		float r = (float) Math.toRadians(yaw);
		return new Vector3f(-(float) Math.sin(r), 0, (float) Math.cos(r));
	}

	private static void floor(Glow g, Live live, Vec3d camera, float age) {
		Mark m = live.mark;
		float t = age / m.ticks();
		if (t < 0 || t > 1) {
			return;
		}
		float in = Math.min(1f, age / 4f), fill = t * t * (3 - 2 * t), beat = 0.85f + 0.15f * (float) Math.sin(age * (0.5f + t));
		int color = m.mine() && m.look() != Mark.Look.CUBE ? MINE : switch (m.look()) {
			case HAND, VOID -> VIOLET;
			case TRAIN -> 0x3FE0D0;
			case GOLD, LUGGAGE -> GOLD;
			case CHIP -> GOLD;
			case SLAM -> 0xFF7A2A;
			case CUBE -> STICKERS[Math.floorMod(live.id / 2, 5)];
			default -> RED;
		};
		// 보라와 청록은 어두운 바닥에서 훨씬 밝아 보여서 한 단계 눌러 둔다
		float calm = color == VIOLET ? 0.55f : m.look() == Mark.Look.TRAIN ? 0.62f : 1;
		float soft = (0.13f + 0.13f * t) * in * beat * calm, hot = (0.30f + 0.28f * t) * in * calm;
		Vector3f c = ChipFx.relative(m.at().add(0, 0.055 + 0.004 * (live.id % 6), 0), camera);
		if (m.shape() == Mark.Shape.LINE) {
			Vector3f f = dir(m.yaw()), s = new Vector3f(f.z, 0, -f.x);
			for (int side = -1; side <= 1; side += 2) {
				Vector3f edge = new Vector3f(s).mul(m.wide() * side), out = new Vector3f(s).mul(m.wide() * 1.35f * side), end = new Vector3f(c).fma(m.size(), f), head = new Vector3f(c).fma(m.size() * fill, f);
				g.flat(c, end, new Vector3f(end).add(edge), new Vector3f(c).add(edge), color, soft, soft * 0.7f, soft * 1.3f, soft * 1.3f);
				g.flat(new Vector3f(c).add(edge), new Vector3f(end).add(edge), new Vector3f(end).add(out), new Vector3f(c).add(out), color, soft * 1.3f, soft * 1.3f, 0, 0);
				// 앞으로 달려가는 빛
				g.flat(c, head, new Vector3f(head).add(edge), new Vector3f(c).add(edge), color, hot * 0.15f, hot, hot * 0.8f, hot * 0.1f);
			}
			return;
		}
		float from = m.shape() == Mark.Shape.CONE ? m.yaw() - m.wide() : 0, to = m.shape() == Mark.Shape.CONE ? m.yaw() + m.wide() : 360;
		disc(g, c, from, to, 0, m.size(), color, soft * 0.7f, soft * 1.5f);
		disc(g, c, from, to, m.size(), m.size() * 1.10f, color, soft * 1.5f, 0);
		float r = m.size() * fill;
		disc(g, c, from, to, 0, r, color, hot * 0.25f, hot);
		disc(g, c, from, to, r, Math.min(m.size() * 1.05f, r + 0.35f), color, hot, 0);
	}

	/** 큐브: 부채꼴 안의 바닥이 스티커 타일로 솟았다가 가라앉는다. */
	private static void stickers(Glow g, Live live, Vec3d camera, float age) {
		Mark m = live.mark;
		float t = age / 9f;
		if (t < 0 || t > 1) {
			return;
		}
		float lift = (float) Math.sin(Math.PI * Math.min(1, t * 1.2f)) * 1.1f, fade = 1 - t * t;
		int color = STICKERS[Math.floorMod(live.id / 2, 5)];
		for (int i = 0; i < 5; i++) {
			float r = 1.6f + i * 2.3f;
			int n = 1 + i;
			for (int k = 0; k < n; k++) {
				float yaw = m.yaw() - m.wide() + 2 * m.wide() * (k + 0.5f) / n;
				Vector3f f = dir(yaw), s = new Vector3f(f.z, 0, -f.x), c = ChipFx.relative(m.at().add(0, 0.1 + lift * (0.6 + 0.4 * ((i + k) % 2)), 0), camera).fma(r, f);
				float tilt = lift * 0.5f * ((i + k) % 2 == 0 ? 1 : -1);
				g.tile(c, new Vector3f(s).mul(0.95f), new Vector3f(f).mul(0.95f).add(0, tilt, 0), color, 0.9f * fade, 0.55f * fade);
			}
		}
	}

	public static void render(WorldRenderContext context) {
		if (MARKS.isEmpty() && CHIPS.isEmpty() && BOXES.isEmpty() && !KitFx.glowing() || context.world() == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		float now = ClientCube.now(), delta = context.tickDelta();
		for (Live live : MARKS) {
			falling(consumers, context.world(), live, view, camera, now - live.born - live.mark.ticks());
		}
		for (Surprise box : BOXES) {
			float age = now - box.born, open = MathHelper.clamp((age - box.fuse + 2) / 3f, 0, 1), size = MathHelper.clamp(age / 3f, 0, 1) * MathHelper.clamp((box.fuse + 16 - age) / 4f, 0, 1);
			if (size > 0.01f) {
				// 뚜껑이 열리며 용수철이 튀어나와 흔들린다
				float spring = open * (1 + 0.25f * (float) (Math.exp(-Math.max(0, age - box.fuse) * 0.25) * Math.sin(Math.max(0, age - box.fuse) * 1.3)));
				PerformerDrawer.surprise(new GamePainter(consumers, WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(box.at.add(0, 0.5, 0))), OverlayTexture.DEFAULT_UV, null), new Matrix4f(view).translate(ChipFx.relative(box.at, camera)).rotateY((float) Math.toRadians(180 - box.yaw)).scale(1.15f * size), spring, age, true);
			}
		}
		for (Chip c : CHIPS) {
			Vec3d at = c.prev.lerp(c.pos, delta);
			float life = c.life - c.age - delta, size = c.size * Math.min(1f, life / 8f);
			if (size > 0.005f) {
				int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at.add(0, 0.2, 0)));
				ChipDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), new Matrix4f(view).translate(ChipFx.relative(at, camera)).rotateY(c.skin * 1.7f + c.age * 0.02f).rotateX((float) Math.PI / 2 + (c.spin < 0.08f ? 0 : MathHelper.lerp(delta, c.lastTurn, c.turn))).scale(size), c.skin, false, 0.2f);
			}
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), view, pass == 0);
			g.rich = true;
			for (Live live : MARKS) {
				floor(g, live, camera, now - live.born);
				if (live.mark.look() == Mark.Look.INK) {
					ink(g, live, camera, now - live.born - live.mark.ticks());
				}
				if (live.mark.look() == Mark.Look.CUBE) {
					stickers(g, live, camera, now - live.born - live.mark.ticks());
				}
			}
			KitFx.glow(g, camera, delta);
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	/** 시그니처: 줄을 따라 잉크 가시가 차례로 솟았다가 스러진다. */
	private static void ink(Glow g, Live live, Vec3d camera, float late) {
		Mark m = live.mark;
		if (late < 0 || late > 14) {
			return;
		}
		Vec3d f = Vec3d.fromPolar(0, m.yaw()), s = new Vec3d(-f.z, 0, f.x);
		int n = Math.round(m.size() * 1.7f);
		for (int i = 0; i < n; i++) {
			float t = (late - i * 0.16f) / 10f;
			if (t <= 0 || t >= 1) {
				continue;
			}
			float rise = ChipFx.ease(Math.min(1, t * 3)), fade = 1 - t * t, side = ((i * 37) % 11 - 5) / 5f, high = (1.3f + 1.3f * ((i * 53) % 7) / 6f) * rise;
			Vec3d root = m.at().add(f.multiply((i + 0.5) * m.size() / n)).add(s.multiply(side * m.wide() * 0.7));
			Vector3f a = ChipFx.relative(root, camera), mid = ChipFx.relative(root.add(f.multiply(high * 0.16)).add(0, high * 0.55, 0), camera), b = ChipFx.relative(root.add(f.multiply(high * 0.42)).add(s.multiply(side * 0.2)).add(0, high, 0), camera);
			g.ribbon(a, mid, 0.34f * fade, INK, 0.9f * fade, 0.9f * fade);
			g.ribbon(mid, b, 0.18f * fade, INK, 0.9f * fade, 0);
			g.ribbon(a, mid, 0.10f * fade, 0xF0FFFA, 0.8f * fade, 0.8f * fade);
			g.ribbon(mid, b, 0.05f * fade, 0xF0FFFA, 0.8f * fade, 0);
		}
	}

	/** 큐브 유성: 돌며 떨어져 박히고, 조각으로 흩어진다. */
	private static void meteor(GamePainter painter, Live live, Matrix4f view, Vec3d camera, float late) {
		Mark m = live.mark;
		if (late < -13 || late > STAY) {
			return;
		}
		float t = Math.min(0, late) / 13f, burst = Math.max(0, (late - 4) / (STAY - 4)), size = m.size() * 0.30f * (1 - burst * burst);
		CubeLook look = new CubeLook().progress(SolveScript.LENGTH * (0.5f + 0.5f * (1 + t)));
		look.explode = 2.4f * ChipFx.ease(burst);
		look.glow = 0.5f + 0.5f * burst;
		if (size > 0.01f) {
			CubeDrawer.draw(painter, new Matrix4f(view).translate(ChipFx.relative(m.at().add(0, m.size() * 0.42 - 17 * t + burst * 1.2, 0), camera)).rotateY(live.id + t * 7).rotateX(0.35f + t * 5).rotateZ(0.2f).scale(size), look);
		}
	}

	/** 칩 기둥: 땅에서 솟구쳤다가 가라앉는다. */
	private static void tower(GamePainter painter, Live live, Matrix4f view, Vec3d camera, float late) {
		Mark m = live.mark;
		if (late < -2 || late > STAY) {
			return;
		}
		float r = m.size() * 0.56f, up = ChipFx.ease((late + 2) / 5f) * (1 - Math.max(0, late - 9) / (STAY - 9)), step = r * 0.235f;
		for (int i = 0; i < 9; i++) {
			float wob = 0.05f * (float) Math.sin(i * 2.1f + live.id);
			ChipDrawer.draw(painter, new Matrix4f(view).translate(ChipFx.relative(m.at().add(wob, (i - 8.6 + 9.1 * up) * step, wob), camera)).rotateY(i * 0.9f + live.id).rotateX((float) Math.PI / 2).scale(r), (live.id + i) % 6, i > 6, 0.35f);
		}
	}

	/** 유령 기관차가 줄을 따라 순식간에 지나간다. */
	private static void rush(VertexConsumerProvider consumers, Live live, Matrix4f view, Vec3d camera, float late) {
		Mark m = live.mark;
		float k = (late + 7) / 14f;
		if (k <= 0 || k >= 1) {
			return;
		}
		Vec3d at = m.at().add(Vec3d.fromPolar(0, m.yaw()).multiply(-7 + (m.size() + 14) * k));
		float scale = m.wide() * 0.62f * Math.min(1, Math.min(k, 1 - k) * 8);
		com.trick_casino.client.render.TrainDrawer.draw(new GamePainter(consumers, 0xF000F0, OverlayTexture.DEFAULT_UV, null), new Matrix4f(view).translate(ChipFx.relative(at.add(0, 0.05, 0), camera)).rotateY((float) Math.toRadians(180 - m.yaw())).scale(scale), k * 40, 1f, false, true);
	}

	/** 예고 끝에 떨어지는 큰 카드와 칩. late = 닿은 뒤 지난 틱 (음수면 떨어지는 중) */
	private static void falling(VertexConsumerProvider consumers, ClientWorld world, Live live, Matrix4f view, Vec3d camera, float late) {
		Mark m = live.mark;
		boolean card = m.look() == Mark.Look.CARD, chip = m.look() == Mark.Look.CHIP, hand = m.look() == Mark.Look.HAND, bars = m.look() == Mark.Look.GOLD, bags = m.look() == Mark.Look.LUGGAGE;
		if (m.look() == Mark.Look.TRAIN) {
			rush(consumers, live, view, camera, late);
			return;
		}
		if (m.look() == Mark.Look.METEOR || m.look() == Mark.Look.TOWER) {
			GamePainter near = new GamePainter(consumers, WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(m.at().add(0, 1, 0))), OverlayTexture.DEFAULT_UV, null);
			if (m.look() == Mark.Look.METEOR) {
				meteor(near, live, view, camera, late);
			} else {
				tower(near, live, view, camera, late);
			}
			return;
		}
		float lead = card ? 6f : hand ? 11f : 9f;
		if (!card && !chip && !hand && !bars && !bags || late < -lead || late > STAY) {
			return;
		}
		float t = Math.min(0f, late) / lead, out = late > STAY - 5 ? (STAY - late) / 5f : 1f;
		int light = WorldRenderer.getLightmapCoordinates(world, BlockPos.ofFloored(m.at().add(0, 1, 0)));
		GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null);
		if (bars || bags) {
			for (int i = 0; i < (bars ? 7 : 1); i++) {
				float a = live.id * 1.3f + i * 2.4f, r = i == 0 ? 0 : m.size() * 0.5f, own = Math.min(0, t + 0.05f * (i % 3)), spin = own < 0 ? own * (4 + i) : 0;
				Matrix4f base = new Matrix4f(view).translate(ChipFx.relative(m.at().add(Math.cos(a) * r, bars ? 0.12 - 11 * own : -11 * own, Math.sin(a) * r), camera)).rotateY(a * 2).rotateX(spin).rotateZ(spin * 0.7f + (bars ? 0.2f * (i % 3 - 1) : 0)).scale((bars ? 1.9f : 1.7f) * out);
				if (bars) {
					com.trick_casino.client.render.CasinoRenderers.bar(painter, base);
				} else {
					com.trick_casino.client.render.CasinoRenderers.bag(painter, base);
				}
			}
			return;
		}
		if (hand) {
			// 허공에서 손바닥을 펴고 멈칫했다가 주먹으로 내리꽂는다
			float k = Math.min(1f, 1 + t), drop = k < 0.45f ? 0 : (k - 0.45f) / 0.55f, y = 5.2f * (1 - drop * drop * drop), grow = Math.min(1f, k * 3) * out;
			Matrix4f base = new Matrix4f(view).translate(ChipFx.relative(m.at().add(0, 0.35 * m.size() + y, 0), camera)).rotateY(live.id * 1.9f).rotateX(0.15f + 0.5f * (1 - drop)).scale(m.size() * 4.4f * grow);
			com.trick_casino.client.render.DealerDrawer.glove(painter, base, drop > 0, 0.6f, true);
			return;
		}
		if (card) {
			// 모서리부터 비스듬히 꽂힌다. 꽂힌 뒤 잠깐 떤다
			float shiver = late > 0 && late < 6 ? 0.10f * (float) Math.sin(late * 3.2f) * (1 - late / 6f) : 0;
			Matrix4f base = new Matrix4f(view).translate(ChipFx.relative(m.at().add(0, 1.15 - 13 * t, 0), camera)).rotateY(live.id * 2.4f).rotateX(0.22f + shiver + t * 0.3f).rotateZ(0.20f).scale(0.62f * out);
			CARDS.reset();
			CARDS.card(new Matrix4f(), live.id * 7, 4, 0.03f, true, 1f);
			DeckDrawer.flush(painter, base, CARDS, 4, false, 0.5f);
		} else {
			float r = m.size() * 0.80f, squash = late > 0 && late < 5 ? 1f - 0.14f * (1 - late / 5f) : 1f;
			Matrix4f base = new Matrix4f(view).translate(ChipFx.relative(m.at().add(0, r * 0.11 - 16 * t, 0), camera)).rotateY(live.id + t * 5f).rotateX((float) Math.PI / 2 + t * 0.4f).scale(r * out, r * out, r * out * squash);
			ChipDrawer.draw(painter, base, live.id % 6, true, 0.4f);
		}
	}
}
