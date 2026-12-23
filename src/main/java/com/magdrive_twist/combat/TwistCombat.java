package com.magdrive_twist.combat;

import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.magdrive_twist.item.TuningStats;
import com.magdrive_twist.momentum.AnchorField;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.magdrive_twist.network.ModPackets;
import com.magdrive_twist.network.ModPackets.Fx;
import com.magdrive_twist.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/** 서버 쪽 전투 진행: 3단 트위스트, 튜닝 반영, 룩어헤드, 궁극기 시작과 틱. */
public final class TwistCombat {
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

	private TwistCombat() {
	}

	/** 저장하지 않는 플레이어별 진행 상태. */
	private static final class Runtime {
		int cooldown;
		long lastSwing = -1000;
		/** 휘두르는 중인 타격. -1 이면 없음 */
		int hitDelay = -1;
		int hitCombo;
		/** 드라이 루브의 회전수 보너스 */
		float rpm;
		/** 룩어헤드가 남은 틱 */
		int lookAhead;
		CfopSolve solve;
		String lastSync = "";
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(TwistCombat::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNTIMES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNTIMES.clear();
			Magnetics.clear();
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> Magnetics.allowDamage(source));
		EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
			if (tracked instanceof ServerPlayerEntity owner && MagDriveCubeItem.isHeld(owner)) {
				ModPackets.sendSync(owner, viewer, CubeData.read(owner.getMainHandStack()));
			}
		});
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		return RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && MagDriveCubeItem.isHeld(player);
	}

	public static boolean isSolving(ServerPlayerEntity player, ItemStack stack) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt != null && rt.solve != null && player.getMainHandStack() == stack;
	}

	public static boolean hasLookAhead(ServerPlayerEntity player, ItemStack stack) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt != null && (rt.lookAhead > 0 || rt.solve != null && rt.solve.lookAhead) && player.getMainHandStack() == stack;
	}

	// ---- 튜닝 -----------------------------------------------------------

	/** GUI 에서 온 값을 큐브에 새긴다. 범위는 CubeData 가 바로잡고, 결과를 그대로 돌려보낸다. */
	public static void tune(ServerPlayerEntity player, CubeData wanted) {
		if (!usable(player)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		CubeData d = CubeData.read(stack);
		if (runtime(player).solve == null) {
			boolean lube = d.lubeMode != wanted.lubeMode, rod = d.cornerRod != wanted.cornerRod || d.edgeRepulsion != wanted.edgeRepulsion;
			d.tensionGear = wanted.tensionGear;
			d.travelGear = wanted.travelGear;
			d.cornerRod = wanted.cornerRod;
			d.edgeRepulsion = wanted.edgeRepulsion;
			d.lubeMode = wanted.lubeMode;
			d.write(stack);
			// 조작한 사람은 화면에서 이미 소리를 들었으므로 둘레 사람에게만 들려준다
			player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), lube ? ModSounds.LUBE : rod ? ModSounds.ROD_SWITCH : ModSounds.GEAR_TICK, SoundCategory.PLAYERS, 0.4f, 1f);
		}
		ModPackets.sendSync(player, null, CubeData.read(stack));
	}

	// ---- 기본 공격 --------------------------------------------------------

	public static void twist(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		// 네트워크 지연으로 조금 일찍 도착한 입력은 버리지 않는다
		if (rt.solve != null || rt.cooldown > 2) {
			return;
		}
		if (rt.hitDelay >= 0) {
			land(player, rt);
		}
		ItemStack stack = player.getMainHandStack();
		CubeData d = CubeData.read(stack);
		TuningStats stats = TuningStats.of(d);
		long now = player.getWorld().getTime();
		int carried = MomentumCore.carriedStep(player, Weapon.CUBE);
		if (carried >= 0) {
			// 다른 무기에서 막 넘어왔으면 콤보를 그 자리에서 잇는다
			d.twistCombo = carried;
		} else if (now - rt.lastSwing > TwistConfig.COMBO_RESET_TICKS || now < rt.lastSwing) {
			d.twistCombo = 0;
			rt.rpm = 0;
		}
		int combo = d.twistCombo, ticks = stats.ticks(combo);
		rt.cooldown = ticks;
		rt.lastSwing = now;
		rt.hitDelay = stats.windup(combo);
		rt.hitCombo = combo;
		d.twistCombo = (combo + 1) % 3;
		d.write(stack);
		MomentumCore.attacked(player, Weapon.CUBE, d.twistCombo);
		AnchorField.trigger(player);

		fx(player, Fx.SWING, player.getPos(), combo, ticks, List.of(), false);
		float weight = (d.tensionGear - 1) / 11f;
		SoundEvent swing = combo == 2 ? ModSounds.TWIST_FINISH : weight > 0.5f ? ModSounds.TWIST_HEAVY : ModSounds.TWIST_LIGHT;
		player.getServerWorld().playSound(player, player.getX(), player.getBodyY(0.6), player.getZ(), swing, SoundCategory.PLAYERS, 0.9f, swingPitch(d, combo));
	}

	/** 텐션이 낮을수록 높은 소리. 클라이언트도 같은 식으로 제 소리를 낸다. */
	public static float swingPitch(CubeData d, int combo) {
		return 1.14f - 0.022f * d.tensionGear + (combo == 1 ? 0.07f : 0f) + (d.lubeMode == TwistConfig.LUBE_DRY ? 0.05f : -0.03f);
	}

	private static void land(ServerPlayerEntity player, Runtime rt) {
		rt.hitDelay = -1;
		int combo = rt.hitCombo;
		ItemStack stack = player.getMainHandStack();
		CubeData d = CubeData.read(stack);
		TuningStats stats = TuningStats.of(d);
		List<LivingEntity> targets = Magnetics.sweep(player, stats.range(), combo == 2 ? Math.min(180f, stats.halfArc() * 1.25f) : stats.halfArc(), stats.cornerCut());
		if (combo == 2) {
			for (LivingEntity near : Magnetics.around(player, player.getPos(), stats.range() * TwistConfig.FINISHER_RING, TwistConfig.VERTICAL_REACH + 1, true)) {
				if (!targets.contains(near)) {
					targets.add(near);
				}
			}
		}

		// 196자석 풀앵글: 닿지 않은 가까운 적까지 끌어온다
		Vec3d look = Magnetics.flatLook(player), focus = player.getPos().add(look.multiply(TwistConfig.ALIGN_DISTANCE));
		List<LivingEntity> pulled = Magnetics.sweep(player, stats.pullRange(), Math.min(180f, stats.halfArc() + 15f), stats.cornerCut());
		pulled.removeAll(targets);
		// 가까이 끌려온 적이 바로 반격하지 못하게, 끌린 적과 맞은 적을 모두 자석으로 붙잡는다
		List<LivingEntity> held = new ArrayList<>(targets);
		held.addAll(pulled);
		Magnetics.lockAll(player, held, stats.lockTicks());
		for (LivingEntity target : pulled) {
			Magnetics.pull(target, focus, stats.pull(), 0.05);
		}
		if (!pulled.isEmpty()) {
			fx(player, Fx.PULL, player.getPos().add(look).add(0, 1.1, 0), stats.pull(), 0, Magnetics.centers(pulled), true);
		}
		if (targets.isEmpty()) {
			rt.rpm = 0;
			return;
		}

		Vec3d eye = player.getEyePos(), aim = player.getRotationVec(1f);
		targets.sort(Comparator.comparingDouble(t -> -Magnetics.center(t).subtract(eye).normalize().dotProduct(aim)));
		LivingEntity primary = targets.get(0);
		boolean precise = player.getRotationVec(1f).dotProduct(Magnetics.center(primary).subtract(eye).normalize()) >= Math.cos(Math.toRadians(TwistConfig.PRECISION_ANGLE))
				|| primary.getBoundingBox().expand(0.1).raycast(eye, eye.add(aim.multiply(stats.range() + 1))).isPresent() || primary.getBoundingBox().contains(eye);
		boolean dry = d.lubeMode == TwistConfig.LUBE_DRY;
		float base = stats.damage() * TwistConfig.COMBO_MULTIPLIER[combo] * (dry ? 1f + rt.rpm : 1f);
		int kills = 0;
		for (LivingEntity target : targets) {
			boolean main = target == primary;
			Vec3d push;
			if (combo == 2) {
				push = Magnetics.away(player.getPos(), target, look).multiply(0.55).add(0, 0.38, 0);
			} else if (main) {
				// 타깃 정렬: 조준선 앞 2.1블록 자리에 끌어다 세운다
				Vec3d to = focus.subtract(target.getPos());
				push = new Vec3d(to.x, 0, to.z).multiply(Math.min(0.5, stats.pull())).add(0, 0.06, 0);
			} else {
				Vec3d to = primary.getPos().subtract(target.getPos());
				push = new Vec3d(to.x, 0, to.z).multiply(stats.pull() * 0.35).add(0, 0.06, 0);
			}
			boolean alive = target.isAlive();
			Magnetics.strike(player, target, base * (main && precise ? stats.precision() : 1f), stats.pierce(), push, stats.hitstop());
			if (alive && !target.isAlive()) {
				kills++;
			}
			if (!dry) {
				restrain(player, target);
			}
		}
		fx(player, Fx.HIT, player.getPos(), stats.hitstop(), combo, Magnetics.centers(targets), true);
		sound(player, ModSounds.SNAP_HIT, 0.9f, 1.12f - 0.02f * d.tensionGear + (combo == 2 ? -0.1f : 0f));

		player.heal(stats.ticks(combo) * TwistConfig.HEAL_PER_TICK * Math.min(TwistConfig.HEAL_MAX_SCALE, 1f + TwistConfig.HEAL_EXTRA * (targets.size() - 1)));

		if (d.edgeRepulsion) {
			pulse(player, primary, targets);
		} else {
			bind(player, targets);
		}
		if (dry) {
			rt.rpm = Math.min(TwistConfig.DRY_RPM_MAX, rt.rpm + TwistConfig.DRY_RPM_STEP);
		} else {
			chain(player, primary, targets, base);
		}
		addCharge(player, Math.min(TwistConfig.CHARGE_CAP, TwistConfig.CHARGE_PER_HIT + TwistConfig.CHARGE_PER_EXTRA * (targets.size() - 1)) + kills * TwistConfig.CHARGE_PER_KILL);
	}

	/** 엣지 반발: 주 대상을 중심으로 나머지를 밖으로 튕긴다. */
	private static void pulse(ServerPlayerEntity player, LivingEntity primary, List<LivingEntity> hit) {
		MomentumCore.pulsed(player);
		Vec3d at = primary.getPos();
		for (LivingEntity target : Magnetics.around(player, at, TwistConfig.PULSE_RADIUS, 2, false)) {
			if (target == primary) {
				continue;
			}
			Vec3d push = Magnetics.away(at, target, Magnetics.flatLook(player)).multiply(TwistConfig.PULSE_KNOCKBACK).add(0, 0.24, 0);
			if (hit.contains(target)) {
				Magnetics.strike(player, target, 0.5f, 0, push, 0);
			} else {
				Magnetics.strike(player, target, TwistConfig.PULSE_DAMAGE, 0, push, 0);
			}
		}
		fx(player, Fx.PULSE, at.add(0, primary.getHeight() * 0.5, 0), TwistConfig.PULSE_RADIUS, 0, List.of(), true);
		sound(player, ModSounds.PULSE, 0.7f, 1f);
	}

	/** 군집 결속: 맞은 적들이 서로 달라붙어 흩어지지 못한다. */
	private static void bind(ServerPlayerEntity player, List<LivingEntity> hit) {
		if (hit.size() < 2) {
			return;
		}
		for (LivingEntity target : hit) {
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, TwistConfig.BIND_TICKS, 3, false, false, false), player);
		}
		fx(player, Fx.BIND, player.getPos(), 0, 0, Magnetics.centers(hit), true);
	}

	/** 실크 구속: 1.5초 동안 붙잡고, 풀리지 않는 보스에게는 느려짐이 남는다. */
	private static void restrain(ServerPlayerEntity player, LivingEntity target) {
		Magnetics.lock(player, target, TwistConfig.SILK_SLOW_TICKS);
		target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, TwistConfig.SILK_SLOW_TICKS, 3, false, false, true), player);
	}

	/** 실크 루브: 맞은 적에서 가까운 적으로 잔상이 이어진다. */
	private static void chain(ServerPlayerEntity player, LivingEntity from, List<LivingEntity> hit, float damage) {
		List<Vec3d> path = new ArrayList<>(List.of(Magnetics.center(from)));
		List<LivingEntity> done = new ArrayList<>(hit);
		LivingEntity last = from;
		for (int i = 0; i < TwistConfig.SILK_CHAIN; i++) {
			Vec3d at = last.getPos();
			LivingEntity next = Magnetics.around(player, at, TwistConfig.SILK_CHAIN_RANGE, 3, false).stream().filter(t -> !done.contains(t))
					.min(Comparator.comparingDouble(t -> t.squaredDistanceTo(at))).orElse(null);
			if (next == null) {
				break;
			}
			Magnetics.strike(player, next, damage * TwistConfig.SILK_CHAIN_DAMAGE, 0, null, 0);
			restrain(player, next);
			done.add(next);
			path.add(Magnetics.center(next));
			last = next;
		}
		if (path.size() > 1) {
			fx(player, Fx.CHAIN, player.getPos(), 0, 0, path, true);
			sound(player, ModSounds.CHAIN, 0.7f, 1f);
		}
	}

	private static void addCharge(ServerPlayerEntity player, int amount) {
		ItemStack stack = player.getMainHandStack();
		CubeData d = CubeData.read(stack);
		boolean full = d.cfopCharge >= 100;
		d.cfopCharge = Math.min(100, d.cfopCharge + amount);
		d.write(stack);
		if (!full && d.cfopCharge >= 100) {
			fx(player, Fx.CHARGED, player.getPos(), 0, 0, List.of(), true);
			sound(player, ModSounds.CHARGED, 0.8f, 1f);
		}
	}

	// ---- 룩어헤드 --------------------------------------------------------

	/** 우클릭을 누르고 있는 동안 매 틱 불린다. */
	public static void inspect(ServerPlayerEntity player, ItemStack stack, int heldTicks) {
		Runtime rt = runtime(player);
		if (heldTicks < TwistConfig.LOOK_AHEAD_HOLD || rt.solve != null) {
			return;
		}
		boolean fresh = rt.lookAhead <= 0;
		rt.lookAhead = TwistConfig.LOOK_AHEAD_GRACE;
		if (fresh) {
			CubeData d = CubeData.read(stack);
			d.lookAheadBonus = true;
			d.write(stack);
			fx(player, Fx.LOOK_AHEAD, player.getPos(), 0, 0, List.of(), true);
			sound(player, ModSounds.LOOK_AHEAD, 0.8f, 1f);
		}
	}

	// ---- 궁극기 ----------------------------------------------------------

	public static void startCfop(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		ItemStack stack = player.getMainHandStack();
		CubeData d = CubeData.read(stack);
		if (rt.solve != null || d.cfopCharge < 100) {
			return;
		}
		player.stopUsingItem();
		rt.hitDelay = -1;
		rt.solve = new CfopSolve(player, d.tensionGear, d.lookAheadBonus || rt.lookAhead > 0);
		rt.lookAhead = 0;
		MomentumCore.attacked(player, Weapon.CUBE, 0);
		AnchorField.trigger(player);
		d.lookAheadBonus = rt.solve.lookAhead;
		d.cfopStage = 1;
		d.cfopTicks = 0;
		d.twistCombo = 0;
		d.write(stack);
	}

	private static void tickSolve(ServerPlayerEntity player, Runtime rt) {
		ItemStack stack = player.getMainHandStack();
		boolean done = rt.solve.step(player);
		CubeData d = CubeData.read(stack);
		if (done) {
			rt.solve = null;
			rt.cooldown = 6;
			d.cfopStage = 0;
			d.cfopTicks = 0;
			d.cfopCharge = 0;
			d.lookAheadBonus = false;
		} else {
			if (rt.solve.stage() != d.cfopStage || rt.solve.tick == 1) {
				// 단계가 넘어갈 때마다 음높이가 한 칸씩 오른다
				SoundGate.play(player.getServerWorld(), player.getEyePos(), ModSounds.CFOP_SOLVE, SoundCategory.PLAYERS, 0.8f, 0.92f + 0.13f * (rt.solve.stage() - 1));
			}
			d.cfopStage = rt.solve.stage();
			d.cfopTicks = rt.solve.tick;
		}
		d.write(stack);
	}

	// ---- 틱 --------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			Runtime rt = RUNTIMES.get(player.getUuid());
			if (rt == null) {
				if (!MagDriveCubeItem.isHeld(player)) {
					continue;
				}
				rt = runtime(player);
			}
			tickPlayer(player, rt);
		}
		Magnetics.tickFrozen();
	}

	private static void tickPlayer(ServerPlayerEntity player, Runtime rt) {
		rt.cooldown = Math.max(0, rt.cooldown - 1);
		if (!usable(player)) {
			if (rt.solve != null) {
				// 도중에 큐브를 내려놓으면 풀이가 끊긴다. 충전은 남는다
				fx(player, Fx.CFOP_CANCEL, player.getPos(), 0, 0, List.of(), true);
				rt.solve = null;
			}
			rt.hitDelay = -1;
			rt.lookAhead = 0;
			rt.lastSync = "";
			return;
		}
		if (rt.lookAhead > 0 && --rt.lookAhead == 0 && rt.solve == null) {
			CubeData d = CubeData.read(player.getMainHandStack());
			d.lookAheadBonus = false;
			d.write(player.getMainHandStack());
		}
		if (rt.hitDelay > 0 && --rt.hitDelay == 0) {
			land(player, rt);
		}
		if (rt.solve != null) {
			tickSolve(player, rt);
		}
		CubeData d = CubeData.read(player.getMainHandStack());
		String key = d.tensionGear + "|" + d.travelGear + "|" + d.cornerRod + "|" + d.edgeRepulsion + "|" + d.lubeMode + "|" + d.twistCombo + "|" + d.cfopCharge + "|" + d.cfopStage + "|" + d.lookAheadBonus;
		if (!key.equals(rt.lastSync)) {
			rt.lastSync = key;
			ModPackets.sendSync(player, null, d);
		}
	}

	// ---- 전송 ------------------------------------------------------------

	static void fx(ServerPlayerEntity player, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, pos, a, b, points, toSelf);
	}

	static void sound(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
		player.getServerWorld().playSound(null, player.getX(), player.getY() + 1, player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
	}
}
