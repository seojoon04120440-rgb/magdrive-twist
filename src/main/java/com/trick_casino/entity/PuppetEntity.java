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

/** 줄에 매달린 꼭두각시. 칼을 휘두르고, 줄에 채여 떠올랐다가 내리찍는다. */
public class PuppetEntity extends CasinoMob {
	public static final int SLASH = 1, DROP = 2;
	private Vec3d drift = Vec3d.ZERO;

	public PuppetEntity(EntityType<? extends PuppetEntity> type, World world) {
		super(type, world);
		experiencePoints = 7;
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 26).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.29).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 26);
	}

	@Override
	protected int length(int action) {
		return action == SLASH ? 28 : 40;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		getLookControl().lookAt(target, 30f, 30f);
		if (rest <= 0 && getVisibilityCache().canSee(target)) {
			if (distance < 2) {
				getNavigation().stop();
				act(SLASH);
				return;
			}
			if (distance < 7 && distance > 3 && random.nextInt(12) == 0) {
				getNavigation().stop();
				act(DROP);
				return;
			}
		}
		if (distance > 1.4) {
			getNavigation().startMovingTo(target, distance > 6 ? 1.25 : 1.0);
		} else {
			getNavigation().stop();
		}
	}

	@Override
	protected void onAct(int action, int tick) {
		getNavigation().stop();
		LivingEntity target = getTarget();
		if (target != null && tick < 12) {
			face(target, 16f);
		}
		float power = (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
		if (action == SLASH) {
			if (tick == 15) {
				Marks.hurt((ServerWorld) getWorld(), this, Mark.cone(Mark.Look.BLADE, getPos(), getYaw(), 2.7f, 55f, 0), power, 0.35f);
				playSound(CasinoSounds.SPEAR, 0.8f, 1.2f);
				rest = 18 + random.nextInt(14);
			}
			return;
		}
		if (tick == 8) {
			Vec3d to = (target == null ? ahead(4) : target.getPos()).subtract(getPos()).multiply(1, 0, 1), goal = getPos().add(to.normalize().multiply(Math.min(7, to.length())));
			drift = goal.subtract(getPos()).multiply(1.0 / 14);
			Marks.place(this, Mark.circle(Mark.Look.SLAM, new Vec3d(goal.x, getY(), goal.z), 1.7f, 17), power + 2, 0.4f);
			playSound(CasinoSounds.PUPPET_STRING, 0.9f, 1.2f);
		}
		if (tick > 8 && tick <= 22) {
			move(net.minecraft.entity.MovementType.SELF, drift);
		}
		if (tick == 25) {
			rest = 26 + random.nextInt(20);
		}
	}

	@Override
	public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.PUPPET_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.PUPPET_FALL;
	}
}
