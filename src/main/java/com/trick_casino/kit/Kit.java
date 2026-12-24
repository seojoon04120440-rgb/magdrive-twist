package com.trick_casino.kit;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/** 트릭 도구: 표식 카드, 연막탄, 조커 카드, 카드 발판. 손에 들고 써도 되고, 가방에 넣어 둔 채 키로 써도 된다. */
public final class Kit {
	/** 키가 보내는 것. 순서가 곧 번호. */
	public enum Action {
		MARK, SMOKE, STEP, SHOW, STOP, SKILL
	}

	/** 공중에서 더 뛸 수 있는 횟수. */
	public static final int STEPS = 2;
	/** 연막 속에 숨는 시간, 가짜가 서 있는 시간. */
	public static final int VANISH = 80, DECOY = 110;
	private static final float AMBUSH = 2f;
	private static final Map<UUID, State> STATES = new HashMap<>();
	private static final List<Task> TASKS = new ArrayList<>();

	static final class State {
		long vanishUntil, markReady, skillReady, showtime, showed;
		boolean ambush;
		float bonus;
		int steps;
		MarkCardEntity mark;
		ShowPlan plan;
		int showAge;
		Vec3d showAt;
	}

	private record Task(ServerPlayerEntity player, ServerWorld world, long at, Runnable run) {
	}

	private Kit() {
	}

