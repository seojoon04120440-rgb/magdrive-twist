package com.trick_chip.combat;

import com.cardistry_deck.DeckConfig;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.SoundGate;
import com.trick_chip.ChipConfig;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.network.ModPackets.Fx;
import com.trick_chip.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * 도탄. 맞은 칩이 갈라져 적에서 적으로 튄다. 튀어 다니는 것도 언제나 칩이다.
 * 고르는 순서: 시야 안의 적 → 체력이 많은 강한 적 → 여럿이 모인 곳. 적이 없으면 벽에 세 번까지 튕기고 마지막에 충격파를 낸다.
 */
public final class ChipRicochetHandler {
	public static final int NORMAL = 0, SWEET = 1, CARD = 2, BLADE = 3, PEN = 4;
	private static final List<Shard> SHARDS = new ArrayList<>();
	private static final List<Pending> PENDING = new ArrayList<>();

	private ChipRicochetHandler() {
	}

	/** 갈라진 칩 하나. */
	private static final class Shard {
		ServerPlayerEntity player;
		int kind, skin, hops, bounces, timer;
		float damage;
		/** 꺾여 나온 갈래. 여기서 또 꺾이지는 않는다. */
		boolean refracted;
		Vec3d at, direction;
		/** 지금 날아가는 목적지. 벽이면 target 이 null 이다. */
		LivingEntity target;
		Vec3d to;
		Direction wall;
		/** 이 칩이 이미 친 적, 같은 칩에서 갈라진 조각들이 노리는 적. */
		final Set<LivingEntity> done = new HashSet<>();
		Set<LivingEntity> claimed;
	}

	/** 조금 뒤에 맞은 것으로 친다. 펜이 칩을 돌리는 동안 기다릴 때 쓴다. */
	public static void strikeLater(ServerPlayerEntity player, TrickChipEntity chip, int kind, int ticks) {
		if (chip.airborne() && PENDING.stream().noneMatch(p -> p.chip == chip)) {
			PENDING.add(new Pending(player, chip, kind, new int[] {ticks}, true));
		}
	}

	/** 연쇄: 남은 칩이 0.05초 간격으로 이어 터진다. */
	private record Pending(ServerPlayerEntity player, TrickChipEntity chip, int kind, int[] ticks, boolean lead) {
	}

	static void clear() {
		SHARDS.clear();
		PENDING.clear();
	}

	/** 떠 있는 칩을 맞혔다. */
	public static void strike(ServerPlayerEntity player, TrickChipEntity chip, int kind) {
		if (!chip.airborne()) {
			return;
		}
		burst(player, chip, kind);
		int order = 1;
		for (TrickChipEntity other : ChipCombat.airborne(player)) {
			if (other.squaredDistanceTo(chip) < ChipConfig.CHAIN_RANGE * ChipConfig.CHAIN_RANGE && PENDING.stream().noneMatch(p -> p.chip == other)) {
				PENDING.add(new Pending(player, other, kind == NORMAL && other.sweet() ? SWEET : kind, new int[] {ChipConfig.CHAIN_TICKS * order++ + 1}, false));
			}
		}
	}

	private static void burst(ServerPlayerEntity player, TrickChipEntity chip, int kind) {
		if (!chip.airborne()) {
			return;
		}
		chip.markStruck();
		chip.discard();
		Vec3d at = chip.getPos().add(0, 0.15, 0);
		int split = ChipConfig.SPLIT[kind], skin = chip.skin();
		ChipCombat.fx(player, Fx.STRIKE, skin, at, split, kind == NORMAL ? 0 : 1, List.of(), true);
		SoundGate.play(player.getServerWorld(), at, ModSounds.CHIP_BURST, SoundCategory.PLAYERS, kind == NORMAL ? 0.7f : 1f, 1.1f - 0.1f * kind);
		Set<LivingEntity> claimed = new HashSet<>();
		Vec3d look = player.getRotationVec(1f), flat = Magnetics.flatLook(player), right = new Vec3d(-flat.z, 0, flat.x);
		for (int i = 0; i < split; i++) {
			Shard s = new Shard();
			s.player = player;
			s.kind = kind;
			s.skin = skin;
			s.hops = ChipConfig.HOPS[kind];
			s.damage = ChipConfig.RICOCHET_DAMAGE[kind];
			s.at = at;
			s.claimed = claimed;
			// 적이 없을 때 뻗는 방향. 여러 갈래면 옆으로 벌린다
			double side = split == 1 ? 0 : (i / (double) (split - 1) - 0.5) * 1.5;
			s.direction = look.add(right.multiply(side)).add(0, -0.45, 0).normalize();
			if (aim(s)) {
				SHARDS.add(s);
			}
		}
	}

