package com.trick_pen.client.fx;

import static com.trick_chip.client.fx.ChipFx.ease;
import static com.trick_chip.client.fx.ChipFx.near;
import static com.trick_chip.client.fx.ChipFx.relative;

import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.fx.ScreenShake;
import com.trick_chip.client.fx.ChipFx;
import com.trick_pen.client.ClientPen;
import com.trick_pen.client.render.PenDrawer;
import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_pen.network.ModPackets.Fx;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** 펜의 한순간짜리 효과. 잉크는 붓으로 그은 것처럼 굵기가 변하고 끝이 갈라진다. */
public final class PenFx {
	private static final int WHITE = 0xFFFFFF, DEEP = 0x12204A;

	private PenFx() {
	}

	public static void play(Fx fx, int ownerId, int mod, Vec3d pos, float a, float b, List<Vec3d> points) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.world == null) {
			return;
		}
		Entity owner = client.world.getEntityById(ownerId);
		AbstractClientPlayerEntity player = owner instanceof AbstractClientPlayerEntity p ? p : null;
		boolean self = client.player != null && ownerId == client.player.getId();
		ClientPen pen = ClientPen.byId(ownerId);
		int ink = PenDrawer.INK[MathHelper.clamp(mod, 0, PenDrawer.INK.length - 1)], kind = Math.round(a);
		switch (fx) {
			case START -> pen.start(player, kind);
			case ARC -> {
				if (player != null) {
					stroke(player, kind, ink, b);
				}
			}
			case HIT -> {
				for (Vec3d point : points) {
					dash(point, kind, ink, 0.55f + 0.35f * b);
					ChipFx.sparks(point, 3 + Math.round(4 * b), 0.20f + 0.10f * b, ink);
				}
				pen.hitstop(0.35f);
				if (self) {
					ScreenShake.add(0.07f + 0.08f * b);
				}
			}
			case CATCH -> {
				if (player != null && (!self || !client.options.getPerspective().isFirstPerson())) {
					ChipFx.sparks(player.getEyePos().add(player.getRotationVec(1f).multiply(0.5)), 6, 0.14f, ink);
				}
				pen.hitstop(0.6f);
				if (self) {
					ScreenShake.add(0.12f + 0.12f * a);
				}
			}
			case WAVE -> {
				if (!points.isEmpty()) {
					wave(pos, points.get(0), Math.max(0.5f, a), ink, b);
				}
				if (self) {
					ScreenShake.add(0.22f + 0.25f * b);
				}
			}
			case DASH -> {
				if (points.size() > 1) {
					blink(points.get(0), points.get(1), a, ink);
				}
			}
			case CHIP -> whirl(pos, ink, a);
			case TWIN -> {
				pen.twin(a);
				if (player != null) {
					ChipFx.sparks(player.getEyePos().add(player.getRotationVec(1f).multiply(0.9)).add(0, -0.2, 0), 10, 0.22f, ink);
				}
			}
			case STORM_END -> {
				ChipFx.flash(pos.add(0, 0.9, 0), ink, 2.0f);
				ChipFx.sparks(pos.add(0, 0.6, 0), 50, 0.62f, ink);
				for (int i = 0; i < 9; i++) {
					splash(pos, i * Math.PI * 2 / 9 + 0.2, a * (0.75f + 0.25f * ((i * 7) % 3) / 2f), ink);
				}
				if (client.player != null) {
					ScreenShake.add(1.2f * MathHelper.clamp(1f - (float) client.player.getPos().distanceTo(pos) / 14f, 0f, 1f));
				}
			}
		}
	}

	private static float clear(Vector3f p) {
		return MathHelper.clamp((p.length() - 0.7f) / 0.9f, 0f, 1f);
	}

	/** 펜 끝이 허공에 그은 획. 빠를수록 여러 겹이고, 차지는 앞으로 찌르는 나선이다. */
	private static void stroke(AbstractClientPlayerEntity player, int kind, int ink, float spin) {
		Vec3d eye = player.getEyePos().add(0, -0.32, 0), look = player.getRotationVec(1f), flat = Vec3d.fromPolar(0, player.getYaw()), right = new Vec3d(-flat.z, 0, flat.x);
		if (kind == PenSpinCombatHandler.CHARGE) {
			Vec3d from = eye.add(right.multiply(0.22)).add(look.multiply(0.9));
			Vector3f ahead = look.toVector3f(), side = right.toVector3f(), up = new Vector3f(side).cross(ahead).normalize();
			ChipFx.add(4.5f, (g, camera, age) -> {
				float t = age / 4.5f, fade = (1 - t) * (0.55f + 0.45f * spin), reach = 2.9f * ease(Math.min(1f, age / 1.6f));
				Vector3f c = relative(from, camera), before = null;
				for (int i = 0; i <= 26; i++) {
					float u = i / 26f, r = 0.24f * (1 - u) * (0.7f + 0.5f * t);
					double turn = u * 15 + age * 1.4;
					Vector3f p = new Vector3f(c).fma(reach * u, ahead).fma((float) Math.cos(turn) * r, side).fma((float) Math.sin(turn) * r, up);
					if (before != null) {
						float k = fade * (0.25f + 0.75f * u) * clear(p);
						g.ribbon(before, p, 0.050f * (1.1f - u), ink, 0.8f * k, 0.8f * k);
						g.ribbon(before, p, 0.014f, WHITE, k, k);
					}
					before = p;
				}
			});
			return;
		}
		boolean storm = kind >= 3;
		int step = storm ? kind - 3 : 0, dir = storm ? step % 2 == 0 ? 1 : -1 : kind == PenSpinCombatHandler.THUMB ? 1 : -1, layers = storm ? 1 : 1 + Math.round(2 * spin);
		float span = storm ? 340f : 128f, reach = storm ? 3.9f : 2.65f, tilt = storm ? 0.32f * (float) Math.sin(step * 1.9) : dir > 0 ? 0.26f : -0.52f;
		Vec3d center = storm ? player.getPos().add(0, 0.5 + 0.09 * step, 0) : eye;
		Vector3f ahead = (storm ? flat : look).toVector3f(), side = right.toVector3f(), up = new Vector3f(side).cross(ahead).normalize(), across = new Vector3f(side).mul((float) Math.cos(tilt)).fma((float) Math.sin(tilt), up);
		ChipFx.add(storm ? 6f : 4.5f, (g, camera, age) -> {
			float t = age / (storm ? 6f : 4.5f), fade = (1 - t) * (1 - t), head = ease(Math.min(1f, age / 1.6f));
			Vector3f c = relative(center, camera);
			for (int layer = 0; layer < layers; layer++) {
				float far = reach * (1 - 0.13f * layer), late = Math.max(0f, head - 0.10f * layer), k = fade * (1 - 0.28f * layer);
				Vector3f shift = new Vector3f(c).fma(-0.10f * layer, up);
				int n = storm ? 44 : 20;
				Vector3f before = null;
				float alphaBefore = 0;
				for (int i = 0; i <= n; i++) {
					float u = i / (float) n;
					if (u > late) {
						break;
					}
					double r = Math.toRadians(90 + dir * span * (0.5 - u));
					Vector3f p = Glow.polar(shift, across, ahead, Math.PI - r, far);
					float w = late <= 0 ? 0 : u / late, alpha = k * w * w * clear(p), body = (float) Math.sin(Math.PI * Math.min(1, u * 1.05f));
					if (before != null) {
						// 붓처럼 가운데가 굵다
						g.ribbon(before, p, 0.03f + 0.11f * body, ink, 0.72f * alphaBefore, 0.72f * alpha);
						g.ribbon(before, p, 0.010f + 0.022f * body, WHITE, alphaBefore, alpha);
					}
					before = p;
					alphaBefore = alpha;
				}
			}
		});
	}

	/** 맞은 자리의 짧은 획 하나. */
	private static void dash(Vec3d pos, int kind, int ink, float size) {
		double turn = kind == PenSpinCombatHandler.THUMB ? 0.30 : kind == PenSpinCombatHandler.SONIC ? -0.62 : 1.45;
		ChipFx.add(5f, (g, camera, age) -> {
			float t = age / 5f, fade = 1 - t, open = ease(Math.min(1f, age / 1.3f));
			Vector3f c = relative(pos, camera);
			c.fma(-0.45f, new Vector3f(c).normalize());
			Vector3f[] axes = ChipFx.facing(c);
			Vector3f p = Glow.polar(c, axes[0], axes[1], turn + Math.PI, 0.62f * size * open), q = Glow.polar(c, axes[0], axes[1], turn, 0.72f * size * open);
			g.ribbon(p, c, 0.085f * fade * size, ink, 0f, fade);
			g.ribbon(c, q, 0.085f * fade * size, ink, fade, 0f);
			g.ribbon(p, c, 0.028f * fade * size, WHITE, 0f, fade);
			g.ribbon(c, q, 0.028f * fade * size, WHITE, fade, 0f);
		});
	}

	/** 앞으로 곧게 뻗는 잉크 한 획. 머리는 휜 붓자국이고, 지나간 자리에 갈라진 먹선과 방울이 남는다. */
	private static void wave(Vec3d from, Vec3d to, float ticks, int ink, float spin) {
		Vector3f ahead = to.subtract(from).normalize().toVector3f(), side = new Vector3f(ahead).cross(0, 1, 0);
		if (side.lengthSquared() < 1e-4f) {
			side.set(1, 0, 0);
		}
		side.normalize();
		Vector3f up = new Vector3f(side).cross(ahead), axis = new Vector3f(side).mul(0.88f).fma(0.47f, up), bulge = new Vector3f(up).mul(0.88f).fma(-0.47f, side);
		float size = 0.75f + 0.55f * spin, length = (float) from.distanceTo(to), life = ticks + 9f;
		ChipFx.add(life, (g, camera, age) -> {
			float t = Math.min(1f, age / ticks), rest = MathHelper.clamp((age - ticks) / 9f, 0f, 1f), fade = 1 - rest;
			Vector3f start = relative(from, camera), head = relative(from.lerp(to, t), camera);
			// 바닥에 깔리듯 이어지는 먹선 다섯 가닥
			for (int k = -2; k <= 2; k++) {
				Vector3f before = null;
				float alphaBefore = 0;
				int n = 22;
				for (int i = 0; i <= n; i++) {
					float u = t * i / n, along = u * length, dry = MathHelper.clamp(1.25f - rest * 1.6f - 0.35f * (float) Math.abs(Math.sin(u * 21 + k * 2.3)) * (0.4f + rest), 0f, 1f);
					float off = (0.24f * k + 0.06f * (float) Math.sin(along * 1.3 + k * 1.7)) * size * (0.35f + 0.65f * u);
					Vector3f p = new Vector3f(start).fma(along, ahead).fma(off, axis);
					float alpha = fade * dry * (0.20f + 0.80f * u) * (1 - 0.22f * Math.abs(k)) * clear(p);
					if (before != null) {
						g.ribbon(before, p, (0.13f - 0.03f * Math.abs(k)) * size, k % 2 == 0 ? ink : DEEP, 0.62f * alphaBefore, 0.62f * alpha);
						if (k == 0) {
							g.ribbon(before, p, 0.035f * size, WHITE, 0.8f * alphaBefore, 0.8f * alpha);
						}
					}
					before = p;
					alphaBefore = alpha;
				}
			}
			// 머리: 앞으로 볼록한 붓자국
			float headFade = fade * fade * clear(head);
			int n = 20;
			for (int i = 0; i < n; i++) {
				double r0 = Math.toRadians(-84 + 168.0 * i / n), r1 = Math.toRadians(-84 + 168.0 * (i + 1) / n);
				float c0 = (float) Math.cos(r0), c1 = (float) Math.cos(r1);
				Vector3f o0 = brush(head, ahead, axis, bulge, r0, size, 0f), o1 = brush(head, ahead, axis, bulge, r1, size, 0f), i0 = brush(head, ahead, axis, bulge, r0, size, 0.95f * c0), i1 = brush(head, ahead, axis, bulge, r1, size, 0.95f * c1);
				g.quad(i0, o0, o1, i1, ink, 0f, 0.9f * headFade, 0.9f * headFade, 0f);
				g.ribbon(o0, o1, (0.03f + 0.10f * c0) * size, ink, 0.9f * headFade, 0.9f * headFade);
				g.ribbon(o0, o1, (0.012f + 0.035f * c0) * size, WHITE, headFade, headFade);
			}
			// 튄 방울
			for (int i = 0; i < 16; i++) {
				float u = (i + 0.5f) / 16f, since = age - u * ticks;
				if (since <= 0 || since > 8) {
					continue;
				}
				float out = (0.35f + 0.5f * ((i * 0.618f) % 1f)) * size * ease(Math.min(1f, since / 5f)), k = (1 - since / 8f) * near(head);
				double turn = i * 2.4;
				Vector3f p = new Vector3f(start).fma(u * length + 0.12f * since, ahead).fma((float) Math.cos(turn) * out, side).fma((float) Math.sin(turn) * out - 0.012f * since * since, up);
				g.ribbon(p, new Vector3f(p).fma(0.10f, ahead), 0.05f * (1 - since / 9f), i % 3 == 0 ? WHITE : ink, 0.9f * k, 0f);
			}
		});
	}

	private static Vector3f brush(Vector3f c, Vector3f ahead, Vector3f axis, Vector3f bulge, double angle, float size, float back) {
		float cos = (float) Math.cos(angle);
		return new Vector3f(c).fma((float) Math.sin(angle) * 1.05f * size, axis).fma((cos - 1f) * 0.75f * size - back * size, ahead).fma(0.16f * (cos - 0.6f) * size, bulge);
	}

	/** 지나온 자리에 남은 사람 모양 잔상 다섯과, 허리 높이의 회전 자국. */
	private static void blink(Vec3d from, Vec3d to, float yaw, int ink) {
		Vec3d line = to.subtract(from);
		if (line.lengthSquared() < 0.05) {
			return;
		}
		Vector3f ahead = Vec3d.fromPolar(0, yaw).toVector3f(), side = new Vector3f(-ahead.z, 0, ahead.x);
		for (int i = 0; i < 5; i++) {
			Vec3d at = from.lerp(to, i / 5.0);
			float late = i * 0.7f, lean = 0.34f, strength = 0.20f + 0.05f * i;
			ChipFx.add(7f + late, (g, camera, age) -> {
				float t = MathHelper.clamp((age - late) / 7f, 0f, 1f), fade = strength * (1 - t) * (1 - t);
				Vector3f c = relative(at, camera);
				// 지나온 길을 뒤에서 똑바로 보면 다섯이 한 줄로 겹치므로 옅게 한다
				fade *= 0.30f + 0.70f * aside(c, ahead);
				fade *= MathHelper.clamp((c.length() - 1.4f) / 1.4f, 0f, 1f);
				if (fade < 0.01f) {
					return;
				}
				// 몸통, 머리, 두 다리, 뻗은 팔을 앞으로 기운 띠로 그린다
				limb(g, c, ahead, side, lean, 0.72f, 0f, 1.38f, 0f, 0.44f, ink, fade);
				limb(g, c, ahead, side, lean, 1.46f, 0f, 1.84f, 0f, 0.36f, ink, fade);
				limb(g, c, ahead, side, lean * 0.4f, 0.04f, -0.34f, 0.74f, -0.02f, 0.20f, ink, 0.8f * fade);
				limb(g, c, ahead, side, lean * 0.4f, 0.10f, 0.38f, 0.74f, 0.02f, 0.20f, ink, 0.8f * fade);
				limb(g, c, ahead, side, lean, 1.30f, 0.05f, 1.22f, 0.72f, 0.14f, ink, 0.9f * fade);
			});
		}
		ChipFx.add(8f, (g, camera, age) -> {
			float t = age / 8f, fade = (1 - t) * (1 - t);
			Vector3f before = null;
			float alphaBefore = 0;
			for (int i = 0; i <= 48; i++) {
				float u = i / 48f;
				double turn = u * Math.PI * 8;
				Vector3f p = relative(from.lerp(to, u).add(0, 1.15, 0), camera).fma((float) Math.cos(turn) * 0.34f, side).add(0, (float) Math.sin(turn) * 0.34f, 0);
				float alpha = (0.25f + 0.75f * aside(p, ahead)) * fade * (0.2f + 0.8f * u) * MathHelper.clamp((p.length() - 0.9f) / 1.2f, 0f, 1f);
				if (before != null) {
					g.ribbon(before, p, 0.045f, ink, 0.8f * alphaBefore, 0.8f * alpha);
					g.ribbon(before, p, 0.012f, WHITE, alphaBefore, alpha);
				}
				before = p;
				alphaBefore = alpha;
			}
		});
	}

	/** 그 방향을 옆에서 보고 있는 정도 0~1. */
	private static float aside(Vector3f from, Vector3f along) {
		float d = new Vector3f(from).normalize().dot(along);
		return (float) Math.sqrt(Math.max(0f, 1f - d * d));
	}

	private static void limb(Glow g, Vector3f c, Vector3f ahead, Vector3f side, float lean, float y0, float out0, float y1, float out1, float width, int ink, float alpha) {
		Vector3f p = new Vector3f(c).add(0, y0, 0).fma(lean * y0 * 0.5f + out0, ahead), q = new Vector3f(c).add(0, y1, 0).fma(lean * y1 * 0.5f + out1, ahead);
		g.ribbon(p, q, width, ink, 0.85f * alpha, 0.85f * alpha);
	}

	/** 펜 회전을 먹은 칩 둘레로 감기는 잉크 소용돌이. */
	private static void whirl(Vec3d pos, int ink, float ticks) {
		ChipFx.add(ticks + 4f, (g, camera, age) -> {
			float t = age / (ticks + 4f), fade = 1 - t * t;
			Vector3f c = relative(pos.add(0, 0.02 * age, 0), camera);
			Vector3f[] axes = ChipFx.facing(c);
			for (int arm = 0; arm < 3; arm++) {
				Vector3f before = null;
				for (int i = 0; i <= 14; i++) {
					float u = i / 14f;
					Vector3f p = Glow.polar(c, axes[0], axes[1], arm * Math.PI * 2 / 3 + age * 1.5 - u * 2.6, 0.18f + 0.62f * u * (1 - 0.6f * t));
					if (before != null) {
						float k = fade * (1 - u) * near(p);
						g.ribbon(before, p, 0.07f * (1 - u) + 0.01f, ink, 0.9f * k, 0.9f * k);
						g.ribbon(before, p, 0.018f, WHITE, k, k);
					}
					before = p;
				}
			}
		});
		ChipFx.sparks(pos, 12, 0.24f, ink);
	}

	/** 바닥에 뻗은 굵은 붓자국 하나. */
	private static void splash(Vec3d pos, double angle, float radius, int ink) {
		ChipFx.add(18f, (g, camera, age) -> {
			float t = age / 18f, fade = 1 - t, open = ease(Math.min(1f, age / 3f));
			Vector3f before = null;
			for (int i = 0; i <= 10; i++) {
				float u = i / 10f, r = 0.5f + (radius - 0.5f) * u * open;
				double a = angle + 0.35 * u;
				Vector3f p = relative(pos.add(Math.cos(a) * r, 0.05 + 0.5 * Math.sin(Math.PI * u) * open * (1 - t), Math.sin(a) * r), camera);
				if (before != null) {
					float k = fade * (1 - 0.7f * u);
					g.ribbon(before, p, 0.34f * (1 - u) + 0.05f, ink, 0.7f * k, 0.7f * k);
					g.ribbon(before, p, 0.07f * (1 - u) + 0.015f, WHITE, k, k);
				}
				before = p;
			}
		});
	}
}
