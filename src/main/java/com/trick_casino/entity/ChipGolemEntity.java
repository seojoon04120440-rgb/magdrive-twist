package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 칩 골렘. 느리지만 단단하다. 바닥을 내리치거나 칩을 굴려 던진다. */
public class ChipGolemEntity extends CasinoMob {
	public static final int SLAM = 1, HURL = 2;

	public ChipGolemEntity(EntityType<? extends ChipGolemEntity> type, World world) {
		super(type, world);
		experiencePoints = 15;
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 64).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.21).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 9).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6).add(EntityAttributes.GENERIC_ARMOR, 6).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24);
	}

	@Override
	protected int length(int action) {
		return action == SLAM ? 46 : 36;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		getLookControl().lookAt(target, 20f, 20f);
		boolean sees = getVisibilityCache().canSee(target);
		if (rest <= 0 && sees && distance < 2.6) {
			act(SLAM);
		} else if (rest <= 0 && sees && distance > 5 && distance < 13) {
			act(HURL);
		} else if (distance > 1.4) {
			getNavigation().startMovingTo(target, 1.0);
		} else {
			getNavigation().stop();
		}
	}

	@Override
	protected void onAct(int action, int tick) {
		getNavigation().stop();
		LivingEntity target = getTarget();
		if (target != null && tick < (action == SLAM ? 7 : 16)) {
			face(target, action == SLAM ? 30f : 12f);
		}
		if (action == SLAM) {
			if (tick == 4) {
				// 몸이 덜 돌았어도 노린 쪽을 내리친다
				Vec3d to = target == null ? Vec3d.fromPolar(0, getYaw()) : target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
				Marks.place(this, Mark.circle(Mark.Look.SLAM, getPos().add(to.multiply(1.7)), 3.0f, 19), (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE), 0.7f);
				playSound(CasinoSounds.GOLEM_RAISE, 1f, 0.9f + random.nextFloat() * 0.1f);
			}
			if (tick == 46 - 1) {
				rest = 26;
			}
		} else if (tick == 19 && target != null) {
			Vec3d from = ahead(1.0).add(0, 0.6, 0), to = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
			CasinoShot.fire(this, CasinoShot.ROLLER, from, to.multiply(0.72), 7f, look());
			playSound(CasinoSounds.CHIP_ROLL, 1f, 1f);
			rest = 50;
		}
	}

	@Override
	protected float gearChance() {
		return 0.26f;
	}

	@Override
	protected float gearBonus() {
		return 0.18f;
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			CasinoPackets.fx(world, CasinoPackets.Fx.CHIPS, getPos().add(0, 1.2, 0), 26, 0);
		}
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(CasinoSounds.GOLEM_STEP, 0.5f, 0.9f + random.nextFloat() * 0.2f);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.GOLEM_DEATH;
	}
}
