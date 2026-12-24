package com.trick_casino.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_casino.client.render.JokerDrawer;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_chip.client.fx.ChipFx;
import com.trick_yoyo.client.render.YoyoDrawer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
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

/** 트릭 도구, 숙련 기술, 쇼타임의 효과. */
public final class KitFx {
	private static final int GOLD = 0xFFC94A, BLADE = 0xBFE6FF;
	/** 무기마다의 빛 (Weapon 순서, 큐브부터). */
	private static final int[] COLORS = {0x4AA8FF, 0xFF5A5A, 0xFFC640, 0xFFC94A, 0xBFE6FF, 0x3FF0C6};
	private static final Random RANDOM = Random.create();
	private static final CardMesh CARDS = new CardMesh();
	private static final List<Prop> PROPS = new ArrayList<>();
	/** 쇼타임인 플레이어와 끝나는 때. */
	private static final Map<Integer, Float> SHOWTIME = new HashMap<>();

	/** 잠깐 나와 있는 물건. */
	private record Prop(Fx kind, Vec3d at, float born, float life, float a, int id) {
		Entity owner() {
			return MinecraftClient.getInstance().world.getEntityById(id);
		}

		Vec3d place(float delta) {
			Entity owner = owner();
			return owner == null ? at : owner.getLerpedPos(delta);
		}
	}

	private KitFx() {
	}

	public static void clear() {
		PROPS.clear();
		SHOWTIME.clear();
	}

	private static float near(Vec3d at, float range) {
		MinecraftClient client = MinecraftClient.getInstance();
		return client.player == null ? 0 : Math.max(0f, 1f - (float) client.player.getPos().distanceTo(at) / range);
	}

	private static void prop(Fx kind, Vec3d at, float life, float a, int id) {
		if (PROPS.size() < 40) {
			PROPS.add(new Prop(kind, at, ClientCube.now(), life, a, id));
		}
	}

	static void play(ClientWorld world, Fx fx, Vec3d at, float a, float b) {
		switch (fx) {
			case SMOKE -> smoke(world, at);
			case BLINK -> {
				CardFx.puff(at, 0, a > .5f ? 22 : 12);
				ChipFx.sparks(at, 16, .32f, 0xC8A0FF);
				seam(at, a > .5f);
				ScreenShake.add(.35f * near(at, 5) * a);
			}
			case JOKER -> {
				prop(fx, at, 46, 0, Math.round(a));
				CardFx.puff(at.add(0, 1, 0), 4, 60);
				ChipFx.sparks(at.add(0, 1, 0), 50, .8f, 0xFF3A4A);
				ChipFx.flash(at.add(0, 1, 0), 0xFF4A5A, 3f);
				CasinoFx.bloom(at, 8f, 0xFF3A4A, 18f);
				ScreenShake.add(1.8f * near(at, 16));
			}
			case STEP -> {
				prop(fx, at, 22, a, -Math.round(b));
				ChipFx.sparks(at, 8, .20f, GOLD);
			}
			case HOUSE, WORLD -> prop(fx, at, b, 0, Math.round(a));
			case SLASH -> slash(at, a, b > .5f);
			case LEVEL -> level(at, COLORS[MathHelper.clamp(Math.round(a) - 1, 0, 5)], Math.round(b));
			case SHOWTIME -> {
				SHOWTIME.put(Math.round(a), ClientCube.now() + b);
				CardFx.puff(at.add(0, 2, 0), 3, 40);
				ChipFx.sparks(at.add(0, 1.4, 0), 40, .55f, GOLD);
				CasinoFx.bloom(at, 5.5f, GOLD, 18f);
			}
			default -> {
			}
		}
	}

	// ---- 연막 -------------------------------------------------------------------

