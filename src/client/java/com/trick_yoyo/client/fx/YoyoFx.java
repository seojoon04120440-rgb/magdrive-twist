package com.trick_yoyo.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.near;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.fx.CardFx;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.trick_chip.client.fx.ChipFx;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.ClientYoyo;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.combat.YoyoPath;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.network.ModPackets.Fx;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** 요요의 한순간짜리 효과. 그리기와 불꽃은 ChipFx 의 목록에 함께 올린다. */
public final class YoyoFx {
	private static final int[] COLORS = {0x3CC8FF, 0xFF4A40, 0xFFC640};

	private YoyoFx() {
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
		ClientYoyo yoyo = ClientYoyo.byId(ownerId);
		int color = color(finish);
		switch (fx) {
			case START -> {
				yoyo.finish = finish;
				boolean star = Math.round(a) == YoyoCombat.STAR;
				yoyo.start(player, Math.round(a), star ? 1f : b);
				yoyo.center = pos;
				if (star) {
					yoyo.starYaw = b;
				}
			}
			case HIT -> {
				int move = Math.round(a);
				boolean small = move == YoyoCombat.SLEEP || move == YoyoCombat.LOOP;
				for (Vec3d point : points) {
					ChipFx.impact(point, color, small ? 0.6f : move == YoyoCombat.BREAK || move == YoyoCombat.RELAY ? 1.15f : 0.9f);
					ChipFx.sparks(point, small ? 4 : 8, small ? 0.20f : 0.30f, color);
				}
				if (self) {
					ScreenShake.add(small ? 0.10f : move == YoyoCombat.BREAK ? 0.4f : 0.2f);
				}
			}
			case SLAM -> {
				ChipFx.wave(pos, color, a);
				cracks(pos, color, a);
				ChipFx.sparks(pos, 26, 0.46f, color);
				shake(client, pos, 0.85f);
			}
			case ABSORB -> {
				for (Vec3d point : points) {
					suck(point, owner, pos, color);
					CardFx.puff(point, 0, 3);
				}
			}
			case BIND -> {
				yoyo.bind(player, pos, yoyo.bearing == YoyoConfig.RESPONSIVE ? 1.25f : 1f);
				if (a > 0f) {
					coil(pos, color, a);
					ChipFx.flash(pos.add(0, 0.2, 0), color, 0.9f + 0.10f * b);
					ChipFx.wave(pos, color, a);
					ChipFx.sparks(pos, 18 + Math.round(b * 3), 0.40f, color);
					if (b > 0f) {
						CardFx.puff(pos.add(0, 0.3, 0), 0, 6 + Math.round(b * 2));
					}
					shake(client, pos, b > 0f ? 0.9f : 0.45f);
				}
			}
			case RELAY -> {
				yoyo.relay(pos, points);
				ChipFx.flash(pos, color, 1.3f);
				ChipFx.sparks(pos, 16, 0.34f, ChipFx.GOLD);
			}
			case CURTAIN -> {
				yoyo.curtain(pos, a);
				ChipFx.wave(pos, color, YoyoConfig.CURTAIN_RADIUS);
				CardFx.puff(pos, 0, 10);
			}
			case STAR_LINE -> {
				ChipFx.wave(pos, color, 1.1f);
				ChipFx.sparks(pos, 10, 0.28f, color);
				for (Vec3d point : points) {
					ChipFx.impact(point, color, 1f);
				}
				if (self) {
					ScreenShake.add(0.25f);
				}
			}
			case STAR_BIND -> {
				burst(pos, yoyo.starYaw, color, a);
				ChipFx.flash(pos.add(0, 0.8, 0), color, 3.2f);
				ChipFx.wave(pos, color, a * 1.25f);
				cracks(pos, color, a);
				ChipFx.sparks(pos.add(0, 0.5, 0), 70, 0.75f, color);
				shake(client, pos, 1.5f);
			}
			case CATCH -> yoyo.caught();
		}
	}

