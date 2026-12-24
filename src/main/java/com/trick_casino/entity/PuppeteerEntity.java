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

import com.trick_casino.boss.PuppeteerMove;

/** 버려진 극장의 인형술사. 두 요요와 줄로 싸우고, 꼭두각시를 부린다. 꼭두각시가 셋 넘게 살아 있으면 잘 안 다친다. */
public class PuppeteerEntity extends CasinoBoss {
	public static final double HEALTH = 700;

	public PuppeteerEntity(EntityType<? extends PuppeteerEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected int length(int action) {
		return PuppeteerMove.byId(action).total;
	}

	@Override
	protected int phases() {
		return 3;
	}

	@Override
	public int tune() {
		return 7;
	}

	@Override
	protected SoundEvent introSound() {
		return CasinoSounds.CURTAIN;
	}

	@Override
	protected double spacing() {
		return 7.5;
	}

	@Override
	protected float exposed() {
		return minions() >= 3 ? 0.45f : 1f;
	}

	@Override
	protected boolean tracks(int action, int tick) {
		PuppeteerMove move = PuppeteerMove.byId(action);
		return move == PuppeteerMove.LASH ? tick < 9 || tick > 17 && tick < 25 : move == PuppeteerMove.HOOK ? tick < 13 || tick > 34 && tick < 40 : tick < move.strike;
	}

	@Override
	protected int pick(double distance) {
		boolean empty = minions() < 2;
		PuppeteerMove[] pool = distance < 3 ? new PuppeteerMove[] {PuppeteerMove.WHEEL, PuppeteerMove.WHEEL, PuppeteerMove.LASH} : phase() == 1 ? new PuppeteerMove[] {PuppeteerMove.LASH, PuppeteerMove.LASH, PuppeteerMove.STRINGS, PuppeteerMove.HOOK, empty ? PuppeteerMove.CALL : PuppeteerMove.WHEEL} : new PuppeteerMove[] {PuppeteerMove.LASH, PuppeteerMove.STRINGS, PuppeteerMove.HOOK, PuppeteerMove.WHEEL, PuppeteerMove.SPOT, empty ? PuppeteerMove.CALL : PuppeteerMove.STRINGS};
		return pool[random.nextInt(pool.length)].ordinal();
	}

	@Override
	protected void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world) {
		PuppeteerMove move = PuppeteerMove.byId(action);
		switch (move) {
			case LASH -> {
				if (tick == 2 || tick == 18) {
					playSound(com.trick_yoyo.registry.ModSounds.YOYO_THROW, 1.3f, 0.8f);
				}
				if (tick == 9 || tick == 25) {
					Marks.place(this, Mark.line(Mark.Look.BLADE, floor(getPos()), getYaw(), 12, 1.0f, tick == 9 ? 6 : 6), power(10), 0.6f);
				}
			}
			case WHEEL -> {
				if (tick == 4) {
					Marks.place(this, Mark.circle(Mark.Look.BLADE, floor(getPos()), 6.2f, move.strike - 2), power(7), 0.9f);
					playSound(com.trick_yoyo.registry.ModSounds.YOYO_LOOPING, 1.4f, 0.7f);
				}
				if (tick > move.strike + 4 && tick < 60 && tick % 6 == 0) {
					// 도는 요요를 따라 부채꼴이 돈다
					float a = getYaw() + tick * 24;
					for (int i = 0; i < 2; i++) {
						Marks.place(this, Mark.cone(Mark.Look.BLADE, floor(getPos()), a + i * 180, 6.6f, 34f, 7), power(6), 0.5f);
					}
					playSound(com.trick_yoyo.registry.ModSounds.YOYO_LOOPING, 1f, 0.9f);
				}
			}
			case STRINGS -> {
				if (tick == 6) {
					playSound(CasinoSounds.PUPPET_STRING, 1.5f, 0.8f);
				}
				if (tick >= 14 && tick <= 62 && tick % 8 == 6) {
					float turn = random.nextFloat() * 180;
					for (int i = 0; i < (phase() == 1 ? 1 : 2); i++) {
						Vec3d dir = Vec3d.fromPolar(0, turn + i * 90);
						Marks.place(this, Mark.line(Mark.Look.VOID, floor(prey.subtract(dir.multiply(6))), turn + i * 90, 12, 0.75f, 20), power(9), 0.2f);
					}
				}
			}
			case CALL -> {
				if (tick == 8) {
					playSound(CasinoSounds.PUPPET_STRING, 1.4f, 1.1f);
				}
				if (tick == move.strike) {
					for (int i = 0; i < 2 + Math.min(2, phase()); i++) {
						call(world, target, new PuppetEntity(CasinoEntities.PUPPET, world), getPos().add(Vec3d.fromPolar(0, getYaw() - 75 + i * 50).multiply(2.8)));
					}
				}
			}
			case HOOK -> {
				if (tick == 12) {
					aim = getYaw();
					Marks.place(this, Mark.line(Mark.Look.AIM, floor(getPos()), aim, 13, 0.9f, move.strike - 12), 0, 0);
				}
				if (tick == move.strike + 1) {
					playSound(com.trick_yoyo.registry.ModSounds.YOYO_STRING, 1.5f, 0.9f);
					Mark line = Mark.line(Mark.Look.AIM, getPos(), aim, 13, 0.9f, 0);
					for (LivingEntity caught : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(14), e -> e != this && e.isAlive() && !(e instanceof net.minecraft.entity.mob.Monster) && !e.isSpectator() && !(e instanceof PlayerEntity p && p.isCreative()))) {
						if (line.covers(caught.getPos(), caught.getWidth() / 2)) {
							// 줄에 걸리면 코앞까지 끌려온다
							Vec3d pull = getPos().subtract(caught.getPos()).multiply(1, 0, 1);
							caught.damage(getDamageSources().mobAttack(this), power(5));
							caught.setVelocity(pull.multiply(0.20).add(0, 0.34, 0));
							caught.velocityModified = true;
						}
					}
				}
				if (tick == 34) {
					Marks.place(this, Mark.circle(Mark.Look.SLAM, floor(ahead(2.2)), 3.4f, 11), power(13), 1.0f);
				}
			}
			case SPOT -> {
				if (tick == 2) {
					playSound(CasinoSounds.FINGER_SNAP, 1.5f, 0.8f);
				}
				// 스포트라이트 셋이 저마다 다른 빠르기로 쫓아와 터진다
				if (tick >= 14 && tick <= 98 && (tick - 14) % 14 == 0) {
					Vec3d lead = target == null ? Vec3d.ZERO : target.getPos().subtract(target.prevX, target.prevY, target.prevZ).multiply(1, 0, 1).multiply(8);
					for (int i = 0; i < (phase() == 3 ? 3 : 2); i++) {
						double a = tick * 0.7 + i * 2.1;
						Marks.place(this, Mark.circle(Mark.Look.VOID, floor(i == 0 ? prey.add(lead) : prey.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4)), 2.1f, 22), power(9), 0.3f);
					}
				}
			}
			default -> {
			}
		}
	}

	@Override
	protected void loot(DamageSource source, int looting) {
		treasure(tier, 0.75f);
		dropStack(new ItemStack(CasinoItems.PUPPET_SHARD));
		dropStack(new ItemStack(CasinoItems.PUPPET_THREAD, 2 + random.nextInt(3)));
		if (random.nextInt(100) < 22 + tier * 8) {
			dropBossCard(Skill.PUPPET);
		}
		if (random.nextInt(100) < 25 + tier * 10) {
			dropStack(new ItemStack(CasinoItems.CURTAIN_LACQUER));
		}
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.DEALER_HURT;
	}
}