	/** 뭉게뭉게 부푸는 자줏빛 연기. 덩어리마다 가장자리가 사라지는 원판 두 겹이다. */
	private static void smoke(ClientWorld world, Vec3d at) {
		ChipFx.flash(at.add(0, .8, 0), 0xC8A0FF, 1.8f);
		CardFx.puff(at.add(0, 1, 0), 2, 18);
		for (int i = 0; i < 30; i++) {
			float turn = i * 2.39996f, far = .5f + 2.1f * RANDOM.nextFloat(), high = .3f + 1.9f * RANDOM.nextFloat(), size = .75f + .7f * RANDOM.nextFloat(), late = RANDOM.nextFloat() * 6, life = 46 + RANDOM.nextFloat() * 26;
			int color = new int[] {0x2E2540, 0x43365C, 0x5B4A78, 0x3A2E4E}[i % 4];
			ChipFx.add(life, (g, camera, age) -> {
				float t = (age - late) / (life - late);
				if (t <= 0 || t >= 1 || !g.base) {
					return;
				}
				float open = ease(Math.min(1, t * 3.2f)), fade = Math.min(1, t * 9) * (1 - t) * (1 - t * .3f), r = size * (.45f + .85f * open + .35f * t);
				Vec3d p = at.add(Math.cos(turn + t * .5) * far * open, high * (.4 + .6 * open) + t * .9, Math.sin(turn + t * .5) * far * open);
				Vector3f c = relative(p, camera);
				Vector3f[] axes = ChipFx.facing(c);
				g.ring(c, axes[0], axes[1], 0, r * .55f, color, .62f * fade, .50f * fade, 14);
				g.ring(c, axes[0], axes[1], r * .55f, r, color, .50f * fade, 0, 14);
				// 위쪽에 걸린 빛
				Vector3f top = new Vector3f(c).fma(r * .28f, axes[1]).fma(-.02f, c);
				g.ring(top, axes[0], axes[1], 0, r * .5f, 0xA892D0, .20f * fade, 0, 12);
			});
		}
		for (int i = 0; i < 12; i++) {
			world.addParticle(ParticleTypes.CLOUD, at.x, at.y + .4, at.z, RANDOM.nextGaussian() * .14, RANDOM.nextFloat() * .1, RANDOM.nextGaussian() * .14);
		}
	}

	/** 공간이 세로로 갈라졌다 닫힌다. */
	private static void seam(Vec3d at, boolean arrive) {
		float life = arrive ? 12 : 9;
		ChipFx.add(life, (g, camera, age) -> {
			float t = age / life, w = (arrive ? 1 - t : (float) Math.sin(t * Math.PI)) * .42f, h = 1.5f * (arrive ? 1 : 1 - t * .6f);
			Vector3f top = relative(at.add(0, h, 0), camera), mid = relative(at, camera), low = relative(at.add(0, -h * .75, 0), camera);
			g.ribbon(top, mid, w, 0xB070FF, 0, .8f * (1 - t));
			g.ribbon(mid, low, w, 0xB070FF, .8f * (1 - t), 0);
			g.ribbon(top, mid, w * .3f, 0xFFFFFF, 0, 1 - t);
			g.ribbon(mid, low, w * .3f, 0xFFFFFF, 1 - t, 0);
		});
	}

	private static void slash(Vec3d at, float i, boolean echo) {
		float life = echo ? 11 : 8, turn = i * 1.963f + (echo ? .8f : 0), reach = echo ? 2.4f : 1.9f;
		ChipFx.sparks(at, echo ? 16 : 9, .4f, BLADE);
		if (echo) {
			ScreenShake.add(.25f * near(at, 10));
		}
		ChipFx.add(life, (g, camera, age) -> {
			float t = age / life, k = ease(t * 2.6f), fade = (1 - t) * (1 - t);
			Vector3f c = relative(at, camera);
			Vector3f[] axes = ChipFx.facing(c);
			for (int s = 0; s < (echo ? 3 : 1); s++) {
				float a = turn + s * 1.05f;
				Vector3f d = new Vector3f(axes[0]).mul((float) Math.cos(a)).fma((float) Math.sin(a), axes[1]), p = new Vector3f(c).fma(-reach, d), q = new Vector3f(c).fma(-reach + 2 * reach * k, d), mid = new Vector3f(p).add(q).mul(.5f);
				float w = .22f * (1 - t);
				g.ribbon(p, mid, w, BLADE, 0, fade);
				g.ribbon(mid, q, w, BLADE, fade, 0);
				g.ribbon(p, mid, w * .35f, 0xFFFFFF, 0, fade);
				g.ribbon(mid, q, w * .35f, 0xFFFFFF, fade, 0);
			}
		});
	}

	/** 숙련도가 올랐다: 발밑에서 빛이 솟고 카드가 감아 오른다. */
	private static void level(Vec3d at, int color, int level) {
		ChipFx.sparks(at.add(0, 1, 0), 30 + level * 8, .5f, color);
		CardFx.puff(at.add(0, 1.2, 0), 3, 8 + level * 4);
		CasinoFx.bloom(at, 3.5f + level * .5f, color, 22f);
		ChipFx.add(34f, (g, camera, age) -> {
			float t = age / 34f, fade = (float) Math.sin(Math.PI * Math.min(1, t * 1.1f));
			for (int k = 0; k < 2 + level; k++) {
				Vector3f last = null;
				for (int i = 0; i <= 16; i++) {
					float u = i / 16f, y = t * 3.4f - u * 1.3f, a = y * 2.6f + k * 6.2832f / (2 + level);
					Vector3f p = relative(at.add(Math.cos(a) * (1.0 - y * .12), Math.max(0, y), Math.sin(a) * (1.0 - y * .12)), camera);
					if (last != null && y > 0) {
						g.ribbon(last, p, .085f * (1 - u), color, fade * (1 - u), fade * (1 - u - 1 / 16f));
					}
					last = p;
				}
			}
		});
	}