	/** Dungeons 보다 먼저 불러야 조커가 먼저 살린다. */
	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (Task task : List.copyOf(TASKS)) {
				if (task.world.getTime() >= task.at && TASKS.remove(task) && task.player.isAlive() && task.player.getWorld() == task.world) {
					task.run.run();
				}
			}
			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				State s = STATES.get(player.getUuid());
				if (s != null) {
					tick(player, s);
				}
			}
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			STATES.clear();
			TASKS.clear();
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUuid()));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CasinoPackets.mastery(handler.player));
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof ServerPlayerEntity player) || source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) || !joker(player));
	}

	static State state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), id -> new State());
	}

	/** ticks 뒤에 한다. 그 사이에 쓰러지거나 다른 세계로 가면 하지 않는다. */
	static void later(ServerPlayerEntity player, int ticks, Runnable run) {
		TASKS.add(new Task(player, player.getServerWorld(), player.getWorld().getTime() + ticks, run));
	}

	/** 도구가 손이나 가방에 있는가. 양쪽에서 부른다. */
	public static boolean has(PlayerEntity player, Item item) {
		return player.getInventory().containsAny(stack -> stack.isOf(item));
	}

	private static boolean take(ServerPlayerEntity player, Item item) {
		if (player.getAbilities().creativeMode) {
			return true;
		}
		for (int i = 0; i < player.getInventory().size(); i++) {
			ItemStack stack = player.getInventory().getStack(i);
			if (stack.isOf(item)) {
				stack.decrement(1);
				return true;
			}
		}
		return false;
	}

	static void sound(ServerPlayerEntity player, Vec3d at, SoundEvent sound, float volume, float pitch) {
		player.getWorld().playSound(null, at.x, at.y, at.z, sound, SoundCategory.PLAYERS, volume, pitch);
	}

	public static void act(ServerPlayerEntity player, Action action) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		switch (action) {
			case MARK -> {
				if (has(player, CasinoItems.MARK_CARD)) {
					mark(player);
				}
			}
			case SMOKE -> {
				if (has(player, CasinoItems.SMOKE_BOMB) && !player.getItemCooldownManager().isCoolingDown(CasinoItems.SMOKE_BOMB)) {
					smoke(player);
				}
			}
			case STEP -> step(player);
			case SHOW -> {
				Show.start(player);
				com.trick_casino.trick.Tricks.done(player, "show");
			}
			case STOP -> Show.stop(player, false);
			case SKILL -> MasterySkill.use(player);
		}
	}

	private static void tick(ServerPlayerEntity player, State s) {
		if (s.steps > 0 && (player.isOnGround() || player.isTouchingWater() || player.isClimbing() || player.hasVehicle())) {
			s.steps = 0;
		}
		if (s.vanishUntil > 0 && player.getWorld().getTime() >= s.vanishUntil) {
			appear(player, s);
		}
		if (s.mark != null && (s.mark.isRemoved() || s.mark.getWorld() != player.getWorld())) {
			s.mark.discard();
			s.mark = null;
		}
		if (s.plan != null) {
			Show.tick(player, s);
		}
	}

	// ---- 표식 카드 ------------------------------------------------------------

	/** 꽂아 둔 카드가 있으면 그 자리로, 없으면 던진다. 웅크리고 있으면 거둬들인다. */
	public static void mark(ServerPlayerEntity player) {
		State s = state(player);
		if (s.mark != null && !s.mark.isRemoved() && s.mark.getWorld() == player.getWorld()) {
			if (player.isSneaking()) {
				CasinoPackets.fx(player.getServerWorld(), Fx.CARDS, s.mark.getPos(), 4, 0);
				s.mark.discard();
				s.mark = null;
				sound(player, player.getPos(), CasinoSounds.CARD_LAND, 0.7f, 1.3f);
			} else {
				blink(player, s);
			}
			return;
		}
		if (player.getWorld().getTime() < s.markReady) {
			return;
		}
		Vec3d look = player.getRotationVec(1f);
		s.mark = new MarkCardEntity(player, player.getEyePos().add(look.multiply(0.5)).add(0, -0.12, 0), look.multiply(2.6));
		player.getWorld().spawnEntity(s.mark);
		s.markReady = player.getWorld().getTime() + 6;
		player.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);
		sound(player, player.getPos(), CasinoSounds.CARD_THROW, 0.9f, 1.15f);
	}

	private static void blink(ServerPlayerEntity player, State s) {
		LivingEntity host = s.mark.host();
		Vec3d to = s.mark.landing(player);
		if (to == null) {
			player.sendMessage(Text.translatable("message.trick_casino.mark_blocked"), true);
			return;
		}
		ServerWorld world = player.getServerWorld();
		Vec3d from = player.getPos();
		float yaw = player.getYaw(), pitch = player.getPitch();
		if (host != null) {
			// 몹에 꽂았으면 등 뒤에서 그 몹을 보고 선다
			yaw = (float) Math.toDegrees(Math.atan2(host.getZ() - to.z, host.getX() - to.x)) - 90f;
			pitch = 8;
		}
		s.mark.discard();
		s.mark = null;
		s.markReady = world.getTime() + 40;
		player.stopRiding();
		if (player.networkHandler != null) {
			player.networkHandler.requestTeleport(to.x, to.y, to.z, yaw, pitch);
		} else {
			player.refreshPositionAndAngles(to.x, to.y, to.z, yaw, pitch);
		}
		player.fallDistance = 0;
		CasinoPackets.fx(world, Fx.BLINK, from.add(0, 0.9, 0), 0, 0);
		CasinoPackets.fx(world, Fx.BLINK, to.add(0, 0.9, 0), 1, 0);
		sound(player, from, CasinoSounds.CARD_VANISH, 0.8f, 1.2f);
		sound(player, to, CasinoSounds.BLINK, 1f, 1f);
		List<LivingEntity> near = Magnetics.around(player, to, 3.0f, 2.5, false);
		for (LivingEntity foe : near) {
			Magnetics.strike(player, foe, 7, 0.3f, Magnetics.away(to, foe, Vec3d.ZERO).multiply(0.35).add(0, 0.12, 0), 2);
		}
		Magnetics.lockAll(player, near, 18);
		MomentumCore.gain(player, 6);
	}

	/** 지금 꽂혀 있거나 날아가는 카드. */
	public static MarkCardEntity marked(ServerPlayerEntity player) {
		return state(player).mark;
	}

	// ---- 연막탄 ---------------------------------------------------------------

	/** 연막 속인가. 몹은 숨은 사람을 새로 노리지 못한다 (MobEntityMixin). */
	public static boolean vanished(PlayerEntity player) {
		State s = STATES.isEmpty() ? null : STATES.get(player.getUuid());
		return s != null && s.vanishUntil > 0;
	}

	public static void smoke(ServerPlayerEntity player) {
		if (!take(player, CasinoItems.SMOKE_BOMB)) {
			return;
		}
		ServerWorld world = player.getServerWorld();
		State s = state(player);
		DecoyEntity decoy = new DecoyEntity(CasinoEntities.DECOY, world);
		decoy.copy(player);
		world.spawnEntity(decoy);
		s.vanishUntil = 0;
		for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(32), mob -> mob.getTarget() == player)) {
			mob.setTarget(decoy);
		}
		s.vanishUntil = world.getTime() + VANISH;
		s.ambush = true;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, VANISH, 0, false, false, false));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, VANISH, 1, false, false, false));
		player.getItemCooldownManager().set(CasinoItems.SMOKE_BOMB, 160);
		CasinoPackets.fx(world, Fx.SMOKE, player.getPos(), 0, 0);
		sound(player, player.getPos(), CasinoSounds.SMOKE, 1.2f, 1f);
	}

	private static void appear(ServerPlayerEntity player, State s) {
		s.vanishUntil = 0;
		s.ambush = false;
		player.removeStatusEffect(StatusEffects.INVISIBILITY);
		CasinoPackets.fx(player.getServerWorld(), Fx.CARDS, player.getPos().add(0, 1, 0), 8, 0);
	}

	// ---- 조커 카드 ------------------------------------------------------------

	/** 죽을 순간에 조커를 한 장 쓴다. @return 살아났으면 true */
	public static boolean joker(ServerPlayerEntity player) {
		if (!has(player, CasinoItems.JOKER_CARD) || !take(player, CasinoItems.JOKER_CARD)) {
			return false;
		}
		player.setHealth(Math.max(6, player.getMaxHealth() * 0.4f));
		for (StatusEffectInstance effect : List.copyOf(player.getStatusEffects())) {
			if (effect.getEffectType().getCategory() == StatusEffectCategory.HARMFUL) {
				player.removeStatusEffect(effect.getEffectType());
			}
		}
		player.extinguish();
		player.fallDistance = 0;
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 50, 3, false, false, false));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 1, false, false, false));
		Vec3d at = player.getPos();
		List<LivingEntity> near = Magnetics.around(player, at, 7f, 4, false);
		for (LivingEntity foe : near) {
			Magnetics.strike(player, foe, 24, 0.5f, Magnetics.away(at, foe, Vec3d.ZERO).multiply(1.1).add(0, 0.4, 0), 3);
		}
		Magnetics.lockAll(player, near, 34);
		CasinoPackets.fx(player.getServerWorld(), Fx.JOKER, at, player.getId(), 0);
		sound(player, at, CasinoSounds.JOKER, 1.3f, 1f);
		return true;
	}

	// ---- 카드 발판 ------------------------------------------------------------

	/** 공중에서 한 번 더 뛰었다. 움직임은 화면 쪽이 이미 했고, 여기서는 횟수와 떨어진 높이를 센다. */
	public static boolean step(ServerPlayerEntity player) {
		State s = state(player);
		if (!has(player, CasinoItems.STEP_CARD) || player.isOnGround() || player.isFallFlying() || s.steps >= STEPS) {
			return false;
		}
		s.steps++;
		player.fallDistance = 0;
		player.addExhaustion(0.1f);
		Vec3d at = player.getPos();
		CasinoPackets.fx(player.getServerWorld(), Fx.STEP, at, player.getYaw(), s.steps);
		sound(player, at, CasinoSounds.STEP, 0.9f, 0.95f + 0.12f * s.steps);
		// 밟힌 카드는 아래로 떨어지며 벤다
		for (LivingEntity foe : player.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(1.3, 0, 1.3).stretch(0, -12, 0), foe -> Magnetics.canHurt(player, foe) && Magnetics.isFoe(player, foe) && foe.getY() < at.y - 0.5)) {
			Magnetics.strike(player, foe, 5, 0.2f, new Vec3d(0, 0.1, 0), 2);
			Magnetics.lock(player, foe, 12);
		}
		return true;
	}

	// ---- 피해 ----------------------------------------------------------------

	/** 이번 한 대에 곱할 값: 기습, 쇼타임, 숙련도. */
	public static float damage(ServerPlayerEntity player, LivingEntity target) {
		float k = Mastery.power(player);
		State s = STATES.get(player.getUuid());
		if (s == null) {
			return k;
		}
		if (player.getWorld().getTime() < s.showtime) {
			k *= 1 + s.bonus;
		}
		if (s.vanishUntil > 0 && s.ambush) {
			// 연막 속의 첫 타는 기습이고, 때리는 순간 모습이 드러난다
			k *= AMBUSH;
			appear(player, s);
			CasinoPackets.fx(player.getServerWorld(), Fx.CRIT, Magnetics.center(target), 0, 0);
		}
		return k;
	}
}
