package com.trick_yoyo.combat;

import com.trick_yoyo.YoyoConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * 요요가 지나는 길. 던진 뒤의 틱만 넣으면 자리가 나오는 순수한 식이라서, 서버의 판정과 화면의 요요가 같은 길을 간다.
 * 길은 언제나 지금 보는 쪽을 기준으로 해서, 날아가는 동안 시선을 돌리면 줄 끝도 따라 휜다.
 */
public final class YoyoPath {
	public static final int PASS = 0, SWEEP = 1, BREAK = 2, LOOP = 3;

	private YoyoPath() {
	}

	/** 손이 있는 자리. side = 오른손잡이 1, 왼손잡이 -1. */
	public static Vec3d hand(Vec3d eye, float yaw, float pitch, int side) {
		Vec3d look = Vec3d.fromPolar(pitch, yaw), right = Vec3d.fromPolar(0, yaw + 90);
		return eye.add(look.multiply(0.55)).add(right.multiply(0.30 * side)).add(0, -0.34, 0);
	}

	/** @param t 나가 있는 시간의 비율 0~1. reach = 막힌 곳까지의 거리로 줄인 사거리 */
	public static Vec3d at(int move, float t, Vec3d eye, float yaw, float pitch, int side, double reach) {
		Vec3d look = Vec3d.fromPolar(pitch, yaw), right = Vec3d.fromPolar(0, yaw + 90).multiply(side), flat = Vec3d.fromPolar(0, yaw), up = right.multiply(side).crossProduct(look).multiply(1), hand = hand(eye, yaw, pitch, side);
		t = MathHelper.clamp(t, 0f, 1f);
		switch (move) {
			case PASS -> {
				// 손 위로 나가 가슴팍에 박히고, 회전으로 갈며 타고 오르다가, 머리 옆으로 튕겨 큰 고리를 그리며 돌아온다
				double out = t < 0.34f ? 1 - Math.pow(1 - t / 0.34f, 2.2) : t < 0.58f ? 1 : 1 - Math.pow((t - 0.58f) / 0.42f, 1.7);
				double grind = MathHelper.clamp((t - 0.34f) / 0.24f, 0, 1), fly = MathHelper.clamp((t - 0.58f) / 0.42f, 0, 1);
				double bow = t < 0.34f ? 0.24 * Math.sin(Math.PI * t / 0.34f) - 0.10 * t / 0.34f : -0.10 + 0.52 * grind * grind * (1 - fly) + 0.10 * fly + 0.55 * Math.sin(Math.PI * fly) * (1 - 0.4 * fly);
				double wide = -0.16 * Math.sin(Math.PI * Math.min(1, t / 0.58f)) - 0.55 * Math.sin(Math.PI * fly);
				Vec3d tip = eye.add(look.multiply(reach));
				return hand.lerp(tip, out).add(up.multiply(bow)).add(right.multiply(wide));
			}
			case SWEEP -> {
				// 오른쪽 뒤에서 왼쪽 뒤까지 크게 휩쓴다. 시선을 따라 기울어진 면 위의 호다
				double open = Math.min(1, Math.min(t / 0.22, (1 - t) / 0.26)), radius = reach * open * (2 - open), angle = Math.toRadians(108 - 216 * smooth(t));
				Vec3d dir = look.multiply(Math.cos(angle)).add(right.multiply(Math.sin(angle)));
				return hand.lerp(eye.add(0, -0.55, 0), open).add(dir.multiply(radius));
			}
			case BREAK -> {
				float slam = YoyoConfig.SLAM_AT;
				Vec3d target = eye.add(flat.multiply(reach)).add(0, -1.45, 0);
				if (t < slam) {
					// 뒤로 떨어뜨렸다가 머리 위를 넘겨 앞을 내려찍는다
					double k = t / slam, eased = k * k * (1.6 - 0.6 * k), angle = Math.toRadians(-125 - 262 * eased), r = 0.6 + 2.3 * Math.sin(Math.PI * Math.min(1, k * 0.62 + 0.10));
					Vec3d circle = eye.add(0, -0.25, 0).add(flat.multiply(Math.cos(angle) * r)).add(0, Math.sin(angle) * r, 0).add(right.multiply(0.45 * (1 - k)));
					double land = smooth((float) MathHelper.clamp((k - 0.70) / 0.30, 0, 1));
					return (k < 0.12 ? hand.lerp(circle, k / 0.12) : circle).lerp(target, land);
				}
				double k = (t - slam) / (1 - slam);
				return target.lerp(hand, k < 0.22 ? 0 : Math.pow((k - 0.22) / 0.78, 1.8)).add(0, 0.55 * Math.sin(Math.PI * k), 0);
			}
			default -> {
				double open = Math.min(1, Math.min(t / 0.24, (1 - t) / 0.20)), radius = reach * open * (2 - open), angle = Math.toRadians(70 - 360 * YoyoConfig.LOOP_TURNS * t);
				Vec3d side2 = Vec3d.fromPolar(0, yaw + 90).multiply(side), dir = flat.multiply(Math.cos(angle)).add(side2.multiply(Math.sin(angle)));
				return hand.lerp(eye.add(0, -0.75, 0), open).add(dir.multiply(radius)).add(0, 0.28 * Math.sin(angle * 2 + 0.6) * open, 0);
			}
		}
	}

