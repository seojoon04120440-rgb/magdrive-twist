package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.item.BossCardItem.Skill;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import com.trick_casino.boss.GolemMove;

/** 폐공장의 큐브 골렘. 몸이 전부 큐브이고, 가슴이 벌어져 코어가 보일 때 가장 아프다. */
public class CubeGolemEntity extends CasinoBoss {
	public static final double HEALTH = 760;

	public CubeGolemEntity(EntityType<? extends CubeGolemEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected int length(int action) {
		return GolemMove.byId(action).total;
	}

	@Override
	protected int phases() {
		return 3;
	}

	@Override
	protected float sturdy() {
		return 170;
	}

	@Override
	public int tune() {
		return 6;
	}

	@Override
	protected SoundEvent introSound() {
		return CasinoSounds.GOLEM_WAKE;
	}

	@Override
	protected double spacing() {
		return 5;
	}

	@Override
	protected float exposed() {
		GolemMove move = GolemMove.byId(action());
		int t = actionTicks();
		return move == GolemMove.MAGNET && t > 14 && t < 66 || move == GolemMove.SCATTER && t > 74 ? 1.8f : move == GolemMove.SCATTER && t > 14 ? 0.3f : 0.9f;
	}

	@Override
	protected boolean tracks(int action, int tick) {
		GolemMove move = GolemMove.byId(action);
		return move == GolemMove.LEAP ? tick < 10 : move != GolemMove.SCATTER && tick < move.strike * 0.7f;
	}

	@Override
	protected int pick(double distance) {
		GolemMove[] pool = distance < 3.5 ? new GolemMove[] {GolemMove.SLAM, GolemMove.SLAM, GolemMove.MAGNET, GolemMove.TURN} : phase() == 1 ? new GolemMove[] {GolemMove.SLAM, GolemMove.METEOR, GolemMove.TURN, GolemMove.LEAP} : phase() == 2 ? new GolemMove[] {GolemMove.METEOR, GolemMove.LEAP, GolemMove.TURN, GolemMove.MAGNET, GolemMove.SCATTER} : new GolemMove[] {GolemMove.LEAP, GolemMove.LEAP, GolemMove.SCATTER, GolemMove.METEOR, GolemMove.TURN, GolemMove.MAGNET};
		return pool[random.nextInt(pool.length)].ordinal();
	}

	@Override
	protected void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world) {
		GolemMove move = GolemMove.byId(action);
		switch (move) {
			case SLAM -> {
				if (tick == 3) {
					playSound(CasinoSounds.GOLEM_RAISE, 1.4f, 0.8f);
					Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(ahead(2.8)), 3.8f, move.strike - 3), power(13), 0.9f);
				}
				if (tick == move.strike) {
					// 큐브의 세 줄처럼 갈라진다
					Vec3d side = Vec3d.fromPolar(0, getYaw() + 90);
					for (int i = -1; i <= 1; i++) {
						Marks.place(this, Mark.line(Mark.Look.CUBE, floor(ahead(3).add(side.multiply(i * 2.6))), getYaw(), 11, 0.95f, 9 + Math.abs(i) * 5), power(9), 0.4f);
					}
				}
			}
			case TURN -> {
				if (tick == 4) {
					aim = getYaw();
					playSound(CasinoSounds.CUBE_RISE, 1.4f, 0.8f);
				}
				if (tick >= 6 && (tick - 6) % 16 == 0 && tick < 72) {
					// 네 쪽 가운데 둘씩, 한 번에 45도씩 돌아간다
					int turn = (tick - 6) / 16;
					for (int i = 0; i < 2; i++) {
						Marks.place(this, Mark.cone(Mark.Look.CUBE, floor(getPos()), aim + turn * 45 + i * 180, 11, 44f, 15), power(9), 0.4f);
					}
					if (phase() == 3) {
						Marks.place(this, Mark.circle(Mark.Look.CUBE, floor(prey), 2f, 17), power(8), 0.3f);
					}
				}
			}
			case METEOR -> {
				if (tick == move.strike) {
					playSound(CasinoSounds.BAR_THROW, 1.5f, 0.7f);
				}
				if (tick >= move.strike + 2 && tick <= 62 && tick % (phase() == 1 ? 9 : 6) == 0) {
					double a = random.nextDouble() * Math.PI * 2, r = tick % 12 == 0 ? 0 : 1.5 + random.nextDouble() * 5;
					Marks.place(this, Mark.circle(Mark.Look.METEOR, floor(prey.add(Math.cos(a) * r, 0, Math.sin(a) * r)), tick % 12 == 0 ? 2.8f : 2f, 24), power(11), 0.6f);
				}
			}
			case LEAP -> {
				// 큐브 한 덩어리로 세 번 뛴다. 24틱에 한 번씩 내려앉는다 (CubeGolemDrawer 의 그림과 같은 박자)
				int hop = (tick - 18) / 24, in = (tick - 18) % 24;
				if (tick >= 18 && hop < 3) {
					if (in == 0) {
						Vec3d to = prey.subtract(getPos()).multiply(1, 0, 1), goal = getPos().add(to.normalize().multiply(Math.min(9, to.length())));
						leap = goal.subtract(getPos()).multiply(1 / 18.0);
						Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(goal), 3.6f, 18), power(14), 1.1f);
						playSound(CasinoSounds.GOLEM_RAISE, 1.2f, 1.1f);
					}
					if (in < 18) {
						move(net.minecraft.entity.MovementType.SELF, leap);
					}
				}
			}
			case MAGNET -> {
				if (tick == 8) {
					playSound(CasinoSounds.VAULT_SUCK, 1.5f, 1.2f);
					Marks.place(this, Mark.circle(Mark.Look.CUBE, floor(getPos()), 4.6f, move.strike - 8), power(17), 1.7f);
				}
				if (tick > 12 && tick < move.strike - 3) {
					drag(world, 14, 0.08);
				}
			}
			case SCATTER -> {
				if (tick == 12) {
					playSound(CasinoSounds.DEALER_BREAK, 1.5f, 0.7f);
					CasinoPackets.fx(world, Fx.BREAK, getPos().add(0, 1.8, 0), 0, 0);
				}
				if (tick >= 18 && tick <= 70 && tick % 5 == 0) {
					double a = tick * 0.9, r = tick % 10 == 0 ? 0.5 : 3 + random.nextDouble() * 4;
					Marks.place(this, Mark.circle(Mark.Look.METEOR, floor(prey.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.8f, 20), power(9), 0.4f);
				}
				if (tick == 76) {
					// 다시 뭉칠 때 코어가 드러난다
					playSound(CasinoSounds.CUBE_RISE, 1.5f, 0.7f);
				}
			}
			default -> {
			}
		}
	}

	private Vec3d leap = Vec3d.ZERO;

	@Override
	protected void loot(DamageSource source, int looting) {
		treasure(tier, 0.75f);
		dropStack(new ItemStack(CasinoItems.CUBE_SHARD));
		dropStack(new ItemStack(CasinoItems.CUBE_PART, 2 + random.nextInt(3)));
		if (random.nextInt(100) < 22 + tier * 8) {
			dropBossCard(Skill.GOLEM);
		}
		if (random.nextInt(100) < 25 + tier * 10) {
			dropStack(new ItemStack(CasinoItems.STICKER_LACQUER));
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.CUBE_HURT;
	}
}
