package com.trick_casino.gear;

import com.cardistry_deck.entity.PlayingCardEntity;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.kit.Kit;
import com.trick_casino.kit.Mastery;
import com.trick_casino.network.CasinoPackets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** 옵션이 싸움에 끼치는 힘. Magnetics.strike 와 MomentumCore 가 부른다. */
public final class GearEffects {
	private static final int CROSS_TICKS = 40, FAN_EVERY = 10, FAN_REST = 12;
	private static final Map<UUID, State> STATES = new HashMap<>();

	private static final class State {
		long crossUntil, fanReady;
		int hits;
	}

	private GearEffects() {
	}

	public static void register() {
		ServerPlayerEvents.COPY_FROM.register((from, to, alive) -> GearInventory.of(to).copy(GearInventory.of(from)));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> CasinoPackets.syncGear(handler.player));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STATES.clear());
		EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
			if (entity instanceof ServerPlayerEntity other) {
				CasinoPackets.sendGear(other, watcher);
			}
		});
	}

	private static State state(ServerPlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), id -> new State());
	}

	/** 이번 한 대의 피해 배율. */
	public static float damage(ServerPlayerEntity player, LivingEntity target) {
		GearInventory gear = GearInventory.of(player);
		float k = 1f + gear.total(Affix.POWER) / 100f;
		if (Magnetics.isBoss(target)) {
			k += gear.total(Affix.BOSS) / 100f;
		}
		if (player.getWorld().getTime() < state(player).crossUntil) {
			k += gear.total(Affix.CROSS) / 100f;
		}
		if (gear.unique(GearInventory.BAND) && MomentumCore.momentum(player) >= 90) {
			k += 0.20f;
		}
		if (gear.total(Affix.CRIT) > 0 && player.getRandom().nextInt(100) < gear.total(Affix.CRIT)) {
			k *= 1.6f;
			CasinoPackets.fx(player.getServerWorld(), CasinoPackets.Fx.CRIT, Magnetics.center(target), 0, 0);
		}
		if (com.trick_casino.ring.RingEntity.rivals(player, target)) {
			k *= 0.45f; // 겨루기는 한 방에 끝나지 않게
		}
		return k * TarotEffects.damage(player, target) * Kit.damage(player, target);
	}

	/** 실제로 들어간 피해 dealt 뒤에 부른다. */
	public static void landed(ServerPlayerEntity player, LivingEntity target, float dealt) {
		GearInventory gear = GearInventory.of(player);
		if (gear.total(Affix.LEECH) > 0 && dealt > 0) {
			player.heal(Math.min(4f, dealt * gear.total(Affix.LEECH) / 100f));
		}
		if (!target.isAlive() && gear.total(Affix.SLAYER) > 0) {
			MomentumCore.gain(player, gear.total(Affix.SLAYER));
		}
		com.trick_casino.ring.RingEntity.hit(player, target);
		if (!target.isAlive()) {
			TarotEffects.killed(player, target);
			Mastery.killed(player, target);
		}
		State s = state(player);
		long now = player.getWorld().getTime();
		if (gear.unique(GearInventory.GLOVES) && now >= s.fanReady && ++s.hits >= FAN_EVERY) {
			s.hits = 0;
			s.fanReady = now + FAN_REST;
			fan(player);
		}
	}

	/** 전설 장갑: 열 번째 적중마다 손끝에서 카드 부채가 나간다. */
	private static void fan(ServerPlayerEntity player) {
		Vec3d look = player.getRotationVec(1f), side = look.crossProduct(new Vec3d(0, 1, 0)).normalize(), from = player.getEyePos().add(look.multiply(0.8)).add(0, -0.25, 0);
		for (int i = -3; i <= 3; i++) {
			player.getWorld().spawnEntity(new PlayingCardEntity(player.getServerWorld(), player, from, look.rotateY((float) Math.toRadians(-i * 9)).multiply(1.35), side.multiply(0.02 * i), 2, 12 + i * 3 + 9, 5f, 0.4f));
		}
		CasinoPackets.fx(player.getServerWorld(), CasinoPackets.Fx.FAN, from, player.getYaw(), 0);
	}

	/** 크로스오버가 터졌다. 근처의 보스는 자세가 더 크게 흔들린다. */
	public static void crossed(ServerPlayerEntity player, Vec3d at) {
		state(player).crossUntil = player.getWorld().getTime() + CROSS_TICKS;
		for (DealerEntity dealer : player.getWorld().getEntitiesByClass(DealerEntity.class, player.getBoundingBox().expand(12), LivingEntity::isAlive)) {
			dealer.shaken(22f);
		}
		for (com.trick_casino.entity.CasinoBoss boss : player.getWorld().getEntitiesByClass(com.trick_casino.entity.CasinoBoss.class, player.getBoundingBox().expand(12), LivingEntity::isAlive)) {
			boss.shaken(22f);
		}
	}

	public static float gain(ServerPlayerEntity player, float amount) {
		if (amount <= 0) {
			return amount;
		}
		GearInventory gear = GearInventory.of(player);
		float k = 1f + gear.total(Affix.GAIN) / 100f;
		if (gear.unique(GearInventory.BAND) && MomentumCore.momentum(player) < 90) {
			k += 0.5f;
		}
		return amount * k;
	}

	public static float decay(ServerPlayerEntity player) {
		return Math.max(0.15f, 1f - GearInventory.of(player).total(Affix.KEEP) / 100f) * (GearInventory.of(player).cursed(Curse.LEAK) ? 3f : 1f);
	}

	public static int link(net.minecraft.entity.player.PlayerEntity player) {
		return GearInventory.of(player).total(Affix.LINK);
	}

	public static float guard(net.minecraft.entity.player.PlayerEntity player) {
		GearInventory gear = GearInventory.of(player);
		return (1f - Math.min(40, gear.total(Affix.GUARD)) / 100f) * (gear.cursed(Curse.GLASS) ? 1.4f : 1f) * TarotEffects.guard(player);
	}

	/** 회복량의 배율. 죽음 카드는 절반, 술 금지 판에서는 거의 낫지 않는다. */
	public static float heal(net.minecraft.entity.player.PlayerEntity player) {
		return TarotEffects.heal(player) * (DealerEntity.dry(player) ? 0.25f : 1f);
	}
}
