package com.magdrive_twist.combat;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.cube.CfopTimeline;
import com.magdrive_twist.network.ModPackets.Fx;
import com.magdrive_twist.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** 궁극기 한 번의 진행. Cross → F2L → OLL → PLL, 24틱. */
final class CfopSolve {
	final boolean lookAhead;
	/** 큐브 공간의 중심. 시작한 자리에 고정된다. */
	final Vec3d center;
	private final float yaw;
	private final float power;
	private List<LivingEntity> pairOrder = List.of();
	int tick;

	CfopSolve(ServerPlayerEntity player, int tension, boolean lookAhead) {
		this.lookAhead = lookAhead;
		this.center = player.getPos();
		this.yaw = player.getYaw();
		// 텐션이 높을수록 궁극기도 조금 세다 (0.9 ~ 1.23배)
		this.power = 0.87f + 0.03f * tension;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, CfopTimeline.TOTAL + 12, 1, false, false, false));
		TwistCombat.fx(player, Fx.CFOP_START, center, lookAhead ? 1 : 0, 0, List.of(), true);
	}

	int stage() {
		return CfopTimeline.stageAt(tick);
	}

	private float radius(int stage) {
		return TwistConfig.CFOP_RADIUS * (lookAhead && stage > CfopTimeline.CROSS ? 1.2f : 1f);
	}

	/** 룩어헤드는 Cross 뒤의 단계만 키운다. */
	private float scaled(float damage, int stage) {
		return damage * power * (lookAhead && stage > CfopTimeline.CROSS ? TwistConfig.LOOK_AHEAD_BONUS : 1f);
	}

	private List<LivingEntity> targets(ServerPlayerEntity player, int stage) {
		// 바닥 아래 동굴이나 벽 뒤의 몹까지 끌어오지 않게 보이는 적만
		return Magnetics.around(player, center, radius(stage), 5, true);
	}

	/** @return 끝났으면 true */
	boolean step(ServerPlayerEntity player) {
		tick++;
		player.fallDistance = 0;
		if (tick <= CfopTimeline.CROSS_HIT) {
			cross(player);
		}
		for (int i = 0; i < CfopTimeline.PAIR_HITS.length; i++) {
			if (tick == CfopTimeline.PAIR_HITS[i]) {
				pair(player, i);
			}
		}
		if (tick >= CfopTimeline.START[CfopTimeline.OLL] && tick <= CfopTimeline.RING_HIT) {
			ring(player);
		}
		if (tick == CfopTimeline.PERMUTE) {
			permute(player);
		}
		if (tick == CfopTimeline.BURST) {
			burst(player);
		}
		return tick >= CfopTimeline.TOTAL;
	}

	/** Cross: 대상을 가장 가까운 십자 축 위로 정렬하면서 가운데로 끌어온다. */
	private void cross(ServerPlayerEntity player) {
		if (tick == 1) {
			TwistCombat.sound(player, ModSounds.CFOP_CROSS, 1.1f, 1f);
		}
		List<LivingEntity> targets = targets(player, CfopTimeline.CROSS);
		if (tick == 1 || tick == CfopTimeline.CROSS_HIT) {
			Magnetics.lockAll(player, targets, TwistConfig.CFOP_LOCK);
		}
		Vec3d ahead = Vec3d.fromPolar(0, yaw), side = ahead.rotateY((float) (-Math.PI / 2));
		for (LivingEntity target : targets) {
			Vec3d d = target.getPos().subtract(center);
			double f = d.dotProduct(ahead), s = d.dotProduct(side);
			// 축에서 벗어난 성분은 없애고, 축 방향 거리는 2.6블록까지 줄인다
			Vec3d goal = Math.abs(f) >= Math.abs(s) ? ahead.multiply(Math.signum(f) * Math.min(Math.abs(f), 2.6)) : side.multiply(Math.signum(s) * Math.min(Math.abs(s), 2.6));
			Magnetics.pull(target, center.add(goal), 0.62, 0.02);
		}
		if (tick == CfopTimeline.CROSS_HIT) {
			for (LivingEntity target : targets) {
				Magnetics.strike(player, target, scaled(TwistConfig.CROSS_DAMAGE, CfopTimeline.CROSS), 0.3f, Vec3d.ZERO, 0);
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 30, 3, false, false, false), player);
			}
			TwistCombat.fx(player, Fx.CFOP_CROSS, center, targets.size(), 0, Magnetics.centers(targets), true);
		}
	}

	/** F2L: 서로 가까운 둘을 자석 사슬로 묶어 맞부딪힌다. 네 번 이어진다. */
	private void pair(ServerPlayerEntity player, int index) {
		if (index == 0) {
			pairOrder = chainOrder(targets(player, CfopTimeline.F2L));
		}
		pairOrder.removeIf(t -> !Magnetics.canHurt(player, t));
		List<LivingEntity> hit = new ArrayList<>();
		int n = pairOrder.size();
		if (n == 1) {
			hit.add(pairOrder.get(0));
		} else if (n > 1) {
			// 많으면 한 번에 여러 쌍을 처리해 네 번 안에 모두가 두 번쯤 맞는다
			int pairs = Math.max(1, (int) Math.ceil(n / 4.0));
			for (int k = 0; k < pairs; k++) {
				LivingEntity a = pairOrder.get((index * pairs + k) * 2 % n), b = pairOrder.get(((index * pairs + k) * 2 + 1) % n);
				if (!hit.contains(a)) {
					hit.add(a);
				}
				if (!hit.contains(b)) {
					hit.add(b);
				}
			}
		}
		for (int i = 0; i < hit.size(); i++) {
			LivingEntity target = hit.get(i), partner = hit.get((i ^ 1) < hit.size() ? i ^ 1 : i);
			Vec3d to = partner.getPos().subtract(target.getPos());
			Vec3d push = new Vec3d(to.x, 0, to.z).multiply(0.28).add(0, 0.06, 0);
			Magnetics.strike(player, target, scaled(TwistConfig.PAIR_DAMAGE, CfopTimeline.F2L), 0.4f, push, 0);
		}
		TwistCombat.fx(player, Fx.CFOP_PAIR, center, index, 0, Magnetics.centers(hit), true);
		TwistCombat.sound(player, ModSounds.CFOP_F2L, 1f, 0.94f + index * 0.09f);
	}

	/** 가까운 것부터 이어 붙인 순서. 앞뒤 둘씩이 한 쌍이 된다. */
	private List<LivingEntity> chainOrder(List<LivingEntity> targets) {
		List<LivingEntity> left = new ArrayList<>(targets), out = new ArrayList<>();
		left.sort(Comparator.comparingDouble(t -> t.squaredDistanceTo(center)));
		while (!left.isEmpty()) {
			LivingEntity a = left.remove(0);
			out.add(a);
			left.stream().min(Comparator.comparingDouble(t -> t.squaredDistanceTo(a))).ifPresent(b -> {
				left.remove(b);
				out.add(b);
			});
		}
		return out;
	}

	/** OLL: 고리가 좁혀지며 떠오른 대상을 위에서 꿰뚫는다. 방어를 무시한다. */
	private void ring(ServerPlayerEntity player) {
		List<LivingEntity> targets = targets(player, CfopTimeline.OLL);
		if (tick == CfopTimeline.START[CfopTimeline.OLL]) {
			TwistCombat.sound(player, ModSounds.CFOP_OLL, 1.1f, 1f);
			for (LivingEntity target : targets) {
				double res = Magnetics.resistance(target);
				if (res < 1) {
					Vec3d in = center.subtract(target.getPos());
					Magnetics.setMotion(target, new Vec3d(in.x * 0.06, 0.62 * (1 - res), in.z * 0.06));
				}
			}
			TwistCombat.fx(player, Fx.CFOP_RING, center, radius(CfopTimeline.OLL), 0, List.of(), true);
		}
		if (tick == CfopTimeline.RING_HIT) {
			for (LivingEntity target : targets) {
				Magnetics.strike(player, target, scaled(TwistConfig.RING_DAMAGE, CfopTimeline.OLL), 1f, new Vec3d(0, -0.5, 0), 0);
			}
			TwistCombat.fx(player, Fx.HIT, center, 2, 2, Magnetics.centers(targets), true);
		}
	}

	/** PLL: 대상들의 자리를 차례로 맞바꾼다. 벽에 끼는 자리로는 옮기지 않는다. */
	private void permute(ServerPlayerEntity player) {
		List<LivingEntity> movable = targets(player, CfopTimeline.PLL);
		movable.removeIf(t -> Magnetics.resistance(t) >= 1 || t instanceof PlayerEntity || t.hasVehicle() || t.hasPassengers());
		if (movable.size() > 8) {
			movable = new ArrayList<>(movable.subList(0, 8));
		}
		List<Vec3d> from = new ArrayList<>(), path = new ArrayList<>();
		for (LivingEntity target : movable) {
			from.add(target.getPos());
		}
		int n = movable.size();
		for (int i = 0; n > 1 && i < n; i++) {
			LivingEntity target = movable.get(i);
			Vec3d to = from.get((i + 1) % n);
			if (target.getWorld().isSpaceEmpty(target, target.getBoundingBox().offset(to.subtract(target.getPos())))) {
				path.add(Magnetics.center(target));
				target.requestTeleport(to.x, to.y, to.z);
				path.add(Magnetics.center(target));
			}
			Magnetics.setMotion(target, Vec3d.ZERO);
		}
		TwistCombat.fx(player, Fx.CFOP_PERMUTE, center, n, 0, path, true);
		TwistCombat.sound(player, ModSounds.CFOP_PLL, 1.1f, 1f);
	}

	/** 완성. 정렬된 자석이 한꺼번에 튕겨 나가며 폭발한다. */
	private void burst(ServerPlayerEntity player) {
		List<LivingEntity> targets = targets(player, CfopTimeline.PLL);
		for (LivingEntity target : targets) {
			double near = 1 - Math.min(1, Magnetics.flatDistance(center, target) / radius(CfopTimeline.PLL)) * 0.35;
			Vec3d push = Magnetics.away(center, target, Magnetics.flatLook(player)).multiply(TwistConfig.BURST_KNOCKBACK * near).add(0, 0.5, 0);
			Magnetics.strike(player, target, (float) (scaled(TwistConfig.BURST_DAMAGE, CfopTimeline.PLL) * near), 0.5f, push, TwistConfig.PLL_HITSTOP);
		}
		if (!targets.isEmpty()) {
			player.heal(TwistConfig.BURST_HEAL);
		}
		TwistCombat.fx(player, Fx.CFOP_BURST, center, lookAhead ? 1 : 0, targets.size(), Magnetics.centers(targets), true);
		TwistCombat.sound(player, ModSounds.CFOP_BURST, 1.4f, 1f);
	}
}
