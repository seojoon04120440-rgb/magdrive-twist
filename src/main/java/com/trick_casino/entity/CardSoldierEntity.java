package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 카드 병정. 검은 무늬(♠♣)는 창으로 찌르고, 붉은 무늬(♥♦)는 거리를 두고 카드를 던진다. */
public class CardSoldierEntity extends CasinoMob {
	public static final int THRUST = 1, TOSS = 2;

	public CardSoldierEntity(EntityType<? extends CardSoldierEntity> type, World world) {
		super(type, world);
		experiencePoints = 6;
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 24).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24);
	}

	/** 0~51 */
	public int card() {
		return look() % 52;
	}

	/** 뒷면 그림. */
	public int skin() {
		return look() / 52 % 4;
	}

	public boolean red() {
		int suit = card() / 13;
		return suit == 1 || suit == 2;
	}

	@Override
	protected int length(int action) {
		return action == THRUST ? 28 : 26;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		getLookControl().lookAt(target, 30f, 30f);
		boolean sees = getVisibilityCache().canSee(target);
		if (red()) {
			if (sees && distance < 13 && rest <= 0 && distance > 1.2) {
				getNavigation().stop();
				act(TOSS);
			} else if (distance > 9 || !sees) {
				getNavigation().startMovingTo(target, 1.0);
			} else if (distance < 4.5) {
				// 바짝 붙으면 물러난다
				Vec3d away = getPos().subtract(target.getPos()).multiply(1, 0, 1).normalize().multiply(5).add(getPos());
				getNavigation().startMovingTo(away.x, getY(), away.z, 1.15);
			} else if (age % 30 == 0) {
				Vec3d side = target.getPos().subtract(getPos()).crossProduct(new Vec3d(0, random.nextBoolean() ? 1 : -1, 0)).normalize().multiply(3).add(getPos());
				getNavigation().startMovingTo(side.x, getY(), side.z, 0.8);
			}
			return;
		}
		if (distance < 2.3 && sees && rest <= 0) {
			getNavigation().stop();
			act(THRUST);
		} else if (distance > 1.6) {
			getNavigation().startMovingTo(target, distance > 6 ? 1.2 : 1.0);
		} else {
			getNavigation().stop();
		}
	}

	@Override
	protected void onAct(int action, int tick) {
		getNavigation().stop();
		LivingEntity target = getTarget();
		if (target != null && tick < 10) {
			face(target, 14f);
		}
		if (action == THRUST) {
			if (tick == 9) {
				playSound(CasinoSounds.SPEAR, 0.8f, 0.95f + random.nextFloat() * 0.1f);
			}
			if (tick == 14) {
				Vec3d push = Vec3d.fromPolar(0, getYaw()).multiply(0.34);
				addVelocity(push.x, 0.04, push.z);
				Marks.hurt((ServerWorld) getWorld(), this, Mark.line(Mark.Look.BLADE, getPos(), getYaw(), 3.3f, 0.55f, 0), (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE), 0.35f);
				rest = 18 + random.nextInt(12);
			}
		} else if (tick == 13 && target != null) {
			Vec3d from = getEyePos().add(ahead(0.5).subtract(getPos())), to = target.getPos().add(0, target.getHeight() * 0.55, 0).subtract(from).normalize();
			for (int i = -1; i <= 1; i++) {
				CasinoShot.fire(this, CasinoShot.CARD, from, to.rotateY((float) Math.toRadians(i * 13)).multiply(0.85), 4f, card() + i * 13 + 13);
			}
			playSound(CasinoSounds.CARD_THROW, 0.9f, 0.95f + random.nextFloat() * 0.1f);
			rest = 34 + random.nextInt(20);
		}
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			com.trick_casino.network.CasinoPackets.fx(world, com.trick_casino.network.CasinoPackets.Fx.CARDS, getPos().add(0, 1.1, 0), 14, skin());
		}
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return CasinoSounds.SOLDIER_STEP;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.SOLDIER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.SOLDIER_DEATH;
	}
}
