package com.trick_casino.entity;

import com.trick_casino.boss.ConductorMove;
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

/** 유령 열차의 차장. 맨 앞 칸에서 기다린다. 좁은 칸이라 줄을 바꿔 가며 피해야 한다. */
public class ConductorEntity extends CasinoBoss {
	public static final double HEALTH = 560;

	public ConductorEntity(EntityType<? extends ConductorEntity> type, World world) {
		super(type, world);
	}

	public ConductorMove move() {
		return ConductorMove.byId(action());
	}

	@Override
	protected int length(int action) {
		return ConductorMove.byId(action).total;
	}

	@Override
	protected int phases() {
		return 2;
	}

	@Override
	public int tune() {
		return 5;
	}

	@Override
	protected SoundEvent introSound() {
		return CasinoSounds.TRAIN_WHISTLE;
	}

	@Override
	protected double spacing() {
		return 5;
	}

	@Override
	protected boolean tracks(int action, int tick) {
		return tick < ConductorMove.byId(action).strike * 0.7f;
	}

	@Override
	protected int pick(double distance) {
		ConductorMove[] pool = distance < 3 ? new ConductorMove[] {ConductorMove.SWEEP, ConductorMove.SWEEP, ConductorMove.DIVE, ConductorMove.BRAKE} : phase() == 1 ? new ConductorMove[] {ConductorMove.TICKETS, ConductorMove.TICKETS, ConductorMove.RAILS, ConductorMove.DIVE, ConductorMove.WHISTLE} : new ConductorMove[] {ConductorMove.RAILS, ConductorMove.RAILS, ConductorMove.BRAKE, ConductorMove.BRAKE, ConductorMove.DIVE, ConductorMove.TICKETS};
		ConductorMove move = pool[random.nextInt(pool.length)];
		return (move == ConductorMove.WHISTLE && minions() >= 3 ? ConductorMove.TICKETS : move).ordinal();
	}

	@Override
	protected void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world) {
		ConductorMove move = ConductorMove.byId(action);
		switch (move) {
			case SWEEP -> {
				if (tick == 4) {
					Marks.place(this, Mark.cone(Mark.Look.VOID, floor(getPos()), getYaw(), 5.2f, 80f, move.strike - 4), power(9), 0.8f);
					playSound(CasinoSounds.LANTERN, 1.2f, 1f);
				}
			}
			case TICKETS -> {
				if (tick == move.strike || tick == move.strike + 10 || phase() == 2 && tick == move.strike + 20) {
					float yaw = yawTo(getPos(), prey);
					for (int i = -3; i <= 3; i++) {
						Vec3d dir = Vec3d.fromPolar(0, yaw + i * 9 + (tick == move.strike + 10 ? 4.5f : 0));
						CasinoShot.fire(this, CasinoShot.CARD, getPos().add(dir.multiply(0.8)).add(0, 1.2, 0), dir.multiply(0.9).add(0, -0.03, 0), power(6), 200 + i * 7);
					}
					playSound(CasinoSounds.CARD_THROW, 1.4f, 0.85f);
				}
			}
			case RAILS -> {
				// 가로로 셋으로 나눈 줄 가운데 둘. 안전한 줄은 매번 바뀐다
				if (tick == 4 || tick == 34 || phase() == 2 && tick == 60) {
					int safe = random.nextInt(3);
					Vec3d base = home == null ? getPos() : home;
					for (int i = 0; i < 3; i++) {
						if (i != safe) {
							Marks.place(this, Mark.line(Mark.Look.TRAIN, floor(new Vec3d(base.x + (i - 1) * 3.6, base.y, base.z + 14)), 180, 34, 1.7f, 30), power(14), 1.0f);
						}
					}
					playSound(CasinoSounds.TRAIN_WHISTLE, 1.0f, 1.25f);
				}
			}
			case BRAKE -> {
				if (tick == 6) {
					playSound(CasinoSounds.TRAIN_BRAKE, 1.5f, 1f);
				}
				if (tick == move.strike) {
					for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(24), p -> p.isAlive() && !p.isSpectator())) {
						Vec3d fling = Vec3d.fromPolar(0, getYaw()).multiply(-0.9);
						player.addVelocity(fling.x, 0.25, fling.z);
						player.velocityModified = true;
					}
				}
				if (tick >= move.strike && tick <= move.strike + 24 && (tick - move.strike) % 6 == 0) {
					for (int i = 0; i < 2; i++) {
						double r = i == 0 ? 0.4 : 3.5;
						Marks.place(this, Mark.circle(Mark.Look.LUGGAGE, floor(prey.add(random.nextGaussian() * r, 0, random.nextGaussian() * r)), 1.7f, 18), power(8), 0.4f);
					}
				}
			}
			case WHISTLE -> {
				if (tick == move.strike) {
					playSound(CasinoSounds.TRAIN_WHISTLE, 1.3f, 1.1f);
					for (int i = -1; i <= 1; i += 2) {
						call(world, target, new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world), floor(getPos().add(Vec3d.fromPolar(0, getYaw() + i * 70).multiply(2.4))));
					}
				}
			}
			case DIVE -> {
				if (tick == 8 && target != null) {
					CasinoPackets.fx(world, Fx.GHOST, getPos().add(0, 1.3, 0), 0, 0);
					playSound(CasinoSounds.CARD_VANISH, 1.3f, 0.7f);
					for (int i = 0; i < 12; i++) {
						Vec3d back = floor(prey.add(Vec3d.fromPolar(0, target.getYaw() + 180 + random.nextInt(60) - 30).multiply(2.2 - i * 0.08)));
						if (fits(back)) {
							requestTeleport(back.x, back.y, back.z);
							break;
						}
					}
					setYaw(yawTo(getPos(), prey));
					bodyYaw = headYaw = getYaw();
					CasinoPackets.fx(world, Fx.GHOST, getPos().add(0, 1.3, 0), 0, 0);
					Marks.place(this, Mark.cone(Mark.Look.BLADE, floor(getPos()), getYaw(), 4.4f, 60f, move.strike - 6), power(11), 0.8f);
				}
			}
			default -> {
			}
		}
	}

	@Override
	protected void loot(DamageSource source, int looting) {
		dropStack((random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(random.nextInt(100) < 50 ? GearRarity.LEGENDARY : GearRarity.EPIC, random));
		dropGear(0.8f);
		if (random.nextInt(100) < 28) {
			dropBossCard(Skill.TRAIN);
		}
		if (random.nextInt(100) < 60) {
			dropTarot();
		}
		if (random.nextInt(100) < 35) {
			dropStack(new ItemStack(CasinoItems.GHOST_LACQUER));
		}
		dropStack(new ItemStack(CasinoItems.VIP_CARD));
	}

	@Override
	protected float curseChance() {
		return 0.15f;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.GHOST_HURT;
	}
}
