package com.flipping_balisong.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.near;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.fx.CardFx;
import com.flipping_balisong.client.ClientBalisong;
import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.network.ModPackets.Fx;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.trick_chip.client.fx.ChipFx;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** 발리송의 한순간짜리 효과. 그리기와 불꽃은 ChipFx 의 목록에 함께 올린다. */
public final class BalisongFx {
	private static final int[] COLORS = {0x9FD8FF, 0xFF4A3C, 0xFFC247};
	private static final int WHITE = 0xFFFFFF, HOT = 0xFFD9A0;

	private BalisongFx() {
	}

	/** 마감마다의 빛. 홀로는 무지개를 돈다. */
	public static int color(int finish) {
		return finish >= COLORS.length ? CardFx.color(DeckConfig.HOLO) : COLORS[Math.max(0, finish)];
	}

	public static void play(Fx fx, int ownerId, int finish, Vec3d pos, float a, float b, List<Vec3d> points) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		Entity owner = client.world.getEntityById(ownerId);
		AbstractClientPlayerEntity player = owner instanceof AbstractClientPlayerEntity p ? p : null;
		boolean self = client.player != null && ownerId == client.player.getId();
		ClientBalisong balisong = ClientBalisong.byId(ownerId);
		int color = color(finish), kind = Math.round(a);
		switch (fx) {
			case START -> balisong.start(player, kind);
			case ARC -> {
				if (player != null) {
					arc(player, kind, 2.7f + b * 0.8f, color, b > 0f);
				}
			}
			case HIT -> {
				boolean stab = kind == BalisongCombatHandler.ICEPICK;
				for (Vec3d point : points) {
					cut(point, kind, color, stab ? 1.35f : 1f);
					ChipFx.sparks(point, stab ? 12 : 6, stab ? 0.36f : 0.26f, b > 0f ? HOT : color);
					if (b > 0f) {
						ChipFx.impact(point, HOT, 1.3f);
					}
				}
				balisong.hitstop(stab ? 2.4f : 0.9f);
				if (self) {
					ScreenShake.add(stab ? 0.5f : 0.16f);
				}
			}
			case CLASH -> {
				if (a > 0f) {
					balisong.clash(player);
				}
				clash(pos, color);
				Vec3d back = player == null ? new Vec3d(0, 0.4, 0) : player.getRotationVec(1f).multiply(-0.5).add(0, 0.6, 0);
				ChipFx.grind(pos, back, 26);
				ChipFx.grind(pos, back.multiply(-1).add(0, 0.8, 0), 14);
				ChipFx.sparks(pos, 18, 0.42f, HOT);
				if (self) {
					ScreenShake.add(0.7f);
				}
			}
			case WAVE -> {
				if (!points.isEmpty()) {
					wave(pos, points.get(0), Math.max(0.5f, a), color);
				}
				if (self) {
					ScreenShake.add(0.25f);
				}
			}
			case WRAP -> {
				balisong.wrap(a);
				for (Vec3d point : points) {
					whirl(point, owner, pos, color);
					CardFx.puff(point, 0, 2);
				}
			}
			case SNAP -> {
				ChipFx.flash(pos, color, 1.1f);
				ChipFx.impact(pos, WHITE, 1.7f);
				ChipFx.sparks(pos, 26, 0.5f, 0x7CF5D0);
				string(pos, owner);
			}
			case STORM_END -> {
				ChipFx.wave(pos.add(0, 0.09, 0), color, a);
				ChipFx.flash(pos.add(0, 0.7, 0), color, 2.4f);
				ChipFx.sparks(pos.add(0, 0.4, 0), 60, 0.68f, color);
				for (int i = 0; i < 8; i++) {
					scar(pos, i * Math.PI / 4 + 0.2, a, color);
				}
				if (client.player != null) {
					ScreenShake.add(1.3f * MathHelper.clamp(1f - (float) client.player.getPos().distanceTo(pos) / 14f, 0f, 1f));
				}
			}
		}
	}

	/** 몸 앞을 훑고 간 칼의 초승달. 단계마다 기울기와 방향이 다르고, 아이스픽은 앞으로 찌르는 줄이다. */
	private static void arc(AbstractClientPlayerEntity player, int kind, float radius, int color, boolean cards) {
		Vec3d eye = player.getEyePos().add(0, -0.35, 0), look = player.getRotationVec(1f), flat = Vec3d.fromPolar(0, player.getYaw()), right = new Vec3d(-flat.z, 0, flat.x);
		if (kind == BalisongCombatHandler.ICEPICK) {
			Vec3d from = eye.add(right.multiply(0.25)).add(look.multiply(0.8)), to = from.add(look.multiply(radius + 1.4f));
			ChipFx.add(5f, (g, camera, age) -> {
				float t = age / 5f, fade = 1 - t;
				Vector3f p = relative(from.lerp(to, 0.5 * t), camera), q = relative(from.lerp(to, Math.min(1, 0.35 + t * 1.4)), camera);
				float n = near(p);
				g.ribbon(p, q, 0.16f * fade, color, 0f, 0.8f * fade);
				g.ribbon(p, q, 0.04f, WHITE, 0f, fade * Math.max(0.2f, n));
			});
			return;
		}
		boolean storm = kind >= 3;
		int step = storm ? kind - 3 : 0;
		float tilt = storm ? (step % 2 == 0 ? 0.36f : -0.42f) + 0.10f * (step - 2.5f) : kind == BalisongCombatHandler.Y2K ? 0.42f : -0.70f, dir = storm ? step % 2 == 0 ? 1 : -1 : kind == BalisongCombatHandler.Y2K ? 1 : -1, span = storm ? 330f : 150f, reach = storm ? radius * 1.75f : radius;
		Vec3d center = storm ? player.getPos().add(0, 0.7 + 0.12 * step, 0) : eye;
		Vector3f ahead = (storm ? flat : look).toVector3f(), side = right.toVector3f(), up = new Vector3f(side).cross(ahead).normalize();
		// 휘두르는 면을 앞 축을 중심으로 기울인다
		Vector3f across = new Vector3f(side).mul((float) Math.cos(tilt)).fma((float) Math.sin(tilt), up);
		ChipFx.add(6f, (g, camera, age) -> {
			float t = age / 6f, head = ease(Math.min(1f, age / 2.2f)), fade = (1 - t) * (1 - t);
			Vector3f c = relative(center, camera);
			int n = storm ? 40 : 22;
			for (int i = 0; i < n; i++) {
				float u0 = i / (float) n, u1 = (i + 1f) / n;
				if (u1 > head) {
					break;
				}
				// 칼이 막 지나간 쪽이 가장 밝고 뒤로 갈수록 스러진다
				float w0 = u0 / head, w1 = u1 / head, a0 = fade * w0 * w0, a1 = fade * w1 * w1;
				double r0 = Math.toRadians(90 + dir * span * (0.5 - u0)), r1 = Math.toRadians(90 + dir * span * (0.5 - u1));
				float thin0 = (float) Math.sin(Math.PI * u0), thin1 = (float) Math.sin(Math.PI * u1);
				Vector3f o0 = Glow.polar(c, across, ahead, Math.PI - r0, reach), o1 = Glow.polar(c, across, ahead, Math.PI - r1, reach), i0 = Glow.polar(c, across, ahead, Math.PI - r0, reach * (1 - 0.34f * thin0)), i1 = Glow.polar(c, across, ahead, Math.PI - r1, reach * (1 - 0.34f * thin1));
				float n0 = clear(o0), n1 = clear(o1);
				g.quad(i0, o0, o1, i1, color, 0f, 0.85f * a0 * n0, 0.85f * a1 * n1, 0f);
				// 옆에서 보면 면이 선처럼 얇아지므로 카메라를 보는 띠를 겹친다
				g.ribbon(o0, o1, 0.17f * (0.25f + 0.75f * thin0), color, 0.85f * a0 * n0, 0.85f * a1 * n1);
				g.ribbon(o0, o1, 0.045f * (0.3f + 0.7f * thin0), WHITE, a0 * n0, a1 * n1);
			}
		});
		if (cards) {
			CardFx.puff(center.add(look.multiply(reach * 0.8)), 0, 5);
		}
	}

	/** 칼의 궤적은 눈앞에서도 보여야 해서 아주 가까운 곳만 지운다. */
	private static float clear(Vector3f p) {
		return MathHelper.clamp((p.length() - 0.7f) / 0.9f, 0f, 1f);
	}

	/** 벤 자리에 남는 가는 선 하나. */
	private static void cut(Vec3d pos, int kind, int color, float size) {
		double turn = kind == BalisongCombatHandler.Y2K ? 0.35 : kind == BalisongCombatHandler.CHAPLIN ? -0.75 : 1.5;
		ChipFx.add(7f, (g, camera, age) -> {
			float t = age / 7f, fade = 1 - t, open = ease(Math.min(1f, age / 1.6f));
			Vector3f c = relative(pos, camera);
			c.fma(-0.5f, new Vector3f(c).normalize());
			Vector3f[] axes = ChipFx.facing(c);
			Vector3f p = Glow.polar(c, axes[0], axes[1], turn + Math.PI, 0.75f * size * open), q = Glow.polar(c, axes[0], axes[1], turn, 0.75f * size * open);
			g.ribbon(p, c, 0.085f * fade * size, color, 0f, fade);
			g.ribbon(c, q, 0.085f * fade * size, color, fade, 0f);
			g.ribbon(p, c, 0.030f * fade * size, WHITE, 0f, fade);
			g.ribbon(c, q, 0.030f * fade * size, WHITE, fade, 0f);
		});
	}

	/** 쇠와 쇠가 부딪힌 섬광: 십자 빛줄기와 번지는 고리. */
	private static void clash(Vec3d pos, int color) {
		ChipFx.add(8f, (g, camera, age) -> {
			float t = age / 8f, fade = (1 - t) * (1 - t), open = ease(Math.min(1f, age / 2f));
			Vector3f c = relative(pos, camera);
			Vector3f[] axes = ChipFx.facing(c);
			float size = Math.max(0.5f, c.length() * 0.55f);
			for (int i = 0; i < 6; i++) {
				float r = size * (i % 3 == 0 ? 1.1f : 0.5f) * open;
				g.ribbon(c, Glow.polar(c, axes[0], axes[1], 0.5 + i * Math.PI / 3, r), 0.035f * size * (1 - t), i % 2 == 0 ? WHITE : HOT, fade, 0f);
			}
			g.ring(c, axes[0], axes[1], 0.42f * size * open, 0.52f * size * open, color, 0f, 0.8f * fade, 36);
			g.ring(c, axes[0], axes[1], 0f, 0.20f * size * (1 - t), HOT, 0.9f * fade, 0f, 20);
		});
	}

	/** 앞으로 날아가는 비스듬한 초승달. 등 뒤에서 봐도 휜 칼금으로 보이게 진행 방향에 수직으로 세운다. */
	private static void wave(Vec3d from, Vec3d to, float ticks, int color) {
		Vector3f ahead = to.subtract(from).normalize().toVector3f(), side = new Vector3f(ahead).cross(0, 1, 0);
		if (side.lengthSquared() < 1e-4f) {
			side.set(1, 0, 0);
		}
		side.normalize();
		Vector3f up = new Vector3f(side).cross(ahead), axis = new Vector3f(up).mul(0.84f).fma(0.54f, side), bulge = new Vector3f(side).mul(0.84f).fma(-0.54f, up);
		ChipFx.add(ticks + 5f, (g, camera, age) -> {
			float t = Math.min(1f, age / ticks), fade = 1 - MathHelper.clamp((age - ticks) / 5f, 0f, 1f);
			for (int ghost = 0; ghost < 4; ghost++) {
				double back = t - ghost * 0.09;
				if (back < 0) {
					break;
				}
				Vector3f c = relative(from.lerp(to, back), camera);
				float a = fade * clear(c) * (1f - ghost * 0.25f), tall = 0.75f + 0.75f * (float) back;
				int n = 18;
				for (int i = 0; i < n; i++) {
					double r0 = Math.toRadians(-82 + 164.0 * i / n), r1 = Math.toRadians(-82 + 164.0 * (i + 1) / n);
					float thin0 = (float) Math.cos(r0), thin1 = (float) Math.cos(r1);
					Vector3f o0 = curve(c, ahead, axis, bulge, r0, tall, 0f), o1 = curve(c, ahead, axis, bulge, r1, tall, 0f), i0 = curve(c, ahead, axis, bulge, r0, tall, 0.42f * thin0), i1 = curve(c, ahead, axis, bulge, r1, tall, 0.42f * thin1);
					g.quad(i0, o0, o1, i1, color, 0f, 0.95f * a, 0.95f * a, 0f);
					if (ghost == 0) {
						g.ribbon(o0, o1, 0.055f * thin0 + 0.01f, WHITE, a, a);
					}
				}
			}
			Vector3f p = relative(from.lerp(to, Math.max(0, t - 0.45)), camera), q = relative(from.lerp(to, t), camera);
			g.ribbon(p, q, 0.05f, color, 0f, 0.7f * fade * clear(q));
		});
	}

	private static Vector3f curve(Vector3f c, Vector3f ahead, Vector3f axis, Vector3f bulge, double angle, float tall, float in) {
		float cos = (float) Math.cos(angle);
		return new Vector3f(c).fma((float) Math.sin(angle) * tall, axis).fma((cos - 0.6f) * tall * 0.55f - in * tall, bulge).fma((cos - 1f) * tall * 0.6f, ahead);
	}

	/** 바닥의 카드가 칼 쪽으로 말려 올라가는 길. */
	private static void whirl(Vec3d from, Entity owner, Vec3d fallback, int color) {
		ChipFx.add(9f, (g, camera, age) -> {
			float t = age / 9f, fade = 1 - t;
			Vec3d to = (owner == null ? fallback : owner.getPos()).add(0, 1.15, 0);
			Vector3f before = null;
			for (int i = 0; i <= 8; i++) {
				float u = ease(MathHelper.clamp(t * 1.5f - i * 0.05f, 0f, 1f)), turn = u * 5f;
				Vec3d p = from.lerp(to, u).add(Math.cos(turn) * 0.45 * (1 - u), 0.5 * Math.sin(Math.PI * u), Math.sin(turn) * 0.45 * (1 - u));
				Vector3f q = relative(p, camera);
				if (before != null) {
					g.ribbon(before, q, 0.05f * (1 - i / 9f), color, 0.8f * fade * near(q), 0.8f * fade * near(q));
				}
				before = q;
			}
		});
	}

	/** 요요 줄이 끊어지듯 튕기는 선. */
	private static void string(Vec3d at, Entity owner) {
		if (owner == null) {
			return;
		}
		ChipFx.add(7f, (g, camera, age) -> {
			float t = age / 7f, fade = 1 - t;
			Vec3d hand = owner.getPos().add(0, 1.1, 0);
			Vector3f before = relative(at, camera);
			for (int i = 1; i <= 10; i++) {
				double u = i / 10.0 * (1 - t);
				Vector3f p = relative(at.lerp(hand, u).add(0, 0.25 * Math.sin(u * 14 + age * 3) * t, 0), camera);
				g.ribbon(before, p, 0.022f, 0x7CF5D0, fade * near(before), fade * near(p));
				before = p;
			}
		});
	}

	private static void scar(Vec3d pos, double angle, float radius, int color) {
		ChipFx.add(16f, (g, camera, age) -> {
			float t = age / 16f, fade = 1 - t, open = ease(Math.min(1f, age / 3f));
			Vec3d p = pos.add(Math.cos(angle) * 0.4, 0.05, Math.sin(angle) * 0.4), q = pos.add(Math.cos(angle + 0.12) * radius * open, 0.05, Math.sin(angle + 0.12) * radius * open);
			g.ribbon(relative(p, camera), relative(q, camera), 0.10f * fade, color, 0.9f * fade, 0f);
			g.ribbon(relative(p, camera), relative(q, camera), 0.03f, WHITE, fade, 0f);
		});
	}
}
