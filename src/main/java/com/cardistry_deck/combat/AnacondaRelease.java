package com.cardistry_deck.combat;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.network.ModPackets.Fx;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.combat.Magnetics;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** 아나콘다 릴리스: 카드 뱀이 S 자로 휘어 나가며 지나간 적을 물고 가다가 끝에서 터진다. 피해는 쏟은 양에 비례한다. */
public final class AnacondaRelease {
	private final Vec3d from, to;
	private final float charge;
	private final int skin;
	private final Set<LivingEntity> bitten = new HashSet<>();
	private int tick;

	AnacondaRelease(ServerPlayerEntity player, DeckData data, float charge) {
		this.charge = charge;
		this.skin = data.backDesign;
		Vec3d eye = player.getEyePos();
		from = eye.add(0, -0.4, 0);
		to = FlourishHandler.clipped(player, eye, eye.add(player.getRotationVec(1f).multiply(6 + 4 * charge)));
		FlourishHandler.fx(player, Fx.SNAKE, from, charge, DeckConfig.SNAKE_TICKS, List.of(to), true);
		FlourishHandler.sound(player, ModSounds.CARD_ANACONDA, 1f, 1.1f - 0.15f * charge);
	}

	/** 뱀 머리의 자리. 클라이언트도 같은 식으로 그린다. t = 0~1 */
	public static Vec3d path(Vec3d from, Vec3d to, double t) {
		Vec3d line = to.subtract(from), side = new Vec3d(-line.z, 0, line.x);
		side = side.lengthSquared() < 1e-6 ? new Vec3d(1, 0, 0) : side.normalize();
		double swing = Math.min(1.7, line.length() * 0.22);
		return from.add(line.multiply(t)).add(side.multiply(Math.sin(t * Math.PI * 2) * swing)).add(0, Math.sin(t * Math.PI) * 0.7, 0);
	}

	/** @return 끝났으면 true */
	boolean step(ServerPlayerEntity player) {
		tick++;
		Vec3d head = path(from, to, tick / (double) DeckConfig.SNAKE_TICKS);
		for (LivingEntity target : Magnetics.around(player, head.add(0, -1, 0), DeckConfig.SNAKE_WIDTH, 2.2, false)) {
			Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
			if (bitten.add(target)) {
				FlourishHandler.hurt(player, target, 2.5f + 4f * charge, skin, null, 0);
			}
		}
		// 문 적은 머리를 따라 끌려간다
		for (LivingEntity target : bitten) {
			if (target.isAlive()) {
				Magnetics.pull(target, head, 0.9, 0.04);
			}
		}
		if (tick < DeckConfig.SNAKE_TICKS) {
			return false;
		}
		float radius = 2.6f + 1.7f * charge + (skin == DeckConfig.GILDED ? DeckConfig.GILDED_BURST : 0f);
		List<LivingEntity> hit = Magnetics.around(player, to.add(0, -1, 0), radius, 2.8, false);
		int kills = 0;
		for (LivingEntity target : hit) {
			Magnetics.lock(player, target, DeckConfig.LOCK_TICKS);
			Vec3d push = Magnetics.away(to, target, Magnetics.flatLook(player)).multiply(0.35 + 0.3 * charge).add(0, 0.32, 0);
			if (FlourishHandler.hurt(player, target, 5f + 15f * charge, skin, push, 2)) {
				kills++;
			}
		}
		FlourishHandler.fx(player, Fx.SNAKE_BURST, to, radius, charge, Magnetics.centers(hit), true);
		player.getServerWorld().playSound(null, to.x, to.y, to.z, ModSounds.CARD_BURST, SoundCategory.PLAYERS, 0.8f + 0.5f * charge, 1.12f - 0.2f * charge);
		if (!hit.isEmpty()) {
			FlourishHandler.addCharge(player, Math.min(DeckConfig.CHARGE_CAP, 4 + 2 * hit.size()) + kills * DeckConfig.CHARGE_KILL);
			player.heal(0.5f + charge);
		}
		// 흩어진 카드가 둘레 바닥에 꽂힌다
		int traps = 1 + Math.round(3 * charge);
		for (int i = 0; i < traps; i++) {
			double angle = Math.PI * 2 * i / traps + tick;
			Vec3d at = to.add(Math.cos(angle) * radius * 0.6, 0.2, Math.sin(angle) * radius * 0.6);
			Vec3d ground = FlourishHandler.clipped(player, at, at.add(0, -3.5, 0));
			if (ground.y > at.y - 3.4) {
				FlourishHandler.trap(player, ground.add(0, -0.3, 0), skin);
			}
		}
		return true;
	}
}
