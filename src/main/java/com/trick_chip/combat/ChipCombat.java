package com.trick_chip.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.ChipConfig;
import com.trick_chip.TrickChipMod;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.item.ChipData;
import com.trick_chip.item.TrickChipItem;
import com.trick_chip.network.ModPackets;
import com.trick_chip.network.ModPackets.Fx;
import com.trick_chip.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/** 서버 쪽 진행: 스냅 콤보, 토스와 회수, 바닥 도미노, 올인. 도탄은 ChipRicochetHandler 가 맡는다. */
public final class ChipCombat {
	public static final RegistryKey<DamageType> CHIP_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, TrickChipMod.id("chip"));
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

	private ChipCombat() {
	}

	private static final class Runtime {
		int cooldown, hitDelay = -1, combo;
		/** 누른 순간 겨냥하고 있던 칩과 그때 스윗스팟이었는지. 손이 나가는 두세 틱 때문에 놓치지 않게 한다. */
		TrickChipEntity aimed;
		boolean aimedSweet;
		long lastSwing = -1000;
		int tossCooldown, tossIndex;
		long lastToss = -1000;
		final List<TrickChipEntity> chips = new ArrayList<>();
		/** 도미노: 남은 틱과 자리. */
		final List<Domino> dominoes = new ArrayList<>();
		/** 올인의 진행 틱. -1 이면 없음 */
		int allIn = -1;
		final List<TrickChipEntity> allInChips = new ArrayList<>();
	}

	private static final class Domino {
		float ticks;
		final Vec3d at;
		final int skin;

		Domino(float ticks, Vec3d at, int skin) {
			this.ticks = ticks;
			this.at = at;
			this.skin = skin;
		}
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(ChipCombat::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNTIMES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNTIMES.clear();
			ChipRicochetHandler.clear();
		});
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		return RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && TrickChipItem.isHeld(player);
	}

	/** 이 플레이어가 띄운 칩 가운데 아직 공중에 있는 것. */
	public static List<TrickChipEntity> airborne(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		if (rt == null || rt.chips.isEmpty()) {
			return List.of();
		}
		List<TrickChipEntity> out = new ArrayList<>();
		for (TrickChipEntity chip : rt.chips) {
			if (chip.airborne()) {
				out.add(chip);
			}
		}
		return out;
	}

	// ---- 좌클릭: 스냅 -------------------------------------------------------

	public static void snap(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		if (rt.cooldown > 2 || rt.allIn >= 0) {
			return;
		}
		if (rt.hitDelay >= 0) {
			land(player, rt);
		}
		ItemStack stack = player.getMainHandStack();
		long now = player.getWorld().getTime();
		int carried = MomentumCore.carriedStep(player, Weapon.CHIP), combo = ChipData.combo(stack);
		if (carried >= 0) {
			combo = carried;
		} else if (now - rt.lastSwing > ChipConfig.COMBO_RESET_TICKS || now < rt.lastSwing) {
			combo = 0;
		}
		int ticks = ticks(combo, ChipData.skin(stack));
		rt.cooldown = ticks;
		rt.lastSwing = now;
		rt.combo = combo;
		rt.hitDelay = ChipConfig.SNAP_WINDUP[combo];
		rt.aimed = aimedChip(player, player.getEyePos(), player.getRotationVec(1f));
		rt.aimedSweet = rt.aimed != null && rt.aimed.sweet();
		int next = (combo + 1) % 3;
		ChipData.setCombo(stack, next);
		MomentumCore.attacked(player, Weapon.CHIP, next);
		fx(player, Fx.SNAP, ChipData.skin(stack), player.getPos(), combo, ticks, List.of(), false);
		player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), snapSound(combo), SoundCategory.PLAYERS, 0.8f, snapPitch(combo));
	}

	public static int ticks(int combo, int skin) {
		return Math.max(5, Math.round(ChipConfig.SNAP_TICKS[combo] * (skin == DeckConfig.BLUE ? 0.88f : 1f)));
	}

	public static SoundEvent snapSound(int combo) {
		return combo == 2 ? ModSounds.CHIP_SPREAD : ModSounds.CHIP_SNAP;
	}

	public static float snapPitch(int combo) {
		return combo == 1 ? 1.08f : 1f;
	}

	private static void land(ServerPlayerEntity player, Runtime rt) {
		rt.hitDelay = -1;
		int combo = rt.combo, skin = ChipData.skin(player.getMainHandStack());
		Vec3d eye = player.getEyePos(), look = player.getRotationVec(1f);
		// 떠 있는 칩을 겨냥했으면 그 칩을 맞힌다
		TrickChipEntity aimed = rt.aimed != null && rt.aimed.airborne() ? rt.aimed : aimedChip(player, eye, look);
		boolean sweet = aimed != null && (aimed.sweet() || aimed == rt.aimed && rt.aimedSweet);
		rt.aimed = null;
		if (aimed != null) {
			fx(player, Fx.HIT, skin, eye.add(look.multiply(0.6)).add(0, -0.2, 0), combo, 1, List.of(aimed.getPos()), true);
			ChipRicochetHandler.strike(player, aimed, sweet ? ChipRicochetHandler.SWEET : ChipRicochetHandler.NORMAL);
		}
		List<LivingEntity> targets = combo == 2 ? Magnetics.sweep(player, ChipConfig.SPREAD_RANGE, ChipConfig.SPREAD_ARC, 0f) : Magnetics.sweep(player, ChipConfig.SWEEP_RANGE, ChipConfig.SWEEP_ARC, 0f);
		LivingEntity far = combo == 2 || aimed != null ? null : aimedFoe(player, eye, look);
		if (far != null && !targets.contains(far)) {
			targets.add(far);
		}
		if (targets.isEmpty()) {
			return;
		}
		Vec3d flat = Magnetics.flatLook(player), focus = player.getPos().add(flat.multiply(2.4));
		for (LivingEntity target : targets) {
			Vec3d push = combo == 2 ? Magnetics.away(player.getPos(), target, flat).multiply(0.55).add(0, 0.34, 0) : target == far ? new Vec3d(0, 0.04, 0)
					: new Vec3d(focus.x - target.getX(), 0, focus.z - target.getZ()).multiply(0.12).add(0, 0.05, 0);
			hurt(player, target, (combo == 2 ? ChipConfig.SPREAD_DAMAGE : ChipConfig.SNAP_DAMAGE) * (target == far ? 1.15f : 1f), skin, push, combo == 2 ? 2 : 1);
		}
		fx(player, Fx.HIT, skin, eye.add(look.multiply(0.6)).add(0, -0.2, 0), combo, 0, Magnetics.centers(targets), true);
		SoundGate.play(player.getServerWorld(), Magnetics.center(targets.get(0)), ModSounds.CHIP_HIT, SoundCategory.PLAYERS, 0.9f, combo == 2 ? 0.92f : 1f);
		player.heal(DeckConfig.HEAL_HIT * Math.min(2f, 1f + 0.25f * (targets.size() - 1)));
	}

	/** 덱 스킨의 성질을 입혀 한 대 때린다. */
	static void hurt(ServerPlayerEntity player, LivingEntity target, float damage, int skin, Vec3d push, int hitstop) {
		Magnetics.lock(player, target, ChipConfig.LOCK_TICKS);
		if (skin == DeckConfig.RED && player.getRandom().nextFloat() < 0.20f) {
			damage *= 1.5f;
		} else if (skin == DeckConfig.HOLO && player.getRandom().nextFloat() < 0.15f + 0.002f * MomentumCore.momentum(player)) {
			damage *= 1.5f;
		}
		if (Magnetics.strike(player, target, damage, ChipConfig.pierce(skin), push, hitstop, CHIP_DAMAGE) && skin == DeckConfig.TIGER) {
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, DeckConfig.TIGER_SLOW_TICKS, 1, false, false, true), player);
		}
	}

	/** 조준선에서 AIM_RADIUS 안에 있는 가장 가까운 칩. */
	private static TrickChipEntity aimedChip(ServerPlayerEntity player, Vec3d eye, Vec3d look) {
		TrickChipEntity best = null;
		double bestOff = Double.MAX_VALUE;
		for (TrickChipEntity chip : airborne(player)) {
			Vec3d to = chip.getPos().add(0, 0.15, 0).subtract(eye);
			double along = to.dotProduct(look), off = to.subtract(look.multiply(along)).length();
			// 멀리 있는 칩은 화면에서 작아지므로 조금 너그럽게 본다
			double allowed = ChipConfig.AIM_RADIUS + Math.max(0, along) * 0.03;
			if (along > -0.3 && along < ChipConfig.AIM_RANGE && off < allowed && off / allowed < bestOff && ChipRicochetHandler.clear(player, eye, chip.getPos())) {
				best = chip;
				bestOff = off / allowed;
			}
		}
		return best;
	}

	private static LivingEntity aimedFoe(ServerPlayerEntity player, Vec3d eye, Vec3d look) {
		LivingEntity best = null;
		double bestDistance = ChipConfig.SNAP_RANGE * ChipConfig.SNAP_RANGE;
		for (LivingEntity target : player.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().stretch(look.multiply(ChipConfig.SNAP_RANGE)).expand(1), t -> Magnetics.canHurt(player, t))) {
			double d = target.squaredDistanceTo(player);
			if (d < bestDistance && Magnetics.aimedAt(player, target, ChipConfig.SNAP_RANGE) && player.canSee(target)) {
				best = target;
				bestDistance = d;
			}
		}
		return best;
	}

	// ---- 우클릭: 토스와 회수 ---------------------------------------------------

	/** @param stack 던지는 손의 칩. 왼손에 들고 있어도 던질 수 있다 */
	public static void toss(ServerPlayerEntity player, ItemStack stack) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		Runtime rt = runtime(player);
		rt.chips.removeIf(TrickChipEntity::isRemoved);
		if (rt.tossCooldown > 0 || rt.chips.size() >= ChipConfig.MAX_CHIPS || rt.allIn >= 0) {
			return;
		}
		long now = player.getWorld().getTime();
		// 잠깐 쉬었다 던지면 대형을 처음부터 다시 만든다
		if (now - rt.lastToss > 16 || now < rt.lastToss) {
			rt.tossIndex = 0;
		}
		int index = rt.tossIndex++ % 3;
		rt.lastToss = now;
		rt.tossCooldown = rt.tossIndex % 3 == 0 ? ChipConfig.TOSS_REST : ChipConfig.TOSS_COOLDOWN;
		boolean pulse = MomentumCore.inPulse(player);
		TrickChipEntity chip = launch(player, ChipData.skin(stack), index, pulse);
		rt.chips.add(chip);
		if (pulse) {
			MomentumCore.crossover(player, Crossover.CUBE_CHIP, chip.getPos());
		}
		fx(player, Fx.TOSS, ChipData.skin(stack), player.getPos(), index, 0, List.of(), false);
		SoundGate.play(player.getServerWorld(), player.getEyePos(), ModSounds.CHIP_TOSS, SoundCategory.PLAYERS, 0.8f, 1f + 0.06f * index);
	}

	/** 앞으로 포물선을 그리게 띄운다. 둘째와 셋째는 좌우로 벌어져 삼각형이 된다. */
	private static TrickChipEntity launch(ServerPlayerEntity player, int skin, int index, boolean pulse) {
		Vec3d flat = Magnetics.flatLook(player), right = new Vec3d(-flat.z, 0, flat.x), look = player.getRotationVec(1f), motion = MomentumCore.motion(player);
		double side = index == 0 ? 0 : index == 1 ? -0.055 : 0.055, boost = pulse ? ChipConfig.PULSE_SPEED : 1;
		Vec3d velocity = flat.multiply(ChipConfig.TOSS_FORWARD * boost * (1 - 0.35 * Math.max(0, look.y))).add(right.multiply(side))
				.add(0, (ChipConfig.TOSS_UP + (index == 0 ? 0.03 : 0) + 0.18 * look.y) * (pulse ? 1.08 : 1), 0)
				.add(motion.x * ChipConfig.INHERIT, Math.max(-0.05, motion.y) * ChipConfig.INHERIT_UP, motion.z * ChipConfig.INHERIT);
		Vec3d at = player.getEyePos().add(flat.multiply(0.55)).add(right.multiply(0.18 + side * 2)).add(0, -0.25, 0);
		TrickChipEntity chip = new TrickChipEntity(player.getWorld(), player, at, velocity, skin, pulse);
		player.getWorld().spawnEntity(chip);
		return chip;
	}

	public static void recall(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		boolean any = false;
		for (TrickChipEntity chip : rt.chips) {
			if (!chip.isRemoved() && chip.state() != TrickChipEntity.RETURNING) {
				chip.comeBack();
				any = true;
			}
		}
		if (any) {
			fx(player, Fx.RECALL, 0, player.getPos(), 0, 0, List.of(), false);
		}
	}

	public static void graze(ServerPlayerEntity player, LivingEntity target, TrickChipEntity chip) {
		hurt(player, target, ChipConfig.RETURN_DAMAGE, chip.skin(), null, 0);
		SoundGate.play(player.getServerWorld(), chip.getPos(), ModSounds.CHIP_HIT, SoundCategory.PLAYERS, 0.5f, 1.25f);
	}

	public static void caught(ServerPlayerEntity player, TrickChipEntity chip) {
		fx(player, Fx.CATCH, chip.skin(), chip.getPos(), 0, 0, List.of(), true);
		SoundGate.play(player.getServerWorld(), player.getEyePos(), ModSounds.CHIP_CATCH, SoundCategory.PLAYERS, 0.6f, 1f);
	}

	// ---- 바닥: 함정 도미노 ----------------------------------------------------

	/** 칩이 땅에 떨어졌다. 카드 함정에 닿으면 이웃한 함정까지 차례로 터진다. */
	public static void landed(ServerPlayerEntity player, TrickChipEntity chip) {
		SoundGate.play(player.getServerWorld(), chip.getPos(), ModSounds.CHIP_LAND, SoundCategory.PLAYERS, 0.7f, 1f);
		Vec3d last = chip.getPos();
		List<Vec3d> first = FlourishHandler.takeTraps(player, last, ChipConfig.DOMINO_REACH);
		if (first.isEmpty()) {
			return;
		}
		Runtime rt = runtime(player);
		List<Vec3d> line = new ArrayList<>(first);
		// 이어진 함정을 가까운 것부터 따라간다
		for (int i = 0; i < line.size() && line.size() < 16; i++) {
			line.addAll(FlourishHandler.takeTraps(player, line.get(i), ChipConfig.DOMINO_LINK));
		}
		for (int i = 0; i < line.size(); i++) {
			rt.dominoes.add(new Domino(1 + i * ChipConfig.DOMINO_TICKS, line.get(i), chip.skin()));
		}
		chip.comeBack();
	}

	private static void domino(ServerPlayerEntity player, Domino d) {
		for (LivingEntity target : Magnetics.around(player, d.at, ChipConfig.DOMINO_RADIUS, 2, false)) {
			hurt(player, target, ChipConfig.DOMINO_DAMAGE, d.skin, Magnetics.away(d.at, target, Magnetics.flatLook(player)).multiply(0.12).add(0, 0.26, 0), 0);
		}
		fx(player, Fx.DOMINO, d.skin, d.at, ChipConfig.DOMINO_RADIUS, 0, List.of(), true);
		SoundGate.play(player.getServerWorld(), d.at, ModSounds.CHIP_BURST, SoundCategory.PLAYERS, 0.8f, 1.15f);
	}

	// ---- 올인 --------------------------------------------------------------

	/** 모멘텀 100을 모두 걸어 칩 셋을 띄우고, 정점에서 하나씩 네 갈래로 터뜨린다. */
	public static void allIn(ServerPlayerEntity player) {
		Runtime rt = runtime(player);
		if (!usable(player) || rt.allIn >= 0 || MomentumCore.momentum(player) < 100f) {
			return;
		}
		MomentumCore.spend(player);
		player.stopUsingItem();
		rt.allIn = 0;
		rt.hitDelay = -1;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, ChipConfig.ALL_IN_TOTAL + 5, 1, false, false, true));
		int skin = ChipData.skin(player.getMainHandStack());
		fx(player, Fx.ALL_IN, skin, player.getPos(), 0, 0, List.of(), true);
		SoundGate.play(player.getServerWorld(), player.getEyePos(), ModSounds.CHIP_ALL_IN, SoundCategory.PLAYERS, 1f, 1f);
	}

	private static void tickAllIn(ServerPlayerEntity player, Runtime rt) {
		int tick = ++rt.allIn, skin = ChipData.skin(player.getMainHandStack());
		if (tick == ChipConfig.ALL_IN_THROW) {
			for (int i = 0; i < 3; i++) {
				TrickChipEntity chip = launch(player, skin, i, true);
				rt.allInChips.add(chip);
			}
			for (LivingEntity target : Magnetics.around(player, player.getPos(), 10, 5, true)) {
				Magnetics.lock(player, target, 40);
			}
		}
		int shot = tick - ChipConfig.ALL_IN_FIRE;
		if (shot >= 0 && shot % 3 == 0 && shot / 3 < rt.allInChips.size()) {
			TrickChipEntity chip = rt.allInChips.get(shot / 3);
			if (chip.airborne()) {
				ChipRicochetHandler.strike(player, chip, ChipRicochetHandler.CARD);
			}
		}
		if (tick >= ChipConfig.ALL_IN_TOTAL) {
			rt.allIn = -1;
			rt.allInChips.clear();
			rt.cooldown = 3;
		}
	}

	// ---- 틱 ----------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			Runtime rt = RUNTIMES.get(player.getUuid());
			if (rt == null) {
				continue;
			}
			rt.cooldown = Math.max(0, rt.cooldown - 1);
			rt.tossCooldown = Math.max(0, rt.tossCooldown - 1);
			rt.chips.removeIf(TrickChipEntity::isRemoved);
			for (Iterator<Domino> it = rt.dominoes.iterator(); it.hasNext(); ) {
				Domino d = it.next();
				if (--d.ticks <= 0) {
					it.remove();
					domino(player, d);
				}
			}
			if (!usable(player)) {
				// 던지고 바로 무기를 바꿔도 칩은 그대로 떠 있다. 올인만 끊긴다
				rt.hitDelay = -1;
				if (rt.allIn >= 0) {
					rt.allInChips.forEach(TrickChipEntity::comeBack);
					rt.allInChips.clear();
					rt.allIn = -1;
				}
				continue;
			}
			if (rt.hitDelay > 0 && --rt.hitDelay == 0) {
				land(player, rt);
			}
			if (rt.allIn >= 0) {
				tickAllIn(player, rt);
			}
		}
		ChipRicochetHandler.tick();
	}

	static void fx(ServerPlayerEntity player, Fx fx, int skin, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, skin, pos, a, b, points, toSelf);
	}
}
