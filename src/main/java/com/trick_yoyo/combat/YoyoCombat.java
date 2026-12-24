package com.trick_yoyo.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.flipping_balisong.BalisongConfig;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.combat.ChipRicochetHandler;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.entity.TrickYoyoEntity;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.network.ModPackets;
import com.trick_yoyo.network.ModPackets.Fx;
import com.trick_yoyo.registry.ModSounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Arm;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 서버 쪽 진행. 요요는 한 사람에 하나이고, 지금 하는 동작 하나가 줄 끝의 자리를 정한다. */
public final class YoyoCombat {
	public static final RegistryKey<DamageType> YOYO_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, TrickYoyoMod.id("yoyo"));
	/** 동작 번호. 0~3 은 YoyoPath 의 길과 같다. */
	public static final int NONE = -1, PASS = YoyoPath.PASS, SWEEP = YoyoPath.SWEEP, BREAK = YoyoPath.BREAK, LOOP = YoyoPath.LOOP, SLEEP = 4, BIND = 5, RELAY = 6, STAR = 7;
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

	private YoyoCombat() {
	}

	private static final class Runtime {
		/** 바인드로 끌어온 적과 그 시각. */
		final Map<LivingEntity, Long> pulled = new HashMap<>();
		int move = NONE, cooldown, finish, bearing, loopRest;
		/** 동작을 시작한 뒤의 틱. 반응형 베어링에서는 조금 빨리 흐른다. */
		float clock, speed = 1f;
		long lastSwing = -1000;
		float rpm;
		TrickYoyoEntity entity;
		Vec3d pos = Vec3d.ZERO, from = Vec3d.ZERO, center = Vec3d.ZERO;
		float yaw;
		/** 이번 구간(나가는 길, 돌아오는 길)에서 이미 맞은 적. */
		final Set<LivingEntity> hit = new HashSet<>();
		int leg;
		boolean slammed, released;
		int sleepTicks, linger, absorbed, curtain;
		List<Vec3d> relay = List.of();
		List<LivingEntity> relayTargets = List.of();
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(YoyoCombat::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			Runtime rt = RUNTIMES.remove(handler.player.getUuid());
			if (rt != null && rt.entity != null) {
				rt.entity.discard();
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNTIMES.clear());
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		return RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && TrickYoyoItem.isHeld(player);
	}

	public static boolean owns(ServerPlayerEntity player, TrickYoyoEntity entity) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt != null && rt.entity == entity;
	}

	/** 지금 하는 동작 (테스트용으로도 쓴다). */
	public static int move(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt == null ? NONE : rt.move;
	}

	public static Vec3d position(ServerPlayerEntity player) {
		return runtime(player).pos;
	}

	private static int side(ServerPlayerEntity player) {
		return player.getMainArm() == Arm.LEFT ? -1 : 1;
	}

	private static Vec3d hand(ServerPlayerEntity player) {
		return YoyoPath.hand(player.getEyePos(), player.getYaw(), player.getPitch(), side(player));
	}

	// ---- 입력 --------------------------------------------------------------

	public static void attack(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		if (rt.move == SLEEP) {
			// 쏟아붓던 요요를 좌클릭으로도 되받을 수 있다
			bind(player, rt);
			return;
		}
		if (rt.cooldown > 2 || rt.move == STAR || rt.move == LOOP || rt.move == RELAY) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		YoyoData d = YoyoData.read(stack);
		long now = player.getWorld().getTime();
		int carried = MomentumCore.carriedStep(player, Weapon.YOYO), combo = d.combo;
		if (carried >= 0) {
			combo = carried;
		} else if (now - rt.lastSwing > YoyoConfig.COMBO_RESET_TICKS || now < rt.lastSwing) {
			combo = 0;
		}
		start(player, rt, combo, player.getPos());
		rt.cooldown = YoyoConfig.interval(combo, d.bearing);
		rt.lastSwing = now;
		int next = (combo + 1) % 3;
		d = YoyoData.read(stack);
		d.combo = next;
		d.write(stack);
		MomentumCore.attacked(player, Weapon.YOYO, next);
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), ModSounds.YOYO_THROW, SoundCategory.PLAYERS, 0.8f, throwPitch(combo));
	}

	public static float throwPitch(int combo) {
		return combo == 0 ? 1.08f : combo == 1 ? 1f : 0.88f;
	}

	/** 우클릭을 누르면 재우고, 떼면 되받는다. */
	public static void sleep(ServerPlayerEntity player, boolean hold) {
		Runtime rt = runtime(player);
		if (!hold) {
			if (rt.move == SLEEP) {
				rt.released = true;
			}
			return;
		}
		if (!usable(player) || rt.cooldown > 3 || rt.move == SLEEP || rt.move == STAR || rt.move == LOOP || rt.move == RELAY) {
			return;
		}
		start(player, rt, SLEEP, player.getPos());
		rt.cooldown = 6;
		MomentumCore.attacked(player, Weapon.YOYO, 1);
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), ModSounds.YOYO_THROW, SoundCategory.PLAYERS, 0.8f, 0.94f);
	}

	public static void loop(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.cooldown > 3 || rt.loopRest > 0 || rt.move == LOOP || rt.move == STAR || rt.move == RELAY) {
			return;
		}
		start(player, rt, LOOP, player.getPos());
		rt.cooldown = YoyoConfig.LOOP_WINDUP + YoyoConfig.LOOP_TICKS;
		rt.loopRest = rt.cooldown + YoyoConfig.LOOP_REST;
		MomentumCore.attacked(player, Weapon.YOYO, 1);
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), ModSounds.YOYO_LOOPING, SoundCategory.PLAYERS, 0.9f, 1f);
	}

	/** 모멘텀 100을 모두 써서 바닥에 거대한 줄별을 그리고 조여 터뜨린다. */
	public static void star(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.move == STAR || rt.move == LOOP || rt.move == RELAY || MomentumCore.momentum(player) < 100f) {
			return;
		}
		MomentumCore.spend(player);
		player.stopUsingItem();
		Vec3d flat = Magnetics.flatLook(player), center = player.getPos().add(flat.multiply(Math.min(YoyoConfig.STAR_DISTANCE, YoyoPath.blocked(player, flat, YoyoConfig.STAR_DISTANCE, 1f))));
		double ground = YoyoPath.ground(player, center.add(0, 0.1, 0));
		start(player, rt, STAR, new Vec3d(center.x, (Double.isNaN(ground) ? center.y : ground) + 0.18, center.z));
		rt.cooldown = YoyoConfig.STAR_TOTAL;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, YoyoConfig.STAR_TOTAL, 1, false, false, true));
		sound(player, player.getEyePos(), ModSounds.YOYO_THROW, 1f, 0.8f);
		for (LivingEntity target : Magnetics.around(player, rt.center, YoyoConfig.STAR_RADIUS + 1.5f, 5, true)) {
			Magnetics.lock(player, target, YoyoConfig.STAR_TOTAL);
		}
	}

	public static void tune(ServerPlayerEntity player, int bearing, int finish) {
		if (!TrickYoyoItem.isHeld(player)) {
			return;
		}
		YoyoData d = YoyoData.read(player.getMainHandStack());
		d.bearing = bearing == YoyoConfig.RESPONSIVE ? YoyoConfig.RESPONSIVE : YoyoConfig.UNRESPONSIVE;
		d.finish = MathHelper.clamp(finish, 0, YoyoConfig.FINISHES - 1);
		d.write(player.getMainHandStack());
	}

	// ---- 시작과 끝 -----------------------------------------------------------

	private static void start(ServerPlayerEntity player, Runtime rt, int move, Vec3d center) {
		YoyoData d = YoyoData.read(player.getMainHandStack());
		remove(rt);
		rt.move = move;
		rt.clock = 0;
		rt.finish = d.finish;
		rt.bearing = d.bearing;
		rt.speed = move <= BREAK ? TrickYoyoItem.speed(d.bearing) : 1f;
		rt.center = center;
		rt.yaw = player.getYaw();
		rt.leg = 0;
		rt.slammed = rt.released = false;
		rt.sleepTicks = rt.linger = rt.absorbed = rt.curtain = 0;
		rt.hit.clear();
		rt.pos = hand(player);
		fx(player, rt, Fx.START, center, move, move == STAR ? rt.yaw : rt.speed, List.of(), move == STAR);
	}

	private static void release(ServerPlayerEntity player, Runtime rt) {
		if (rt.entity != null) {
			return;
		}
		rt.entity = new TrickYoyoEntity(player.getWorld(), player, rt.pos, rt.finish);
		player.getWorld().spawnEntity(rt.entity);
		rt.rpm = Math.min(YoyoConfig.MAX_RPM, Math.max(rt.rpm + YoyoConfig.THROW_RPM, rt.move == SLEEP || rt.move == STAR ? 5200f : 0f));
	}

	private static void remove(Runtime rt) {
		if (rt.entity != null) {
			rt.entity.discard();
			rt.entity = null;
		}
	}

	private static void finish(ServerPlayerEntity player, Runtime rt) {
		remove(rt);
		rt.move = NONE;
		rt.hit.clear();
		fx(player, rt, Fx.CATCH, player.getEyePos(), 0, 0, List.of(), true);
		if (TrickYoyoItem.isHeld(player)) {
			sound(player, player.getEyePos(), ModSounds.YOYO_CATCH, 0.6f, 1f);
		}
	}

	/** 줄을 감는다. 삼킨 카드가 있거나 비반응형이면 감기는 순간 그 자리에서 터진다. */
	private static void bind(ServerPlayerEntity player, Runtime rt) {
		if (rt.entity == null) {
			rt.released = true;
			return;
		}
		Vec3d at = rt.pos;
		float radius = rt.absorbed > 0 ? YoyoConfig.TRAP_RADIUS + YoyoConfig.TRAP_RADIUS_EACH * rt.absorbed : rt.bearing == YoyoConfig.UNRESPONSIVE && rt.sleepTicks > 10 ? YoyoConfig.BIND_RADIUS : 0f;
		if (radius > 0f) {
			float damage = rt.absorbed > 0 ? YoyoConfig.TRAP_BURST + YoyoConfig.TRAP_BURST_EACH * rt.absorbed : YoyoConfig.BIND_BURST;
			List<LivingEntity> targets = Magnetics.around(player, at, radius, 2.5, false);
			for (LivingEntity target : targets) {
				hurt(player, rt, target, damage, Magnetics.away(at, target, Magnetics.flatLook(player)).multiply(-0.18).add(0, 0.30, 0), 2);
				rt.pulled.put(target, player.getWorld().getTime());
			}
			if (rt.absorbed > 0) {
				MomentumCore.crossover(player, Crossover.CARD_YOYO, at.add(0, 0.4, 0));
			}
			sound(player, at, ModSounds.YOYO_BURST, rt.absorbed > 0 ? 1.1f : 0.8f, rt.absorbed > 0 ? 0.9f : 1.1f);
		}
		fx(player, rt, Fx.BIND, at, radius, rt.absorbed, List.of(), true);
		sound(player, hand(player), ModSounds.YOYO_BIND_SNAP, 0.9f, rt.bearing == YoyoConfig.RESPONSIVE ? 1.12f : 1f);
		rt.move = BIND;
		rt.clock = 0;
		rt.speed = rt.bearing == YoyoConfig.RESPONSIVE ? 1.25f : 1f;
		rt.from = at;
		rt.absorbed = rt.curtain = rt.linger = 0;
		rt.hit.clear();
		rt.cooldown = Math.max(rt.cooldown, Math.round((YoyoConfig.BIND_TICKS - 1) / rt.speed));
	}

	// ---- 틱 ----------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			boolean held = TrickYoyoItem.isHeld(player);
			Runtime rt = held ? runtime(player) : RUNTIMES.get(player.getUuid());
			if (rt == null) {
				continue;
			}
			rt.cooldown = Math.max(0, rt.cooldown - 1);
			rt.loopRest = Math.max(0, rt.loopRest - 1);
			if (!player.isAlive() || player.isSpectator() || rt.entity != null && rt.entity.getWorld() != player.getWorld()) {
				remove(rt);
				rt.move = NONE;
				rt.rpm = 0;
				continue;
			}
			step(player, rt, held);
			if (held) {
				store(player, rt);
			}
		}
	}

	private static void store(ServerPlayerEntity player, Runtime rt) {
		rt.rpm = Math.max(0f, rt.rpm - (rt.move == NONE ? YoyoConfig.HELD_DECAY : YoyoConfig.SLEEP_DECAY[rt.bearing]));
		ItemStack stack = player.getMainHandStack();
		YoyoData d = YoyoData.read(stack);
		boolean sleeping = rt.move == SLEEP;
		UUID id = rt.entity == null ? null : rt.entity.getUuid();
		// 바늘이 뚝뚝 끊기지 않을 만큼만 자주 적는다
		if (d.sleeping != sleeping || !java.util.Objects.equals(d.entity, id) || Math.abs(d.rpm - rt.rpm) > 400f || rt.rpm == 0f && d.rpm > 0f) {
			d.sleeping = sleeping;
			d.entity = id;
			d.rpm = rt.rpm;
			d.write(stack);
		}
	}

	private static void step(ServerPlayerEntity player, Runtime rt, boolean held) {
		if (rt.move == NONE) {
			return;
		}
		rt.clock += rt.speed;
		Vec3d before = rt.pos;
		switch (rt.move) {
			case PASS, SWEEP, BREAK, LOOP -> flight(player, rt, before);
			case SLEEP -> sleeping(player, rt, held, before);
			case BIND -> binding(player, rt, before);
			case RELAY -> relaying(player, rt, before);
			default -> starring(player, rt, held, before);
		}
		if (rt.entity != null) {
			rt.entity.setPosition(rt.pos);
		}
		if (rt.move != NONE && rt.move != BIND && rt.move != RELAY && rt.move != STAR && rt.entity != null) {
			touchChips(player, rt, before);
		}
	}

	private static void flight(ServerPlayerEntity player, Runtime rt, Vec3d before) {
		boolean loop = rt.move == LOOP;
		int windup = loop ? YoyoConfig.LOOP_WINDUP : YoyoConfig.WINDUP[rt.move], length = loop ? YoyoConfig.LOOP_TICKS : YoyoConfig.FLIGHT[rt.move];
		if (rt.clock < windup) {
			rt.pos = hand(player);
			return;
		}
		if (rt.entity == null && !loop) {
			brush(player, rt);
		}
		release(player, rt);
		float t = Math.min(1f, (rt.clock - windup) / length);
		rt.pos = YoyoPath.at(rt.move, t, player.getEyePos(), player.getYaw(), player.getPitch(), side(player), YoyoPath.reach(player, rt.move, 1f));
		if (loop) {
			looping(player, rt, before, t);
		} else {
			// 나가는 길과 돌아오는 길에서 한 번씩 맞는다
			int leg = t < (rt.move == PASS ? 0.58f : rt.move == BREAK ? YoyoConfig.SLAM_AT : 2f) ? 0 : 1;
			if (leg != rt.leg) {
				rt.leg = leg;
				rt.hit.clear();
			}
			// 전방 던지기는 맨 앞의 몸에서 멈추지만, 충격은 바로 뒤의 적까지 꿰뚫는다
			strikeAlong(player, rt, before, rt.move == PASS && leg == 0 ? rt.pos.add(player.getRotationVec(1f).multiply(YoyoConfig.PASS_PIERCE)) : rt.pos, leg);
			if (rt.move == BREAK && !rt.slammed && t >= YoyoConfig.SLAM_AT) {
				rt.slammed = true;
				slam(player, rt);
			}
		}
		if (t >= 1f) {
			finish(player, rt);
		}
	}

	private static void strikeAlong(ServerPlayerEntity player, Runtime rt, Vec3d a, Vec3d b, int leg) {
		List<LivingEntity> targets = along(player, a, b, YoyoConfig.HIT_RADIUS);
		targets.removeIf(target -> !rt.hit.add(target));
		if (targets.isEmpty()) {
			return;
		}
		Vec3d flat = Magnetics.flatLook(player);
		for (LivingEntity target : targets) {
			Vec3d away = Magnetics.away(player.getPos(), target, flat);
			// 멀리 있는 적만 끌어온다. 이미 가까운 적을 코앞에 쌓지 않는다
			double tug = MathHelper.clamp((Magnetics.flatDistance(player.getPos(), target) - 3.0) / 2.0, 0, 1);
			// 나갈 때는 살짝 밀고, 돌아올 때는 줄에 걸려 끌려온다
			Vec3d push = rt.move == PASS ? away.multiply(leg == 0 ? 0.12 : -0.34 * tug).add(0, 0.08, 0) : rt.move == SWEEP ? away.multiply(-0.20 * tug).add(0, 0.10, 0) : away.multiply(leg == 0 ? 0 : -0.36 * tug).add(0, 0.12, 0);
			hurt(player, rt, target, YoyoConfig.DAMAGE[rt.move] * (leg == 0 ? 1f : 0.7f), push, leg == 0 ? 1 : 0);
		}
		fx(player, rt, Fx.HIT, b, rt.move, 0, Magnetics.centers(targets), true);
		sound(player, Magnetics.center(targets.get(0)), ModSounds.YOYO_HIT, 0.9f, 1.06f - 0.08f * rt.move + 0.06f * leg);
		player.heal(DeckConfig.HEAL_HIT * Math.min(2f, 1f + 0.25f * (targets.size() - 1)));
	}

	private static void brush(ServerPlayerEntity player, Runtime rt) {
		for (LivingEntity target : Magnetics.sweep(player, YoyoConfig.BRUSH_RANGE, YoyoConfig.BRUSH_ARC, 0f)) {
			hurt(player, rt, target, YoyoConfig.BRUSH_DAMAGE, Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(0.34).add(0, 0.10, 0), 0);
		}
	}

	private static void slam(ServerPlayerEntity player, Runtime rt) {
		for (LivingEntity target : Magnetics.around(player, rt.pos, YoyoConfig.SLAM_RADIUS, 2.5, false)) {
			hurt(player, rt, target, YoyoConfig.SLAM_DAMAGE, Magnetics.away(rt.pos, target, Magnetics.flatLook(player)).multiply(0.10).add(0, 0.42, 0), 2);
			rt.hit.add(target);
		}
		fx(player, rt, Fx.SLAM, rt.pos, YoyoConfig.SLAM_RADIUS, 0, List.of(), true);
		sound(player, rt.pos, ModSounds.YOYO_SLAM, 1f, 1f);
	}

	private static void looping(ServerPlayerEntity player, Runtime rt, Vec3d before, float t) {
		List<LivingEntity> near = Magnetics.around(player, player.getPos(), YoyoConfig.LOOP_RADIUS + 1.2f, 2.6, true);
		for (LivingEntity target : near) {
			Magnetics.lock(player, target, 16);
			// 고리 안쪽으로 모으되 몸에 붙이지는 않는다
			if (Magnetics.flatDistance(player.getPos(), target) > 3.3) {
				Magnetics.pull(target, player.getPos().add(Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(3.2)), 0.42, 0.02);
			}
		}
		if (t > 0.10f && t < 0.90f && (int) rt.clock % YoyoConfig.LOOP_HIT_TICKS == 0 && !near.isEmpty()) {
			for (LivingEntity target : near) {
				hurt(player, rt, target, YoyoConfig.LOOP_DAMAGE, null, 0);
			}
			MomentumCore.gain(player, YoyoConfig.LOOP_MOMENTUM * Math.min(4, near.size()));
			rt.rpm = Math.min(YoyoConfig.MAX_RPM, rt.rpm + YoyoConfig.LOOP_RPM * near.size());
			fx(player, rt, Fx.HIT, rt.pos, LOOP, 0, Magnetics.centers(near), true);
			sound(player, rt.pos, ModSounds.YOYO_HIT, 0.7f, 1.18f);
			player.heal(DeckConfig.HEAL_HIT);
		}
	}

	private static void sleeping(ServerPlayerEntity player, Runtime rt, boolean held, Vec3d before) {
		if (rt.clock < 3) {
			rt.pos = hand(player);
			return;
		}
		release(player, rt);
		rt.sleepTicks++;
		if (rt.linger > 0 || !held) {
			// 요요를 돌려 둔 채 다른 무기로 바꿨다. 그 자리에서 조금 더 돈다
			if (rt.linger == 0) {
				rt.linger = YoyoConfig.LINGER_TICKS;
			}
			if (held || --rt.linger <= 0 || player.getEyePos().distanceTo(rt.pos) > 14) {
				bind(player, rt);
				return;
			}
		} else {
			rt.pos = YoyoPath.steer(player, rt.pos);
		}
		if (rt.released && held && rt.clock > 6 || rt.rpm <= 200f || rt.sleepTicks > YoyoConfig.SLEEP_MAX_TICKS) {
			bind(player, rt);
			return;
		}
		boolean ground = !Double.isNaN(YoyoPath.ground(player, rt.pos)) && rt.pos.y - YoyoPath.ground(player, rt.pos) < YoyoConfig.RADIUS + 0.12;
		if (ground && held) {
			List<Vec3d> cards = FlourishHandler.takeTraps(player, rt.pos, YoyoConfig.TRAP_REACH);
			if (!cards.isEmpty()) {
				rt.absorbed = Math.min(10, rt.absorbed + cards.size());
				fx(player, rt, Fx.ABSORB, rt.pos, rt.absorbed, 0, cards, true);
				sound(player, rt.pos, ModSounds.YOYO_STRING, 0.8f, 0.9f + 0.06f * rt.absorbed);
			}
		}
		if (rt.curtain > 0) {
			curtain(player, rt);
		}
		if (rt.sleepTicks % YoyoConfig.SLEEP_HIT_TICKS == 0) {
			float scale = rt.bearing == YoyoConfig.UNRESPONSIVE ? YoyoConfig.UNRESPONSIVE_SLEEP : 1f;
			List<LivingEntity> targets = Magnetics.around(player, rt.pos.add(0, -0.4, 0), YoyoConfig.SLEEP_RADIUS * (scale > 1 ? 1.15f : 1f), 1.8, false);
			if (!targets.isEmpty()) {
				for (LivingEntity target : targets) {
					hurt(player, rt, target, (ground ? YoyoConfig.WALK_DAMAGE : YoyoConfig.SLEEP_DAMAGE) * scale, null, 0);
					if (ground) {
						target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, YoyoConfig.SLOW_TICKS, 1, false, false, true), player);
					}
				}
				rt.rpm = Math.min(YoyoConfig.MAX_RPM, rt.rpm + YoyoConfig.HIT_RPM * 0.5f);
				fx(player, rt, Fx.HIT, rt.pos, SLEEP, ground ? 1 : 0, Magnetics.centers(targets), true);
				sound(player, rt.pos, ModSounds.YOYO_HIT, 0.5f, 1.25f);
				player.heal(DeckConfig.HEAL_CARD);
			}
			if (ground && before.squaredDistanceTo(rt.pos) > 0.003) {
				sound(player, rt.pos, ModSounds.YOYO_GRIND, 0.5f, 1f);
			}
		}
	}

	/** 바인드에 걸려 끌려온 지 얼마 안 된 적인가. 발리송의 아이스픽이 쓴다. */
	public static boolean pulled(ServerPlayerEntity player, LivingEntity target) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		Long at = rt == null ? null : rt.pulled.get(target);
		return at != null && player.getWorld().getTime() - at <= BalisongConfig.PULLED_TICKS;
	}

	private static void binding(ServerPlayerEntity player, Runtime rt, Vec3d before) {
		float t = rt.clock / YoyoConfig.BIND_TICKS;
		Vec3d hand = hand(player);
		rt.pos = YoyoPath.back(rt.from, hand, t);
		List<LivingEntity> targets = along(player, before, rt.pos, YoyoConfig.HIT_RADIUS);
		targets.removeIf(target -> !rt.hit.add(target));
		for (LivingEntity target : targets) {
			// 작은 몹은 줄에 감겨 조금 끌려온다
			boolean small = target.getWidth() < 1.1f && target.getMaxHealth() <= 60f;
			Vec3d pull = Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(-YoyoConfig.BIND_PULL * MathHelper.clamp((Magnetics.flatDistance(player.getPos(), target) - 2.6) / 2.0, 0, 1)).add(0, 0.12, 0);
			hurt(player, rt, target, YoyoConfig.BIND_DAMAGE, small ? pull : null, 0);
			rt.pulled.put(target, player.getWorld().getTime());
		}
		if (!targets.isEmpty()) {
			fx(player, rt, Fx.HIT, rt.pos, BIND, 0, Magnetics.centers(targets), true);
			sound(player, rt.pos, ModSounds.YOYO_HIT, 0.7f, 1.12f);
		}
		if (t >= 1f) {
			rt.pulled.keySet().removeIf(target -> target.isRemoved() || !target.isAlive());
			finish(player, rt);
		}
	}

	// ---- 연계 ----------------------------------------------------------------

	/** YOYO → CHIP: 떠 있는 칩에 닿으면 칩은 갈라져 튀고, 요요는 칩을 축으로 꺾여 적들을 차례로 들른다. */
	private static void touchChips(ServerPlayerEntity player, Runtime rt, Vec3d before) {
		for (TrickChipEntity chip : ChipCombat.airborne(player)) {
			Vec3d at = chip.getPos().add(0, 0.15, 0);
			if (distance(at, before, rt.pos) > YoyoConfig.CHIP_TOUCH) {
				continue;
			}
			List<LivingEntity> foes = Magnetics.around(player, at.add(0, -2, 0), (float) YoyoConfig.RELAY_RANGE, 8, false);
			foes.removeIf(foe -> !clear(player, at, Magnetics.center(foe)));
			List<LivingEntity> order = new ArrayList<>();
			Vec3d last = at;
			while (!foes.isEmpty() && order.size() < YoyoConfig.RELAY_TARGETS) {
				Vec3d from = last;
				LivingEntity next = foes.stream().min(Comparator.comparingDouble(foe -> foe.squaredDistanceTo(from))).get();
				foes.remove(next);
				order.add(next);
				last = next.getPos();
			}
			MomentumCore.crossover(player, Crossover.YOYO_CHIP, at);
			rt.pos = at;
			ChipRicochetHandler.strike(player, chip, ChipRicochetHandler.SWEET);
			if (order.isEmpty()) {
				bind(player, rt);
				return;
			}
			rt.move = RELAY;
			rt.clock = 0;
			rt.speed = 1f;
			rt.center = at;
			rt.relayTargets = order;
			rt.relay = Magnetics.centers(order);
			rt.leg = 0;
			rt.cooldown = Math.max(rt.cooldown, YoyoConfig.RELAY_LEG * order.size() + 4);
			fx(player, rt, Fx.RELAY, at, order.size(), 0, rt.relay, true);
			return;
		}
	}

	private static void relaying(ServerPlayerEntity player, Runtime rt, Vec3d before) {
		int leg = (int) (rt.clock / YoyoConfig.RELAY_LEG);
		while (rt.leg < leg && rt.leg < rt.relay.size()) {
			LivingEntity target = rt.relayTargets.get(rt.leg);
			rt.pos = rt.relay.get(rt.leg);
			if (target.isAlive() && target.getPos().distanceTo(rt.pos) < 4) {
				hurt(player, rt, target, YoyoConfig.RELAY_DAMAGE, new Vec3d(0, 0.18, 0), 2);
				fx(player, rt, Fx.HIT, rt.pos, RELAY, rt.leg, List.of(Magnetics.center(target)), true);
				sound(player, rt.pos, ModSounds.YOYO_HIT, 0.9f, 0.95f + 0.09f * rt.leg);
			}
			rt.leg++;
		}
		if (rt.leg >= rt.relay.size()) {
			rt.sleepTicks = 0;
			bind(player, rt);
			return;
		}
		Vec3d from = rt.leg == 0 ? rt.center : rt.relay.get(rt.leg - 1);
		rt.pos = from.lerp(rt.relay.get(rt.leg), rt.clock / YoyoConfig.RELAY_LEG - rt.leg);
	}

	/** YOYO → CARD: 자고 있는 요요 곁을 지나는 카드는 회전에 휘말려 둘레를 도는 커튼이 된다. @return 카드를 붙잡았으면 true */
	public static boolean catchCard(ServerPlayerEntity player, Vec3d from, Vec3d to) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		if (rt == null || rt.move != SLEEP || rt.entity == null || distance(rt.pos, from, to) > 1.4) {
			return false;
		}
		if (rt.curtain <= YoyoConfig.CURTAIN_TICKS - 10) {
			MomentumCore.crossover(player, Crossover.YOYO_CARD, rt.pos);
			rt.curtain = YoyoConfig.CURTAIN_TICKS;
			rt.linger = Math.max(rt.linger, YoyoConfig.CURTAIN_TICKS + 4);
			rt.rpm = Math.min(YoyoConfig.MAX_RPM, rt.rpm + 1500f);
			fx(player, rt, Fx.CURTAIN, rt.pos, YoyoConfig.CURTAIN_TICKS, 0, List.of(), true);
		}
		return true;
	}

	private static void curtain(ServerPlayerEntity player, Runtime rt) {
		rt.curtain--;
		for (ProjectileEntity shot : player.getWorld().getEntitiesByClass(ProjectileEntity.class, new Box(rt.pos, rt.pos).expand(YoyoConfig.CURTAIN_RADIUS), p -> !(p instanceof PlayingCardEntity) && p.getOwner() != player)) {
			shot.setVelocity(shot.getVelocity().multiply(-0.35).add(0, 0.12, 0));
			shot.velocityModified = true;
			shot.setOwner(player);
		}
		if (rt.curtain % YoyoConfig.CURTAIN_HIT_TICKS != 0) {
			return;
		}
		List<LivingEntity> targets = Magnetics.around(player, rt.pos.add(0, -0.8, 0), YoyoConfig.CURTAIN_RADIUS, 2.2, false);
		for (LivingEntity target : targets) {
			hurt(player, rt, target, YoyoConfig.CURTAIN_DAMAGE, null, 0);
		}
		if (!targets.isEmpty()) {
			fx(player, rt, Fx.HIT, rt.pos, SLEEP, 0, Magnetics.centers(targets), true);
			sound(player, rt.pos, com.cardistry_deck.registry.ModSounds.CARD_HIT, 0.7f, 1.1f);
		}
	}

	// ---- 스트링 스타 -------------------------------------------------------------

	private static void starring(ServerPlayerEntity player, Runtime rt, boolean held, Vec3d before) {
		if (!held) {
			remove(rt);
			rt.move = NONE;
			return;
		}
		float t = rt.clock;
		if (t < 4) {
			rt.pos = hand(player);
			return;
		}
		release(player, rt);
		if (t < YoyoConfig.STAR_FROM) {
			rt.pos = hand(player).lerp(YoyoPath.star(rt.center, rt.yaw, 0, 0), (t - 4) / (YoyoConfig.STAR_FROM - 4));
		} else if (t < YoyoConfig.STAR_FROM + 5 * YoyoConfig.STAR_LEG) {
			float step = (t - YoyoConfig.STAR_FROM) / YoyoConfig.STAR_LEG;
			rt.pos = YoyoPath.onStar(rt.center, rt.yaw, step, 0);
			starLines(player, rt, (int) step);
		} else if (t < YoyoConfig.STAR_BIND) {
			starLines(player, rt, 5);
			float pull = Math.max(0f, (t - YoyoConfig.STAR_PULL) / (YoyoConfig.STAR_BIND - YoyoConfig.STAR_PULL));
			rt.pos = YoyoPath.star(rt.center, rt.yaw, 0, pull);
			for (LivingEntity target : Magnetics.around(player, rt.center, YoyoConfig.STAR_RADIUS + 1.5f, 4, false)) {
				Magnetics.lock(player, target, 20);
				Magnetics.pull(target, rt.center, 0.55 + 0.5 * pull, 0.02);
			}
		} else if (rt.leg < 6) {
			rt.leg = 6;
			rt.pos = rt.center;
			for (LivingEntity target : Magnetics.around(player, rt.center, YoyoConfig.STAR_RADIUS, 4, false)) {
				hurt(player, rt, target, YoyoConfig.STAR_BIND_DAMAGE, Magnetics.away(rt.center, target, Magnetics.flatLook(player)).multiply(0.35).add(0, 0.55, 0), 3);
			}
			player.heal(6f);
			fx(player, rt, Fx.STAR_BIND, rt.center, YoyoConfig.STAR_RADIUS, 0, List.of(), true);
			sound(player, rt.center, ModSounds.YOYO_BURST, 1.3f, 0.75f);
			sound(player, hand(player), ModSounds.YOYO_BIND_SNAP, 1f, 0.85f);
		} else {
			float back = (t - YoyoConfig.STAR_BIND) / 6f;
			rt.pos = YoyoPath.back(rt.center, hand(player), back);
			if (back >= 1f) {
				finish(player, rt);
			}
		}
	}

	/** 새로 이어진 변마다 그 줄에 걸친 적을 벤다. */
	private static void starLines(ServerPlayerEntity player, Runtime rt, int done) {
		while (rt.leg < done) {
			Vec3d a = YoyoPath.star(rt.center, rt.yaw, YoyoPath.corner(rt.leg), 0), b = YoyoPath.star(rt.center, rt.yaw, YoyoPath.corner(rt.leg + 1), 0);
			List<LivingEntity> targets = along(player, a.add(0, 0.6, 0), b.add(0, 0.6, 0), 1.0f);
			for (LivingEntity target : targets) {
				Magnetics.lock(player, target, 30);
				hurt(player, rt, target, YoyoConfig.STAR_LINE_DAMAGE, new Vec3d(0, 0.12, 0), 1);
			}
			fx(player, rt, Fx.STAR_LINE, b, rt.leg, 0, Magnetics.centers(targets), true);
			sound(player, b, ModSounds.YOYO_STRING, 1f, 0.84f + 0.10f * rt.leg);
			rt.leg++;
		}
	}

	// ---- 도구 ----------------------------------------------------------------

	private static void hurt(ServerPlayerEntity player, Runtime rt, LivingEntity target, float damage, Vec3d push, int hitstop) {
		Magnetics.lock(player, target, YoyoConfig.LOCK_TICKS);
		if (Magnetics.strike(player, target, damage * YoyoConfig.power(rt.rpm), 0.1f, push, hitstop, YOYO_DAMAGE)) {
			rt.rpm = Math.min(YoyoConfig.MAX_RPM, rt.rpm + YoyoConfig.HIT_RPM);
		}
	}

	/** 요요가 이번 틱에 지나간 길에 닿은 적. */
	private static List<LivingEntity> along(ServerPlayerEntity player, Vec3d a, Vec3d b, float radius) {
		Box box = new Box(a, b).expand(radius + 0.5);
		return new ArrayList<>(player.getWorld().getEntitiesByClass(LivingEntity.class, box, target -> {
			if (!Magnetics.canHurt(player, target) || !Magnetics.isFoe(player, target) && !Magnetics.aimedAt(player, target, YoyoConfig.PASS_REACH)) {
				return false;
			}
			Box body = target.getBoundingBox().expand(radius);
			return (body.contains(a) || body.contains(b) || body.raycast(a, b).isPresent()) && player.canSee(target);
		}));
	}

	private static double distance(Vec3d p, Vec3d a, Vec3d b) {
		Vec3d line = b.subtract(a);
		double t = MathHelper.clamp(p.subtract(a).dotProduct(line) / Math.max(1e-6, line.lengthSquared()), 0, 1);
		return a.add(line.multiply(t)).distanceTo(p);
	}

	private static boolean clear(ServerPlayerEntity player, Vec3d a, Vec3d b) {
		return player.getWorld().raycast(new RaycastContext(a, b, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
	}

	private static void sound(ServerPlayerEntity player, Vec3d at, SoundEvent sound, float volume, float pitch) {
		SoundGate.play(player.getServerWorld(), at, sound, SoundCategory.PLAYERS, volume, pitch);
	}

	private static void fx(ServerPlayerEntity player, Runtime rt, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, rt.finish, pos, a, b, points, toSelf);
	}
}
