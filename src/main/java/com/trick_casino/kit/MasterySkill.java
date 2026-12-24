package com.trick_casino.kit;

import com.cardistry_deck.entity.PlayingCardEntity;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.finish.Finisher;
import com.trick_casino.item.BossCardItem;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/** 숙련도 2에서 열리는 무기마다의 기술. 4부터는 한 단계 자란다. */
public final class MasterySkill {
	public static final int REST = 160, REST_MASTER = 110;
	/** 카드 집이 도는 시간. */
	public static final int HOUSE = 80;

	private MasterySkill() {
	}

	public static int rest(int level) {
		return level >= Mastery.MASTER ? REST_MASTER : REST;
	}

	public static boolean use(ServerPlayerEntity player) {
		Weapon weapon = Weapon.of(player.getMainHandStack());
		int level = Mastery.level(player, weapon);
		Kit.State s = Kit.state(player);
		if (level < Mastery.OPEN || player.getWorld().getTime() < s.skillReady || Finisher.running(player) || !play(player, weapon, level >= Mastery.GROWN)) {
			return false;
		}
		s.skillReady = player.getWorld().getTime() + rest(level);
		return true;
	}

	/** @param grown 자란 기술 */
	public static boolean play(ServerPlayerEntity player, Weapon weapon, boolean grown) {
		ServerWorld world = player.getServerWorld();
		Vec3d here = player.getPos(), dir = Vec3d.fromPolar(0, player.getYaw());
		switch (weapon) {
			case CUBE -> {
				// 큐브 유성: 보는 곳에 거대한 큐브가 떨어지고, 자라면 조각 넷이 뒤따른다
				Vec3d at = BossCardItem.aim(player);
				Marks.place(player, Mark.circle(Mark.Look.METEOR, at, 3.4f, 18).byPlayer(), 20, 0.7f);
				for (int i = 0; grown && i < 4; i++) {
					double a = Math.PI / 4 + i * Math.PI / 2;
					Marks.place(player, Mark.circle(Mark.Look.METEOR, BossCardItem.floor(player, at.add(Math.cos(a) * 4.2, 0, Math.sin(a) * 4.2)), 1.9f, 24 + i * 3).byPlayer(), 9, 0.4f);
				}
				Kit.sound(player, here, CasinoSounds.CUBE_RISE, 1.1f, 1.15f);
			}
			case CARD -> {
				// 카드 집: 카드가 둘레를 돌며 베고, 날아오는 것을 막는다. 자라면 끝에 사방으로 쏘아진다
				CasinoPackets.fx(world, Fx.HOUSE, here, player.getId(), HOUSE);
				Kit.sound(player, here, com.cardistry_deck.registry.ModSounds.SYBIL_FLOURISH, 1f, 1f);
				for (int t = 4; t <= HOUSE; t += 4) {
					boolean hit = t % 8 == 0;
					Kit.later(player, t, () -> {
						if (hit) {
							for (LivingEntity foe : Magnetics.around(player, player.getPos(), 3.3f, 3, false)) {
								Magnetics.strike(player, foe, 4f, 0.3f, Magnetics.away(player.getPos(), foe, Vec3d.ZERO).multiply(0.28).add(0, 0.05, 0), 0);
							}
						}
						for (ProjectileEntity shot : world.getEntitiesByClass(ProjectileEntity.class, player.getBoundingBox().expand(3.2), p -> p.getOwner() != player && !p.isRemoved())) {
							CasinoPackets.fx(world, Fx.CARDS, shot.getPos(), 3, 0);
							shot.discard();
						}
					});
				}
				if (grown) {
					Kit.later(player, HOUSE, () -> {
						Vec3d from = player.getPos().add(0, 1.1, 0);
						List<LivingEntity> foes = Magnetics.around(player, player.getPos(), 14, 6, false);
						for (int i = 0; i < 16; i++) {
							Vec3d to = foes.isEmpty() ? Vec3d.fromPolar(0, player.getYaw() + i * 22.5f) : Magnetics.center(foes.get(i % foes.size())).subtract(from).normalize().rotateY((float) Math.toRadians((i / Math.max(1, foes.size()) % 3 - 1) * 5));
							world.spawnEntity(new PlayingCardEntity(world, player, from, to.multiply(1.4), Vec3d.ZERO, 2, i * 3, 6f, 0.4f));
						}
						Kit.sound(player, from, com.cardistry_deck.registry.ModSounds.SYBIL_BURST, 1f, 1.1f);
					});
				}
			}
			case CHIP -> {
				// 칩 기둥: 앞으로 줄지어 솟으며 적을 띄운다. 자라면 끝에 거대한 칩이 덮친다
				for (int i = 0; i < 5; i++) {
					Marks.place(player, Mark.circle(Mark.Look.TOWER, BossCardItem.floor(player, here.add(dir.multiply(2.4 + i * 2.3))), 1.7f, 6 + i * 4).byPlayer(), 10, 0.1f);
				}
				if (grown) {
					Marks.place(player, Mark.circle(Mark.Look.CHIP, BossCardItem.floor(player, here.add(dir.multiply(8))), 4.2f, 38).byPlayer(), 16, 0.7f);
				}
				Kit.sound(player, here, CasinoSounds.CHIP_ROLL, 1f, 1.2f);
			}
			case YOYO -> {
				// 세계 일주: 커다란 요요가 둘레를 돌며 끌어모은다. 자라면 마지막에 땅을 찍는다
				int turns = grown ? 6 : 4;
				CasinoPackets.fx(world, Fx.WORLD, here, player.getId(), turns * 7);
				Kit.sound(player, here, com.trick_yoyo.registry.ModSounds.YOYO_THROW, 1.1f, 0.85f);
				for (int i = 1; i <= turns; i++) {
					Kit.later(player, i * 7, () -> {
						Vec3d at = player.getPos();
						List<LivingEntity> foes = Magnetics.around(player, at, 6.2f, 4, false);
						for (LivingEntity foe : foes) {
							Magnetics.strike(player, foe, 5f, 0.3f, null, 0);
							Magnetics.pull(foe, at.add(Magnetics.away(at, foe, dir).multiply(2.4)), 0.7, 0.1);
						}
						Magnetics.lockAll(player, foes, 12);
						Kit.sound(player, at, com.trick_yoyo.registry.ModSounds.YOYO_LOOPING, 0.9f, 0.9f);
					});
				}
				if (grown) {
					Kit.later(player, turns * 7, () -> Marks.place(player, Mark.circle(Mark.Look.SLAM, player.getPos(), 5f, 6).byPlayer(), 13, 0.5f));
				}
			}
			case BALISONG -> {
				// 그림자 베기: 가까운 적 여럿을 차례로 벤다. 자라면 벤 자리가 한꺼번에 다시 벌어진다
				List<LivingEntity> foes = Magnetics.around(player, here, 9, 4, true).stream().sorted(Comparator.comparingDouble(foe -> foe.squaredDistanceTo(player))).limit(grown ? 8 : 5).toList();
				if (foes.isEmpty()) {
					return false;
				}
				Magnetics.lockAll(player, foes, 14 + foes.size() * 3);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, foes.size() * 3 + 8, 2, false, false, false));
				for (int i = 0; i < foes.size(); i++) {
					LivingEntity foe = foes.get(i);
					int k = i;
					Kit.later(player, i * 3 + 1, () -> slash(player, foe, 11, k, false));
					if (grown) {
						Kit.later(player, foes.size() * 3 + 8, () -> slash(player, foe, 8, k, true));
					}
				}
				Kit.sound(player, here, CasinoSounds.BLADE_RUSH, 1f, 1.2f);
			}
			case PEN -> {
				// 시그니처: 앞으로 잉크 획이 뻗었다가 가시처럼 솟는다. 자라면 세 획
				float yaw = player.getYaw();
				Marks.place(player, Mark.line(Mark.Look.INK, BossCardItem.floor(player, here.add(dir)), yaw, 14, 1.35f, 10).byPlayer(), 16, 0.35f);
				for (int side = -1; grown && side <= 1; side += 2) {
					Marks.place(player, Mark.line(Mark.Look.INK, BossCardItem.floor(player, here.add(dir)), yaw + side * 24, 13, 1.35f, 16).byPlayer(), 11, 0.35f);
				}
				Kit.sound(player, here, com.trick_pen.registry.ModSounds.PEN_WHIP, 1.1f, 0.85f);
			}
			default -> {
				return false;
			}
		}
		return true;
	}

	private static void slash(ServerPlayerEntity player, LivingEntity foe, float damage, int i, boolean echo) {
		if (!foe.isAlive() || foe.getWorld() != player.getWorld()) {
			return;
		}
		Magnetics.strike(player, foe, damage, 0.6f, new Vec3d(0, 0.08, 0), 2);
		CasinoPackets.fx(player.getServerWorld(), Fx.SLASH, Magnetics.center(foe), i, echo ? 1 : 0);
		Kit.sound(player, foe.getPos(), com.flipping_balisong.registry.ModSounds.BALISONG_SLASH, 0.8f, 1f + 0.05f * i);
	}
}
