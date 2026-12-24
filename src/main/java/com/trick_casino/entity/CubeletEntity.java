package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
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

/** 폐공장에서 돌아다니는 작은 큐브. 통통 뛰어다니다가 높이 뛰어 덮친다. */
public class CubeletEntity extends CasinoMob {
	public static final int POUNCE = 1, LAND = 20;
	private Vec3d leap = Vec3d.ZERO;
	/** 화면용: 뛸 때마다 구른 각도. */
	public float roll, lastRoll;

	public CubeletEntity(EntityType<? extends CubeletEntity> type, World world) {
		super(type, world);
		experiencePoints = 6;
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 22).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 26);
	}

	@Override
	protected int length(int action) {
		return 34;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		getLookControl().lookAt(target, 30f, 30f);
		if (distance < 6 && rest <= 0 && isOnGround() && getVisibilityCache().canSee(target)) {
			getNavigation().stop();
			act(POUNCE);
		} else if (distance > 1.5) {
			getNavigation().startMovingTo(target, 1.1);
		}
	}

	@Override
	protected void onAct(int action, int tick) {
		getNavigation().stop();
		LivingEntity target = getTarget();
		if (target != null && tick < 6) {
			face(target, 24f);
		}
		if (tick == 6) {
			Vec3d to = (target == null ? ahead(3) : target.getPos()).subtract(getPos()).multiply(1, 0, 1), goal = getPos().add(to.normalize().multiply(Math.min(6, to.length())));
			leap = goal.subtract(getPos()).multiply(1.0 / (LAND - 7));
			Marks.place(this, Mark.circle(Mark.Look.CUBE, new Vec3d(goal.x, getY(), goal.z), 1.5f, LAND - 6), (float) getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE), 0.4f);
			playSound(CasinoSounds.DICE_HOP, 1f, 1.2f);
		}
		if (tick > 6 && tick <= LAND - 1) {
			move(net.minecraft.entity.MovementType.SELF, leap);
		}
		if (tick == LAND) {
			rest = 24 + random.nextInt(24);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			lastRoll = roll;
			double moved = Math.hypot(getX() - prevX, getZ() - prevZ);
			// 가만히 서면 가장 가까운 면으로 눕는다
			float rest = Math.round(roll / 1.5708f) * 1.5708f;
			roll = action() == POUNCE ? roll : moved > 0.02 ? roll + (float) moved * 1.6f : roll + (rest - roll) * 0.25f;
		}
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			CasinoPackets.fx(world, Fx.STICKERS, getPos().add(0, 0.4, 0), 10, 0);
		}
	}

	@Override
	public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.CUBE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return com.magdrive_twist.registry.ModSounds.TWIST_FINISH;
	}
}
