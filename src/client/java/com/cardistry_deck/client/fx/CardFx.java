package com.cardistry_deck.client.fx;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.ClientDeck;
import com.cardistry_deck.client.hud.DeckHud;
import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.cardistry_deck.combat.AnacondaRelease;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.cardistry_deck.network.ModPackets.Fx;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.render.GamePainter;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 카드 월드 효과 전부. 궤적도 폭발도 모두 진짜 카드 메시로 만들고, 빛은 그 위에 얇게 얹는다. */
public final class CardFx {
	private static final int[] COLORS = {0xFF5A48, 0x4FA4FF, 0xC3CCE6, 0xFFC94A, 0xFFB338}, SECOND = {0xFFD890, 0xDDF0FF, 0xE23A34, 0xFFF3C4, 0xFFF0B8};
	private static final int INK = 0x0B0B12;
	/** 카드 1인치 = 몇 블록 (월드 효과). */
	private static final float INCH = 0.125f;
	private static final int LIMIT = 340;
	private static final Random RANDOM = Random.create();
	private static final CardMesh MESH = new CardMesh();

	static {
		MESH.clear = 1.1f;
	}

	private static final List<Effect> EFFECTS = new ArrayList<>();
	private static final List<Loose> LOOSE = new ArrayList<>();

	private CardFx() {
	}

	/** 카드 묶음이 만드는 효과 하나. 빛이 없으면 light 를 비워 둔다. */
	private static final class Effect {
		float born, life;
		int owner, skin;
		Vec3d at;
		Cards cards;
		Light light;
	}

	private interface Cards {
		/** 메시에 카드를 담는다. 좌표는 카메라 기준 블록이다. */
		void add(CardMesh mesh, Vector3f origin, float age);
	}

	private interface Light {
		void draw(Glow g, Vector3f origin, float age);
	}

	/** 흩날리는 카드 한 장. 돌면서 떨어지다가 바닥에 눕고 사라진다. */
	private static final class Loose {
		Vec3d pos, prev, velocity;
		int skin, card, age, life;
		float size, spin, ax, ay, az, flutter;
		boolean rested;
	}

	public static int color(int skin) {
		// 홀로는 시간에 따라 무지개를 돈다
		return skin == DeckConfig.HOLO ? rainbow(ClientCube.now() * 0.045f) : COLORS[MathHelper.clamp(skin, 0, 4)];
	}

	public static int second(int skin) {
		return skin == DeckConfig.HOLO ? rainbow(ClientCube.now() * 0.045f + 0.33f) : SECOND[MathHelper.clamp(skin, 0, 4)];
	}

	/** 너무 어두운 색이 끼지 않는 옅은 무지개. */
	private static int rainbow(float t) {
		int rgb = 0;
		for (int i = 0; i < 3; i++) {
			rgb = rgb << 8 | Math.round(150 + 105 * MathHelper.cos((t + i / 3f) * MathHelper.TAU));
		}
		return rgb;
	}

	/** 다른 무기의 효과가 카드를 조금 흩날릴 때. */
	public static void puff(Vec3d at, int skin, int count) {
		scatter(at, skin, count, 0.15f, 0.14f);
	}

	public static void clear() {
		EFFECTS.clear();
		LOOSE.clear();
	}

	// ---- 신호 -------------------------------------------------------------

