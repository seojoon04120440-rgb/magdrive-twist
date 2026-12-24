package com.cardistry_deck.combat;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.network.ModPackets;
import com.cardistry_deck.network.ModPackets.Fx;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.SoundGate;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.combat.ChipRicochetHandler;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_pen.PenConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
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
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** 서버 쪽 전투 진행: 3단 콤보, 스프링 난사, 컷 캔슬, 아나콘다, 시빌 컷 시작과 틱. */
public final class FlourishHandler {
	public static final RegistryKey<DamageType> CARD_DAMAGE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, CardistryDeckMod.id("card"));
	private static final Map<UUID, Runtime> RUNTIMES = new HashMap<>();

	private FlourishHandler() {
	}

	/** 저장하지 않는 플레이어별 진행 상태. */
	private static final class Runtime {
		int cooldown;
		long lastSwing = -1000;
		/** 타격까지 남은 틱. -1 이면 없음. 크로스는 두 칸을 다 쓴다 */
		final int[] hits = {-1, -1};
		int combo;
		boolean springing;
		/** 펜 → 카드: 잔상 카드가 겹쳐 나가는 남은 틱, 그리고 펜으로 넘어간 뒤에도 쏠 수 있게 적어 둔 덱. */
		int echo;
		DeckData echoDeck;
		int springTicks;
		/** 아직 쏘지 않은 카드의 소수점 몫과, 지금까지 쏜 장 수 */
		float cards;
		int fired;
		float chargeRest;
		/** 홀로 백: 잇달아 맞힌 횟수와 마지막으로 맞힌 때. */
		int streak;
		long lastHit;
		AnacondaRelease snake;
		SybilCut sybil;
		final List<CardTrapEntity> traps = new ArrayList<>();
		String lastSync = "";
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(FlourishHandler::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> RUNTIMES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RUNTIMES.clear());
		EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
			if (tracked instanceof ServerPlayerEntity owner && CardistryDeckItem.isHeld(owner)) {
				ModPackets.sendSync(owner, viewer, DeckData.read(owner.getMainHandStack()));
			}
		});
	}

	private static Runtime runtime(ServerPlayerEntity player) {
		return RUNTIMES.computeIfAbsent(player.getUuid(), id -> new Runtime());
	}

	private static boolean usable(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && CardistryDeckItem.isHeld(player);
	}

	public static boolean isSpringing(ServerPlayerEntity player, ItemStack stack) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		return rt != null && rt.springing && player.getMainHandStack() == stack;
	}

	// ---- 덱 고르기 ----------------------------------------------------------

	/** GUI 에서 온 뒷면과 텐션을 새기고, 확정한 값을 그대로 돌려보낸다. */
	public static void customize(ServerPlayerEntity player, DeckData wanted) {
		if (!usable(player)) {
			return;
		}
		ItemStack stack = player.getMainHandStack();
		DeckData d = DeckData.read(stack);
		if (runtime(player).sybil == null && (d.backDesign != wanted.backDesign || d.springTension != wanted.springTension)) {
			boolean back = d.backDesign != wanted.backDesign;
			d.backDesign = wanted.backDesign;
			d.springTension = wanted.springTension;
			d.write(stack);
			player.getServerWorld().playSound(player, player.getX(), player.getEyeY(), player.getZ(), back ? ModSounds.CARD_SHUFFLE : ModSounds.CARD_SNAP, SoundCategory.PLAYERS, 0.5f, 1f);
		}
		ModPackets.sendSync(player, null, DeckData.read(stack));
	}

	// ---- 좌클릭 -----------------------------------------------------------

	public static void attack(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		if (rt.sybil != null) {
			return;
		}
		if (rt.springing) {
			cutCancel(player, rt);
			return;
		}
		// 네트워크 지연으로 조금 일찍 도착한 입력은 버리지 않는다
		if (rt.cooldown > 2) {
			return;
		}
		flush(player, rt);
		ItemStack stack = player.getMainHandStack();
		DeckData d = DeckData.read(stack);
		long now = player.getWorld().getTime();
		int carried = MomentumCore.carriedStep(player, Weapon.CARD);
		if (carried >= 0) {
			d.comboStep = carried;
		} else if (now - rt.lastSwing > DeckConfig.COMBO_RESET_TICKS || now < rt.lastSwing) {
			d.comboStep = 0;
		}
		int combo = d.comboStep, ticks = DeckConfig.ticks(combo, d.backDesign);
		rt.cooldown = ticks;
		rt.lastSwing = now;
		rt.combo = combo;
		rt.hits[0] = DeckConfig.COMBO_WINDUP[combo];
		rt.hits[1] = combo == 1 ? DeckConfig.CROSS_SECOND : -1;
		d.comboStep = (combo + 1) % 3;
		d.write(stack);
		MomentumCore.attacked(player, Weapon.CARD, d.comboStep);
		fx(player, Fx.SWING, player.getPos(), combo, ticks, List.of(), false);
		soundExcept(player, swingSound(combo), 0.9f, swingPitch(combo));
	}

	public static SoundEvent swingSound(int combo) {
		return combo == 2 ? ModSounds.CARD_SHUFFLE : ModSounds.CARD_FAN;
	}

	public static float swingPitch(int combo) {
		return combo == 1 ? 1.14f : 1f;
	}

	/** 다음 동작에 밀려 아직 안 들어간 타격을 지금 넣는다. */
	private static void flush(ServerPlayerEntity player, Runtime rt) {
		for (int i = 0; i < 2; i++) {
			if (rt.hits[i] >= 0) {
				rt.hits[i] = -1;
				land(player, rt, i);
			}
		}
	}

	private static void land(ServerPlayerEntity player, Runtime rt, int part) {
		int combo = rt.combo;
		DeckData d = DeckData.read(player.getMainHandStack());
		cutChips(player, DeckConfig.COMBO_ARC[combo]);
		float radius = DeckConfig.RADIUS + (combo == 2 && d.backDesign == DeckConfig.GOLD ? DeckConfig.GOLD_SNAP_RADIUS : 0f);
		List<LivingEntity> targets = Magnetics.sweep(player, radius, DeckConfig.COMBO_ARC[combo], 0f);
		Vec3d look = Magnetics.flatLook(player), focus = player.getPos().add(look.multiply(2.4));
		if (d.backDesign == DeckConfig.BLUE) {
			// 블루 백: 닿지 않은 적까지 앞으로 끌어온다
			List<LivingEntity> pulled = Magnetics.sweep(player, radius + DeckConfig.BLUE_RANGE, DeckConfig.COMBO_ARC[combo], 0f);
			pulled.removeAll(targets);
			for (LivingEntity target : pulled) {
				Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
				Magnetics.pull(target, focus, 0.5, 0.05);
			}
			if (!pulled.isEmpty()) {
				fx(player, Fx.PULL, focus.add(0, 1, 0), 0, 0, Magnetics.centers(pulled), true);
			}
		}
		if (targets.isEmpty()) {
			return;
		}
		int kills = 0;
		float damage = DeckConfig.BASE_DAMAGE * DeckConfig.COMBO_MULTIPLIER[combo];
		for (LivingEntity target : targets) {
			Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
			Vec3d push;
			if (combo == 2) {
				push = Magnetics.away(player.getPos(), target, look).multiply(0.60).add(0, 0.36, 0);
			} else {
				// 앞쪽 한곳으로 모아서 다음 카드가 여럿을 함께 베게 한다
				Vec3d to = focus.subtract(target.getPos());
				push = new Vec3d(to.x, 0, to.z).multiply(d.backDesign == DeckConfig.BLUE ? 0.26 : 0.12).add(0, 0.05, 0);
			}
			if (hurt(player, target, damage, d.backDesign, push, combo == 2 ? 3 : 1)) {
				kills++;
			}
		}
		fx(player, Fx.HIT, player.getPos(), combo, part, Magnetics.centers(targets), true);
		sound(player, combo == 2 ? ModSounds.CARD_BURST : ModSounds.CARD_HIT, combo == 2 ? 0.7f : 0.9f, combo == 2 ? 1.25f : 1f);
		player.heal(DeckConfig.HEAL_HIT * Math.min(2f, 1f + 0.25f * (targets.size() - 1)) * (combo == 1 ? 0.6f : 1f));
		int gain = Math.min(DeckConfig.CHARGE_CAP, DeckConfig.CHARGE_HIT + DeckConfig.CHARGE_EXTRA * (targets.size() - 1));
		addCharge(player, rt, (combo == 1 ? gain * 0.6f : gain) + kills * DeckConfig.CHARGE_KILL);
	}

	/** CHIP → CARD: 부채가 떠 있는 내 칩을 벤다. 칩은 네 갈래로 튄다. */
	private static void cutChips(ServerPlayerEntity player, float halfArc) {
		Vec3d eye = player.getEyePos(), look = player.getRotationVec(1f);
		double limit = Math.cos(Math.toRadians(Math.min(halfArc, 60f)));
		for (TrickChipEntity chip : ChipCombat.airborne(player)) {
			Vec3d to = chip.getPos().subtract(eye);
			if (to.length() < DeckConfig.CHIP_REACH && (to.length() < 1.5 || to.normalize().dotProduct(look) > limit)) {
				hitChip(player, chip);
				return; // 나머지 칩은 연쇄로 터진다
			}
		}
	}

	private static void hitChip(ServerPlayerEntity player, TrickChipEntity chip) {
		if (chip.airborne()) {
			MomentumCore.crossover(player, Crossover.CHIP_CARD, chip.getPos());
			ChipRicochetHandler.strike(player, chip, ChipRicochetHandler.CARD);
		}
	}

	/** 날아가는 카드가 이번 틱에 지나는 길에 칩이 있으면 꿰뚫는다. 카드는 멈추지 않는다. */
	public static void pierceChips(ServerPlayerEntity player, Vec3d from, Vec3d to) {
		for (TrickChipEntity chip : ChipCombat.airborne(player)) {
			Vec3d at = chip.getPos().add(0, 0.15, 0), line = to.subtract(from);
			double t = MathHelper.clamp(at.subtract(from).dotProduct(line) / Math.max(1e-6, line.lengthSquared()), 0, 1);
			if (from.add(line.multiply(t)).squaredDistanceTo(at) < 0.65 * 0.65) {
				hitChip(player, chip);
				return;
			}
		}
	}

	/** 뒷면 효과를 입혀 한 대 때린다. @return 이번에 쓰러졌는가 */
	static boolean hurt(ServerPlayerEntity player, LivingEntity target, float damage, int skin, Vec3d push, int hitstop) {
		boolean alive = target.isAlive(), crit = false;
		if (skin == DeckConfig.RED) {
			crit = player.getRandom().nextFloat() < DeckConfig.RED_CRIT;
		} else if (skin == DeckConfig.HOLO) {
			Runtime rt = runtime(player);
			long now = player.getWorld().getTime();
			rt.streak = now - rt.lastHit > DeckConfig.HOLO_RESET_TICKS || now < rt.lastHit ? 0 : rt.streak + 1;
			rt.lastHit = now;
			crit = player.getRandom().nextFloat() < Math.min(DeckConfig.HOLO_MAX, rt.streak * DeckConfig.HOLO_STEP);
		}
		if (crit) {
			damage *= skin == DeckConfig.HOLO ? DeckConfig.HOLO_CRIT_DAMAGE : DeckConfig.RED_CRIT_DAMAGE;
			fx(player, Fx.CRIT, Magnetics.center(target), 0, 0, List.of(), true);
		}
		boolean hit = Magnetics.strike(player, target, damage, skin == DeckConfig.TIGER ? DeckConfig.TIGER_PIERCE : 0f, push, hitstop, CARD_DAMAGE);
		if (hit && skin == DeckConfig.TIGER) {
			target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, DeckConfig.TIGER_SLOW_TICKS, 1, false, false, true), player);
		}
		return alive && !target.isAlive();
	}

	static void addCharge(ServerPlayerEntity player, float amount) {
		addCharge(player, runtime(player), amount);
	}

	private static void addCharge(ServerPlayerEntity player, Runtime rt, float amount) {
		ItemStack stack = player.getMainHandStack();
		if (!(stack.getItem() instanceof CardistryDeckItem) || rt.sybil != null) {
			return;
		}
		DeckData d = DeckData.read(stack);
		rt.chargeRest += amount * (d.backDesign == DeckConfig.GOLD ? DeckConfig.GOLD_CHARGE : 1f);
		int whole = (int) rt.chargeRest;
		rt.chargeRest -= whole;
		d.flourishCharge = Math.min(100, d.flourishCharge + whole);
		if (d.flourishCharge >= 100 && !d.readyNotified) {
			d.readyNotified = true;
			fx(player, Fx.READY, player.getPos(), 0, 0, List.of(), true);
			sound(player, ModSounds.CARD_READY, 0.8f, 1f);
		}
		d.write(stack);
	}

	// ---- 우클릭: 스프링 ------------------------------------------------------

	public static void spring(ServerPlayerEntity player, boolean hold) {
		Runtime rt = runtime(player);
		if (!hold) {
			if (rt.springing && !usable(player)) {
				abandon(player, rt);
			}
			if (rt.springing) {
				release(player, rt);
			}
			return;
		}
		if (!usable(player) || rt.springing || rt.sybil != null || rt.snake != null || rt.cooldown > 3) {
			return;
		}
		flush(player, rt);
		rt.springing = true;
		rt.springTicks = 0;
		rt.cards = 0;
		writeSpring(player, rt);
		if (MomentumCore.carriedStep(player, Weapon.CARD) >= 0 && MomentumCore.lastWeapon(player) == Weapon.PEN) {
			// 펜을 돌리던 손으로 곧바로 쏟으면 회전이 카드에 옮겨붙는다
			startEcho(player, rt);
			MomentumCore.attacked(player, Weapon.CARD, DeckData.read(player.getMainHandStack()).comboStep);
		}
	}

	private static void startEcho(ServerPlayerEntity player, Runtime rt) {
		rt.echo = PenConfig.ECHO_TICKS;
		MomentumCore.crossover(player, Crossover.PEN_CARD, player.getEyePos().add(player.getRotationVec(1f).multiply(1.4)).add(0, -0.2, 0));
	}

	/** 쏟던 중에 무기를 바꿨다. 펜으로 바꿨으면 남은 카드가 잔상으로 마저 나간다. */
	private static void abandon(ServerPlayerEntity player, Runtime rt) {
		if (rt.springTicks >= DeckConfig.SPRING_START_DELAY && rt.echoDeck != null && Weapon.of(player.getMainHandStack()) == Weapon.PEN) {
			startEcho(player, rt);
			rt.cards = 0;
		}
		rt.springing = false;
		rt.springTicks = 0;
	}

	/** 펜을 든 동안 매 틱 부른다: 스프링에서 넘어온 잔상 연사. */
	public static void echoSpring(ServerPlayerEntity player) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		if (rt == null || rt.echo <= 0 || rt.echoDeck == null || rt.springing) {
			return;
		}
		rt.echo--;
		rt.cards += DeckConfig.cardRate(rt.echoDeck.springTension) / 20f;
		fire(player, rt, rt.echoDeck, true);
	}

	private static void writeSpring(ServerPlayerEntity player, Runtime rt) {
		ItemStack stack = player.getMainHandStack();
		if (stack.getItem() instanceof CardistryDeckItem) {
			DeckData d = DeckData.read(stack);
			d.isSpringing = rt.springing;
			d.springTicks = rt.springing ? rt.springTicks : 0;
			d.write(stack);
		}
	}

	private static void tickSpring(ServerPlayerEntity player, Runtime rt) {
		rt.springTicks++;
		writeSpring(player, rt);
		if (rt.springTicks < DeckConfig.SPRING_START_DELAY) {
			return;
		}
		DeckData d = DeckData.read(player.getMainHandStack());
		rt.echoDeck = d;
		rt.echo = Math.max(0, rt.echo - 1);
		rt.cards += DeckConfig.cardRate(d.springTension) / 20f;
		fire(player, rt, d, false);
	}

	/** 모인 만큼 카드를 쏜다. ghosts = 잔상만 쏜다 */
	private static void fire(ServerPlayerEntity player, Runtime rt, DeckData d, boolean ghosts) {
		int tension = d.springTension;
		if (rt.cards < 1f) {
			return;
		}
		// 앞쪽의 적들에게 카드를 번갈아 나눠 준다
		Vec3d eye = player.getEyePos(), look = player.getRotationVec(1f);
		List<LivingEntity> foes = Magnetics.sweep(player, DeckConfig.CARD_RANGE, 24f, 0f);
		foes.sort((a, b) -> Double.compare(a.squaredDistanceTo(player), b.squaredDistanceTo(player)));
		Vec3d right = look.crossProduct(new Vec3d(0, 1, 0));
		right = right.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, player.getYaw() + 90) : right.normalize();
		// 떠 있는 내 칩이 앞에 있으면 두 장에 한 장은 칩을 노린다
		TrickChipEntity chip = ChipCombat.airborne(player).stream().filter(c -> c.getPos().subtract(eye).normalize().dotProduct(look) > 0.80 && c.squaredDistanceTo(player) < 15 * 15).findFirst().orElse(null);
		Vec3d up = right.crossProduct(look), from = eye.add(look.multiply(0.55)).add(up.multiply(-0.24));
		while (rt.cards >= 1f) {
			rt.cards--;
			int i = rt.fired++;
			Vec3d aim = foes.isEmpty() ? eye.add(look.multiply(10)) : Magnetics.center(foes.get(i % Math.min(foes.size(), 8)));
			boolean atChip = chip != null && i % 2 == 0;
			if (atChip) {
				// 칩이 움직이는 만큼 앞을 겨눈다
				double flight = chip.getPos().distanceTo(from) / DeckConfig.cardSpeed(tension);
				aim = chip.getPos().add(chip.getVelocity().multiply(flight)).add(0, 0.15, 0);
			}
			Vec3d direction = aim.subtract(from).normalize();
			// 황금각으로 돌려서 활의 방향이 고르게 퍼진다
			double angle = i * 2.39996, spread = DeckConfig.cardSpread(tension) * (0.55 + 0.45 * player.getRandom().nextDouble());
			// 가까운 적에게는 덜 휘어야 빗나가지 않는다
			spread *= atChip ? 0.12 : MathHelper.clamp(aim.distanceTo(from) / 7.0, 0.25, 1.0);
			Vec3d side = right.multiply(Math.cos(angle) * spread).add(up.multiply((Math.sin(angle) * 0.55 + 0.45) * spread));
			float damage = DeckConfig.cardDamage(tension) * (1f + 0.35f * Math.min(1f, rt.springTicks / (float) DeckConfig.SPRING_FULL));
			if (!ghosts) {
				player.getWorld().spawnEntity(new PlayingCardEntity(player.getWorld(), player, from, direction.multiply(DeckConfig.cardSpeed(tension)), side, d.backDesign, (i * 7 + 3) % 52, damage, 0f));
			}
			if (ghosts || rt.echo > 0) {
				// 잔상은 반대쪽으로 휘어 두 겹의 나선을 그린다
				player.getWorld().spawnEntity(new PlayingCardEntity(player.getWorld(), player, from, direction.multiply(DeckConfig.cardSpeed(tension) * 1.12), side.multiply(-0.85), d.backDesign, (i * 11 + 5) % 52, damage * PenConfig.ECHO_DAMAGE, 0f).asEcho());
			}
		}
	}

	/** 날아간 카드가 맞았다. */
	public static void cardHit(ServerPlayerEntity player, LivingEntity target, PlayingCardEntity card) {
		int skin = card.skin();
		Magnetics.lock(player, target, DeckConfig.CARD_LOCK);
		Vec3d push = card.getVelocity().multiply(1, 0, 1).normalize().multiply(skin == DeckConfig.BLUE ? -0.10 : 0.10).add(0, 0.02, 0);
		boolean killed = hurt(player, target, card.damage(), skin, push, 0);
		player.heal(DeckConfig.HEAL_CARD);
		addCharge(player, DeckConfig.CHARGE_CARD + (killed ? DeckConfig.CHARGE_KILL : 0));
		SoundGate.play(player.getServerWorld(), Magnetics.center(target), ModSounds.CARD_LAND, SoundCategory.PLAYERS, 0.5f, 1.15f + player.getRandom().nextFloat() * 0.2f);
	}

	/** 날아간 카드가 벽이나 바닥에 닿았다. 바닥이면 가끔 함정이 된다. */
	public static void cardLanded(ServerPlayerEntity player, PlayingCardEntity card, BlockHitResult hit) {
		if (!card.echo() && hit.getSide() == Direction.UP && player.getRandom().nextFloat() < DeckConfig.TRAP_CHANCE) {
			trap(player, hit.getPos(), card.skin());
		}
	}

	static void trap(ServerPlayerEntity player, Vec3d at, int skin) {
		Runtime rt = runtime(player);
		rt.traps.removeIf(trap -> trap.isRemoved());
		if (rt.traps.size() >= DeckConfig.TRAP_LIMIT) {
			// 꽉 차면 다 쓰고 누워 있는 것부터 치운다
			CardTrapEntity old = rt.traps.stream().filter(trap -> !trap.active()).findFirst().orElse(null);
			if (old == null) {
				return;
			}
			old.discard();
			rt.traps.remove(old);
		}
		if (rt.traps.stream().anyMatch(trap -> trap.squaredDistanceTo(at) < 0.8)) {
			return;
		}
		CardTrapEntity trap = new CardTrapEntity(player.getWorld(), player, at.x, at.y + 0.01, at.z, skin);
		rt.traps.add(trap);
		player.getWorld().spawnEntity(trap);
	}

	/** 중심에서 reach 안에 있는 내 함정을 거두어 자리를 돌려준다. 가까운 것부터 늘어놓는다. 큐브의 말뚝과 칩의 도미노가 쓴다. */
	public static List<Vec3d> takeTraps(ServerPlayerEntity player, Vec3d center, double reach) {
		Runtime rt = RUNTIMES.get(player.getUuid());
		if (rt == null) {
			return new ArrayList<>();
		}
		List<CardTrapEntity> near = new ArrayList<>(rt.traps);
		near.removeIf(trap -> trap.isRemoved() || trap.squaredDistanceTo(center) > reach * reach);
		near.sort((a, b) -> Double.compare(a.squaredDistanceTo(center), b.squaredDistanceTo(center)));
		List<Vec3d> out = new ArrayList<>();
		for (CardTrapEntity trap : near) {
			out.add(trap.getPos());
			trap.discard();
			rt.traps.remove(trap);
		}
		return out;
	}

	private static void stopSpring(ServerPlayerEntity player, Runtime rt) {
		rt.springing = false;
		rt.springTicks = 0;
		writeSpring(player, rt);
	}

	/** 떼면 그동안 쏟은 카드가 아나콘다가 되어 덮친다. */
	private static void release(ServerPlayerEntity player, Runtime rt) {
		int ticks = rt.springTicks;
		stopSpring(player, rt);
		if (!usable(player) || ticks < DeckConfig.RELEASE_MIN) {
			return;
		}
		float charge = Math.min(1f, ticks / (float) DeckConfig.SPRING_FULL);
		rt.snake = new AnacondaRelease(player, DeckData.read(player.getMainHandStack()), charge);
		rt.cooldown = DeckConfig.SNAKE_TICKS;
	}

	/** 쏟는 중의 좌클릭: 발사를 끊고 앞 180도에 카드 장막을 친다. */
	private static void cutCancel(ServerPlayerEntity player, Runtime rt) {
		float charge = Math.min(1f, rt.springTicks / (float) DeckConfig.SPRING_FULL);
		stopSpring(player, rt);
		rt.cooldown = DeckConfig.CUT_TICKS;
		cutChips(player, 90f);
		MomentumCore.gain(player, DeckConfig.CUT_MOMENTUM);
		MomentumCore.attacked(player, Weapon.CARD, DeckData.read(player.getMainHandStack()).comboStep);
		DeckData d = DeckData.read(player.getMainHandStack());
		Vec3d look = Magnetics.flatLook(player);
		List<LivingEntity> targets = Magnetics.sweep(player, DeckConfig.CUT_RADIUS, 90f, 0f);
		int kills = 0;
		for (LivingEntity target : targets) {
			Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
			Vec3d push = Magnetics.away(player.getPos(), target, look).multiply(DeckConfig.CUT_KNOCKBACK).add(0, 0.30, 0);
			if (hurt(player, target, 6f + 7f * charge, d.backDesign, push, 2)) {
				kills++;
			}
		}
		// 장막은 날아오는 화살도 쳐낸다
		for (ProjectileEntity shot : player.getWorld().getEntitiesByClass(ProjectileEntity.class, player.getBoundingBox().expand(DeckConfig.CUT_RADIUS),
				p -> !(p instanceof PlayingCardEntity) && p.getOwner() != player && p.getPos().subtract(player.getPos()).dotProduct(look) > -0.3)) {
			shot.setVelocity(shot.getVelocity().multiply(-0.35).add(0, 0.12, 0));
			shot.velocityModified = true;
			shot.setOwner(player);
		}
		fx(player, Fx.CUT, player.getPos(), charge, 0, Magnetics.centers(targets), false);
		if (!targets.isEmpty()) {
			fx(player, Fx.HIT, player.getPos(), 2, 0, Magnetics.centers(targets), true);
			player.heal(DeckConfig.HEAL_HIT * 2);
			addCharge(player, rt, Math.min(DeckConfig.CHARGE_CAP, DeckConfig.CHARGE_HIT + DeckConfig.CHARGE_EXTRA * (targets.size() - 1)) + kills * DeckConfig.CHARGE_KILL);
		}
		soundExcept(player, ModSounds.CARD_CURTAIN, 1f, 1f);
	}

	// ---- 궁극기 ------------------------------------------------------------

	public static void startSybil(ServerPlayerEntity player) {
		if (!usable(player)) {
			return;
		}
		Runtime rt = runtime(player);
		ItemStack stack = player.getMainHandStack();
		if (rt.sybil != null || DeckData.read(stack).flourishCharge < 100) {
			return;
		}
		if (rt.springing) {
			stopSpring(player, rt);
		}
		player.stopUsingItem();
		rt.hits[0] = rt.hits[1] = -1;
		DeckData d = DeckData.read(stack);
		d.comboStep = 0;
		d.write(stack);
		rt.sybil = new SybilCut(player, d.backDesign);
	}

	// ---- 틱 ----------------------------------------------------------------

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : List.copyOf(server.getPlayerManager().getPlayerList())) {
			Runtime rt = RUNTIMES.get(player.getUuid());
			if (rt == null) {
				if (!CardistryDeckItem.isHeld(player)) {
					continue;
				}
				rt = runtime(player);
			}
			tickPlayer(player, rt);
		}
	}

	private static void tickPlayer(ServerPlayerEntity player, Runtime rt) {
		rt.cooldown = Math.max(0, rt.cooldown - 1);
		// 이미 던진 뱀은 무기를 바꿔도 끝까지 간다
		if (rt.snake != null && (!player.isAlive() || rt.snake.step(player))) {
			rt.snake = null;
		}
		if (!usable(player)) {
			if (rt.sybil != null) {
				fx(player, Fx.SYBIL_CANCEL, player.getPos(), 0, 0, List.of(), true);
				rt.sybil = null;
			}
			if (rt.springing) {
				abandon(player, rt);
			}
			rt.hits[0] = rt.hits[1] = -1;
			rt.lastSync = "";
			return;
		}
		for (int i = 0; i < 2; i++) {
			if (rt.hits[i] > 0 && --rt.hits[i] == 0) {
				rt.hits[i] = -1;
				land(player, rt, i);
			}
		}
		if (rt.springing) {
			tickSpring(player, rt);
		}
		if (rt.sybil != null) {
			boolean done = rt.sybil.step(player);
			if (done || rt.sybil.tick == 1) {
				DeckData d = DeckData.read(player.getMainHandStack());
				if (done) {
					rt.sybil = null;
					rt.cooldown = 4;
				}
				d.flourishCharge = 0;
				d.readyNotified = false;
				d.write(player.getMainHandStack());
			}
		}
		DeckData d = DeckData.read(player.getMainHandStack());
		String key = d.backDesign + "|" + d.springTension + "|" + d.flourishCharge + "|" + d.comboStep + "|" + d.isSpringing + "|" + d.springTicks / 5;
		if (!key.equals(rt.lastSync)) {
			rt.lastSync = key;
			ModPackets.sendSync(player, null, d);
		}
	}

	// ---- 도우미 -------------------------------------------------------------

	static Vec3d clipped(ServerPlayerEntity player, Vec3d from, Vec3d to) {
		BlockHitResult hit = player.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
		return hit.getType() == HitResult.Type.MISS ? to : hit.getPos().subtract(to.subtract(from).normalize().multiply(0.3));
	}

	static void fx(ServerPlayerEntity player, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		ModPackets.sendFx(player, fx, pos, a, b, points, toSelf);
	}

	static void sound(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
		player.getServerWorld().playSound(null, player.getX(), player.getBodyY(0.6), player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch + (player.getRandom().nextFloat() - 0.5f) * 0.08f);
	}

	/** 조작한 사람은 제 화면에서 먼저 듣는다. */
	private static void soundExcept(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
		player.getServerWorld().playSound(player, player.getX(), player.getBodyY(0.6), player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
	}
}
