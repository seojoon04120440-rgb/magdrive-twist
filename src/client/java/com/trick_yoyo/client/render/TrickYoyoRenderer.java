package com.trick_yoyo.client.render;

import com.cardistry_deck.client.anim.CardPose;
import com.cardistry_deck.client.render.CardMesh;
import com.cardistry_deck.client.render.DeckDrawer;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.fx.ChipFx;
import com.trick_chip.item.ChipData;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.client.fx.YoyoFx;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.combat.YoyoPath;
import com.trick_yoyo.entity.TrickYoyoEntity;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 나가 있는 요요와 줄. 엔티티 하나로는 손끝에서 이어지는 줄을 그릴 수 없어서, 사람마다 ClientYoyo 를 보고 월드 패스에서 한 번에 그린다.
 * 줄은 손가락 고리 → (칩이나 왼손 검지에서 꺾임) → 베어링까지 진짜 대롱으로 이어지고, 림은 회전수만큼 빛난다.
 */
public final class TrickYoyoRenderer extends EntityRenderer<TrickYoyoEntity> {
	private static final CardMesh CARDS = new CardMesh();
	/** 1인칭 손은 늘 시야각 70도로 그려진다. */
	private static final float HAND_ZOOM = 1f / (float) Math.tan(Math.toRadians(35));

	public TrickYoyoRenderer(EntityRendererFactory.Context context) {
		super(context);
		shadowRadius = 0.12f;
	}

	/** 그림자만 바닐라가 그린다. */
	@Override
	public void render(TrickYoyoEntity entity, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
	}

	@Override
	public Identifier getTexture(TrickYoyoEntity entity) {
		return GamePainter.YOYO;
	}

	/** 한 사람의 요요를 그리는 데 필요한 이번 프레임의 값. */
	private record Shot(ClientYoyo yoyo, AbstractClientPlayerEntity player, Vector3f at, Vector3f axis, float size, List<Vector3f> line) {
	}

