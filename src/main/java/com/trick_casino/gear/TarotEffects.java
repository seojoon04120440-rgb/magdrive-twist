package com.trick_casino.gear;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** 타로 카드 여덟 장의 규칙. */
public final class TarotEffects {
	/** 은둔자가 사라지기까지 가만히 있어야 하는 틱, 광대가 지루해지기까지의 타수. */
	public static final int STILL = 36, BORED = 8;
	private static final Map<UUID, State> STATES = new HashMap<>();
	private static boolean blasting;

	private static final class State {
		Weapon last = Weapon.NONE;
		int streak, still;
		long tick = -1;
		float shared = 1f;
		boolean hidden;
		Vec3d at = Vec3d.ZERO;
	}

	private TarotEffects() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(server.getPlayerManager().getPlayerList()).forEach(TarotEffects::tick));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STATES.remove(handler.player.getUuid()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STATES.clear());
	}

	private static State state(PlayerEntity player) {
		return STATES.computeIfAbsent(player.getUuid(), id -> new State());
	}

	private static Tarot card(PlayerEntity player) {
		return GearInventory.of(player).tarot();
	}

	public static boolean hidden(PlayerEntity player) {
		State s = STATES.get(player.getUuid());
		return s != null && s.hidden;
	}

	private static void tick(ServerPlayerEntity player) {
		if (player.age % 20 == 0 && GearInventory.of(player).cursed(Curse.HUNGER)) {
			player.addExhaustion(0.5f);
		}
		Tarot card = card(player);
		if (card == null && !STATES.containsKey(player.getUuid())) {
			return;
		}
		State s = state(player);
		if (card == Tarot.HERMIT && player.isAlive() && !player.isSpectator()) {
			s.still = player.getPos().squaredDistanceTo(s.at) < 1e-4 && !player.handSwinging && player.hurtTime == 0 ? s.still + 1 : s.hidden ? s.still : 0;
			// 사라진 뒤에는 걸어서 뒤를 잡아도 된다. 때리거나 맞으면 드러난다
			if (!s.hidden && s.still >= STILL) {
				s.hidden = true;
				player.getWorld().playSound(null, player.getBlockPos(), CasinoSounds.CARD_VANISH, SoundCategory.PLAYERS, 0.7f, 1.3f);
				CasinoPackets.fx(player.getServerWorld(), Fx.CARDS, player.getPos().add(0, 1, 0), 10, 2);
			}
			if (s.hidden) {
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 12, 0, false, false, false));
				for (MobEntity mob : player.getWorld().getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(24), m -> m.getTarget() == player && !Magnetics.isBoss(m))) {
					mob.setTarget(null);
				}
				if (player.hurtTime > 0) {
					reveal(player, s);
				}
			}
		} else if (s.hidden) {
			reveal(player, s);
		}
		s.at = player.getPos();
		if (card == Tarot.SUN && player.age % 40 == 0 && bright(player)) {
			player.heal(0.5f);
		}
	}

	private static void reveal(ServerPlayerEntity player, State s) {
		s.hidden = false;
		s.still = 0;
		player.removeStatusEffect(StatusEffects.INVISIBILITY);
	}

	private static boolean bright(PlayerEntity player) {
		return player.getWorld().getLightLevel(player.getBlockPos().up()) >= 12;
	}

	/** 이번 한 대의 배율. 같은 틱에 여럿을 맞히면 모두 같은 배율을 받는다. */
	static float damage(ServerPlayerEntity player, LivingEntity target) {
		Tarot card = card(player);
		if (card == null) {
			return 1f;
		}
		State s = state(player);
		long now = player.getWorld().getTime();
		if (s.tick == now) {
			return s.shared;
		}
		float k = switch (card) {
			case FOOL -> {
				Weapon held = Weapon.of(player.getMainHandStack());
				boolean fresh = held != s.last;
				s.streak = fresh ? 1 : s.streak + 1;
				s.last = held;
				yield fresh ? 2f : s.streak > BORED ? 0.65f : 1f;
			}
			case MAGICIAN -> MomentumCore.momentum(player) < 30 ? 0.85f : 1.1f;
			case HERMIT -> {
				boolean ambush = s.hidden;
				if (ambush) {
					reveal(player, s);
				}
				s.still = 0;
				yield ambush ? 3f : 0.9f;
			}
			case WHEEL -> {
				int roll = player.getRandom().nextInt(10);
				yield roll < 2 ? 3f : roll < 5 ? 0.25f : 1f;
			}
			case HANGED -> player.isOnGround() ? 0.8f : 1.6f;
			case DEATH -> 1f + 1.2f * (1f - player.getHealth() / player.getMaxHealth());
			case TOWER -> 1f;
			case SUN -> bright(player) ? 1.3f : 0.8f;
		};
		s.tick = now;
		s.shared = k;
		if (k >= 1.55f && card != Tarot.DEATH) {
			CasinoPackets.fx(player.getServerWorld(), Fx.TAROT, Magnetics.center(target), card.ordinal(), k);
		}
		return k;
	}

	/** 탑: 쓰러뜨린 자리가 터진다. 그 폭발로 쓰러진 것도 다시 터진다. */
	static void killed(ServerPlayerEntity player, LivingEntity target) {
		if (card(player) != Tarot.TOWER || blasting && player.getRandom().nextInt(3) == 0) {
			return;
		}
		boolean outer = blasting;
		blasting = true;
		Vec3d at = Magnetics.center(target);
		CasinoPackets.fx(player.getServerWorld(), Fx.DICE, at, 5, 0);
		player.getWorld().playSound(null, at.x, at.y, at.z, CasinoSounds.DICE_BLAST, SoundCategory.PLAYERS, 0.8f, 1.15f);
		float damage = Math.min(16f, 5f + target.getMaxHealth() * 0.25f);
		for (LivingEntity near : Magnetics.around(player, target.getPos(), 3.6f, 3, false)) {
			if (near != target && near.isAlive()) {
				Magnetics.strike(player, near, damage, 0.3f, Magnetics.away(target.getPos(), near, Vec3d.ZERO).multiply(0.5).add(0, 0.25, 0), 0);
			}
		}
		blasting = outer;
	}

	/** 받는 피해. */
	static float guard(PlayerEntity player) {
		return card(player) == Tarot.TOWER ? 1.15f : 1f;
	}

	static float heal(PlayerEntity player) {
		return card(player) == Tarot.DEATH ? 0.5f : 1f;
	}

	public static boolean noFall(PlayerEntity player) {
		return card(player) == Tarot.HANGED;
	}

	/** 궁극기를 쓴 뒤 남는 모멘텀. */
	public static float kept(PlayerEntity player) {
		return card(player) == Tarot.MAGICIAN ? 50f : 0f;
	}
}