	/** 벽에 막히면 그만큼 짧게 던진다. */
	public static double reach(Entity player, int move, float tickDelta) {
		return switch (move) {
			case PASS -> contact(player, player.getRotationVec(tickDelta), blocked(player, player.getRotationVec(tickDelta), YoyoConfig.PASS_REACH, tickDelta), tickDelta);
			case BREAK -> blocked(player, Vec3d.fromPolar(0, player.getYaw(tickDelta)), YoyoConfig.BREAK_REACH, tickDelta);
			case SWEEP -> YoyoConfig.SWEEP_RADIUS;
			default -> YoyoConfig.LOOP_RADIUS;
		};
	}

	/** 조준선에 처음 걸리는 몸의 앞면까지. 요요가 몸 뒤로 사라지지 않고 앞에서 맞는 게 보인다. */
	private static double contact(Entity player, Vec3d dir, double range, float tickDelta) {
		Vec3d eye = player.getCameraPosVec(tickDelta), end = eye.add(dir.multiply(range));
		EntityHitResult hit = ProjectileUtil.raycast(player, eye, end, new Box(eye, end).expand(1), e -> e instanceof LivingEntity && e.isAlive() && e.canHit() && !e.isSpectator(), range * range);
		return hit == null ? range : Math.max(1.3, hit.getPos().distanceTo(eye) - 0.22);
	}

	public static double blocked(Entity player, Vec3d dir, double range, float tickDelta) {
		Vec3d eye = player.getCameraPosVec(tickDelta);
		BlockHitResult hit = player.getWorld().raycast(new RaycastContext(eye, eye.add(dir.multiply(range)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		return hit.getType() == HitResult.Type.MISS ? range : Math.max(0.6, hit.getPos().distanceTo(eye) - 0.25);
	}

	/** 슬립: 줄 끝을 조준한 곳으로 한 틱만큼 옮긴다. 발밑이 가까우면 바닥에 붙어 구른다(워크 더 독). */
	public static Vec3d steer(Entity player, Vec3d from) {
		Vec3d eye = player.getCameraPosVec(1f), look = player.getRotationVec(1f), want = eye.add(look.multiply(blocked(player, look, YoyoConfig.SLEEP_REACH, 1f)));
		Vec3d step = want.subtract(from).multiply(0.34);
		if (step.length() > YoyoConfig.SLEEP_STEP) {
			step = step.normalize().multiply(YoyoConfig.SLEEP_STEP);
		}
		Vec3d to = from.add(step);
		double ground = ground(player, to);
		return Double.isNaN(ground) ? to : new Vec3d(to.x, ground + YoyoConfig.RADIUS, to.z);
	}

	/** 바로 아래 바닥의 높이. GROUND_SNAP 안에 없으면 NaN. */
	public static double ground(Entity player, Vec3d at) {
		BlockHitResult hit = player.getWorld().raycast(new RaycastContext(at.add(0, 0.6, 0), at.add(0, -YoyoConfig.GROUND_SNAP, 0), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		return hit.getType() == HitResult.Type.MISS || hit.isInsideBlock() ? Double.NaN : hit.getPos().y;
	}

	/** 돌아오는 길: 처음엔 느리게 풀리다가 손으로 빨려 든다. */
	public static Vec3d back(Vec3d from, Vec3d hand, float t) {
		double k = Math.pow(MathHelper.clamp(t, 0f, 1f), 1.8);
		return from.lerp(hand, k).add(0, 0.5 * Math.sin(Math.PI * k) * Math.min(1, from.distanceTo(hand) / 5), 0);
	}

	/** 별의 꼭짓점. i = 0~4 는 시계 방향, 조이는 정도 pull 0~1 이면 돌면서 오므라든다. */
	public static Vec3d star(Vec3d center, float yaw, int i, float pull) {
		double angle = Math.toRadians(yaw + 90 + 72 * i + 100 * pull), r = YoyoConfig.STAR_RADIUS * (1 - 0.86 * pull * pull);
		return center.add(Math.cos(angle) * r, 0, Math.sin(angle) * r);
	}

	/** 한붓그리기 순서: 0 → 2 → 4 → 1 → 3 → 0. */
	public static int corner(int step) {
		return step * 2 % 5;
	}

	/** 별을 그리는 동안의 요요. step = 지나온 변의 수(소수 포함). */
	public static Vec3d onStar(Vec3d center, float yaw, float step, float pull) {
		int leg = Math.min(4, (int) step);
		return star(center, yaw, corner(leg), pull).lerp(star(center, yaw, corner(leg + 1), pull), smooth(Math.min(1f, step - leg)));
	}

	private static float smooth(float t) {
		t = MathHelper.clamp(t, 0f, 1f);
		return t * t * (3 - 2 * t);
	}
}
