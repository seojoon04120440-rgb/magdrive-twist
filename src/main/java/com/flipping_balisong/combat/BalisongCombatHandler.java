package com.flipping_balisong.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.flipping_balisong.BalisongConfig;
import com.flipping_balisong.BalisongMod;
import com.flipping_balisong.item.BalisongData;
import com.flipping_balisong.item.FlippingBalisongItem;
import com.flipping_balisong.network.ModPackets;
import com.flipping_balisong.network.ModPackets.Fx;
import com.flipping_balisong.registry.ModSounds;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.combat.ChipRicochetHandler;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_pen.PenConfig;
import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_yoyo.combat.YoyoCombat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 서버 쪽 진행: 플립 슬래시 3단, 패링과 반격, 스냅 윕, 블레이드 스톰, 연계 셋. */
public final class BalisongCombatHandler {
	public static final RegistryKey<DamageType> BLADE_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, BalisongMod.id("balisong"));
	/** 동작 번호. 0~2 는 콤보 단계와 같다. */
	public static final int NONE = -1, Y2K = 0, CHAPLIN = 1, ICEPICK = 2, GUARD = 3, WHIP = 4, SWAP = 5, STORM = 6;
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();
	private static final Map<LivingEntity, Bleed> BLEEDING = new HashMap<>();

	private BalisongCombatHandler() {
	}

	private static final class Runtime {
		int cooldown, hitDelay = -1, combo, parry, parryRest, riposte, whipDelay = -1, whipRest, wrap, swapDelay = -1, storm = -1;
		/** 이번 패링에서 이미 한 번 받아 냈는가. 보상은 한 번만 준다. */
		boolean caught;
		long lastSwing = -1000;
		final List<Wave> waves = new ArrayList<>();
	}

	/** 날아가는 참격. */
	private static final class Wave {
		Vec3d at, step;
		int ticks;
		final Set<LivingEntity> hit = new HashSet<>();
	}

	private static final class Bleed {
		final ServerPlayerEntity player;
		int ticks;

		Bleed(ServerPlayerEntity player) {
			this.player = player;
		}
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(BalisongCombatHandler::tick);
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !(entity instanceof ServerPlayerEntity player) || !parry(player, source));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNTIMES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNTIMES.clear();
			BLEEDING.clear();
		});
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		return RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && FlippingBalisongItem.isHeld(player);
	}

	/** 칼날에 카드가 감겨 있는 남은 틱 (테스트용으로도 쓴다). */
	public static int wrapped(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt == null ? 0 : rt.wrap;
	}

	public static boolean isBleeding(LivingEntity target) {
		return BLEEDING.containsKey(target);
	}

	// ---- 좌클릭: 플립 슬래시 ----------------------------------------------------

	public static void slash(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		if (rt.cooldown > 2 || rt.storm >= 0) {
			return;
		}
		if (rt.hitDelay >= 0) {
			land(player, rt);
		}
		ItemStack stack = player.getMainHandStack();
		BalisongData d = BalisongData.read(stack);
		long now = player.getWorld().getTime();
		int carried = MomentumCore.carriedStep(player, Weapon.BALISONG), combo = d.combo;
		if (carried >= 0) {
			combo = carried;
			if (MomentumCore.lastWeapon(player) == Weapon.PEN) {
				PenSpinCombatHandler.twin(player, Crossover.PEN_BALISONG);
			}
		} else if (now - rt.lastSwing > BalisongConfig.COMBO_RESET_TICKS || now < rt.lastSwing) {
			combo = 0;
		}
		rt.cooldown = MomentumCore.twin(player) ? PenConfig.hasten(BalisongConfig.INTERVAL[combo]) : BalisongConfig.INTERVAL[combo];
		rt.lastSwing = now;
		rt.combo = combo;
		rt.hitDelay = BalisongConfig.HIT[combo];
		// 베기 시작하면 막기는 끝난다
		rt.parry = 0;
		d.parry = 0;
		d.combo = (combo + 1) % 3;
		d.flipAngle = BalisongConfig.FLIP_ANGLE[combo];
		d.write(stack);
		MomentumCore.attacked(player, Weapon.BALISONG, d.combo);
		gather(player, rt);
		if (combo == ICEPICK) {
			// 짧게 파고든다. 이미 붙어 있으면 더 나가지 않는다
			boolean close = Magnetics.sweep(player, 1.6f, 40f, 0f).isEmpty();
			player.addVelocity(Magnetics.flatLook(player).multiply(close ? BalisongConfig.ICEPICK_STEP : 0.08));
			player.velocityModified = true;
		}
		fx(player, Fx.START, player.getPos(), combo, 0, List.of(), false);
		others(player, ModSounds.BALISONG_FLIP, 0.7f, flipPitch(combo));
	}

	public static float flipPitch(int combo) {
		return combo == 0 ? 1.06f : combo == 1 ? 1.16f : 0.92f;
	}

	private static void land(ServerPlayerEntity player, Runtime rt) {
		rt.hitDelay = -1;
		int combo = rt.combo;
		float extra = rt.wrap > 0 ? BalisongConfig.WRAP_REACH : 0f, range = BalisongConfig.RANGE[combo] + extra;
		fx(player, Fx.ARC, player.getEyePos(), combo, extra, List.of(), true);
		sound(player, player.getEyePos(), ModSounds.BALISONG_SLASH, 0.7f, combo == ICEPICK ? 0.86f : 1f + 0.08f * combo);
		cutChips(player, range);
		shove(player);
		List<LivingEntity> targets = Magnetics.sweep(player, range, BalisongConfig.ARC[combo], 0f);
		if (targets.isEmpty()) {
			return;
		}
		Vec3d flat = Magnetics.flatLook(player), side = new Vec3d(-flat.z, 0, flat.x);
		float power = rt.riposte > 0 ? BalisongConfig.RIPOSTE : 1f;
		rt.riposte = 0;
		boolean snapped = false;
		for (LivingEntity target : targets) {
			boolean pulled = combo == ICEPICK && YoyoCombat.pulled(player, target);
			Vec3d push = combo == ICEPICK ? Magnetics.away(player.getPos(), target, flat).multiply(0.42).add(0, 0.16, 0) : side.multiply(combo == Y2K ? -0.10 : 0.10).add(0, 0.05, 0);
			if (pulled) {
				snapped = true;
				fx(player, Fx.SNAP, Magnetics.center(target), 0, 0, List.of(), true);
				MomentumCore.crossover(player, Crossover.YOYO_BALISONG, Magnetics.center(target));
			}
			hurt(player, target, BalisongConfig.DAMAGE[combo] * power + (pulled ? BalisongConfig.SNAP_DAMAGE : 0f), combo == ICEPICK ? BalisongConfig.ICEPICK_PIERCE : 0f, push, combo == ICEPICK ? 3 : 1, rt.wrap > 0);
		}
		if (snapped) {
			MomentumCore.refreshSwap(player);
		}
		fx(player, Fx.HIT, player.getEyePos(), combo, power > 1f ? 1f : 0f, Magnetics.centers(targets), true);
		Vec3d at = Magnetics.center(targets.get(0));
		sound(player, at, combo == ICEPICK ? ModSounds.BALISONG_STAB : ModSounds.BALISONG_HIT, 0.9f, combo == ICEPICK ? 1f : 1f + 0.07f * combo);
		if (combo == ICEPICK) {
			sound(player, player.getEyePos(), ModSounds.BALISONG_OPEN_SNAP, 0.9f, snapped ? 1.18f : 1f);
		}
		player.heal(DeckConfig.HEAL_HIT * Math.min(2f, 0.9f + 0.25f * (targets.size() - 1)));
	}

	/** 초근접 무기라 둘러싸이기 쉽다. 벨 때마다 몸에 붙은 적은 칼바람에 밀려나고 잠깐 굳는다. */
	private static void shove(ServerPlayerEntity player) {
		for (LivingEntity target : Magnetics.around(player, player.getPos(), BalisongConfig.SHOVE_RADIUS, 2, true)) {
			if (Magnetics.lock(player, target, BalisongConfig.LOCK_TICKS)) {
				Magnetics.setMotion(target, Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(0.20 * (1 - Magnetics.resistance(target))).add(0, 0.03, 0));
			}
		}
	}

	private static boolean hurt(ServerPlayerEntity player, LivingEntity target, float damage, float pierce, Vec3d push, int hitstop, boolean bleed) {
		Magnetics.lock(player, target, BalisongConfig.LOCK_TICKS);
		if (!Magnetics.strike(player, target, damage, pierce, push, hitstop, BLADE_DAMAGE)) {
			return false;
		}
		if (bleed && target.isAlive()) {
			BLEEDING.computeIfAbsent(target, t -> new Bleed(player)).ticks = BalisongConfig.BLEED_TICKS;
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, BalisongConfig.BLEED_TICKS, 1, false, false, true), player);
		}
		return true;
	}

	// ---- 우클릭: 패링 ---------------------------------------------------------

	public static void guard(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.parryRest > 0 || rt.cooldown > 3 || rt.storm >= 0 || rt.whipDelay >= 0) {
			return;
		}
		rt.parry = BalisongConfig.PARRY_WINDOW;
		rt.parryRest = BalisongConfig.PARRY_COOLDOWN;
		rt.cooldown = 4;
		rt.hitDelay = -1;
		rt.caught = false;
		store(player, rt.parry);
		MomentumCore.attacked(player, Weapon.BALISONG, BalisongData.read(player.getMainHandStack()).combo);
		gather(player, rt);
		fx(player, Fx.START, player.getPos(), GUARD, 0, List.of(), false);
		others(player, ModSounds.BALISONG_FLIP, 0.7f, 1.24f);
	}

	private static void store(ServerPlayerEntity player, int window) {
		if (FlippingBalisongItem.isHeld(player)) {
			BalisongData d = BalisongData.read(player.getMainHandStack());
			d.parry = window;
			d.write(player.getMainHandStack());
		}
	}

	/** 막을 수 있는 공격이면 상쇄한다. @return 막았으면 true */
	private static boolean parry(ServerPlayerEntity player, DamageSource source) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		Entity from = source.getSource();
		if (rt == null || rt.parry <= 0 || from == null || from == player || !usable(player) || source.isIn(DamageTypeTags.IS_EXPLOSION) || source.isIn(DamageTypeTags.BYPASSES_SHIELD) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		if (!facing(player, from.getPos())) {
			return false;
		}
		Vec3d at = from.getBoundingBox().getCenter();
		Vec3d eye = player.getEyePos(), to = new Vec3d(at.x - eye.x, 0, at.z - eye.z);
		// 때린 쪽으로 팔을 뻗은 자리, 눈높이 바로 아래에서 부딪힌다
		clash(player, rt, eye.add(to.lengthSquared() < 0.04 ? Magnetics.flatLook(player) : to.normalize()).add(0, -0.15, 0));
		if (from instanceof ProjectileEntity shot) {
			reflect(player, shot);
		} else if (from instanceof LivingEntity attacker) {
			// 휘청이게 만들어 되받아칠 틈을 준다
			Magnetics.lock(player, attacker, BalisongConfig.STAGGER_TICKS);
			Vec3d push = Magnetics.away(player.getPos(), attacker, Magnetics.flatLook(player)).multiply(BalisongConfig.PARRY_PUSH * (1 - Magnetics.resistance(attacker)));
			Magnetics.setMotion(attacker, push.add(0, 0.12, 0));
		}
		return true;
	}

	private static boolean facing(ServerPlayerEntity player, Vec3d at) {
		Vec3d to = new Vec3d(at.x - player.getX(), 0, at.z - player.getZ());
		return to.lengthSquared() < 0.04 || to.normalize().dotProduct(Magnetics.flatLook(player)) > BalisongConfig.PARRY_ARC;
	}

	private static void clash(ServerPlayerEntity player, Runtime rt, Vec3d at) {
		boolean first = !rt.caught;
		rt.caught = true;
		// 한꺼번에 덮친 나머지도 받아 낼 만큼만 더 버틴다
		rt.parry = Math.max(rt.parry, BalisongConfig.PARRY_LINGER);
		rt.riposte = BalisongConfig.RIPOSTE_TICKS;
		rt.parryRest = Math.min(rt.parryRest, 6);
		rt.cooldown = 0;
		fx(player, Fx.CLASH, at, first ? 1 : 0, 0, List.of(), true);
		sound(player, at, ModSounds.BALISONG_PARRY, first ? 1f : 0.7f, first ? 1f : 1.1f);
		if (first) {
			MomentumCore.gain(player, BalisongConfig.PARRY_MOMENTUM);
			player.heal(1f);
		}
	}

	/** 바라보는 쪽으로 되돌려 보낸다. */
	private static void reflect(ServerPlayerEntity player, ProjectileEntity shot) {
		double speed = Math.max(1.1, shot.getVelocity().length());
		shot.setOwner(player);
		shot.setPosition(player.getEyePos().add(player.getRotationVec(1f).multiply(0.9)));
		shot.setVelocity(player.getRotationVec(1f).multiply(speed));
		shot.velocityModified = true;
	}

	/** 화살은 몸에 닿기 전에 쳐낸다. 닿은 뒤에 막으면 바닐라가 화살을 떨어뜨려 버린다. */
	private static void deflect(ServerPlayerEntity player, Runtime rt) {
		for (ProjectileEntity shot : player.getWorld().getEntitiesByClass(ProjectileEntity.class, player.getBoundingBox().expand(BalisongConfig.DEFLECT_REACH), p -> p.getOwner() != player && facing(player, p.getPos()))) {
			Vec3d to = player.getEyePos().subtract(shot.getPos());
			if (shot.getVelocity().lengthSquared() > 0.04 && shot.getVelocity().dotProduct(to) > 0) {
				clash(player, rt, shot.getPos());
				reflect(player, shot);
			}
		}
	}

	// ---- Shift+우클릭: 스냅 윕 ---------------------------------------------------

	public static void whip(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.whipRest > 0 || rt.cooldown > 3 || rt.storm >= 0) {
			return;
		}
		rt.whipDelay = BalisongConfig.WHIP_FIRE;
		rt.whipRest = BalisongConfig.WHIP_COOLDOWN;
		rt.cooldown = BalisongConfig.WHIP_FIRE + 3;
		rt.hitDelay = -1;
		rt.parry = 0;
		store(player, 0);
		MomentumCore.attacked(player, Weapon.BALISONG, BalisongData.read(player.getMainHandStack()).combo);
		gather(player, rt);
		fx(player, Fx.START, player.getPos(), WHIP, 0, List.of(), false);
		others(player, ModSounds.BALISONG_FLIP, 0.7f, 0.96f);
	}

	private static void fire(ServerPlayerEntity player, Runtime rt) {
		rt.whipDelay = -1;
		Vec3d look = player.getRotationVec(1f), from = player.getEyePos().add(0, -0.25, 0).add(look.multiply(0.6)), to = from.add(look.multiply(BalisongConfig.WHIP_SPEED * BalisongConfig.WHIP_TICKS));
		HitResult wall = player.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		double length = wall.getType() == HitResult.Type.MISS ? from.distanceTo(to) : wall.getPos().distanceTo(from);
		Wave wave = new Wave();
		wave.at = from;
		wave.step = look.multiply(BalisongConfig.WHIP_SPEED);
		wave.ticks = Math.max(1, (int) Math.ceil(length / BalisongConfig.WHIP_SPEED));
		rt.waves.add(wave);
		fx(player, Fx.WAVE, from, (float) (length / BalisongConfig.WHIP_SPEED), 0, List.of(from.add(look.multiply(length))), true);
		sound(player, from, ModSounds.BALISONG_WHIP, 1f, 1f);
	}

	/** @return 다 갔으면 true */
	private static boolean advance(ServerPlayerEntity player, Runtime rt, Wave wave) {
		Vec3d a = wave.at, b = a.add(wave.step);
		wave.at = b;
		List<LivingEntity> targets = new ArrayList<>(player.getWorld().getEntitiesByClass(LivingEntity.class, new Box(a, b).expand(2), target -> {
			Box body = target.getBoundingBox().expand(BalisongConfig.WHIP_WIDTH);
			return !wave.hit.contains(target) && Magnetics.canHurt(player, target) && (Magnetics.isFoe(player, target) || Magnetics.aimedAt(player, target, 16)) && (body.contains(a) || body.raycast(a, b).isPresent()) && player.canSee(target);
		}));
		for (LivingEntity target : targets) {
			wave.hit.add(target);
			hurt(player, target, BalisongConfig.WHIP_DAMAGE * (rt.riposte > 0 ? BalisongConfig.RIPOSTE : 1f), 0.25f, wave.step.normalize().multiply(0.35).add(0, 0.14, 0), 1, rt.wrap > 0);
		}
		if (!targets.isEmpty()) {
			rt.riposte = 0;
			fx(player, Fx.HIT, a, CHAPLIN, 0, Magnetics.centers(targets), true);
			sound(player, Magnetics.center(targets.get(0)), ModSounds.BALISONG_HIT, 0.8f, 1.12f);
			player.heal(DeckConfig.HEAL_HIT);
		}
		return --wave.ticks <= 0;
	}

	// ---- 연계 --------------------------------------------------------------

	/** BALISONG → CHIP: 칼에 베인 칩은 더 잘게 갈라지고, 더 여러 번 튀고, 치명타가 잘 터진다. */
	private static void cutChips(ServerPlayerEntity player, float range) {
		Vec3d eye = player.getEyePos(), look = player.getRotationVec(1f);
		for (TrickChipEntity chip : ChipCombat.airborne(player)) {
			Vec3d to = chip.getPos().add(0, 0.15, 0).subtract(eye);
			double along = Math.max(0, Math.min(range + 0.8, to.dotProduct(look)));
			if (to.subtract(look.multiply(along)).length() < BalisongConfig.CHIP_REACH) {
				Vec3d at = chip.getPos();
				ChipRicochetHandler.strike(player, chip, ChipRicochetHandler.BLADE);
				MomentumCore.crossover(player, Crossover.BALISONG_CHIP, at);
				sound(player, at, ModSounds.BALISONG_PARRY, 0.5f, 1.3f);
				return;
			}
		}
	}

	/** BALISONG → CARD: 발밑에 깔린 카드가 칼바람에 말려 올라와 칼날에 감긴다. */
	private static void gather(ServerPlayerEntity player, Runtime rt) {
		List<Vec3d> cards = FlourishHandler.takeTraps(player, player.getPos().add(Magnetics.flatLook(player).multiply(1.2)), BalisongConfig.WRAP_FIND);
		if (cards.isEmpty()) {
			return;
		}
		rt.wrap = BalisongConfig.WRAP_TICKS;
		fx(player, Fx.WRAP, player.getPos(), rt.wrap, 0, cards, true);
		MomentumCore.crossover(player, Crossover.BALISONG_CARD, player.getPos().add(Magnetics.flatLook(player).multiply(1.4)).add(0, 0.9, 0));
	}

	// ---- 궁극기와 마감 ---------------------------------------------------------

	/** 모멘텀 100을 모두 써서 여섯 번 베고 거꾸로 꽂는다. */
	public static void storm(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.storm >= 0 || MomentumCore.momentum(player) < 100f) {
			return;
		}
		MomentumCore.spend(player);
		player.stopUsingItem();
		rt.storm = 0;
		rt.hitDelay = rt.whipDelay = rt.swapDelay = -1;
		rt.parry = 0;
		store(player, 0);
		gather(player, rt);
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, BalisongConfig.STORM_TOTAL, 2, false, false, true));
		fx(player, Fx.START, player.getPos(), STORM, 0, List.of(), true);
		sound(player, player.getEyePos(), ModSounds.BALISONG_FLIP, 1f, 0.86f);
		for (LivingEntity target : Magnetics.around(player, player.getPos(), BalisongConfig.STORM_RADIUS + 1.5f, 4, true)) {
			Magnetics.lock(player, target, BalisongConfig.STORM_TOTAL);
		}
	}

	private static void storming(ServerPlayerEntity player, Runtime rt) {
		int tick = ++rt.storm, since = tick - BalisongConfig.STORM_FIRST, step = since / BalisongConfig.STORM_EVERY;
		if (since >= 0 && since % BalisongConfig.STORM_EVERY == 0 && step < BalisongConfig.STORM_SLASHES) {
			fx(player, Fx.ARC, player.getEyePos(), 3 + step, 0, List.of(), true);
			sound(player, player.getEyePos(), ModSounds.BALISONG_SLASH, 0.9f, 0.92f + 0.07f * step);
			List<LivingEntity> targets = Magnetics.around(player, player.getPos(), BalisongConfig.STORM_RADIUS, 3, true);
			for (LivingEntity target : targets) {
				// 멀리 있는 적은 칼바람에 말려 조금씩 안으로 들어온다
				Vec3d pull = Magnetics.flatDistance(player.getPos(), target) > 2.6 ? Magnetics.away(player.getPos(), target, Magnetics.flatLook(player)).multiply(-0.22).add(0, 0.06, 0) : Vec3d.ZERO;
				hurt(player, target, BalisongConfig.STORM_DAMAGE, 0.3f, pull, 0, rt.wrap > 0);
			}
			if (!targets.isEmpty()) {
				fx(player, Fx.HIT, player.getEyePos(), step % 2, 0, Magnetics.centers(targets), true);
				sound(player, Magnetics.center(targets.get(0)), ModSounds.BALISONG_HIT, 0.8f, 0.96f + 0.06f * step);
				player.heal(DeckConfig.HEAL_HIT);
			}
		}
		if (tick == BalisongConfig.STORM_STAB) {
			Vec3d at = player.getPos().add(Magnetics.flatLook(player).multiply(0.9));
			for (LivingEntity target : Magnetics.around(player, at, BalisongConfig.STORM_RADIUS, 3, true)) {
				hurt(player, target, BalisongConfig.STORM_STAB_DAMAGE, 0.5f, Magnetics.away(at, target, Magnetics.flatLook(player)).multiply(0.55).add(0, 0.42, 0), 3, rt.wrap > 0);
			}
			fx(player, Fx.STORM_END, at, BalisongConfig.STORM_RADIUS, 0, List.of(), true);
			sound(player, at, ModSounds.BALISONG_STAB, 1.2f, 0.82f);
			sound(player, at, ModSounds.BALISONG_OPEN_SNAP, 1.1f, 0.92f);
		}
		if (tick >= BalisongConfig.STORM_TOTAL) {
			rt.storm = -1;
		}
	}

	/** 칼을 접었다 펴면서 다음 마감으로 바꾼다. */
	public static void nextFinish(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.swapDelay >= 0 || rt.storm >= 0 || rt.cooldown > 2) {
			return;
		}
		rt.swapDelay = BalisongConfig.SWAP_AT;
		fx(player, Fx.START, player.getPos(), SWAP, 0, List.of(), false);
	}

	// ---- 틱 ----------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		bleed();
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			Runtime rt = RUNTIMES.get(player.getUuid());
			if (rt == null) {
				continue;
			}
			rt.cooldown = Math.max(0, rt.cooldown - 1);
			rt.parryRest = Math.max(0, rt.parryRest - 1);
			rt.whipRest = Math.max(0, rt.whipRest - 1);
			rt.riposte = Math.max(0, rt.riposte - 1);
			rt.wrap = Math.max(0, rt.wrap - 1);
			// 쏜 참격은 무기를 바꿔도 끝까지 날아간다
			rt.waves.removeIf(wave -> !player.isAlive() || advance(player, rt, wave));
			if (!usable(player)) {
				rt.hitDelay = rt.whipDelay = rt.swapDelay = rt.storm = -1;
				rt.parry = 0;
				continue;
			}
			if (rt.parry > 0) {
				deflect(player, rt);
				if (--rt.parry == 0) {
					store(player, 0);
				}
			}
			if (rt.hitDelay > 0 && --rt.hitDelay == 0) {
				land(player, rt);
			}
			if (rt.whipDelay > 0 && --rt.whipDelay == 0) {
				fire(player, rt);
			}
			if (rt.swapDelay > 0 && --rt.swapDelay == 0) {
				rt.swapDelay = -1;
				BalisongData d = BalisongData.read(player.getMainHandStack());
				d.finish = (d.finish + 1) % BalisongConfig.FINISHES;
				d.write(player.getMainHandStack());
			}
			if (rt.storm >= 0) {
				storming(player, rt);
			}
		}
	}

	private static void bleed() {
		for (Iterator<Map.Entry<LivingEntity, Bleed>> it = BLEEDING.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<LivingEntity, Bleed> entry = it.next();
			LivingEntity target = entry.getKey();
			Bleed b = entry.getValue();
			if (target.isRemoved() || !target.isAlive() || b.player.isRemoved() || b.ticks <= 0) {
				it.remove();
				continue;
			}
			if (b.ticks-- % BalisongConfig.BLEED_EVERY == 0 && Magnetics.canHurt(b.player, target)) {
				Magnetics.strike(b.player, target, BalisongConfig.BLEED_DAMAGE, 1f, null, 0, BLADE_DAMAGE);
			}
		}
	}

	private static void fx(ServerPlayerEntity player, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, BalisongData.read(player.getMainHandStack()).finish, pos, a, b, points, toSelf);
	}

	private static void sound(ServerPlayerEntity player, Vec3d at, SoundEvent sound, float volume, float pitch) {
		SoundGate.play(player.getServerWorld(), at, sound, SoundCategory.PLAYERS, volume, pitch);
	}

	/** 본인은 누른 순간 직접 들었으므로 다른 사람에게만 들려준다. */
	private static void others(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
	}
}