	private static void shake(MinecraftClient client, Vec3d pos, float strength) {
		if (client.player != null) {
			ScreenShake.add(strength * MathHelper.clamp(1.4f - (float) client.player.getPos().distanceTo(pos) / 14f, 0f, 1f));
		}
	}

	/** 바닥이 갈라지듯 뻗는 빛줄기. */
	private static void cracks(Vec3d pos, int color, float radius) {
		float seed = (float) (pos.x * 7.3 + pos.z * 3.1);
		ChipFx.add(16f, (g, camera, age) -> {
			float t = age / 16f, open = ease(Math.min(1f, age / 4f)), fade = 1 - t * t;
			Vector3f c = relative(pos, camera);
			c.y -= (float) YoyoConfig.RADIUS - 0.03f;
			for (int i = 0; i < 9; i++) {
				float angle = seed + i * 0.698f;
				Vector3f last = new Vector3f(c);
				for (int k = 1; k <= 4; k++) {
					float r = radius * open * k / 4f * (0.75f + 0.25f * MathHelper.sin(i * 5.1f)), bent = angle + 0.22f * MathHelper.sin(i * 3.7f + k * 2.3f);
					Vector3f p = new Vector3f(c).add(MathHelper.cos(bent) * r, 0, MathHelper.sin(bent) * r);
					g.ribbon(last, p, 0.09f * (1 - k / 5f), color, 0.9f * fade * (1 - (k - 1) / 4.5f), 0.9f * fade * (1 - k / 4.5f));
					g.ribbon(last, p, 0.03f * (1 - k / 5f), 0xFFFFFF, fade * (1 - (k - 1) / 4.5f), fade * (1 - k / 4.5f));
					last = p;
				}
			}
		});
	}

	/** 바닥의 카드가 빛줄기로 바뀌어 요요에게 빨려 든다. */
	private static void suck(Vec3d from, Entity owner, Vec3d fallback, int color) {
		ChipFx.add(9f, (g, camera, age) -> {
			float t = ease(age / 9f), tail = Math.max(0f, t - 0.35f);
			Vec3d to = owner instanceof AbstractClientPlayerEntity player && ClientYoyo.of(player).out() ? ClientYoyo.of(player).position(player, MinecraftClient.getInstance().getTickDelta()) : fallback;
			Vector3f a = relative(from.lerp(to, tail).add(0, 0.7 * Math.sin(Math.PI * tail), 0), camera), b = relative(from.lerp(to, t).add(0, 0.7 * Math.sin(Math.PI * t), 0), camera);
			g.ribbon(a, b, 0.09f, color, 0f, 0.8f);
			g.ribbon(a, b, 0.03f, 0xFFFFFF, 0f, 1f);
		});
	}

	/** 바인드: 줄이 소용돌이치며 한 점으로 감긴다. */
	private static void coil(Vec3d pos, int color, float radius) {
		ChipFx.add(8f, (g, camera, age) -> {
			float t = age / 8f, r = radius * (1 - ease(t)), fade = 1 - t * 0.6f;
			Vector3f c = relative(pos.add(0, 0.25, 0), camera);
			for (int arm = 0; arm < 3; arm++) {
				Vector3f last = null;
				for (int k = 0; k <= 22; k++) {
					double a = arm * Math.PI * 2 / 3 + k * 0.30 + age * 0.9;
					float d = r * (1 - k / 26f);
					Vector3f p = new Vector3f(c).add((float) Math.cos(a) * d, 0.5f * k / 22f * (1 - t), (float) Math.sin(a) * d);
					if (last != null) {
						g.ribbon(last, p, 0.06f, color, 0.8f * fade, 0.8f * fade);
						g.ribbon(last, p, 0.018f, 0xFFFFFF, fade, fade);
					}
					last = p;
				}
			}
		});
	}

