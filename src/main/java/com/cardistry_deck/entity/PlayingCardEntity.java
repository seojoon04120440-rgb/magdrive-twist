package com.cardistry_deck.entity;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.registry.ModEntities;
import com.magdrive_twist.combat.Magnetics;
import com.trick_yoyo.combat.YoyoCombat;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Vector3f;

/**
 * 스프링으로 쏘는 카드 한 장. 옆으로 부풀어 나갔다가 조준한 곳으로 모이는 활 모양으로 난다.
 * 궤적은 처음 속도와 bend 값만으로 정해져서 서버와 클라이언트가 같은 길을 계산한다.
 */
public class PlayingCardEntity extends ProjectileEntity {
	private static final TrackedData<Byte> SKIN = DataTracker.registerData(PlayingCardEntity.class, TrackedDataHandlerRegistry.BYTE);
	private static final TrackedData<Byte> CARD = DataTracker.registerData(PlayingCardEntity.class, TrackedDataHandlerRegistry.BYTE);
	private static final TrackedData<Vector3f> BEND = DataTracker.registerData(PlayingCardEntity.class, TrackedDataHandlerRegistry.VECTOR3F);
	private static final TrackedData<Boolean> ECHO = DataTracker.registerData(PlayingCardEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	/** 활 모양이 끝나고 곧게 나는 시점과 수명. */
	public static final int BEND_TICKS = 7, LIFE = 13;
	/** 클라이언트가 채워 넣는다: 벽이나 바닥에 닿은 카드가 팔랑이며 떨어지는 효과. */
	public static Consumer<PlayingCardEntity> landed = card -> {
	};

	private float damage = 1f;
	private float pierce;

	public PlayingCardEntity(EntityType<? extends PlayingCardEntity> type, World world) {
		super(type, world);
		setNoGravity(true);
	}

	public PlayingCardEntity(World world, ServerPlayerEntity owner, Vec3d from, Vec3d velocity, Vec3d side, int skin, int card, float damage, float pierce) {
		this(ModEntities.PLAYING_CARD, world);
		setOwner(owner);
		refreshPositionAndAngles(from.x, from.y, from.z, owner.getYaw(), owner.getPitch());
		setVelocity(velocity.add(side));
		dataTracker.set(SKIN, (byte) skin);
		dataTracker.set(CARD, (byte) card);
		dataTracker.set(BEND, side.multiply(-2.0 / BEND_TICKS).toVector3f());
		this.damage = damage;
		this.pierce = pierce;
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(SKIN, (byte) 0);
		dataTracker.startTracking(CARD, (byte) 0);
		dataTracker.startTracking(BEND, new Vector3f());
		dataTracker.startTracking(ECHO, false);
	}

	/** 펜의 회전이 남긴 잔상 카드. 작고 길게 번지며, 함정이 되지 않는다. */
	public PlayingCardEntity asEcho() {
		dataTracker.set(ECHO, true);
		return this;
	}

	public boolean echo() {
		return dataTracker.get(ECHO);
	}

	public int skin() {
		return dataTracker.get(SKIN);
	}

	public int card() {
		return dataTracker.get(CARD);
	}

	public float damage() {
		return damage;
	}

	public float pierce() {
		return pierce;
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && (age > LIFE || !(getOwner() instanceof ServerPlayerEntity owner) || owner.isRemoved())) {
			discard();
			return;
		}
		if (isRemoved()) {
			return;
		}
		Vec3d bend = new Vec3d(dataTracker.get(BEND));
		if (age <= BEND_TICKS) {
			setVelocity(getVelocity().add(age == BEND_TICKS ? bend.multiply(1 - BEND_TICKS / 2.0) : bend));
		} else {
			setVelocity(getVelocity().add(0, -0.028, 0));
		}
		if (getOwner() instanceof ServerPlayerEntity owner && !getWorld().isClient) {
			FlourishHandler.pierceChips(owner, getPos(), getPos().add(getVelocity()));
			if (YoyoCombat.catchCard(owner, getPos(), getPos().add(getVelocity()))) {
				discard();
				return;
			}
		}
		HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
		Vec3d next = getPos().add(getVelocity());
		if (hit.getType() == HitResult.Type.ENTITY) {
			onEntityHit((EntityHitResult) hit);
		} else if (hit.getType() == HitResult.Type.BLOCK) {
			setPosition(hit.getPos().subtract(getVelocity().normalize().multiply(0.06)));
			onBlockHit((BlockHitResult) hit);
			return;
		}
		setPosition(next);
		checkBlockCollision();
	}

	/** 우리 편과 가축은 통과한다. 맞았는지는 서버만 판단한다. */
	@Override
	protected boolean canHit(Entity entity) {
		return !getWorld().isClient && getOwner() instanceof ServerPlayerEntity owner && entity instanceof LivingEntity target && Magnetics.canHurt(owner, target)
				&& (Magnetics.isFoe(owner, target) || Magnetics.aimedAt(owner, target, 16));
	}

	@Override
	protected void onEntityHit(EntityHitResult hit) {
		if (getOwner() instanceof ServerPlayerEntity owner && hit.getEntity() instanceof LivingEntity target) {
			FlourishHandler.cardHit(owner, target, this);
		}
		discard();
	}

	@Override
	protected void onBlockHit(BlockHitResult hit) {
		if (getWorld().isClient) {
			landed.accept(this);
			setVelocity(Vec3d.ZERO);
			setInvisible(true);
		} else {
			if (getOwner() instanceof ServerPlayerEntity owner) {
				FlourishHandler.cardLanded(owner, this, hit);
			}
			discard();
		}
	}

	@Override
	public boolean shouldRender(double distance) {
		return distance < 96 * 96;
	}
}
