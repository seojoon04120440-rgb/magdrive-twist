package com.magdrive_twist.momentum;

import com.cardistry_deck.combat.FlourishHandler;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.network.ModPackets;
import com.magdrive_twist.network.ModPackets.Fx;
import com.magdrive_twist.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Vec3d;

/** CARD → CUBE. 바닥에 남은 카드들이 자석 말뚝이 되어 둘레의 적을 가운데로 끌어모으고, 마지막에 한 번 맞물린다. */
public final class AnchorField {
	public static final int TICKS = 18;
	/** 큐브를 돌릴 때 이 안에 있는 내 카드만 말뚝이 된다. */
	private static final float REACH = 6.5f, RADIUS = 7.5f;
	private static final List<AnchorField> ACTIVE = new ArrayList<>();

	private final ServerPlayerEntity player;
	private final List<Vec3d> anchors;
	private final Vec3d center;
	private int tick;

	private AnchorField(ServerPlayerEntity player, List<Vec3d> anchors) {
		this.player = player;
		this.anchors = anchors;
		Vec3d sum = Vec3d.ZERO;
		for (Vec3d anchor : anchors) {
			sum = sum.add(anchor);
		}
		center = sum.multiply(1.0 / anchors.size());
	}

	/** 큐브 트위스트나 CFOP 를 시작할 때 부른다. */
	public static void trigger(ServerPlayerEntity player) {
		List<Vec3d> anchors = FlourishHandler.takeTraps(player, player.getPos(), REACH);
		if (anchors.isEmpty()) {
			return;
		}
		AnchorField field = new AnchorField(player, anchors);
		ACTIVE.add(field);
		ModPackets.sendFx(player, Fx.ANCHOR, field.center, TICKS, RADIUS, anchors, true);
		MomentumCore.crossover(player, Crossover.CARD_CUBE, field.center.add(0, 0.6, 0));
		SoundGate.play(player.getServerWorld(), field.center, ModSounds.ANCHOR, SoundCategory.PLAYERS, 1f, 1f);
	}

	static void clear() {
		ACTIVE.clear();
	}

	static void tickAll() {
		ACTIVE.removeIf(AnchorField::step);
	}

	private boolean step() {
		if (player.isRemoved() || !player.isAlive()) {
			return true;
		}
		tick++;
		List<LivingEntity> targets = Magnetics.around(player, center, RADIUS, 4, false);
		targets.removeIf(target -> Magnetics.flatDistance(center, target) > 1.5 && !player.canSee(target));
		for (LivingEntity target : targets) {
			Magnetics.lock(player, target, 22);
			Magnetics.pull(target, center, 0.85, 0.03);
		}
		if (tick < TICKS) {
			return false;
		}
		for (LivingEntity target : targets) {
			if (Magnetics.flatDistance(center, target) < 3.5) {
				Magnetics.strike(player, target, 5f + 1.5f * Math.min(6, anchors.size()), 0.3f, Vec3d.ZERO, 2);
			}
		}
		ModPackets.sendFx(player, Fx.PULSE, center.add(0, 0.8, 0), 3.5f, 0, List.of(), true);
		SoundGate.play(player.getServerWorld(), center, ModSounds.PULSE, SoundCategory.PLAYERS, 0.8f, 0.85f);
		return true;
	}
}