	/** 스트링 스타가 끊어지는 순간: 별 모양 그대로 밖으로 터진다. */
	private static void burst(Vec3d pos, float yaw, int color, float radius) {
				ChipFx.add(16f, (g, camera, age) -> {
			float t = age / 16f, open = ease(t), fade = (1 - t) * (1 - t);
			Vector3f c = relative(pos, camera);
			for (int layer = 0; layer < 3; layer++) {
				float r = radius * (0.35f + (1.05f - 0.22f * layer) * open), y = 0.15f + layer * (0.6f + 1.5f * open);
				Vector3f last = null;
				for (int i = 0; i <= 5; i++) {
					double a = Math.toRadians(yaw + 90 + 144 * i + 40 * open * (layer % 2 == 0 ? 1 : -1));
					Vector3f p = new Vector3f(c).add((float) Math.cos(a) * r, y, (float) Math.sin(a) * r);
					if (last != null) {
						g.ribbon(last, p, 0.22f * (1 - 0.5f * t), color, 0.8f * fade, 0.8f * fade);
						g.ribbon(last, p, 0.06f, 0xFFFFFF, fade, fade);
					}
					last = p;
				}
			}
			// 가운데에서 솟는 빛기둥
			for (int i = 0; i < 12; i++) {
				double a = i * Math.PI / 6 + 0.3;
				Vector3f from = new Vector3f(c).add((float) Math.cos(a) * 0.4f, 0, (float) Math.sin(a) * 0.4f), to = new Vector3f(c).add((float) Math.cos(a) * radius * 0.55f * open, 5.5f * open, (float) Math.sin(a) * radius * 0.55f * open);
				g.ribbon(from, to, 0.12f * (1 - t), i % 2 == 0 ? 0xFFFFFF : color, 0.8f * fade, 0f);
			}
		});
	}

	/** 한 틱에 한 번: 워크 더 독의 불꽃과 바닥에 남는 자국. */
	public static void tick(MinecraftClient client) {
		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			ClientYoyo yoyo = ClientYoyo.of(player);
			if (yoyo.grinding()) {
				// 맞은 자리에서 회전으로 갈리는 불꽃
				ChipFx.grind(yoyo.position(player, 1f), Vec3d.fromPolar(-50, player.getYaw() + 180), 9);
			}
			if (yoyo.move != YoyoCombat.SLEEP || !yoyo.out()) {
				continue;
			}
			Vec3d at = yoyo.position(player, 1f), before = yoyo.position(player, 0f), step = at.subtract(before);
			double ground = YoyoPath.ground(player, at);
			if (Double.isNaN(ground) || at.y - ground > YoyoConfig.RADIUS + 0.12) {
				continue;
			}
			Vec3d foot = new Vec3d(at.x, ground + 0.03, at.z), dir = step.lengthSquared() > 1e-5 ? step.normalize().multiply(-1) : Vec3d.fromPolar(0, player.getYaw()).multiply(-1);
			ChipFx.grind(foot, dir, TrickYoyoItem.isHeld(player) ? 5 : 2);
			if (step.lengthSquared() > 0.0016) {
				skid(before.add(0, 0.03 - (before.y - ground), 0), foot, color(yoyo.finish));
			}
		}
	}

	private static void skid(Vec3d a, Vec3d b, int color) {
		ChipFx.add(22f, (Glow g, Vec3d camera, float age) -> {
			float fade = 1 - age / 22f;
			Vector3f p = relative(a, camera), q = relative(b, camera), side = new Vector3f(q).sub(p);
			side.set(side.z, 0, -side.x);
			if (side.lengthSquared() < 1e-6f) {
				return;
			}
			side.normalize(0.085f);
			// 두 림이 남긴 두 줄
			for (int s = -1; s <= 1; s += 2) {
				Vector3f shift = new Vector3f(side).mul(s);
				g.ribbon(new Vector3f(p).add(shift), new Vector3f(q).add(shift), 0.035f, age < 5 ? 0xFFE0A0 : color, fade * near(p), fade * near(q));
			}
		});
	}

}
