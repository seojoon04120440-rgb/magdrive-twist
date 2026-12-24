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
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** 주사위 폭탄. 통통 굴러와 심지에 불을 붙인다. 다른 몹 사이에서 터지면 그쪽이 더 아프므로, 날려 보내는 것이 이득이다. */
public class DiceBombEntity extends CasinoMob {
	public static final int FUSE = 1, FUSE_TICKS = 32;
	private static final float RADIUS = 3.0f;

	/** 화면용: 주사위가 굴러간 자세. */
	public final Quaternionf roll = new Quaternionf(), lastRoll = new Quaternionf();
	private int hop;

	public DiceBombEntity(EntityType<? extends DiceBombEntity> type, World world) {
		super(type, world);
		experiencePoints = 5;
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 16).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.2).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 20);
	}

	@Override
	protected int length(int action) {
		return FUSE_TICKS + 1;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		face(target, 40f);
		if (distance < 1.7 && rest <= 0 && isOnGround()) {
			act(FUSE);
			return;
		}
		if (isOnGround() && ++hop >= 9) {
			hop = 0;
			Vec3d to = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
			double speed = MathHelper.clamp(distance * 0.10, 0.22, 0.46);
			setVelocity(to.x * speed, 0.36, to.z * speed);
			velocityModified = true;
			playSound(CasinoSounds.DICE_HOP, 0.7f, 0.9f + random.nextFloat() * 0.25f);
		}
	}

	@Override
	protected void onAct(int action, int tick) {
		if (tick == 1) {
			playSound(CasinoSounds.DICE_FUSE, 1f, 1f);
			Marks.place(this, Mark.circle(Mark.Look.AIM, getPos(), RADIUS, FUSE_TICKS), 0, 0);
		}
		if (tick >= FUSE_TICKS) {
			blast();
		}
	}

	private void blast() {
		ServerWorld world = (ServerWorld) getWorld();
		int face = 1 + random.nextInt(6);
		CasinoPackets.fx(world, CasinoPackets.Fx.DICE, getPos().add(0, 0.4, 0), face, RADIUS);
		world.playSound(null, getBlockPos(), CasinoSounds.DICE_BLAST, getSoundCategory(), 1.2f, 0.95f + random.nextFloat() * 0.1f);
		// 눈이 클수록 아프다. 다른 몹에게는 두 배
		float damage = 4f + face * 1.4f;
		for (LivingEntity other : world.getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(RADIUS), e -> e != this && e.isAlive() && e.squaredDistanceTo(this) < RADIUS * RADIUS * 1.3)) {
			boolean mob = other instanceof Monster;
			if (other instanceof DealerEntity) {
				continue;
			}
			DamageSource source = mob && getTarget() instanceof net.minecraft.entity.player.PlayerEntity player ? world.getDamageSources().playerAttack(player) : world.getDamageSources().mobAttack((MobEntity) this);
			if (other.damage(source, mob ? damage * 2 : damage)) {
				Vec3d away = other.getPos().subtract(getPos()).multiply(1, 0, 1).normalize();
				other.addVelocity(away.x * 0.6, 0.3, away.z * 0.6);
				other.velocityModified = true;
			}
		}
		discard();
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			lastRoll.set(roll);
			Vector3f moved = new Vector3f((float) (getX() - prevX), 0, (float) (getZ() - prevZ));
			float d = moved.length();
			if (d > 0.004f) {
				Vector3f axis = new Vector3f(0, 1, 0).cross(moved).normalize();
				roll.premul(new Quaternionf().rotateAxis(d / 0.42f, axis));
			}
			if (d < 0.06f && isOnGround()) {
				// 멈추면 가장 가까운 면으로 눕는다
				roll.slerp(flat(roll), 0.4f);
			}
			if (action() == FUSE) {
				getWorld().addParticle(net.minecraft.particle.ParticleTypes.SMALL_FLAME, getX(), getY() + 0.95, getZ(), (random.nextFloat() - 0.5) * 0.04, 0.05, (random.nextFloat() - 0.5) * 0.04);
			}
		}
	}

	/** 축에 가장 가까운 자세. */
	private static Quaternionf flat(Quaternionf q) {
		Vector3f x = snap(q.transform(new Vector3f(1, 0, 0)), null), y = snap(q.transform(new Vector3f(0, 1, 0)), x), z = new Vector3f(x).cross(y);
		return new Quaternionf().setFromNormalized(new org.joml.Matrix3f(x, y, z));
	}

	private static Vector3f snap(Vector3f v, Vector3f not) {
		int best = -1;
		for (int i = 0; i < 3; i++) {
			if ((not == null || not.get(i) == 0) && (best < 0 || Math.abs(v.get(i)) > Math.abs(v.get(best)))) {
				best = i;
			}
		}
		return new Vector3f().setComponent(best, Math.signum(v.get(best)) == 0 ? 1 : Math.signum(v.get(best)));
	}

	@Override
	public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.DICE_HOP;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.DICE_HOP;
	}
}
