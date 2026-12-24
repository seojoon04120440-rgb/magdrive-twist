package com.trick_casino.entity;

import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoSounds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 카지노 몹이 던지는 것: 카드, 칩, 바닥을 굴러가는 큰 칩. 다른 몹은 맞지 않는다. */
public class CasinoShot extends ProjectileEntity {
	public static final int CARD = 0, CHIP = 1, ROLLER = 2, BAR = 3;
	private static final TrackedData<Integer> KIND = DataTracker.registerData(CasinoShot.class, TrackedDataHandlerRegistry.INTEGER);
	private final Set<Integer> struck = new HashSet<>();
	private float damage = 4;
	private int life = 40;

	public CasinoShot(EntityType<? extends CasinoShot> type, World world) {
		super(type, world);
		setNoGravity(true);
	}

	public static CasinoShot fire(MobEntity owner, int kind, Vec3d from, Vec3d velocity, float damage, int look) {
		CasinoShot shot = new CasinoShot(CasinoEntities.SHOT, owner.getWorld());
		shot.setOwner(owner);
		shot.refreshPositionAndAngles(from.x, from.y, from.z, owner.getYaw(), 0);
		shot.setVelocity(velocity);
		shot.dataTracker.set(KIND, kind | (look & 0xFFFF) << 4);
		shot.damage = damage;
		shot.life = kind == ROLLER ? 34 : 40;
		owner.getWorld().spawnEntity(shot);
		return shot;
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(KIND, 0);
	}

	public int kind() {
		return dataTracker.get(KIND) & 15;
	}

	public int look() {
		return dataTracker.get(KIND) >> 4;
	}

	@Override
	protected boolean canHit(Entity entity) {
		return super.canHit(entity) && entity instanceof LivingEntity && !(entity instanceof Monster) && !struck.contains(entity.getId());
	}

	@Override
	public void tick() {
		super.tick();
		boolean roller = kind() == ROLLER;
		HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
		if (!getWorld().isClient && hit.getType() != HitResult.Type.MISS) {
			onCollision(hit);
			if (isRemoved()) {
				return;
			}
		}
		if (roller && !getWorld().isClient) {
			// 폭이 넓은 칩: 스치기만 해도 맞는다
			for (LivingEntity near : getWorld().getEntitiesByClass(LivingEntity.class, getBoundingBox().expand(0.25), this::canHit)) {
				onEntityHit(new EntityHitResult(near));
			}
		}
		if (kind() == BAR) {
			setVelocity(getVelocity().add(0, -0.012, 0)); // 무거워서 처진다
		}
		Vec3d v = getVelocity();
		setPosition(getX() + v.x, getY() + v.y, getZ() + v.z);
		if (!getWorld().isClient && age > life) {
			discard();
		}
	}

	@Override
	protected void onEntityHit(EntityHitResult hit) {
		if (!(getOwner() instanceof MobEntity owner)) {
			discard();
			return;
		}
		struck.add(hit.getEntity().getId());
		boolean hurt = hit.getEntity().damage(getDamageSources().mobProjectile(this, owner), damage);
		if (hurt && owner instanceof DealerEntity dealer && hit.getEntity() instanceof net.minecraft.entity.player.PlayerEntity) {
			dealer.touched();
		}
		if (hurt && hit.getEntity() instanceof LivingEntity target && kind() == ROLLER) {
			Vec3d push = getVelocity().multiply(0.8);
			target.addVelocity(push.x, 0.32, push.z);
			target.velocityModified = true;
		}
		if (kind() != ROLLER) {
			discard();
		}
	}

	@Override
	protected void onBlockHit(BlockHitResult hit) {
		super.onBlockHit(hit);
		if (kind() != ROLLER || hit.getSide().getAxis().isHorizontal()) {
			getWorld().playSound(null, getBlockPos(), kind() == CARD ? CasinoSounds.CARD_LAND : kind() == BAR ? CasinoSounds.BAR_FALL : CasinoSounds.CHIP_LAND, getSoundCategory(), 0.6f, 0.9f + random.nextFloat() * 0.2f);
			discard();
		}
	}

	@Override
	public boolean shouldSave() {
		return false;
	}
}
