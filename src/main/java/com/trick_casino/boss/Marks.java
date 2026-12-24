package com.trick_casino.boss;

import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoSounds;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import com.magdrive_twist.combat.Magnetics;
import com.trick_casino.entity.DealerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** 깔려 있는 바닥 예고들. 시간이 되면 그 안에 있는 플레이어와 길들인 동물이 맞는다. */
public final class Marks {
	private static final List<Live> LIVE = new ArrayList<>();
	private static int next;

	private static final class Live {
		ServerWorld world;
		LivingEntity owner;
		Mark mark;
		float damage, push;
		int left, id;
	}

	private Marks() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LIVE.clear());
	}

	public static void place(LivingEntity owner, Mark mark, float damage, float push) {
		Live live = new Live();
		live.world = (ServerWorld) owner.getWorld();
		live.owner = owner;
		live.mark = mark;
		live.damage = damage;
		live.push = push;
		live.left = mark.ticks();
		live.id = ++next;
		LIVE.add(live);
		CasinoPackets.mark(live.world, mark, live.id);
	}

	/** 이 몹의 예고를 모두 거둔다. */
	public static void cancel(LivingEntity owner) {
		LIVE.removeIf(live -> {
			if (live.owner != owner) {
				return false;
			}
			CasinoPackets.mark(live.world, new Mark(live.mark.shape(), Mark.Look.AIM, live.mark.at(), 0, 0, 0, 0), live.id);
			return true;
		});
	}

	public static int count(LivingEntity owner) {
		return (int) LIVE.stream().filter(live -> live.owner == owner).count();
	}

	private static void tick() {
		for (Live live : List.copyOf(LIVE)) {
			if (live.owner.isRemoved() || live.owner.getWorld() != live.world || !live.owner.isAlive()) {
				if (LIVE.contains(live)) {
					cancel(live.owner);
				}
				continue;
			}
			if (--live.left <= 0 && LIVE.remove(live)) {
				land(live);
			}
		}
	}

	private static void land(Live live) {
		Mark m = live.mark;
		if (m.look() == Mark.Look.AIM) {
			return;
		}
		SoundEvent sound = switch (m.look()) {
			case CARD -> CasinoSounds.CARD_STAB;
			case CHIP -> CasinoSounds.CHIP_CRASH;
			case CUBE -> CasinoSounds.FLOOR_TURN;
			case BLADE -> CasinoSounds.BLADE_RUSH;
			case SLAM -> CasinoSounds.GOLEM_SLAM;
			case HAND -> CasinoSounds.HAND_SLAM;
			case VOID -> CasinoSounds.VOID_RISE;
			case GOLD -> CasinoSounds.BAR_FALL;
			case LUGGAGE -> CasinoSounds.CHIP_CRASH;
			case TRAIN -> CasinoSounds.TRAIN_ROLL;
			case METEOR -> CasinoSounds.FLOOR_TURN;
			case TOWER -> CasinoSounds.CHIP_LAND;
			case INK -> com.trick_pen.registry.ModSounds.PEN_HIT;
			default -> CasinoSounds.DICE_BLAST;
		};
		live.world.playSound(null, m.at().x, m.at().y, m.at().z, sound, m.mine() ? SoundCategory.PLAYERS : SoundCategory.HOSTILE, 1.1f, 0.94f + live.world.random.nextFloat() * 0.12f);
		hurt(live.world, live.owner, m, live.damage, live.push);
	}

	/** 예고 없이 같은 모양으로 때린다. */
	public static void hurt(ServerWorld world, LivingEntity owner, Mark m, float damage, float push) {
		double r = m.size() + 2;
		if (owner instanceof ServerPlayerEntity player) {
			// 보스 기술 카드: 플레이어가 깔았으니 적만 맞는다. 장비와 모멘텀도 그대로 먹는다
			for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, new Box(m.at().x - r, m.at().y - 3, m.at().z - r, m.at().x + r, m.at().y + 4, m.at().z + r), t -> Magnetics.canHurt(player, t) && Magnetics.isFoe(player, t) && m.covers(t.getPos(), t.getWidth() / 2))) {
				Vec3d away = Magnetics.away(m.at(), target, Vec3d.ZERO);
				Magnetics.strike(player, target, damage, 0.3f, away.multiply(push).add(0, m.look() == Mark.Look.TOWER ? 0.72 : 0.18 + push * 0.25, 0), 2);
				if (m.look() == Mark.Look.TOWER || m.look() == Mark.Look.INK) {
					Magnetics.lock(player, target, 26);
				}
			}
			return;
		}
		for (LivingEntity target : world.getEntitiesByClass(LivingEntity.class, new Box(m.at().x - r, m.at().y - 3, m.at().z - r, m.at().x + r, m.at().y + 4, m.at().z + r), t -> t != owner && t.isAlive() && !(t instanceof Monster) && !t.isSpectator())) {
			if (!m.covers(target.getPos(), target.getWidth() / 2)) {
				continue;
			}
			boolean hit = target.damage(world.getDamageSources().mobAttack(owner), damage);
			if (hit && owner instanceof DealerEntity dealer && target instanceof PlayerEntity) {
				dealer.touched();
			}
			if (hit && push > 0) {
				Vec3d from = m.shape() == Mark.Shape.LINE ? m.at() : m.at(), away = new Vec3d(target.getX() - from.x, 0, target.getZ() - from.z);
				away = away.lengthSquared() < 1e-4 ? Vec3d.fromPolar(0, m.yaw()) : away.normalize();
				target.addVelocity(away.x * push, 0.18 + push * 0.22, away.z * push);
				target.velocityModified = true;
			}
		}
	}
}
