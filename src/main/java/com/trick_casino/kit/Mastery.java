package com.trick_casino.kit;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** 무기 숙련도. 한 무기로 쓰러뜨릴수록 오르고, 2에서 숙련 기술이 열리고 4에서 그 기술이 자란다. 죽어도 남는다. */
public final class Mastery {
	/** 단계마다 필요한 점수. 보통 몹 하나가 1점, 튼튼할수록 많고 보스는 40점. */
	public static final int[] NEED = {15, 50, 120, 240, 420};
	private static final float[] POWER = {1f, 1.04f, 1.04f, 1.08f, 1.08f, 1.15f};
	public static final int OPEN = 2, GROWN = 4, MASTER = 5;

	private Mastery() {
	}

	public static int level(int points) {
		int level = 0;
		while (level < NEED.length && points >= NEED[level]) {
			level++;
		}
		return level;
	}

	public static int level(PlayerEntity player, Weapon weapon) {
		return weapon == Weapon.NONE ? 0 : level(GearInventory.of(player).mastery[weapon.ordinal() - 1]);
	}

	private static Weapon using(ServerPlayerEntity player) {
		Weapon held = Weapon.of(player.getMainHandStack());
		return held == Weapon.NONE ? MomentumCore.lastWeapon(player) : held;
	}

	static float power(ServerPlayerEntity player) {
		return POWER[level(player, using(player))];
	}

	/** 쓰러뜨렸다. */
	public static void killed(ServerPlayerEntity player, LivingEntity target) {
		Weapon weapon = using(player);
		if (weapon != Weapon.NONE && (target instanceof Monster || Magnetics.isBoss(target))) {
			add(player, weapon, Magnetics.isBoss(target) ? 40 : Math.max(1, Math.round(target.getMaxHealth() / 20f)));
		}
	}

	public static void add(ServerPlayerEntity player, Weapon weapon, int points) {
		int[] all = GearInventory.of(player).mastery;
		int i = weapon.ordinal() - 1, before = level(all[i]);
		all[i] = Math.min(9999, all[i] + points);
		int now = level(all[i]);
		CasinoPackets.mastery(player);
		if (now > before) {
			for (int level = before + 1; level <= now; level++) {
				com.trick_casino.trick.Tricks.done(player, "mastery_" + level);
			}
			CasinoPackets.fx(player.getServerWorld(), Fx.LEVEL, player.getPos(), weapon.ordinal(), now);
			Kit.sound(player, player.getPos(), CasinoSounds.LEVEL, 1f, 0.94f + 0.04f * now);
			Text name = Text.translatable("weapon.trick_casino." + weapon.name().toLowerCase(java.util.Locale.ROOT));
			player.sendMessage(now == OPEN || now == GROWN ? Text.translatable(now == OPEN ? "message.trick_casino.mastery_open" : "message.trick_casino.mastery_grown", name, now, Text.keybind("key.trick_casino.skill")) : Text.translatable("message.trick_casino.mastery", name, now), false);
		}
	}
}
