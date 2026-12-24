package com.trick_casino.kit;

import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.finish.Finisher;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** 자랑 모션. 끝까지 해내면 쇼타임: 20초 동안 피해 +20%. 가까이에서 함께 해내면 둘 다 30초 동안 +30%. */
public final class Show {
	public static final int SOLO = 400, DUET = 600;
	/** 이 안에 끝맺으면 함께 한 것으로 친다. */
	private static final int TOGETHER = 120;

	private Show() {
	}

	public static boolean running(ServerPlayerEntity player) {
		return Kit.state(player).plan != null;
	}

	public static boolean showtime(ServerPlayerEntity player) {
		return player.getWorld().getTime() < Kit.state(player).showtime;
	}

	public static boolean start(ServerPlayerEntity player) {
		Weapon weapon = Weapon.of(player.getMainHandStack());
		Kit.State s = Kit.state(player);
		if (weapon == Weapon.NONE || s.plan != null || Finisher.running(player) || !player.isOnGround() || player.hasVehicle()) {
			return false;
		}
		s.plan = ShowPlan.of(weapon.ordinal());
		s.showAge = 0;
		s.showAt = player.getPos();
		CasinoPackets.show(player, s.plan.ordinal());
		return true;
	}

	public static void stop(ServerPlayerEntity player, boolean done) {
		Kit.State s = Kit.state(player);
		if (s.plan == null) {
			return;
		}
		s.plan = null;
		if (!done) {
			CasinoPackets.show(player, -1);
		}
	}

	static void tick(ServerPlayerEntity player, Kit.State s) {
		if (++s.showAge > 3 && (player.hurtTime > 0 || !player.isAlive() || player.getPos().squaredDistanceTo(s.showAt) > 0.8 || ShowPlan.of(Weapon.of(player.getMainHandStack()).ordinal()) != s.plan)) {
			stop(player, false);
			return;
		}
		if (s.showAge == s.plan.end()) {
			long now = player.getWorld().getTime();
			s.showed = now;
			reward(player, s, false);
			for (PlayerEntity other : player.getWorld().getPlayers()) {
				if (other instanceof ServerPlayerEntity friend && friend != player && friend.squaredDistanceTo(player) < 144) {
					Kit.State o = Kit.state(friend);
					if (o.showed > 0 && now - o.showed <= TOGETHER) {
						reward(player, s, true);
						reward(friend, o, true);
					}
				}
			}
			Kit.sound(player, player.getPos(), CasinoSounds.SHOWTIME, 1.1f, 1f);
		}
		if (s.showAge >= s.plan.total) {
			stop(player, true);
		}
	}

	private static void reward(ServerPlayerEntity player, Kit.State s, boolean duet) {
		int ticks = duet ? DUET : SOLO;
		s.showtime = player.getWorld().getTime() + ticks;
		s.bonus = duet ? 0.30f : 0.20f;
		MomentumCore.gain(player, duet ? 15 : 25);
		CasinoPackets.fx(player.getServerWorld(), Fx.SHOWTIME, player.getPos(), player.getId(), ticks);
	}
}
