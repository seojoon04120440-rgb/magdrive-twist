package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.boss.VaultMove;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.item.BossCardItem.Skill;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** VIP층의 금고지기. 걸어 다니는 큰 금고다. 가슴의 문이 열려 있을 때가 가장 약하다. */
public class VaultKeeperEntity extends CasinoBoss {
	public static final double HEALTH = 640;

	public VaultKeeperEntity(EntityType<? extends VaultKeeperEntity> type, World world) {
		super(type, world);
	}

	public VaultMove move() {
		return VaultMove.byId(action());
	}

	@Override
	protected int length(int action) {
		return VaultMove.byId(action).total;
	}

	@Override
	protected int phases() {
		return 2;
	}

	@Override
	public int tune() {
		return 4;
	}

	@Override
	protected SoundEvent introSound() {
		return CasinoSounds.VAULT_OPEN;
	}

	@Override
	protected float exposed() {
		return move() == VaultMove.VACUUM && actionTicks() > 14 && actionTicks() < VaultMove.VACUUM.strike ? 1.8f : 0.9f;
	}

	@Override
	protected double spacing() {
		return 4.5;
	}

	@Override
	protected boolean tracks(int action, int tick) {
		VaultMove move = VaultMove.byId(action);
		return move == VaultMove.CHARGE ? tick < 8 : move == VaultMove.SPIN ? tick < 6 : tick < move.strike * 0.7f;
	}

	@Override
	protected int pick(double distance) {
		VaultMove[] pool = distance < 3 ? new VaultMove[] {VaultMove.SLAM, VaultMove.SLAM, VaultMove.VACUUM, VaultMove.SPIN} : phase() == 1 ? new VaultMove[] {VaultMove.SLAM, VaultMove.BARS, VaultMove.BARS, VaultMove.CHARGE, VaultMove.VACUUM} : new VaultMove[] {VaultMove.RAIN, VaultMove.RAIN, VaultMove.CHARGE, VaultMove.VACUUM, VaultMove.SPIN, VaultMove.SPIN, VaultMove.BARS};
		return pool[random.nextInt(pool.length)].ordinal();
	}

	@Override
	protected void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world) {
		VaultMove move = VaultMove.byId(action);
		switch (move) {
			case SLAM -> {
				if (tick == 4) {
					playSound(CasinoSounds.GOLEM_RAISE, 1.4f, 0.7f);
					Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(ahead(2.4)), 3.6f, move.strike - 4), power(12), 0.9f);
				}
				if (tick == move.strike) {
					// 부채로 갈라지는 바닥
					for (int i = -1; i <= 1; i++) {
						Marks.place(this, Mark.line(Mark.Look.SLAM, floor(ahead(3.5)), getYaw() + i * 26, 9, 0.9f, 10 + (phase() == 2 ? 0 : 4)), power(8), 0.5f);
					}
				}
			}
			case BARS -> {
				if (tick >= move.strike && tick <= move.strike + 16 && (tick - move.strike) % (phase() == 2 ? 4 : 8) == 0) {
					Vec3d from = getPos().add(0, 2.0, 0), to = prey.add(0, 0.8, 0).subtract(from).normalize();
					for (int i = -2; i <= 2; i++) {
						CasinoShot.fire(this, CasinoShot.BAR, from.add(to.multiply(1.2)), to.rotateY((float) Math.toRadians(i * 13)).multiply(0.85).add(0, 0.05, 0), power(7), i + 2);
					}
					playSound(CasinoSounds.BAR_THROW, 1.2f, 0.9f + random.nextFloat() * 0.2f);
				}
			}
			case RAIN -> {
				if (tick == 4) {
					playSound(CasinoSounds.VAULT_OPEN, 1.2f, 1.2f);
				}
				if (tick >= 12 && tick <= 60 && tick % 6 == 0) {
					for (int i = 0; i < 2; i++) {
						double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? random.nextDouble() * 1.2 : 2.5 + random.nextDouble() * 5;
						Marks.place(this, Mark.circle(Mark.Look.GOLD, floor(prey.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.8f, 22), power(9), 0.35f);
					}
				}
			}
			case VACUUM -> {
				if (tick == 6) {
					playSound(CasinoSounds.VAULT_OPEN, 1.5f, 1f);
				}
				if (tick == 12) {
					Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(getPos()), 3.4f, move.strike - 12), power(17), 1.6f);
					playSound(CasinoSounds.VAULT_SUCK, 1.5f, 1f);
				}
				if (tick > 14 && tick < move.strike - 4) {
					for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(12), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
						Vec3d pull = getPos().subtract(player.getPos()).multiply(1, 0, 1);
						double far = pull.length();
						if (far > 1.5) {
							// 달리면 겨우 벗어날 만큼
							Vec3d v = pull.normalize().multiply(0.075 + 0.05 * Math.max(0, 1 - far / 12));
							player.addVelocity(v.x, 0, v.z);
							player.velocityModified = true;
						}
					}
				}
				if (tick == move.strike) {
					playSound(CasinoSounds.VAULT_SHUT, 1.8f, 1f);
				}
			}
			case CHARGE -> {
				if (tick == 8) {
					aim = yawTo(getPos(), prey);
					setYaw(aim);
					bodyYaw = aim;
					Marks.place(this, Mark.line(Mark.Look.SLAM, floor(getPos()), aim, 12, 1.6f, move.strike - 8), power(13), 1.3f);
					playSound(CasinoSounds.GOLEM_RAISE, 1.3f, 0.8f);
				}
				if (tick >= move.strike && tick < move.strike + 6) {
					move(MovementType.SELF, Vec3d.fromPolar(0, aim).multiply(1.9));
					CasinoPackets.fx(world, Fx.CHIPS, getPos().add(0, 0.4, 0), 2, 0);
				}
			}
			case SPIN -> {
				if (tick == 4) {
					playSound(CasinoSounds.VAULT_SHUT, 1.2f, 1.2f);
				}
				// 벽에 부딪힐 때까지 세 번 굴러 간다
				int round = (tick - 8) / 26, in = (tick - 8) % 26;
				if (tick >= 8 && round < 3) {
					if (in == 0) {
						aim = yawTo(getPos(), prey);
						setYaw(aim);
						bodyYaw = aim;
						Marks.place(this, Mark.line(Mark.Look.SLAM, floor(getPos()), aim, 11, 1.4f, 13), power(10), 1.0f);
						playSound(CasinoSounds.CHIP_ROLL, 1.4f, 0.7f);
					}
					if (in >= 13 && in < 22) {
						move(MovementType.SELF, Vec3d.fromPolar(0, aim).multiply(1.2));
					}
				}
			}
			default -> {
			}
		}
	}

	@Override
	protected void loot(DamageSource source, int looting) {
		// 깊이 들어올수록(위험한 문을 고를수록) 좋아진다
		dropStack((random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(random.nextInt(100) < 45 + tier * 12 ? GearRarity.LEGENDARY : GearRarity.EPIC, random));
		dropGear(0.7f + tier * 0.1f);
		if (random.nextInt(100) < 18 + tier * 9) {
			dropBossCard(Skill.VAULT);
		}
		if (random.nextInt(100) < 45 + tier * 8) {
			dropTarot();
		}
		if (random.nextInt(100) < 20 + tier * 10) {
			dropStack(new ItemStack(CasinoItems.BULLION_LACQUER));
		}
		dropStack(new ItemStack(CasinoItems.INVITATION));
	}

	@Override
	protected float curseChance() {
		return 0.12f + 0.03f * tier;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.VAULT_HURT;
	}
}