	// ---- 진행과 그리기 ------------------------------------------------------------

	public static void tick(ClientWorld world) {
		float now = ClientCube.now();
		PROPS.removeIf(p -> now - p.born > p.life || now < p.born - 40);
		SHOWTIME.entrySet().removeIf(e -> e.getValue() < now);
		if (world.getTime() % 3 == 0) {
			for (int id : SHOWTIME.keySet()) {
				Entity player = world.getEntityById(id);
				if (player != null && !player.isInvisible()) {
					// 쇼타임: 몸 둘레에 금빛 알갱이가 떠오른다
					double a = RANDOM.nextDouble() * Math.PI * 2, r = .5 + RANDOM.nextDouble() * .35;
					Vec3d at = player.getPos().add(Math.cos(a) * r, .2 + RANDOM.nextDouble() * 1.3, Math.sin(a) * r);
					ChipFx.add(14f, (g, camera, age) -> {
						float t = age / 14f;
						Vector3f p = relative(at.add(0, t * .55, 0), camera), q = relative(at.add(0, t * .55 + .10, 0), camera);
						g.ribbon(p, q, .022f * (1 - t), GOLD, .9f * (1 - t), 0);
					});
				}
			}
		}
	}

	public static void render(WorldRenderContext context) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (PROPS.isEmpty() || context.world() == null) {
			return;
		}
		VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = context.matrixStack().peek().getPositionMatrix();
		float delta = context.tickDelta(), now = ClientCube.now();
		for (Prop prop : PROPS) {
			float t = now - prop.born;
			Vec3d at = prop.kind == Fx.STEP ? prop.at : prop.place(delta);
			int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(at.add(0, 1, 0)));
			GamePainter painter = new GamePainter(consumers, prop.kind == Fx.JOKER ? 0xF000F0 : light, OverlayTexture.DEFAULT_UV, null);
			switch (prop.kind) {
				case STEP -> step(painter, view, camera, prop, t);
				case HOUSE -> house(painter, new Matrix4f(view).translate(relative(at, camera)), t, prop.life);
				case WORLD -> world(painter, new Matrix4f(view).translate(relative(at, camera)), t, prop.life);
				case JOKER -> joker(painter, view, camera, context, prop, at, t);
				default -> {
				}
			}
		}
		consumers.draw();
	}

	/** 발밑에 눕는 큰 카드. 밟히면 살짝 눌렸다가 떨어진다. */
	private static void step(GamePainter painter, Matrix4f view, Vec3d camera, Prop prop, float t) {
		float in = Math.min(1, t / 1.5f), press = Math.max(0, 1 - Math.abs(t - 2) / 3f), fall = Math.max(0, t - 5), out = Math.max(0, 1 - Math.max(0, t - 14) / 8f), side = prop.id % 2 == 0 ? 1 : -1;
		Matrix4f m = new Matrix4f(view).translate(relative(prop.at.add(0, -.06 - .10 * press - .035 * fall * fall, 0), camera)).rotateY((float) Math.toRadians(-prop.a)).rotateX(-(float) Math.PI / 2 + .02f * fall * side).rotateY(.05f * fall * side).rotateZ(.25f * side + .03f * fall).scale(.78f * in * out);
		CARDS.reset();
		CARDS.card(new Matrix4f(), prop.id == -1 ? 0 : 39, 3, .12f * press, true, 1f);
		DeckDrawer.flush(painter, m, CARDS, 3, false, .8f);
	}

	/** 둘레를 도는 카드 두 겹. 위 겹은 안으로 기울어 지붕이 된다. */
	private static void house(GamePainter painter, Matrix4f m, float t, float life) {
		float in = ease(t / 9f), out = Math.min(1, (life - t) / 7f), k = in * Math.max(0, out);
		CARDS.reset();
		for (int i = 0; i < 9; i++) {
			float a = (float) Math.PI * 2 * i / 9 + t * .13f;
			CARDS.card(new Matrix4f().rotateY(a).translate(0, .42f - (1 - in) * .9f, 2.15f).rotateY(.16f * (float) Math.sin(t * .2f + i)).rotateX(-.06f).scale(.86f * k), i * 5, 1, 0, false, 1f);
			CARDS.card(new Matrix4f().rotateY(-a * .8f + .35f).translate(0, 2.85f + (1 - in) * .8f, 1.6f).rotateX(-.85f).scale(.66f * k), i * 5 + 3, 1, 0, false, 1f);
		}
		DeckDrawer.flush(painter, m, CARDS, 1, false, .55f);
	}

	/** 줄 끝의 커다란 요요가 둘레를 돈다. */
	private static void world(GamePainter painter, Matrix4f m, float t, float life) {
		float in = ease(t / 6f) * Math.max(0, Math.min(1, (life - t) / 5f)), a = -t * .45f, r = 5.2f * in;
		Vector3f at = new Vector3f((float) Math.cos(a) * r, 1.0f + .35f * (float) Math.sin(a * .5f), (float) Math.sin(a) * r), hand = new Vector3f(0, 1.5f, 0);
		List<Vector3f> line = new ArrayList<>();
		for (int i = 0; i <= 16; i++) {
			// 줄은 요요보다 조금 뒤처져 휜다
			float u = i / 16f, b = a + (1 - u) * .7f;
			line.add(new Vector3f((float) Math.cos(b) * r * u, hand.y + (at.y - hand.y) * u, (float) Math.sin(b) * r * u));
		}
		YoyoDrawer.string(painter, m, line, .022f, 2, true, .8f);
		YoyoDrawer.Look look = new YoyoDrawer.Look();
		look.finish = 2;
		look.angle = t * 1.8f;
		look.rpm = 1;
		look.glow = .8f;
		YoyoDrawer.draw(painter, new Matrix4f(m).translate(at).rotateY(-a).rotateX(1.25f).scale(Math.max(.02f, .62f * in)), look);
	}

	/** 조커가 눈앞에 떠올라 한 바퀴 돌고 산산이 흩어진다. 남의 것은 머리 위에 뜬다. */
	private static void joker(GamePainter painter, Matrix4f view, Vec3d camera, WorldRenderContext context, Prop prop, Vec3d at, float t) {
		MinecraftClient client = MinecraftClient.getInstance();
		float in = ease(t / 9f), out = Math.max(0, 1 - Math.max(0, t - 34) / 9f), size = in * out;
		if (size <= .02f) {
			return;
		}
		boolean mine = client.player != null && client.player.getId() == prop.id && client.options.getPerspective().isFirstPerson();
		float yaw = context.camera().getYaw(), pitch = context.camera().getPitch();
		Vec3d spot = mine ? camera.add(Vec3d.fromPolar(pitch, yaw).multiply(2.3)).add(0, .10 * Math.sin(t * .2), 0) : at.add(0, 2.9 + .1 * Math.sin(t * .2), 0);
		Matrix4f m = new Matrix4f(view).translate(relative(spot, camera)).rotateY((float) Math.toRadians(180 - yaw)).rotateX(mine ? (float) Math.toRadians(-pitch) : 0).rotateY((1 - in) * 7 + (1 - out) * 5).rotateZ(.06f * (float) Math.sin(t * .35f)).scale((mine ? .80f : 1.0f) * size);
		JokerDrawer.card(painter, m, .6f + .4f * (float) Math.sin(t * .7f), true);
	}

	/** 요요가 지나간 길. */
	static void glow(Glow g, Vec3d camera, float delta) {
		float now = ClientCube.now();
		for (Prop prop : PROPS) {
			if (prop.kind != Fx.WORLD) {
				continue;
			}
			Vec3d at = prop.place(delta);
			float t = now - prop.born;
			Vector3f last = null;
			for (int i = 0; i <= 18; i++) {
				float s = Math.max(0, t - i * .28f), in = ease(s / 6f) * Math.max(0, Math.min(1, (prop.life - s) / 5f)), a = -s * .45f, r = 5.2f * in;
				Vector3f p = relative(at.add(Math.cos(a) * r, 1.0 + .35 * Math.sin(a * .5), Math.sin(a) * r), camera);
				if (last != null) {
					g.ribbon(last, p, .42f * (1 - i / 19f), GOLD, .7f * (1 - (i - 1) / 19f), .7f * (1 - i / 19f));
				}
				last = p;
			}
		}
	}

	static boolean glowing() {
		return PROPS.stream().anyMatch(p -> p.kind == Fx.WORLD);
	}
}
