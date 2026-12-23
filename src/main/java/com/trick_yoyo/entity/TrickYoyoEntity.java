package com.trick_yoyo.entity;

import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 줄 끝에 나가 있는 요요. 스스로 날지 않고 YoyoCombat 이 매 틱 줄의 자리에 옮겨 놓는다. */
public class TrickYoyoEntity extends Entity {
	private static final TrackedData<Integer> OWNER = DataTracker.registerData(TrickYoyoEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Byte> FINISH = DataTracker.registerData(TrickYoyoEntity.class, TrackedDataHandlerRegistry.BYTE);
	private ServerPlayerEntity owner;

	public TrickYoyoEntity(EntityType<? extends TrickYoyoEntity> type, World world) {
		super(type, world);
		setNoGravity(true);
		noClip = true;
	}

	public TrickYoyoEntity(World world, ServerPlayerEntity owner, Vec3d at, int finish) {
		this(ModEntities.TRICK_YOYO, world);
		this.owner = owner;
		refreshPositionAndAngles(at.x, at.y, at.z, owner.getYaw(), 0);
		dataTracker.set(OWNER, owner.getId());
		dataTracker.set(FINISH, (byte) finish);
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(OWNER, 0);
		dataTracker.startTracking(FINISH, (byte) 0);
	}

	public int ownerId() {
		return dataTracker.get(OWNER);
	}

	public int finish() {
		return dataTracker.get(FINISH);
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient && (owner == null || owner.isRemoved() || owner.getWorld() != getWorld() || !YoyoCombat.owns(owner, this))) {
			discard();
		}
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
	}

	@Override
	public boolean shouldRender(double distance) {
		return distance < 96 * 96;
	}
}
