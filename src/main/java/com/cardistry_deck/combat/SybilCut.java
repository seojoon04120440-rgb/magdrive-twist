package com.cardistry_deck.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.network.ModPackets.Fx;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.combat.Magnetics;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** 시빌 컷: 다섯 묶음이 고리를 돌며 적을 가운데로 끌어모으고, 3틱 간격으로 차례차례 터진다. */
public final class SybilCut {
	private final Vec3d center;
	private final int skin;
	int tick;

	SybilCut(ServerPlayerEntity player, int skin) {
		this.skin = skin;
		Vec3d eye = player.getEyePos(), look = Magnetics.flatLook(player);
		Vec3d ahead = FlourishHandler.clipped(player, eye, eye.add(look.multiply(DeckConfig.SYBIL_DISTANCE)));
		center = new Vec3d(ahead.x, player.getY(), ahead.z);
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, DeckConfig.SYBIL_TOTAL + 5, 1, false, false, true));
		FlourishHandler.fx(player, Fx.SYBIL_START, center, DeckConfig.SYBIL_RADIUS, 0, List.of(), true);
		FlourishHandler.sound(player, ModSounds.SYBIL_FLOURISH, 1.1f, 1f);
	}

	/** @return 끝났으면 true */
	boolean step(ServerPlayerEntity player) {
		tick++;
		if (tick >= DeckConfig.SYBIL_GATHER && tick < DeckConfig.SYBIL_FIRST + 4 * DeckConfig.SYBIL_GAP) {
			for (LivingEntity target : Magnetics.around(player, center, DeckConfig.SYBIL_RADIUS, 4, false)) {
				if (Magnetics.flatDistance(center, target) > 1.0 && !player.canSee(target)) {
					continue; // 벽 너머의 적은 건드리지 않는다
				}
				Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
				if (tick % 2 == 0) {
					// 조금씩 돌면서 빨려 든다
					Vec3d in = center.subtract(target.getPos()).multiply(1, 0, 1), turn = new Vec3d(-in.z, 0, in.x).multiply(0.28);
					Magnetics.pull(target, center.add(turn), 0.62, 0.05);
				}
			}
		}
		int since = tick - DeckConfig.SYBIL_FIRST;
		if (since >= 0 && since % DeckConfig.SYBIL_GAP == 0 && since / DeckConfig.SYBIL_GAP < 5) {
			burst(player, since / DeckConfig.SYBIL_GAP);
		}
		return tick >= DeckConfig.SYBIL_TOTAL;
	}

	private void burst(ServerPlayerEntity player, int index) {
		boolean last = index == 4;
		List<LivingEntity> hit = Magnetics.around(player, center, last ? DeckConfig.SYBIL_BLAST + 1 : DeckConfig.SYBIL_BLAST, 4, false);
		hit.removeIf(target -> Magnetics.flatDistance(center, target) > 1.0 && !player.canSee(target));
		for (LivingEntity target : hit) {
			Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
			Vec3d push = last ? Magnetics.away(center, target, Magnetics.flatLook(player)).multiply(0.95).add(0, 0.55, 0) : null;
			FlourishHandler.hurt(player, target, last ? DeckConfig.SYBIL_FINAL_DAMAGE : DeckConfig.SYBIL_DAMAGE, skin, push, last ? 3 : 0);
		}
		if (last && !hit.isEmpty()) {
			player.heal(DeckConfig.HEAL_SYBIL);
		}
		FlourishHandler.fx(player, Fx.SYBIL_BURST, center, index, 0, Magnetics.centers(hit), true);
		player.getServerWorld().playSound(null, center.x, center.y + 1, center.z, ModSounds.SYBIL_BURST, SoundCategory.PLAYERS, last ? 1.4f : 1f, last ? 0.82f : 1f + 0.07f * index);
	}
}