	public static void play(Fx fx, int ownerId, Vec3d pos, float yaw, float pitch, float a, float b, List<Vec3d> points) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientWorld world = client.world;
		if (world == null) {
			return;
		}
		Entity owner = world.getEntityById(ownerId);
		AbstractClientPlayerEntity player = owner instanceof AbstractClientPlayerEntity p ? p : null;
		boolean self = client.player != null && ownerId == client.player.getId();
		ClientDeck deck = ClientDeck.byId(ownerId);
		int skin = deck.data.backDesign;
		switch (fx) {
			case SWING -> {
				int combo = MathHelper.clamp(Math.round(a), 0, 2);
				deck.swing(player, combo, b);
				if (combo == 0) {
					sweep(ownerId, pos, yaw, skin, 1.6f, 118, -118, 24, 1.1f, 30);
				} else if (combo == 1) {
					sweep(ownerId, pos, yaw, skin, 1.4f, -96, 96, 34, 0.95f, 24);
					sweep(ownerId, pos, yaw, skin, 4.4f, 96, -96, 34, 0.95f, 24);
				} else {
					snapRing(ownerId, pos, yaw, skin, 4.2f, DeckConfig.RADIUS + (skin == DeckConfig.GOLD ? DeckConfig.GOLD_SNAP_RADIUS : 0f));
				}
			}
			case HIT -> {
				int combo = Math.round(a);
				deck.hitstop(combo == 2 ? 1.6f : 0.8f);
				for (Vec3d point : points) {
					paperCut(point, skin, combo == 2 ? 1.25f : 0.95f, b > 0.5f);
					scatter(point, skin, combo == 2 ? 3 : 2, 0.16f, 0.10f);
				}
				if (self) {
					ScreenShake.add(combo == 2 ? 0.50f : 0.20f);
				}
			}
			case PULL -> {
				for (Vec3d point : points) {
					suction(point, pos, skin);
				}
			}
			case CRIT -> edgeSpark(pos, skin);
			case CUT -> {
				deck.cut(player);
				curtain(ownerId, pos, yaw, skin, a);
				if (self) {
					ScreenShake.add(0.45f);
				}
			}
			case SNAKE -> {
				deck.anaconda(player);
				if (!points.isEmpty()) {
					snake(pos, points.get(0), skin, a, b);
				}
			}
			case SNAKE_BURST -> {
				burst(pos, skin, 16 + Math.round(30 * b), 0.26f + 0.16f * b, a);
				for (Vec3d point : points) {
					paperCut(point, skin, 1.1f, false);
				}
				shakeNear(client, pos, 0.35f + 0.45f * b);
			}
			case SYBIL_START -> {
				deck.sybil();
				sybil(ownerId, pos, skin, a);
				if (self) {
					ScreenShake.add(0.30f);
				}
			}
			case SYBIL_BURST -> {
				int index = MathHelper.clamp(Math.round(a), 0, 4);
				Vec3d from = pos.add(packet(index, DeckConfig.SYBIL_FIRST + index * DeckConfig.SYBIL_GAP));
				burst(index == 4 ? pos.add(0, 1.1, 0) : from, skin, index == 4 ? 60 : 16, index == 4 ? 0.50f : 0.26f, index == 4 ? 5.5f : 2.6f);
				for (Vec3d point : points) {
					paperCut(point, skin, index == 4 ? 1.5f : 1f, index % 2 == 0);
				}
				shakeNear(client, pos, index == 4 ? 1.1f : 0.4f);
			}
			case SYBIL_CANCEL -> {
				deck.cancelSybil();
				EFFECTS.removeIf(e -> e.owner == ownerId && e.life > 30f);
			}
			case READY -> {
				if (owner != null) {
					ready(ownerId, skin);
				}
				if (self) {
					DeckHud.ready();
				}
			}
		}
	}

	private static void shakeNear(MinecraftClient client, Vec3d pos, float strength) {
		if (client.player != null) {
			ScreenShake.add(strength * MathHelper.clamp(1.4f - (float) client.player.getPos().distanceTo(pos) / 14f, 0f, 1f));
		}
	}

	private static Effect effect(int owner, Vec3d at, int skin, float delay, float life, Cards cards, Light light) {
		Effect e = new Effect();
		e.born = ClientCube.now() + delay;
		e.life = life;
		e.owner = owner;
		e.at = at;
		e.skin = skin;
		e.cards = cards;
		e.light = light;
		if (EFFECTS.size() < 120) {
			EFFECTS.add(e);
		}
		return e;
	}

	// ---- 기본 공격 -----------------------------------------------------------

	/**
	 * 기울어진 호를 따라 카드가 날처럼 줄지어 쓸고 지나간다.
	 *
	 * @param from,to 시선 기준 각도(도, + 가 오른쪽)
	 * @param tilt    호가 기운 각도
	 */
	private static void sweep(int owner, Vec3d pos, float yaw, int skin, float delay, float from, float to, float tilt, float height, int count) {
		float life = 7f, reach = DeckConfig.RADIUS;
		// 시선이 +z 인 좌표계를 플레이어의 yaw 로 돌린다. x+ 는 왼쪽이라 부호를 뒤집는다
		Matrix4f frame = new Matrix4f().rotateY((float) Math.toRadians(-yaw)).rotateZ((float) Math.toRadians(to > from ? tilt : -tilt) * 0.6f);
		effect(owner, pos.add(0, height, 0), skin, delay, life, (mesh, o, age) -> {
			float head = MathHelper.clamp(age / 3.6f, 0f, 1f), fade = MathHelper.clamp((life - age) / 3f, 0f, 1f);
			for (int i = 0; i < count; i++) {
				float behind = i / (float) count, t = ease(head) * 1.12f - behind * 0.42f;
				if (t < 0 || t > 1.02f) {
					continue;
				}
				float angle = (float) Math.toRadians(-MathHelper.lerp(t, from, to)), r = reach * (0.62f + 0.38f * hash(i * 3 + skin)) - 0.35f;
				float size = INCH * 1.25f * fade * (1f - 0.45f * behind);
				Matrix4f m = new Matrix4f().translate(o).mul(frame).rotateY(angle).translate(0, (hash(i + 7) - 0.5f) * 0.30f, r).rotateX((i % 3 == 0 ? 0.5f : -0.5f) * (float) Math.PI).rotateZ(age * 1.1f + i).rotateX(0.5f * (hash(i + 1) - 0.5f)).scale(size);
				mesh.card(m, i * 7 + 3, skin, 0.08f, false, 1f);
			}
		}, (g, o, age) -> {
			float head = ease(MathHelper.clamp(age / 3.6f, 0f, 1f)), fade = MathHelper.clamp((life - age) / 4f, 0f, 1f);
			int steps = 26;
			for (int i = 0; i < steps; i++) {
				float t0 = head * i / steps, t1 = head * (i + 1) / steps, glow0 = (float) Math.pow(i / (float) steps, 1.8) * fade, glow1 = (float) Math.pow((i + 1) / (float) steps, 1.8) * fade;
				Vector3f d0 = arc(frame, from, to, t0), d1 = arc(frame, from, to, t1);
				Vector3f in0 = new Vector3f(o).fma(reach * 0.46f, d0), in1 = new Vector3f(o).fma(reach * 0.46f, d1), out0 = new Vector3f(o).fma(reach, d0), out1 = new Vector3f(o).fma(reach, d1);
				blade(g, skin, in0, out0, out1, in1, 0f, 0.42f * glow0, 0.42f * glow1, 0f);
				g.ribbon(out0, out1, 0.045f, second(skin), 0.9f * glow0, 0.9f * glow1);
			}
		});
	}

	private static Vector3f arc(Matrix4f frame, float from, float to, float t) {
		double angle = Math.toRadians(-MathHelper.lerp(t, from, to));
		return frame.transformDirection(new Vector3f((float) Math.sin(angle), 0, (float) Math.cos(angle)));
	}

	/** 덱 색의 면. 흑호는 빛 대신 검은 잔상을 남긴다. */
	private static void blade(Glow g, int skin, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float aa, float ab, float ac, float ad) {
		if (skin == DeckConfig.TIGER) {
			g.flat(a, b, c, d, INK, aa * 1.6f, ab * 1.6f, ac * 1.6f, ad * 1.6f);
		} else {
			g.quad(a, b, c, d, color(skin), aa, ab, ac, ad);
		}
	}

	/** 더블리프트 스냅: 튕겨 나간 커다란 카드 한 장과, 둘레로 터져 나가는 카드 고리. */
	private static void snapRing(int owner, Vec3d pos, float yaw, int skin, float delay, float radius) {
		float life = 11f;
		Vec3d look = Vec3d.fromPolar(0, yaw);
		int count = 38;
		effect(owner, pos.add(0, 1.0, 0), skin, delay, life, (mesh, o, age) -> {
			float t = ease(age / 7f), fade = MathHelper.clamp((life - age) / 4f, 0f, 1f);
			for (int i = 0; i < count; i++) {
				float angle = (float) (Math.PI * 2 * i / count) + (i % 2) * 0.05f, r = 0.7f + (radius - 0.9f) * t * (0.82f + 0.18f * hash(i));
				Matrix4f m = new Matrix4f().translate(o).rotateY(angle).translate(0, 0.35f * (hash(i + 3) - 0.5f) + 0.20f * (float) Math.sin(t * Math.PI), r).rotateX((i % 3 == 0 ? 0.5f : -0.5f) * (float) Math.PI - 0.15f).rotateZ(age * 1.4f + i).scale(INCH * 1.2f * fade);
				mesh.card(m, i * 5, skin, 0.08f, false, 1f);
			}
			// 앞으로 날아가는 두 장
			float far = 0.6f + 6.5f * t;
			for (int i = 0; i < 2; i++) {
				Matrix4f m = new Matrix4f().translate(o).translate((float) look.x * far, 0.25f, (float) look.z * far).rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.PI / 2 - 0.3f).rotateZ(-age * 2.4f + i * 0.35f).translate(0, 0, i * 0.03f).scale(INCH * 3.2f * fade);
				mesh.card(m, i == 0 ? 0 : 13, skin, 0.12f, true, 1f);
			}
		}, (g, o, age) -> {
			float t = ease(age / 7f), fade = 1f - age / life, r = 0.6f + radius * t;
			Vector3f x = new Vector3f(1, 0, 0), z = new Vector3f(0, 0, 1);
			g.ring(o, x, z, r * 0.70f, r, color(skin), 0f, 0.55f * fade, 56);
			g.ring(new Vector3f(o).add(0, -0.85f, 0), x, z, r * 0.88f, r, second(skin), 0f, 0.75f * fade, 56);
		});
	}

	/** 종이에 베인 자국: 가늘고 긴 빛 한 줄, 크로스의 두 번째 타격은 반대로 긋는다. */
	private static void paperCut(Vec3d at, int skin, float scale, boolean mirror) {
		float turn = RANDOM.nextFloat() * 0.5f - 0.25f, life = 7f;
		effect(-1, at, skin, 0, life, null, (g, o, age) -> {
			float t = age / life, open = ease(MathHelper.clamp(age / 2f, 0f, 1f)), half = 0.95f * scale * open;
			Vector3f away = new Vector3f(o).normalize(), side = away.cross(new Vector3f(0, 1, 0), new Vector3f());
			if (side.lengthSquared() < 1e-4f) {
				return;
			}
			side.normalize();
			double angle = (mirror ? -0.65 : 0.65) + turn;
			Vector3f d = new Vector3f(side).mul((float) Math.cos(angle)).add(0, (float) Math.sin(angle), 0), front = new Vector3f(o).fma(-0.45f, away);
			Vector3f a = new Vector3f(front).fma(-half, d), b = new Vector3f(front).fma(half, d);
			g.ribbon(a, front, 0.085f * scale * (1 - t), color(skin), 0f, 1f - t);
			g.ribbon(front, b, 0.085f * scale * (1 - t), color(skin), 1f - t, 0f);
			g.ribbon(a, front, 0.030f * scale * (1 - t), 0xFFFFFF, 0f, 1f - t);
			g.ribbon(front, b, 0.030f * scale * (1 - t), 0xFFFFFF, 1f - t, 0f);
		});
	}

	/** 레드 백과 홀로의 치명타: 카드 모서리에서 튀는 별 모양 불꽃. */
	private static void edgeSpark(Vec3d at, int skin) {
		float turn = RANDOM.nextFloat() * 3f, life = 8f;
		effect(-1, at, 0, 0, life, null, (g, o, age) -> {
			float t = age / life;
			Vector3f away = new Vector3f(o).normalize(), side = away.cross(new Vector3f(0, 1, 0), new Vector3f());
			if (side.lengthSquared() < 1e-4f) {
				return;
			}
			side.normalize();
			Vector3f up = side.cross(away, new Vector3f()), c = new Vector3f(o).fma(-0.5f, away);
			for (int i = 0; i < 10; i++) {
				double angle = turn + Math.PI * 2 * i / 10;
				float from = 0.15f + 0.5f * ease(t), to = from + (i % 2 == 0 ? 0.75f : 0.40f) * (1 - t);
				g.ribbon(Glow.polar(c, side, up, angle, from), Glow.polar(c, side, up, angle, to), 0.05f * (1 - t), skin == DeckConfig.HOLO ? rainbow(i * 0.1f + age * 0.05f) : i % 2 == 0 ? 0xFFE9A0 : 0xFF6A30, 1f - t, 0f);
			}
		});
	}

	/** 블루 백 흡인: 적에게서 앞쪽으로 빨려 오는 카드와 물결. */
	private static void suction(Vec3d from, Vec3d to, int skin) {
		float life = 8f;
		Vec3d line = to.subtract(from);
		effect(-1, from, skin, 0, life, (mesh, o, age) -> {
			for (int i = 0; i < 6; i++) {
				float t = age / life * 1.3f - i * 0.07f;
				if (t > 0 && t < 1) {
					Matrix4f m = new Matrix4f().translate(o).translate((float) line.x * t, (float) (line.y * t + 0.35 * Math.sin(t * Math.PI) * (i % 2 == 0 ? 1 : -1)), (float) line.z * t).rotateY(age + i).rotateX(age * 0.8f + i).scale(INCH * (1 - t * 0.5f));
					mesh.card(m, i * 9, skin, 0.1f, false, 1f);
				}
			}
		}, (g, o, age) -> {
			float t = age / life;
			Vector3f end = new Vector3f(o).add((float) line.x, (float) line.y, (float) line.z);
			g.ribbon(new Vector3f(o).lerp(end, t), end, 0.10f * (1 - t), COLORS[1], 0.1f, 0.8f * (1 - t));
		});
	}

	/** 컷 캔슬: 앞 180도에 카드가 벽처럼 서고, 잠깐 버티다 흩날린다. */
	private static void curtain(int owner, Vec3d pos, float yaw, int skin, float charge) {
		int rows = 4, columns = 21;
		float life = 11f;
		effect(owner, pos, skin, 1.2f, life, (mesh, o, age) -> {
			float open = ease(age / 3.5f), fade = MathHelper.clamp((life - age) / 3f, 0f, 1f), r = 1.5f + 1.3f * open;
			for (int row = 0; row < rows; row++) {
				for (int i = 0; i < columns; i++) {
					float side = (i - (columns - 1) / 2f) / ((columns - 1) / 2f);
					if (Math.abs(side) > open * 1.05f) {
						continue;
					}
					float angle = (float) Math.toRadians(-yaw + side * 92f + (row % 2) * 4f), wave = (float) Math.sin(age * 0.9f - Math.abs(side) * 4f + row) * 0.12f;
					Matrix4f m = new Matrix4f().translate(o).rotateY(angle).translate(0, 0.28f + row * 0.52f, r + wave).rotateX(-0.10f + wave).rotateZ(side * -0.25f).rotateY((row + i) % 2 == 0 ? 0f : (float) Math.PI).scale(INCH * 1.42f * fade * (0.6f + 0.4f * open));
					mesh.card(m, row * 13 + i, skin, 0.05f, false, 1f);
				}
			}
		}, (g, o, age) -> {
			float open = ease(age / 3.5f), fade = 1f - age / life, r = 1.5f + 1.5f * open;
			for (int i = 0; i < 28; i++) {
				float s0 = (i / 28f * 2 - 1) * open, s1 = ((i + 1) / 28f * 2 - 1) * open;
				Vector3f d0 = flat(yaw + s0 * 92f), d1 = flat(yaw + s1 * 92f);
				Vector3f a = new Vector3f(o).fma(r, d0), b = new Vector3f(o).fma(r, d1);
				blade(g, skin, new Vector3f(a).add(0, 0.05f, 0), new Vector3f(a).add(0, 2.2f, 0), new Vector3f(b).add(0, 2.2f, 0), new Vector3f(b).add(0, 0.05f, 0), 0.34f * fade, 0.04f, 0.04f, 0.34f * fade);
				g.ribbon(a.add(0, 0.05f, 0), b.add(0, 0.05f, 0), 0.05f, second(skin), 0.9f * fade, 0.9f * fade);
			}
		});
		Vec3d center = pos.add(Vec3d.fromPolar(0, yaw).multiply(2.2)).add(0, 1.1, 0);
		scatter(center, skin, 8 + Math.round(10 * charge), 0.24f, 0.16f);
	}

	private static Vector3f flat(float yaw) {
		double r = Math.toRadians(yaw);
		return new Vector3f((float) -Math.sin(r), 0, (float) Math.cos(r));
	}

	// ---- 아나콘다 ------------------------------------------------------------

	/** 카드 비늘로 된 뱀. 몸통은 머리가 지나간 길을 나선으로 감으며 따라간다. */
	private static void snake(Vec3d from, Vec3d to, int skin, float charge, float ticks) {
		int count = 46 + Math.round(50 * charge);
		float life = ticks + 7f, thick = 0.20f + 0.20f * charge;
		effect(-1, from, skin, 0, life, (mesh, o, age) -> {
			for (int i = 0; i < count; i++) {
				float t = age / ticks - i * 0.72f / count;
				if (t <= 0.01f || t > 1f) {
					continue;
				}
				Vec3d p = AnacondaRelease.path(Vec3d.ZERO, to.subtract(from), t), q = AnacondaRelease.path(Vec3d.ZERO, to.subtract(from), Math.min(1.02, t + 0.02));
				Vector3f d = q.subtract(p).toVector3f();
				if (d.lengthSquared() < 1e-8f) {
					continue;
				}
				d.normalize();
				float neck = i < 4 ? 1.25f : 1f - 0.75f * i / count;
				Matrix4f m = new Matrix4f().translate(o).translate((float) p.x, (float) p.y, (float) p.z).rotate(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), d)).rotateZ(i * 0.95f - age * 0.5f)
						.translate(0, thick * neck, 0).rotateX(-0.95f).scale(INCH * (1.0f + 0.5f * charge) * neck);
				mesh.card(m, i * 5, skin, 0.12f, false, 1f);
			}
		}, (g, o, age) -> {
			Vec3d line = to.subtract(from);
			float head = Math.min(1f, age / ticks), fade = MathHelper.clamp((life - age) / 6f, 0f, 1f);
			int steps = 22;
			for (int i = 0; i < steps; i++) {
				float t0 = head * i / steps, t1 = head * (i + 1) / steps, k0 = i / (float) steps, k1 = (i + 1) / (float) steps;
				Vector3f a = AnacondaRelease.path(Vec3d.ZERO, line, t0).toVector3f().add(o), b = AnacondaRelease.path(Vec3d.ZERO, line, t1).toVector3f().add(o);
				g.ribbon(a, b, 0.55f + 0.45f * charge, color(skin), 0.30f * k0 * k0 * fade, 0.30f * k1 * k1 * fade);
			}
		});
	}

	/** 카드 폭발: 사방으로 튀는 카드, 납작한 충격파, 짧은 섬광. */
	private static void burst(Vec3d at, int skin, int count, float speed, float radius) {
		for (int i = 0; i < count; i++) {
			// 구 위에 고르게 뿌리되 위쪽을 조금 더
			double y = 1 - 2 * (i + 0.5) / count, r = Math.sqrt(1 - y * y), turn = i * 2.39996;
			Vec3d v = new Vec3d(Math.cos(turn) * r, y * 0.7 + 0.30, Math.sin(turn) * r).multiply(speed * (0.7 + 0.6 * RANDOM.nextDouble()));
			loose(at.add(v.multiply(0.8)), v, skin, 16 + RANDOM.nextInt(16), 1.15f);
		}
		float life = 9f;
		effect(-1, at, skin, 0, life, null, (g, o, age) -> {
			float t = age / life, grow = ease(t), fade = (1 - t) * (1 - t);
			Vector3f x = new Vector3f(1, 0, 0), y = new Vector3f(0, 1, 0), z = new Vector3f(0, 0, 1);
			g.ring(o, x, z, radius * grow * 0.72f, radius * grow, color(skin), 0f, 0.8f * fade, 52);
			g.ring(o, new Vector3f(0.8f, 0.6f, 0), z, radius * grow * 0.58f, radius * grow * 0.70f, second(skin), 0f, 0.6f * fade, 44);
			g.ring(o, new Vector3f(0.6f, -0.8f, 0), z, radius * grow * 0.58f, radius * grow * 0.70f, second(skin), 0f, 0.6f * fade, 44);
			Vector3f away = new Vector3f(o).normalize(), side = away.cross(y, new Vector3f());
			if (side.lengthSquared() > 1e-4f && age < 5f) {
				side.normalize();
				Vector3f up = side.cross(away, new Vector3f());
				for (int i = 0; i < 14; i++) {
					double angle = i * 0.4488 + radius;
					g.ribbon(Glow.polar(o, side, up, angle, radius * 0.10f), Glow.polar(o, side, up, angle, radius * (0.45f + 0.35f * hash(i)) * grow), 0.06f, second(skin), fade, 0f);
				}
			}
		});
	}

	// ---- 시빌 컷 -------------------------------------------------------------

	/** 고리를 도는 다섯 묶음의 자리 (중심 기준). */
	private static Vec3d packet(int index, float age) {
		float out = ease(age / 7f), in = MathHelper.clamp((age - 9f) / 15f, 0f, 1f), r = MathHelper.lerp(in * in, 4.6f * out, 2.1f);
		double turn = index * Math.PI * 2 / 5 + 0.10 * age + 0.0050 * age * age;
		return new Vec3d(Math.cos(turn) * r, 1.45 + 0.30 * Math.sin(age * 0.3 + index * 1.7) + 0.5 * in, Math.sin(turn) * r);
	}

	private static void sybil(int owner, Vec3d center, int skin, float radius) {
		float life = DeckConfig.SYBIL_FIRST + 4 * DeckConfig.SYBIL_GAP + 1f;
		effect(owner, center, skin, 0, life, (mesh, o, age) -> {
			for (int k = 0; k < 5; k++) {
				float end = DeckConfig.SYBIL_FIRST + k * DeckConfig.SYBIL_GAP;
				if (age > end) {
					continue;
				}
				Vec3d p = packet(k, age);
				float swell = 1f + 0.55f * MathHelper.clamp((age - end + 3f) / 3f, 0f, 1f), size = 0.40f * ease(age / 5f) * swell;
				float face = (float) (MathHelper.atan2(p.x, p.z) + Math.PI);
				Matrix4f m = new Matrix4f().translate(o).translate((float) p.x, (float) p.y, (float) p.z).rotateY(face).rotateZ(0.30f * (float) Math.sin(age * 0.25f + k)).rotateX(-0.18f).scale(size);
				mesh.packet(m, 11, k * 13 % 52 + k, skin, 0.03f * (float) Math.sin(age * 0.5f + k), 0.2f, true);
				// 묶음에서 풀려 뒤따라가는 카드들
				for (int i = 1; i <= 7; i++) {
					float past = age - i * 0.75f;
					if (past > 1) {
						Vec3d q = packet(k, past);
						Matrix4f n = new Matrix4f().translate(o).translate((float) q.x, (float) q.y - 0.05f * i, (float) q.z).rotateY((float) (MathHelper.atan2(q.x, q.z) + Math.PI)).rotateZ(-0.35f * i).scale(size * (0.62f - 0.065f * i));
						mesh.card(n, i * 9 + k, skin, 0.1f, false, 1f - 0.06f * i);
					}
				}
			}
			// 바닥을 훑으며 가운데로 빨려 드는 카드
			for (int i = 0; i < 36; i++) {
				float cycle = (age * 0.075f + hash(i)) % 1f, r = radius * (1 - cycle) + 0.4f;
				if (age < 5) {
					continue;
				}
				double turn = i * 2.39996 + cycle * 3.2;
				Matrix4f m = new Matrix4f().translate(o).translate((float) Math.cos(turn) * r, 0.18f + cycle * 1.4f, (float) Math.sin(turn) * r).rotateY((float) -turn).rotateX(1.2f - cycle).rotateZ(age * 0.6f + i).scale(INCH * 1.05f * Math.min(1f, cycle * 5f) * MathHelper.clamp((1 - cycle) * 4f, 0f, 1f));
				mesh.card(m, i * 3, skin, 0.1f, false, 1f);
			}
		}, (g, o, age) -> {
			float fade = Math.min(1f, age / 4f) * MathHelper.clamp((life - age) / 3f, 0f, 1f), spin = age * 0.05f;
			Vector3f x = new Vector3f((float) Math.cos(spin), 0, (float) Math.sin(spin)), z = new Vector3f((float) -Math.sin(spin), 0, (float) Math.cos(spin)), floor = new Vector3f(o).add(0, 0.05f, 0);
			float r = radius * ease(age / 6f);
			g.ring(floor, x, z, r * 0.95f, r, second(skin), 0.1f * fade, 0.8f * fade, 72);
			g.ring(floor, x, z, r * 0.60f, r * 0.95f, color(skin), 0f, 0.14f * fade, 72);
			// 오각별 마법진
			for (int k = 0; k < 5; k++) {
				double a = Math.PI * 2 * k / 5, b = Math.PI * 2 * (k + 2) / 5;
				g.ribbon(Glow.polar(floor, x, z, a, r * 0.95f), Glow.polar(floor, x, z, b, r * 0.95f), 0.05f, color(skin), 0.6f * fade, 0.6f * fade);
			}
			// 묶음과 중심을 잇는 실
			for (int k = 0; k < 5; k++) {
				if (age > 6 && age < DeckConfig.SYBIL_FIRST + k * DeckConfig.SYBIL_GAP) {
					Vector3f p = packet(k, age).toVector3f().add(o);
					g.ribbon(p, new Vector3f(o).add(0, 0.9f, 0), 0.06f, second(skin), 0.7f * fade, 0.1f);
				}
			}
		});
	}

	/** 충전 완료: 몸을 감고 오르는 카드. */
	private static void ready(int owner, int skin) {
		float life = 26f;
		effect(owner, null, skin, 0, life, (mesh, o, age) -> {
			for (int i = 0; i < 26; i++) {
				float t = age / 18f - i * 0.018f;
				if (t > 0 && t < 1.2f) {
					double turn = i * 0.42 + age * 0.30;
					Matrix4f m = new Matrix4f().translate(o).translate((float) Math.cos(turn) * 0.95f, 2.1f * t, (float) Math.sin(turn) * 0.95f).rotateY((float) (Math.PI / 2 - turn)).rotateZ(0.5f).scale(INCH * 0.95f * MathHelper.clamp((1.2f - t) * 4f, 0f, 1f) * Math.min(1f, t * 6f));
					mesh.card(m, i * 2, skin, 0.05f, false, 1f);
				}
			}
		}, (g, o, age) -> {
			float t = age / life;
			g.ring(new Vector3f(o).add(0, 0.1f + 1.9f * ease(t), 0), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), 0.85f, 1.05f, second(skin), 0f, 0.8f * (1 - t), 40);
		});
	}

	// ---- 흩날리는 카드 ---------------------------------------------------------

	/** 벽이나 바닥에 닿은 투사체가 남기는 카드. */
	public static void landed(PlayingCardEntity card) {
		loose(card.getPos(), new Vec3d((RANDOM.nextDouble() - 0.5) * 0.10, 0.10, (RANDOM.nextDouble() - 0.5) * 0.10), card.skin(), 26 + RANDOM.nextInt(16), 0.92f);
	}

	private static void scatter(Vec3d at, int skin, int count, float speed, float lift) {
		for (int i = 0; i < count; i++) {
			double turn = RANDOM.nextDouble() * Math.PI * 2;
			loose(at, new Vec3d(Math.cos(turn) * speed, lift + RANDOM.nextDouble() * 0.12, Math.sin(turn) * speed), skin, 16 + RANDOM.nextInt(14), 1f);
		}
	}

	private static void loose(Vec3d at, Vec3d velocity, int skin, int life, float size) {
		if (LOOSE.size() >= LIMIT) {
			LOOSE.remove(0);
		}
		Loose l = new Loose();
		l.pos = l.prev = at;
		l.velocity = velocity;
		l.skin = skin;
		l.card = RANDOM.nextInt(52);
		l.life = life;
		l.size = size * INCH;
		l.spin = 24f + RANDOM.nextFloat() * 30f;
		Vector3f axis = new Vector3f(RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f, RANDOM.nextFloat() - 0.5f).normalize();
		l.ax = axis.x;
		l.ay = axis.y;
		l.az = axis.z;
		l.flutter = RANDOM.nextFloat() * 6f;
		LOOSE.add(l);
	}

	public static void tick(ClientWorld world) {
		EFFECTS.removeIf(e -> ClientCube.now() - e.born > e.life || ClientCube.now() < e.born - 100f);
		LOOSE.removeIf(l -> ++l.age >= l.life);
		for (Loose l : LOOSE) {
			l.prev = l.pos;
			if (l.rested) {
				continue;
			}
			// 카드는 가벼워서 금방 느려지고, 좌우로 미끄러지며 떨어진다
			double sway = Math.sin(l.age * 0.55 + l.flutter) * 0.012;
			l.velocity = l.velocity.multiply(0.86, 0.90, 0.86).add(sway, -0.022, sway * 0.7);
			Vec3d next = l.pos.add(l.velocity);
			BlockPos block = BlockPos.ofFloored(next);
			if (!world.getBlockState(block).getCollisionShape(world, block).isEmpty()) {
				double top = block.getY() + world.getBlockState(block).getCollisionShape(world, block).getMax(net.minecraft.util.math.Direction.Axis.Y);
				if (l.pos.y >= top - 0.05) {
					l.pos = new Vec3d(next.x, top + 0.012 + (l.card % 9) * 0.0015, next.z);
					l.rested = true;
				} else {
					l.velocity = l.velocity.multiply(-0.3, 1, -0.3);
				}
			} else {
				l.pos = next;
			}
		}
	}

	// ---- 그리기 --------------------------------------------------------------

	public static void render(WorldRenderContext context) {
		if (EFFECTS.isEmpty() && LOOSE.isEmpty() || context.world() == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		float now = ClientCube.now(), delta = context.tickDelta();
		List<Effect> active = new ArrayList<>();
		for (Effect e : EFFECTS) {
			float age = now - e.born;
			if (age >= 0 && age <= e.life) {
				active.add(e);
			}
		}
		for (Effect e : active) {
			if (e.cards == null) {
				continue;
			}
			Vec3d at = place(e, context, delta);
			if (at == null) {
				continue;
			}
			MESH.reset();
			e.cards.add(MESH, relative(at, camera), now - e.born);
			flush(context, consumers, view, at.add(0, 0.6, 0), e.skin, camera, 0.35f);
		}
		for (int skin = 0; skin < DeckConfig.SKINS; skin++) {
			Vec3d any = null;
			MESH.reset();
			for (Loose l : LOOSE) {
				if (l.skin != skin) {
					continue;
				}
				Vec3d p = l.prev.lerp(l.pos, delta);
				Vector3f at = relative(p, camera);
				float age = l.age + delta, shrink = MathHelper.clamp((l.life - age) / 6f, 0f, 1f);
				Matrix4f m = new Matrix4f().translate(at);
				if (l.rested) {
					m.rotateY(l.flutter).rotateX((l.card % 2 == 0 ? -1 : 1) * (float) Math.PI / 2);
				} else {
					m.rotateY(l.flutter).rotate((float) Math.toRadians(age * l.spin), l.ax, l.ay, l.az);
				}
				MESH.card(m.scale(l.size * shrink), l.card, skin, l.rested ? 0f : 0.10f, false, 1f);
				any = p;
			}
			if (any != null) {
				flush(context, consumers, view, any.add(0, 0.3, 0), skin, camera, 0.1f);
			}
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), view, pass == 0);
			for (Effect e : active) {
				Vec3d at = e.light == null ? null : place(e, context, delta);
				if (at != null) {
					e.light.draw(g, relative(at, camera), now - e.born);
				}
			}
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	/** at 이 없으면 주인을 따라다니는 효과다. */
	private static Vec3d place(Effect e, WorldRenderContext context, float delta) {
		if (e.at != null) {
			return e.at;
		}
		Entity owner = context.world().getEntityById(e.owner);
		return owner == null ? null : owner.getLerpedPos(delta);
	}

	private static void flush(WorldRenderContext context, VertexConsumerProvider consumers, Matrix4f view, Vec3d at, int skin, Vec3d camera, float glow) {
		int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at));
		DeckDrawer.flush(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), view, MESH, skin, at.squaredDistanceTo(camera) > 20, glow);
	}

	private static Vector3f relative(Vec3d p, Vec3d camera) {
		return new Vector3f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z));
	}

	private static float hash(int i) {
		int h = i * 0x9E3779B1;
		h ^= h >>> 15;
		return (h * 0x85EBCA6B >>> 8) / 16777216f;
	}

	private static float ease(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return 1f - (1f - t) * (1f - t) * (1f - t);
	}
}