	/** 다음에 튈 곳을 정하고 날아가기 시작한다. @return 갈 곳이 없으면 false */
	private static boolean aim(Shard s) {
		s.timer = ChipConfig.HOP_TICKS;
		s.target = s.bounces > 0 || s.hops <= 0 ? null : choose(s);
		s.wall = null;
		if (s.target != null) {
			s.claimed.add(s.target);
			s.to = Magnetics.center(s.target);
		} else if (s.done.isEmpty() && s.bounces < ChipConfig.BLOCK_BOUNCES) {
			BlockHitResult hit = s.player.getWorld().raycast(new RaycastContext(s.at, s.at.add(s.direction.multiply(16)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, s.player));
			if (hit.getType() == HitResult.Type.MISS) {
				s.to = s.at.add(s.direction.multiply(16));
				s.bounces = ChipConfig.BLOCK_BOUNCES;
			} else {
				s.wall = hit.getSide();
				s.to = hit.getPos().add(Vec3d.of(s.wall.getVector()).multiply(0.08));
			}
		} else {
			return false;
		}
		ChipCombat.fx(s.player, Fx.HOP, s.skin, s.at, ChipConfig.HOP_TICKS, ChipConfig.SPLIT[s.kind], List.of(s.to), true);
		return true;
	}

	private static LivingEntity choose(Shard s) {
		float range = ChipConfig.ricochetRange(s.skin);
		List<LivingEntity> foes = Magnetics.around(s.player, s.at.add(0, -2, 0), range, 9, false);
		Vec3d eye = s.player.getEyePos(), look = s.player.getRotationVec(1f);
		LivingEntity best = null;
		double bestScore = -1e9;
		for (LivingEntity foe : foes) {
			// 방금 친 적은 다른 적이 없을 때만 다시 친다
			if (s.done.contains(foe) && foes.size() > s.done.size() || !clear(s.player, s.at, Magnetics.center(foe))) {
				continue;
			}
			double score = -foe.squaredDistanceTo(s.at) * 0.15;
			if (Magnetics.center(foe).subtract(eye).normalize().dotProduct(look) > 0.76) {
				score += 1000;
			}
			if (foe.getMaxHealth() >= 40f || Magnetics.isBoss(foe)) {
				score += 300 + Math.min(150, foe.getHealth() * 0.5);
			}
			for (LivingEntity near : foes) {
				if (near != foe && near.squaredDistanceTo(foe) < 9) {
					score += 14;
				}
			}
			if (s.claimed.contains(foe)) {
				score -= 700;
			}
			if (s.done.contains(foe)) {
				score -= 2000;
			}
			if (score > bestScore) {
				best = foe;
				bestScore = score;
			}
		}
		return best;
	}

	static boolean clear(ServerPlayerEntity player, Vec3d from, Vec3d to) {
		return player.getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS;
	}

	static void tick() {
		for (Pending p : List.copyOf(PENDING)) {
			if (--p.ticks[0] <= 0) {
				PENDING.remove(p);
				if (!p.player.isRemoved()) {
					if (p.lead) {
						strike(p.player, p.chip, p.kind);
					} else {
						burst(p.player, p.chip, p.kind);
					}
				}
			}
		}
		if (SHARDS.isEmpty()) {
			return;
		}
		List<Shard> now = new ArrayList<>(SHARDS);
		SHARDS.clear();
		for (Shard s : now) {
			if (s.player.isRemoved() || !s.player.isAlive()) {
				continue;
			}
			if (--s.timer > 0 || arrive(s)) {
				SHARDS.add(s);
			}
		}
	}

	/** 목적지에 닿았다. @return 계속 튀면 true */
	private static boolean arrive(Shard s) {
		s.at = s.to;
		if (s.target != null) {
			LivingEntity target = s.target;
			if (Magnetics.canHurt(s.player, target)) {
				s.at = Magnetics.center(target);
				Vec3d push = Magnetics.away(s.player.getPos(), target, Magnetics.flatLook(s.player)).multiply(0.10).add(0, 0.08, 0);
				float crit = s.kind == BLADE && s.player.getRandom().nextFloat() < ChipConfig.BLADE_CRIT ? ChipConfig.BLADE_CRIT_POWER : 1f;
				ChipCombat.hurt(s.player, target, s.damage * crit * (s.done.contains(target) ? 0.5f : 1f), s.skin, push, s.kind == SWEET || crit > 1f ? 2 : s.kind == CARD ? 1 : 0);
				ChipCombat.fx(s.player, Fx.HOP_HIT, s.skin, s.at, ChipConfig.SPLIT[s.kind], 0, List.of(s.at), true);
				SoundGate.play(s.player.getServerWorld(), s.at, ModSounds.CHIP_RICOCHET, SoundCategory.PLAYERS, 0.8f, 0.95f + 0.09f * (ChipConfig.HOPS[s.kind] - s.hops));
				s.player.heal(DeckConfig.HEAL_CARD * 2);
			}
			s.done.add(target);
			if (s.kind == PEN && !s.refracted) {
				refract(s);
			}
			s.damage *= ChipConfig.HOP_FALLOFF;
			s.hops--;
			return s.hops > 0 && aim(s);
		}
		s.bounces++;
		if (s.wall != null && s.bounces < ChipConfig.BLOCK_BOUNCES) {
			Vec3d n = Vec3d.of(s.wall.getVector());
			s.direction = s.direction.subtract(n.multiply(2 * s.direction.dotProduct(n)));
			SoundGate.play(s.player.getServerWorld(), s.at, ModSounds.CHIP_RICOCHET, SoundCategory.PLAYERS, 0.7f, 0.9f + 0.12f * s.bounces);
			return aim(s);
		}
		if (s.wall != null) {
			shock(s);
		}
		return false;
	}

	/** 펜이 먹인 회전이 부딪힌 자리에서 한 갈래를 더 꺾어 낸다. */
	private static void refract(Shard from) {
		Shard s = new Shard();
		s.player = from.player;
		s.kind = from.kind;
		s.skin = from.skin;
		s.hops = 1;
		s.damage = from.damage * ChipConfig.REFRACT;
		s.at = from.at;
		s.claimed = from.claimed;
		s.done.addAll(from.done);
		s.direction = from.direction;
		s.refracted = true;
		if (aim(s)) {
			SHARDS.add(s);
		}
	}

	private static void shock(Shard s) {
		for (LivingEntity target : Magnetics.around(s.player, s.at.add(0, -0.5, 0), ChipConfig.SHOCK_RADIUS, 2.5, false)) {
			ChipCombat.hurt(s.player, target, ChipConfig.SHOCK_DAMAGE, s.skin, Magnetics.away(s.at, target, Magnetics.flatLook(s.player)).multiply(0.5).add(0, 0.25, 0), 1);
		}
		ChipCombat.fx(s.player, Fx.SHOCK, s.skin, s.at, ChipConfig.SHOCK_RADIUS, 0, List.of(), true);
		SoundGate.play(s.player.getServerWorld(), s.at, ModSounds.CHIP_BURST, SoundCategory.PLAYERS, 0.8f, 0.9f);
	}
}
