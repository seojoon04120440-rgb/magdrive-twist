package com.trick_casino.finish;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** 피니시 무브. 무릎 꿇은 보스 앞에서 궁극기 키를 누르면 든 무기의 마무리가 나간다. 그동안 나는 다치지 않는다. */
public final class Finisher {
	/** 이만큼 가까워야 붙잡는다. */
	public static final double REACH = 6.5;
	/** 전체 피해(최대 체력의 비율)와 마지막 한 대의 몫. */
	private static final float SHARE = 0.10f, LAST = 0.5f;
	private static final double STAND = 3.0;
	private static final Map<UUID, Run> RUNS = new HashMap<>();

	private static final class Run {
		LivingEntity target;
		FinishPlan plan;
		int age;
	}

	private Finisher() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNS.clear());
	}

	public static boolean running(PlayerEntity player) {
		return !RUNS.isEmpty() && RUNS.containsKey(player.getUuid());
	}

	/** 붙잡을 수 있는 가장 가까운 보스. 양쪽에서 쓴다. */
	public static LivingEntity target(PlayerEntity player) {
		if (Weapon.of(player.getMainHandStack()) == Weapon.NONE || player.isSpectator() || !player.isAlive()) {
			return null;
		}
		LivingEntity best = null;
		for (LivingEntity e : player.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(REACH), e -> e instanceof Finishable boss && e.isAlive() && boss.kneeling())) {
			if (e.distanceTo(player) <= REACH && (best == null || e.distanceTo(player) < best.distanceTo(player))) {
				best = e;
			}
		}
		return best;
	}

	public static boolean start(ServerPlayerEntity player) {
		LivingEntity target = running(player) ? null : target(player);
		if (target == null || RUNS.values().stream().anyMatch(run -> run.target == target)) {
			return false;
		}
		Run run = new Run();
		run.target = target;
		run.plan = FinishPlan.of(Weapon.of(player.getMainHandStack()).ordinal());
		((Finishable) target).caught(run.plan.total + 6);
		// 보스를 마주 보고 정해진 거리에 선다. 막혀 있으면 있던 자리에서 돌아보기만 한다
		Vec3d away = Magnetics.away(target.getPos(), player, Vec3d.fromPolar(0, target.getYaw())), spot = target.getPos().add(away.multiply(STAND));
		spot = new Vec3d(spot.x, target.getY(), spot.z);
		boolean fits = player.getWorld().isSpaceEmpty(player, player.getBoundingBox().offset(spot.subtract(player.getPos())).contract(0.02)) && !player.getWorld().getBlockState(BlockPos.ofFloored(spot).down()).getCollisionShape(player.getWorld(), BlockPos.ofFloored(spot).down()).isEmpty();
		Vec3d at = fits ? spot : player.getPos();
		float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - at.z, target.getX() - at.x)) - 90f;
		player.stopRiding();
		if (player.networkHandler != null) {
			player.networkHandler.requestTeleport(at.x, at.y, at.z, yaw, 0f);
		} else {
			player.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0f);
		}
		RUNS.put(player.getUuid(), run);
		Magnetics.lockAll(player, Magnetics.around(player, player.getPos(), 12, 4, false), run.plan.total);
		CasinoPackets.finish(player, target, run.plan);
		player.getWorld().playSound(null, target.getX(), target.getY(), target.getZ(), CasinoSounds.FINISH_OPEN, SoundCategory.PLAYERS, 1.3f, 1f);
		return true;
	}

	private static void tick() {
		for (Map.Entry<UUID, Run> entry : List.copyOf(RUNS.entrySet())) {
			Run run = entry.getValue();
			if (!(run.target.getWorld() instanceof ServerWorld world) || !(world.getPlayerByUuid(entry.getKey()) instanceof ServerPlayerEntity player) || !player.isAlive() || run.target.isRemoved()) {
				RUNS.remove(entry.getKey());
				continue;
			}
			run.age++;
			Finishable boss = (Finishable) run.target;
			for (int hit : run.plan.hits) {
				if (hit == run.age && run.target.isAlive()) {
					boss.finished(player, SHARE * (1 - LAST) / run.plan.hits.length, false);
				}
			}
			if (run.age == run.plan.last) {
				if (run.target.isAlive()) {
					boss.finished(player, SHARE * LAST, true);
				}
				com.trick_casino.trick.Tricks.done(player, "finisher");
				MomentumCore.gain(player, 40);
				player.heal(6);
				world.playSound(null, run.target.getX(), run.target.getY(), run.target.getZ(), CasinoSounds.FINISH_HIT, SoundCategory.PLAYERS, 1.5f, 1f);
			}
			if (run.age >= run.plan.total) {
				RUNS.remove(entry.getKey());
			}
		}
	}
}