	public static void world(WorldRenderContext context) {
		if (context.world() == null) {
			return;
		}
		MinecraftClient client = MinecraftClient.getInstance();
		VertexConsumerProvider.Immediate consumers = client.getBufferBuilders().getEntityVertexConsumers();
		Vec3d camera = context.camera().getPos();
		Matrix4f view = new Matrix4f(context.matrixStack().peek().getPositionMatrix()), inverse = new Matrix4f(view).invert();
		float delta = context.tickDelta(), now = ClientCube.now();
		List<Shot> shots = new ArrayList<>();
		for (AbstractClientPlayerEntity player : context.world().getPlayers()) {
			ClientYoyo yoyo = ClientYoyo.of(player);
			yoyo.update(player);
			if (!yoyo.out() || player.isSpectator() || player.squaredDistanceTo(camera) > 96 * 96) {
				continue;
			}
			Vec3d world = yoyo.position(player, delta);
			Vector3f at = relative(world, camera), from = finger(yoyo, player, delta, camera, inverse, context.projectionMatrix(), false);
			Vector3f axis = turn(yoyo, player, delta);
			float grown = MathHelper.clamp(at.distance(from) / 1.6f, 0f, 1f), size = MathHelper.lerp(grown, YoyoHands.RADIUS * YoyoHands.UNIT * 0.9f, (float) YoyoConfig.RADIUS);
			if (at.length() < 0.35f) {
				continue; // 눈앞을 지나가는 순간은 그리지 않는다
			}
			Shot shot = new Shot(yoyo, player, at, axis, size, line(yoyo, player, delta, camera, inverse, context.projectionMatrix(), from, at, now));
			shots.add(shot);
			int light = WorldRenderer.getLightmapCoordinates(context.world(), BlockPos.ofFloored(world));
			GamePainter painter = new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null);
			boolean near = at.length() < 3.5f;
			YoyoDrawer.Look look = yoyo.scene.look;
			look.fine = near;
			look.glow = 0.15f + 0.45f * yoyo.rpm();
			YoyoDrawer.draw(painter, new Matrix4f(view).mul(YoyoHands.basis(new Vector3f(at), new Vector3f(axis), 0f)).scale(size), look);
			YoyoDrawer.string(painter, view, shot.line, -0.0030f, yoyo.finish, near, 0.6f);
			if (yoyo.move == YoyoCombat.STAR) {
				star(painter, view, yoyo, camera, now);
			}
			if (now < yoyo.curtainUntil) {
				curtain(consumers, view, yoyo, player, at, light, now);
			}
		}
		if (shots.isEmpty()) {
			return;
		}
		consumers.draw();
		for (int pass = 0; pass < 2; pass++) {
			Glow g = new Glow(consumers.getBuffer(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW), view, pass == 0);
			g.rich = true;
			for (Shot shot : shots) {
				glow(g, shot, camera, now);
			}
			consumers.draw(pass == 0 ? FxLayers.COLOR : FxLayers.GLOW);
		}
	}

	// ---- 자리 ----------------------------------------------------------------

	/** 손이 화면에 그려진 자리를 월드(카메라 기준)로 되돌린다. 1인칭 손은 시야각이 달라서 그만큼 펴 준다. */
	private static Vector3f finger(ClientYoyo yoyo, AbstractClientPlayerEntity player, float delta, Vec3d camera, Matrix4f inverse, Matrix4f projection, boolean prop) {
		boolean first = player == MinecraftClient.getInstance().player && MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
		if (ClientCube.now() - yoyo.fingerAt > 3f || yoyo.fingerInHand != first) {
			return relative(YoyoPath.hand(player.getCameraPosVec(delta), player.getYaw(delta), player.getPitch(delta), yoyo.side()), camera);
		}
		Vector3f p = new Vector3f(yoyo.finger);
		if (first) {
			// 손의 자세는 이번 프레임 것이고, 걸음 흔들림만 지난 프레임 것이다
			CardPose pose = yoyo.hands();
			float unit = YoyoHands.UNIT * pose.get(CardPose.SCALE);
			yoyo.handView.transformPosition((prop ? YoyoHands.prop(pose, yoyo.lead(), unit) : YoyoHands.anchor(pose, yoyo.lead(), unit)).mul(unit), p);
			float k = HAND_ZOOM / projection.m11();
			p.x *= k;
			p.y *= k;
		}
		return inverse.transformPosition(p);
	}

	private static Vector3f turn(ClientYoyo yoyo, AbstractClientPlayerEntity player, float delta) {
		Vec3d right = Vec3d.fromPolar(0, player.getYaw(delta) + 90);
		Vector3f want = switch (yoyo.move) {
			case YoyoCombat.SWEEP, YoyoCombat.LOOP -> new Vector3f((float) right.x * 0.25f, 1f, (float) right.z * 0.25f);
			case YoyoCombat.STAR -> new Vector3f(0.12f, 1f, 0.1f);
			default -> {
				// 살짝 틀어서 옆면이 보이게 한다
				Vec3d look = Vec3d.fromPolar(0, player.getYaw(delta));
				yield new Vector3f((float) (right.x + look.x * 0.45), 0.06f, (float) (right.z + look.z * 0.45));
			}
		};
		want.normalize();
		if (want.dot(yoyo.axis) < 0) {
			want.negate();
		}
		return new Vector3f(yoyo.axis.lerp(want, yoyo.clock < 3.6f ? 1f : 0.25f).normalize());
	}

	/** 손끝에서 요요까지의 줄. 움직이는 쪽의 반대로 휘고, 되감길 때는 꼬불꼬불해진다. */
	private static List<Vector3f> line(ClientYoyo yoyo, AbstractClientPlayerEntity player, float delta, Vec3d camera, Matrix4f inverse, Matrix4f projection, Vector3f from, Vector3f to, float now) {
		List<Vector3f> knots = new ArrayList<>();
		knots.add(from);
		float bow = 0f, wave = 0f;
		Vector3f drag = new Vector3f(0, 1, 0);
		switch (yoyo.move) {
			case YoyoCombat.SLEEP -> {
				if (yoyo.propWeight > 0.05f && yoyo.fingerInHand) {
					knots.add(finger(yoyo, player, delta, camera, inverse, projection, true).lerp(new Vector3f(from).lerp(to, 0.12f), 1f - yoyo.propWeight));
				}
				wave = 0.010f;
			}
			case YoyoCombat.RELAY -> {
				knots.add(relative(yoyo.center, camera));
				for (int i = 0; i < Math.min(yoyo.relay.size(), (int) (yoyo.clock / YoyoConfig.RELAY_LEG)); i++) {
					knots.add(relative(yoyo.relay.get(i), camera));
				}
				wave = 0.02f;
			}
			case YoyoCombat.BIND -> wave = 0.10f * MathHelper.sin((float) Math.PI * MathHelper.clamp(yoyo.clock / YoyoConfig.BIND_TICKS, 0f, 1f));
			case YoyoCombat.STAR -> {
				if (yoyo.clock >= YoyoConfig.STAR_FROM && yoyo.clock < YoyoConfig.STAR_BIND) {
					to = relative(YoyoPath.star(yoyo.center, yoyo.starYaw, 0, yoyo.starPull()), camera);
				}
				wave = 0.015f;
			}
			default -> {
				// 줄은 요요를 따라오느라 지나온 쪽으로 휜다
				if (yoyo.trail.size() > 3) {
					Object[] old = null;
					for (Object[] point : yoyo.trail) {
						old = point;
						if (now - (float) point[1] > 1.6f) {
							break;
						}
					}
					drag = relative((Vec3d) old[0], camera).sub(to);
					bow = Math.min(0.9f, drag.length() * 0.22f);
					if (drag.lengthSquared() > 1e-6f) {
						drag.normalize();
					}
				}
			}
		}
		knots.add(new Vector3f(to));
		List<Vector3f> out = new ArrayList<>();
		for (int k = 0; k + 1 < knots.size(); k++) {
			Vector3f a = knots.get(k), b = knots.get(k + 1), span = new Vector3f(b).sub(a), side = new Vector3f(span).cross(0, 1, 0);
			if (side.lengthSquared() < 1e-6f) {
				side.set(1, 0, 0);
			}
			side.normalize();
			Vector3f up = new Vector3f(side).cross(span).normalize();
			int n = Math.max(6, Math.min(26, (int) (span.length() * 5)));
			for (int i = k == 0 ? 0 : 1; i <= n; i++) {
				float t = i / (float) n, arch = MathHelper.sin((float) Math.PI * t);
				Vector3f p = new Vector3f(a).lerp(b, t).fma(bow * arch, drag);
				float w = wave * arch;
				p.fma(w * MathHelper.sin(t * 14f + now * 4.3f), side).fma(w * MathHelper.cos(t * 11f - now * 3.7f), up);
				out.add(p);
			}
		}
		return out;
	}

	// ---- 별과 카드 커튼 -----------------------------------------------------------

	private static void star(GamePainter painter, Matrix4f view, ClientYoyo yoyo, Vec3d camera, float now) {
		float step = MathHelper.clamp((yoyo.clock - YoyoConfig.STAR_FROM) / YoyoConfig.STAR_LEG, 0f, 5f), pull = yoyo.starPull();
		if (step <= 0f || yoyo.clock >= YoyoConfig.STAR_BIND) {
			return;
		}
		for (int i = 0; i < 5 && i < step; i++) {
			Vector3f a = relative(YoyoPath.star(yoyo.center, yoyo.starYaw, YoyoPath.corner(i), pull), camera), b = relative(YoyoPath.star(yoyo.center, yoyo.starYaw, YoyoPath.corner(i + 1), pull), camera);
			float to = Math.min(1f, step - i);
			List<Vector3f> points = new ArrayList<>();
			for (int k = 0; k <= 14; k++) {
				float t = to * k / 14f;
				points.add(new Vector3f(a).lerp(b, t).add(0, 0.05f + (0.02f + 0.10f * pull) * MathHelper.sin((float) Math.PI * t) * MathHelper.sin(now * 7f + i * 1.7f), 0));
			}
			YoyoDrawer.string(painter, view, points, 0.026f, yoyo.finish, false, 0.6f);
		}
	}

	/** 회전에 휘말린 진짜 카드들이 세 겹으로 돈다. */
	private static void curtain(VertexConsumerProvider consumers, Matrix4f view, ClientYoyo yoyo, AbstractClientPlayerEntity player, Vector3f at, int light, float now) {
		float in = MathHelper.clamp((now - yoyo.curtainFrom) / 6f, 0f, 1f), out = MathHelper.clamp((yoyo.curtainUntil - now) / 6f, 0f, 1f), size = 0.125f * in * out;
		if (size < 0.004f) {
			return;
		}
		int skin = player.getMainHandStack().getItem() instanceof CardistryDeckItem ? DeckData.read(player.getMainHandStack()).backDesign : ChipData.deckSkin(player);
		CARDS.reset();
		for (int i = 0; i < YoyoConfig.CURTAIN_CARDS * 2; i++) {
			int ring = i % 3;
			float turn = i * 2.399f + now * (ring == 1 ? -0.42f : 0.36f + 0.05f * ring), r = (YoyoConfig.CURTAIN_RADIUS - 0.55f * ring) * (0.35f + 0.65f * in), y = 0.35f + 0.62f * ring + 0.16f * MathHelper.sin(now * 0.2f + i);
			Matrix4f m = new Matrix4f().translate(at).rotateY(turn).translate(0, y - 0.5f, r).rotateY(1.35f).rotateZ(0.3f * MathHelper.sin(i * 1.7f)).rotateX(0.25f).scale(size);
			CARDS.card(m, i * 7, skin, 0.10f, false, 1f);
		}
		DeckDrawer.flush(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), view, CARDS, skin, true, 0.35f);
	}

	// ---- 빛 -----------------------------------------------------------------

	private static void glow(Glow g, Shot shot, Vec3d camera, float now) {
		ClientYoyo yoyo = shot.yoyo;
		int color = YoyoFx.color(yoyo.finish);
		float rpm = Math.max(0.25f, yoyo.rpm());
		Vector3f x = new Vector3f(shot.axis).cross(Math.abs(shot.axis.y) < 0.9f ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0)).normalize(), y = new Vector3f(shot.axis).cross(x);
		// 두 림의 고리: 회전수만큼 밝다
		for (int side = -1; side <= 1; side += 2) {
			Vector3f c = new Vector3f(shot.at).fma(side * shot.size * 0.62f, shot.axis);
			g.ring(c, x, y, shot.size * 0.98f, shot.size * (1.10f + 0.22f * rpm), color, 0.75f * rpm, 0f, 32);
			// 도는 결이 보이는 짧은 빛 셋
			for (int i = 0; i < 3; i++) {
				double a = now * 2.1 + i * Math.PI * 2 / 3;
				Vector3f last = Glow.polar(c, x, y, a, shot.size * 1.04f);
				for (int k = 1; k <= 5; k++) {
					Vector3f p = Glow.polar(c, x, y, a - 0.16 * k, shot.size * 1.04f);
					g.ribbon(last, p, shot.size * 0.07f, 0xFFFFFF, rpm * (1 - (k - 1) / 5f) * 0.8f, rpm * (1 - k / 5f) * 0.8f);
					last = p;
				}
			}
		}
		// 지나온 길
		Vector3f before = null;
		float beforeFade = 0;
		boolean sheet = yoyo.move == YoyoCombat.SWEEP || yoyo.move == YoyoCombat.LOOP || yoyo.move == YoyoCombat.BREAK;
		Vector3f hub = shot.line.get(0);
		for (Object[] point : yoyo.trail) {
			float fade = 1f - (now - (float) point[1]) / 4.6f;
			if (fade <= 0f) {
				break;
			}
			Vector3f p = relative((Vec3d) point[0], camera);
			fade *= ChipFx.near(p);
			if (before != null && p.length() > 0.8f && before.length() > 0.8f) {
				g.ribbon(before, p, shot.size * 0.85f * beforeFade, color, 0.55f * beforeFade, 0.55f * fade);
				g.ribbon(before, p, shot.size * 0.22f, 0xFFFFFF, 0.85f * beforeFade * beforeFade, 0.85f * fade * fade);
				if (sheet) {
					// 줄이 쓸고 지나간 면이 얇은 막처럼 남는다
					Vector3f a = new Vector3f(hub).lerp(before, 0.42f), b = new Vector3f(hub).lerp(p, 0.42f);
					if (a.length() > 0.9f && b.length() > 0.9f) {
						g.quad(a, before, p, b, color, 0f, 0.20f * beforeFade * beforeFade, 0.20f * fade * fade, 0f);
					}
				}
			}
			before = p;
			beforeFade = fade;
		}
		// 팽팽한 줄을 타고 오르는 빛
		int n = shot.line.size();
		for (int i = 0; i + 1 < n; i++) {
			float t = i / (float) n, pulse = MathHelper.clamp(1f - Math.abs((now * 0.11f) % 1f - (1 - t)) * 6f, 0f, 1f);
			if (shot.line.get(i).length() > 0.5f) {
				g.ribbon(shot.line.get(i), shot.line.get(i + 1), 0.022f, color, 0.16f + 0.6f * pulse * rpm, 0.16f + 0.6f * pulse * rpm);
			}
		}
		if (yoyo.move == YoyoCombat.STAR && yoyo.clock >= YoyoConfig.STAR_FROM && yoyo.clock < YoyoConfig.STAR_BIND) {
			starGlow(g, yoyo, camera, color, now);
		}
	}

	private static void starGlow(Glow g, ClientYoyo yoyo, Vec3d camera, int color, float now) {
		float step = MathHelper.clamp((yoyo.clock - YoyoConfig.STAR_FROM) / YoyoConfig.STAR_LEG, 0f, 5f), pull = yoyo.starPull(), flash = 0.75f + 0.25f * MathHelper.sin(now * 2.2f);
		for (int i = 0; i < 5 && i < step; i++) {
			Vector3f a = relative(YoyoPath.star(yoyo.center, yoyo.starYaw, YoyoPath.corner(i), pull), camera).add(0, 0.05f, 0), b = relative(YoyoPath.star(yoyo.center, yoyo.starYaw, YoyoPath.corner(i + 1), pull), camera).add(0, 0.05f, 0);
			b = new Vector3f(a).lerp(b, Math.min(1f, step - i));
			g.ribbon(a, b, 0.20f + 0.12f * pull, color, 0.55f * flash, 0.55f * flash);
			g.ribbon(a, b, 0.05f, 0xFFFFFF, 0.9f, 0.9f);
			// 줄 위로 선 얇은 빛의 벽
			float h = 1.5f * Math.min(1f, (step - i) * 0.8f) * (1f + 0.4f * pull);
			g.quad(a, b, new Vector3f(b).add(0, h, 0), new Vector3f(a).add(0, h, 0), color, 0.30f, 0.30f, 0f, 0f);
			ChipFx.star(g, new Vector3f(a).add(0, 0.15f, 0), 0.26f + 0.08f * flash, now * 0.06f, 0.8f, 4);
		}
		Vector3f c = relative(yoyo.center, camera);
		float r = YoyoConfig.STAR_RADIUS * (1 - 0.86f * pull * pull) * Math.min(1f, step);
		g.ring(c, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), r * 0.97f, r, color, 0.1f, 0.9f, 72);
		g.ring(c, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), r, r * 1.10f, color, 0.45f, 0f, 72);
	}

	private static Vector3f relative(Vec3d p, Vec3d camera) {
		return new Vector3f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z));
	}
}
