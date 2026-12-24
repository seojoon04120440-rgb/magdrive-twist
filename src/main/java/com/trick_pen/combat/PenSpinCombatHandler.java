package com.trick_pen.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.combat.ChipRicochetHandler;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_pen.PenConfig;
import com.trick_pen.TrickPenMod;
import com.trick_pen.item.PenData;
import com.trick_pen.item.TrickPenItem;
import com.trick_pen.network.ModPackets;
import com.trick_pen.network.ModPackets.Fx;
import com.trick_pen.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 서버 쪽 진행: 회전수, 핑거 패스 연타, 캐치 & 윕, 블링크 스핀, 잉크 스톰, 연계 셋. */
public final class PenSpinCombatHandler {
	public static final RegistryKey<DamageType> PEN_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, TrickPenMod.id("pen"));
	/** 동작 번호. 0~2 는 콤보 단계와 같다: 썸 어라운드, 소닉, 차지. */
	public static final int NONE = -1, THUMB = 0, SONIC = 1, CHARGE = 2, WHIP = 3, CATCH = 4, DASH = 5, SWAP = 6, STORM = 7;
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

	private PenSpinCombatHandler() {
	}

	private static final class Runtime {
		int cooldown, hitDelay = -1, combo, step, whipDelay = -1, whipRest, dash, dashRest, safe, swapDelay = -1, storm = -1, coast;
		/** 이번 캐치가 웨이브를 쏘는가, 쏠 때의 회전수 비율. */
		boolean wave;
		float spun;
		/** 회전수와 그 가속 0~1. NBT 에는 몇 틱에 한 번씩만 옮겨 적는다. */
		float rpm = -1f, accel, phase;
		int saved;
		long lastSwing = -1000;
		Vec3d dashLook = Vec3d.ZERO, dashFrom = Vec3d.ZERO;
		final Set<LivingEntity> dashed = new HashSet<>();
		final List<Wave> waves = new ArrayList<>();
	}

	/** 날아가는 잉크. */
	private static final class Wave {
		Vec3d at, step;
		int ticks;
		float damage;
		final Set<LivingEntity> hit = new HashSet<>();
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(PenSpinCombatHandler::tick);
		// 대시하는 짧은 순간은 잔상이 대신 맞는다
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayerEntity player) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || !blinking(player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNTIMES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNTIMES.clear());
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
		if (rt.rpm < 0 && TrickPenItem.isHeld(player)) {
			PenData d = PenData.read(player.getMainHandStack());
			rt.rpm = d.rpm;
			rt.phase = d.spinPhase;
		}
		return rt;
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && TrickPenItem.isHeld(player);
	}

	private static boolean blinking(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt != null && rt.safe > 0;
	}

	/** 기억하던 회전을 지운다. 다음에는 아이템에 적힌 회전수를 읽는다. */
	public static void forget(ServerPlayerEntity player) {
		RUNTIMES.remove(player.getUuid());
	}

	/** 지금 회전수의 비율 0~1. */
	public static float spin(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt == null ? 0f : PenConfig.ratio(rt.rpm);
	}

	private static int mod(ServerPlayerEntity player) {
		return PenData.read(player.getMainHandStack()).modWeight;
	}

	// ---- 회전수 ------------------------------------------------------------

	private static void accelerate(ServerPlayerEntity player, Runtime rt, float amount) {
		float before = rt.rpm;
		rt.rpm = MathHelper.clamp(rt.rpm + amount * PenConfig.GAIN[mod(player)], 0f, PenConfig.RPM_MAX);
		// 올라간 만큼이 그대로 "막 빨라진 정도"다. 꼭대기에서도 조금은 남는다
		rt.accel = Math.min(1f, rt.accel + Math.max(0.12f, (rt.rpm - before) / 70f));
		rt.coast = PenConfig.COAST_TICKS;
	}

	private static void turn(ServerPlayerEntity player, Runtime rt) {
		rt.phase = MathHelper.floorMod(rt.phase + rt.rpm / 1200f, 1f);
		rt.accel *= 0.90f;
		if (rt.coast > 0) {
			rt.coast--;
		} else {
			rt.rpm += (PenConfig.RPM_IDLE - rt.rpm) * PenConfig.FRICTION[mod(player)] * 3f;
		}
		if (++rt.saved >= 4) {
			save(player, rt, -1);
		}
	}

	/** @param chain 새 콤보 수. 음수면 그대로 */
	private static void save(ServerPlayerEntity player, Runtime rt, int chain) {
		rt.saved = 0;
		ItemStack stack = player.getMainHandStack();
		PenData d = PenData.read(stack);
		if (chain < 0 && Math.abs(d.rpm - rt.rpm) < 1.5f) {
			return;
		}
		d.rpm = rt.rpm;
		d.spinPhase = rt.phase;
		if (chain >= 0) {
			d.comboChain = chain;
		}
		d.write(stack);
	}

	// ---- 좌클릭: 핑거 패스 연타 --------------------------------------------------

	public static void flurry(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		if (rt.cooldown > 1 || rt.storm >= 0) {
			return;
		}
		if (rt.hitDelay >= 0) {
			land(player, rt);
		}
		long now = player.getWorld().getTime();
		boolean fresh = now - rt.lastSwing > PenConfig.COMBO_RESET_TICKS || now < rt.lastSwing;
		int carried = MomentumCore.carriedStep(player, Weapon.PEN);
		if (carried >= 0) {
			rt.step = carried;
			if (MomentumCore.lastWeapon(player) == Weapon.BALISONG) {
				twin(player, Crossover.BALISONG_PEN);
			}
		} else if (fresh) {
			rt.step = 0;
		}
		rt.combo = rt.step;
		rt.step = (rt.step + 1) % 3;
		accelerate(player, rt, PenConfig.SPIN_SWING);
		int interval = PenConfig.interval(rt.rpm);
		rt.cooldown = MomentumCore.twin(player) ? PenConfig.hasten(interval) : interval;
		rt.lastSwing = now;
		rt.hitDelay = PenConfig.HIT;
		save(player, rt, fresh && carried < 0 ? 0 : PenData.read(player.getMainHandStack()).comboChain);
		MomentumCore.attacked(player, Weapon.PEN, rt.step);
		fx(player, Fx.START, player.getPos(), rt.combo, 0, List.of(), false);
		others(player, ModSounds.PEN_PASS, 0.8f, passPitch(rt.combo));
	}

	public static float passPitch(int combo) {
		return combo == 0 ? 1f : combo == 1 ? 1.12f : 0.92f;
	}

	private static void land(ServerPlayerEntity player, Runtime rt) {
		rt.hitDelay = -1;
		int combo = rt.combo;
		float spin = PenConfig.ratio(rt.rpm);
		boolean thrust = combo == CHARGE;
		float range = thrust ? PenConfig.THRUST_RANGE : PenConfig.RANGE;
		fx(player, Fx.ARC, player.getEyePos(), combo, spin, List.of(), true);
		touchChips(player, range, player.getEyePos(), player.getRotationVec(1f));
		shove(player);
		List<LivingEntity> targets = Magnetics.sweep(player, range, thrust ? PenConfig.THRUST_ARC : PenConfig.ARC, 0f);
		if (targets.isEmpty()) {
			// 헛스윙이어도 펜은 계속 돈다
			return;
		}
		Vec3d flat = Magnetics.flatLook(player), side = new Vec3d(-flat.z, 0, flat.x);
		float damage = PenConfig.BASE * PenConfig.POWER[mod(player)] * (1f + spin * PenConfig.SPIN + rt.accel * PenConfig.ACCEL) * (thrust ? PenConfig.THRUST : 1f);
		for (LivingEntity target : targets) {
			hurt(player, target, damage, 0f, thrust ? flat.multiply(0.10).add(0, 0.03, 0) : side.multiply(combo == THUMB ? -0.06 : 0.06).add(0, 0.03, 0), 0);
		}
		accelerate(player, rt, PenConfig.SPIN_HIT);
		save(player, rt, PenData.read(player.getMainHandStack()).comboChain + 1);
		fx(player, Fx.HIT, player.getEyePos(), combo, spin, Magnetics.centers(targets), true);
		sound(player, Magnetics.center(targets.get(0)), ModSounds.PEN_HIT, 0.8f, 0.94f + 0.05f * combo + 0.22f * spin);
		player.heal(DeckConfig.HEAL_HIT * 0.5f * Math.min(2f, 0.9f + 0.25f * (targets.size() - 1)));
	}

	/** 몸에 붙은 적은 펜 바람에 조금씩 밀려나고 굳는다. */
	private static void shove(ServerPlayerEntity player) {
		for (LivingEntity target : Magnetics.around(player, player.getPos(), PenConfig.SHOVE_RADIUS, 2, true)) {
			if (Magnetics.lock(player, target, PenConfig.LOCK_TICKS)) {
				Magnetics.setMotion(target, Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(0.16 * (1 - Magnetics.resistance(target))).add(0, 0.02, 0));
			}
		}
	}

	private static boolean hurt(ServerPlayerEntity player, LivingEntity target, float damage, float pierce, Vec3d push, int hitstop) {
		Magnetics.lock(player, target, PenConfig.LOCK_TICKS);
		return Magnetics.strike(player, target, damage, pierce, push, hitstop, PEN_DAMAGE);
	}

	// ---- 우클릭: 캐치 & 윕 -----------------------------------------------------

	public static void whip(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.whipRest > 0 || rt.cooldown > 3 || rt.storm >= 0 || rt.dash > 0) {
			return;
		}
		rt.wave = canWhip(rt.rpm);
		rt.whipDelay = PenConfig.WHIP_FIRE;
		rt.whipRest = PenConfig.WHIP_COOLDOWN;
		rt.cooldown = PenConfig.WHIP_FIRE + 3;
		rt.hitDelay = -1;
		MomentumCore.attacked(player, Weapon.PEN, rt.step);
		fx(player, Fx.START, player.getPos(), rt.wave ? WHIP : CATCH, 0, List.of(), false);
		others(player, ModSounds.PEN_PASS, 0.8f, 1.2f);
	}

	/** 이 회전수면 잉크 웨이브가 나가는가. 클라이언트도 같은 식으로 동작을 고른다. */
	public static boolean canWhip(float rpm) {
		return PenConfig.ratio(rpm) >= PenConfig.WHIP_NEED;
	}

	private static void whipping(ServerPlayerEntity player, Runtime rt) {
		rt.whipDelay--;
		if (rt.whipDelay == PenConfig.WHIP_FIRE - PenConfig.WHIP_CATCH) {
			// 공중에서 낚아챈다
			fx(player, Fx.CATCH, player.getEyePos(), PenConfig.ratio(rt.rpm), 0, List.of(), true);
			sound(player, player.getEyePos(), ModSounds.PEN_CATCH_SNAP, 0.9f, rt.wave ? 1f : 1.12f);
			if (!rt.wave) {
				accelerate(player, rt, PenConfig.CATCH_SPIN);
				save(player, rt, -1);
				rt.whipDelay = -1;
				rt.cooldown = 0;
				rt.whipRest = Math.min(rt.whipRest, 6);
			}
		} else if (rt.whipDelay == 0) {
			fire(player, rt);
		}
	}

	/** 손에 모인 회전을 잉크로 바꿔 앞으로 곧게 긋는다. */
	private static void fire(ServerPlayerEntity player, Runtime rt) {
		rt.whipDelay = -1;
		float spin = PenConfig.ratio(rt.rpm);
		rt.rpm = Math.max(PenConfig.RPM_IDLE, rt.rpm - PenConfig.WHIP_COST * (PenConfig.RPM_MAX - PenConfig.RPM_IDLE));
		rt.coast = PenConfig.COAST_TICKS;
		save(player, rt, -1);
		Vec3d look = player.getRotationVec(1f), from = player.getEyePos().add(0, -0.25, 0).add(look.multiply(0.6)), to = from.add(look.multiply(PenConfig.WAVE_SPEED * PenConfig.WAVE_TICKS));
		HitResult wall = player.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		double length = wall.getType() == HitResult.Type.MISS ? from.distanceTo(to) : wall.getPos().distanceTo(from);
		Wave wave = new Wave();
		wave.at = from;
		wave.step = look.multiply(PenConfig.WAVE_SPEED);
		wave.ticks = Math.max(1, (int) Math.ceil(length / PenConfig.WAVE_SPEED));
		wave.damage = (PenConfig.WAVE_DAMAGE + PenConfig.WAVE_SPIN_DAMAGE * spin) * PenConfig.POWER[mod(player)];
		rt.waves.add(wave);
		fx(player, Fx.WAVE, from, (float) (length / PenConfig.WAVE_SPEED), spin, List.of(from.add(look.multiply(length))), true);
		sound(player, from, ModSounds.PEN_WHIP, 1f, 1.08f - 0.14f * spin);
	}

	/** @return 다 갔으면 true */
	private static boolean advance(ServerPlayerEntity player, Wave wave) {
		Vec3d a = wave.at, b = a.add(wave.step);
		wave.at = b;
		touchChips(player, (float) wave.step.length(), a, wave.step.normalize());
		List<LivingEntity> targets = player.getWorld().getEntitiesByClass(LivingEntity.class, new Box(a, b).expand(2), target -> {
			Box body = target.getBoundingBox().expand(PenConfig.WAVE_WIDTH);
			return !wave.hit.contains(target) && Magnetics.canHurt(player, target) && (Magnetics.isFoe(player, target) || Magnetics.aimedAt(player, target, 18)) && (body.contains(a) || body.raycast(a, b).isPresent()) && player.canSee(target);
		});
		for (LivingEntity target : targets) {
			wave.hit.add(target);
			if (hurt(player, target, wave.damage, PenConfig.WAVE_PIERCE, wave.step.normalize().multiply(0.34).add(0, 0.13, 0), 1)) {
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, PenConfig.INK_TICKS, 1, false, false, true), player);
			}
		}
		if (!targets.isEmpty()) {
			fx(player, Fx.HIT, a, CHARGE, 1f, Magnetics.centers(targets), true);
			sound(player, Magnetics.center(targets.get(0)), ModSounds.PEN_HIT, 0.9f, 0.86f);
			player.heal(DeckConfig.HEAL_HIT);
		}
		return --wave.ticks <= 0;
	}

	// ---- Shift+우클릭: 블링크 스핀 -----------------------------------------------

	public static void dash(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.dashRest > 0 || rt.storm >= 0) {
			return;
		}
		Vec3d look = Magnetics.flatLook(player);
		rt.dash = PenConfig.DASH_TICKS;
		rt.dashRest = PenConfig.DASH_COOLDOWN[mod(player)];
		rt.safe = PenConfig.DASH_SAFE;
		rt.dashLook = look;
		rt.dashFrom = player.getPos();
		rt.dashed.clear();
		rt.cooldown = 2;
		rt.hitDelay = rt.whipDelay = -1;
		accelerate(player, rt, PenConfig.DASH_SPIN);
		save(player, rt, -1);
		player.fallDistance = 0f;
		push(player, rt);
		MomentumCore.attacked(player, Weapon.PEN, rt.step);
		fx(player, Fx.START, player.getPos(), DASH, 0, List.of(), false);
		others(player, ModSounds.PEN_DASH, 0.9f, 1f);
	}

	private static void push(ServerPlayerEntity player, Runtime rt) {
		double fade = 1.0 - 0.12 * (PenConfig.DASH_TICKS - rt.dash);
		player.setVelocity(rt.dashLook.x * PenConfig.DASH_SPEED * fade, player.isOnGround() ? 0.04 : Math.max(-0.05, player.getVelocity().y * 0.3), rt.dashLook.z * PenConfig.DASH_SPEED * fade);
		player.velocityModified = true;
	}

	private static void dashing(ServerPlayerEntity player, Runtime rt) {
		// 스치고 지나간 적은 한 번씩 베인다. 서버가 아는 자리는 늦으므로 앞을 넉넉히 본다
		Vec3d at = player.getPos().add(rt.dashLook.multiply(0.8));
		List<LivingEntity> targets = Magnetics.around(player, at, PenConfig.DASH_WIDTH, 2, false);
		targets.removeIf(target -> !rt.dashed.add(target));
		Vec3d side = new Vec3d(-rt.dashLook.z, 0, rt.dashLook.x);
		for (LivingEntity target : targets) {
			hurt(player, target, PenConfig.DASH_DAMAGE * PenConfig.POWER[mod(player)] * (1f + 0.6f * PenConfig.ratio(rt.rpm)), 0f, side.multiply(target.getPos().subtract(at).dotProduct(side) < 0 ? -0.34 : 0.34).add(0, 0.12, 0), 0);
		}
		if (!targets.isEmpty()) {
			fx(player, Fx.HIT, at, THUMB, PenConfig.ratio(rt.rpm), Magnetics.centers(targets), true);
			sound(player, Magnetics.center(targets.get(0)), ModSounds.PEN_HIT, 0.9f, 1.05f);
			player.heal(DeckConfig.HEAL_HIT);
		}
		touchChips(player, 1.6f, player.getEyePos(), rt.dashLook);
		if (--rt.dash > 0) {
			push(player, rt);
			return;
		}
		player.setVelocity(rt.dashLook.multiply(0.22).add(0, Math.min(0, player.getVelocity().y), 0));
		player.velocityModified = true;
		fx(player, Fx.DASH, rt.dashFrom, player.getYaw(), 0, List.of(rt.dashFrom, player.getPos()), true);
	}

	// ---- 연계 --------------------------------------------------------------

	/** PEN ↔ BALISONG (트윈 스핀): 두 무기를 번갈아 쓰면 스왑 버퍼가 늘고 둘 다 빨라진다. 발리송 쪽에서도 부른다. */
	public static void twin(ServerPlayerEntity player, Crossover kind) {
		MomentumCore.startTwin(player, PenConfig.TWIN_TICKS, PenConfig.TWIN_BUFFER);
		MomentumCore.crossover(player, kind, player.getEyePos().add(player.getRotationVec(1f).multiply(1.3)).add(0, -0.2, 0));
		if (TrickPenItem.isHeld(player)) {
			fx(player, Fx.TWIN, player.getPos(), PenConfig.TWIN_TICKS, 0, List.of(), true);
		}
	}

	/** PEN → CHIP: 펜 끝에 닿은 칩은 제자리에서 팽이처럼 빨라지다가, 튈 때마다 꺾여 갈라지는 도탄이 된다. */
	private static void touchChips(ServerPlayerEntity player, float range, Vec3d from, Vec3d look) {
		for (TrickChipEntity chip : ChipCombat.airborne(player)) {
			if (chip.spinning()) {
				continue;
			}
			Vec3d to = chip.getPos().add(0, 0.15, 0).subtract(from);
			double along = MathHelper.clamp(to.dotProduct(look), 0, range + 0.8);
			if (to.subtract(look.multiply(along)).length() < PenConfig.CHIP_REACH) {
				chip.spinUp();
				ChipRicochetHandler.strikeLater(player, chip, ChipRicochetHandler.PEN, PenConfig.CHIP_SPIN_TICKS);
				MomentumCore.crossover(player, Crossover.PEN_CHIP, chip.getPos());
				fx(player, Fx.CHIP, chip.getPos().add(0, 0.15, 0), PenConfig.CHIP_SPIN_TICKS, 0, List.of(), true);
				sound(player, chip.getPos(), ModSounds.PEN_CATCH_SNAP, 0.7f, 1.35f);
				return;
			}
		}
	}

	// ---- 궁극기와 무게 추 -------------------------------------------------------

	/** 모멘텀 100을 모두 써서 펜을 최고로 돌리며 둘레를 연타하고, 마지막에 사방으로 긋는다. */
	public static void storm(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.storm >= 0 || MomentumCore.momentum(player) < 100f) {
			return;
		}
		MomentumCore.spend(player);
		player.stopUsingItem();
		rt.storm = 0;
		rt.hitDelay = rt.whipDelay = rt.swapDelay = -1;
		rt.dash = 0;
		rt.rpm = PenConfig.RPM_MAX;
		rt.coast = PenConfig.STORM_TOTAL;
		save(player, rt, -1);
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, PenConfig.STORM_TOTAL, 2, false, false, true));
		fx(player, Fx.START, player.getPos(), STORM, 0, List.of(), true);
		sound(player, player.getEyePos(), ModSounds.PEN_DASH, 1f, 0.8f);
		for (LivingEntity target : Magnetics.around(player, player.getPos(), PenConfig.STORM_RADIUS + 1.5f, 4, true)) {
			Magnetics.lock(player, target, PenConfig.STORM_TOTAL);
		}
	}

	private static void storming(ServerPlayerEntity player, Runtime rt) {
		int tick = ++rt.storm, since = tick - PenConfig.STORM_FIRST, step = since / PenConfig.STORM_EVERY;
		if (since >= 0 && since % PenConfig.STORM_EVERY == 0 && step < PenConfig.STORM_HITS) {
			fx(player, Fx.ARC, player.getEyePos(), 3 + step, 1f, List.of(), true);
			sound(player, player.getEyePos(), ModSounds.PEN_PASS, 1f, 0.9f + 0.05f * step);
			List<LivingEntity> targets = Magnetics.around(player, player.getPos(), PenConfig.STORM_RADIUS, 3, true);
			for (LivingEntity target : targets) {
				Vec3d pull = Magnetics.flatDistance(player.getPos(), target) > 2.6 ? Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(-0.18).add(0, 0.05, 0) : Vec3d.ZERO;
				hurt(player, target, PenConfig.STORM_DAMAGE * PenConfig.POWER[mod(player)], 0.3f, pull, 0);
			}
			if (!targets.isEmpty()) {
				fx(player, Fx.HIT, player.getEyePos(), step % 2, 1f, Magnetics.centers(targets), true);
				sound(player, Magnetics.center(targets.get(0)), ModSounds.PEN_HIT, 0.8f, 0.92f + 0.05f * step);
				player.heal(DeckConfig.HEAL_HIT * 0.6f);
			}
		}
		if (tick == PenConfig.STORM_END - 2) {
			sound(player, player.getEyePos(), ModSounds.PEN_CATCH_SNAP, 1f, 0.9f);
		}
		if (tick == PenConfig.STORM_END) {
			for (LivingEntity target : Magnetics.around(player, player.getPos(), PenConfig.STORM_RADIUS + 0.8f, 3, true)) {
				hurt(player, target, PenConfig.STORM_END_DAMAGE * PenConfig.POWER[mod(player)], 0.4f, Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(0.60).add(0, 0.38, 0), 3);
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, PenConfig.INK_TICKS, 1, false, false, true), player);
			}
			fx(player, Fx.STORM_END, player.getPos(), PenConfig.STORM_RADIUS + 0.8f, 0, List.of(), true);
			sound(player, player.getEyePos(), ModSounds.PEN_WHIP, 1.3f, 0.78f);
		}
		if (tick >= PenConfig.STORM_TOTAL) {
			rt.storm = -1;
		}
	}

	/** 다음 무게 추로 갈아 끼운다. */
	public static void nextMod(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.swapDelay >= 0 || rt.storm >= 0 || rt.cooldown > 2) {
			return;
		}
		rt.swapDelay = PenConfig.SWAP_AT;
		fx(player, Fx.START, player.getPos(), SWAP, 0, List.of(), false);
		others(player, ModSounds.PEN_MOD, 0.7f, 1f);
	}

	// ---- 틱 ----------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			boolean held = TrickPenItem.isHeld(player);
			if (!held && !RUNTIMES.containsKey(player.getUuid())) {
				continue;
			}
			Runtime rt = runtime(player);
			rt.cooldown = Math.max(0, rt.cooldown - 1);
			rt.whipRest = Math.max(0, rt.whipRest - 1);
			rt.dashRest = Math.max(0, rt.dashRest - 1);
			rt.safe = Math.max(0, rt.safe - 1);
			// 쏜 잉크는 무기를 바꿔도 끝까지 날아간다
			rt.waves.removeIf(wave -> !player.isAlive() || advance(player, wave));
			if (!usable(player)) {
				rt.hitDelay = rt.whipDelay = rt.swapDelay = rt.storm = -1;
				rt.dash = 0;
				rt.rpm = -1f;
				rt.accel = 0f;
				continue;
			}
			turn(player, rt);
			if (rt.hitDelay > 0 && --rt.hitDelay == 0) {
				land(player, rt);
			}
			if (rt.whipDelay > 0) {
				whipping(player, rt);
			}
			if (rt.dash > 0) {
				dashing(player, rt);
			}
			if (rt.swapDelay > 0 && --rt.swapDelay == 0) {
				rt.swapDelay = -1;
				PenData d = PenData.read(player.getMainHandStack());
				d.modWeight = (d.modWeight + 1) % PenConfig.MODS;
				d.write(player.getMainHandStack());
			}
			if (rt.storm >= 0) {
				storming(player, rt);
			}
			// 카드 스프링을 쏟다가 펜으로 바꾸면 남은 카드가 잔상으로 마저 나간다
			FlourishHandler.echoSpring(player);
		}
	}

	private static void fx(ServerPlayerEntity player, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, mod(player), pos, a, b, points, toSelf);
	}

	private static void sound(ServerPlayerEntity player, Vec3d at, SoundEvent sound, float volume, float pitch) {
		SoundGate.play(player.getServerWorld(), at, sound, SoundCategory.PLAYERS, volume, pitch);
	}

	/** 본인은 누른 순간 직접 들었으므로 다른 사람에게만 들려준다. */
	private static void others(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
	}
}
