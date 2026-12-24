package com.trick_chip.entity;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.ChipConfig;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.registry.ModEntities;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** 던진 칩. 공중에 뜸 → 땅에 떨어짐 → 1.5초 뒤 자석으로 돌아옴. 정점 부근에서는 중력이 약해져 잠깐 머문다. */
public class TrickChipEntity extends Entity {
	public static final int AIR = 0, GROUND = 1, RETURNING = 2;
	private static final TrackedData<Byte> SKIN = DataTracker.registerData(TrickChipEntity.class, TrackedDataHandlerRegistry.BYTE);
	private static final TrackedData<Byte> STATE = DataTracker.registerData(TrickChipEntity.class, TrackedDataHandlerRegistry.BYTE);
	private static final TrackedData<Boolean> WIDE = DataTracker.registerData(TrickChipEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Integer> OWNER = DataTracker.registerData(TrickChipEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Boolean> SPINNING = DataTracker.registerData(TrickChipEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	/** 클라이언트가 채워 넣는다: 정점에 들어서는 순간의 맑은 소리와 반짝임. */
	public static Consumer<TrickChipEntity> apex = chip -> {
	};
	/** 날아온 자리들 (클라이언트의 꼬리 빛). 새것이 앞이다. */
	public final Vec3d[] trail = new Vec3d[14];

	private ServerPlayerEntity owner;
	private int stateTicks;
	private boolean struck;
	private final Set<LivingEntity> grazed = new HashSet<>();

	public TrickChipEntity(EntityType<? extends TrickChipEntity> type, World world) {
		super(type, world);
		setNoGravity(true);
	}

	public TrickChipEntity(World world, ServerPlayerEntity owner, Vec3d at, Vec3d velocity, int skin, boolean wide) {
		this(ModEntities.TRICK_CHIP, world);
		this.owner = owner;
		refreshPositionAndAngles(at.x, at.y, at.z, owner.getYaw(), 0);
		setVelocity(velocity);
		dataTracker.set(SKIN, (byte) skin);
		dataTracker.set(WIDE, wide);
		dataTracker.set(OWNER, owner.getId());
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(SKIN, (byte) 0);
		dataTracker.startTracking(STATE, (byte) AIR);
		dataTracker.startTracking(WIDE, false);
		dataTracker.startTracking(OWNER, 0);
		dataTracker.startTracking(SPINNING, false);
	}

	public int skin() {
		return dataTracker.get(SKIN);
	}

	public int state() {
		return dataTracker.get(STATE);
	}

	public boolean wide() {
		return dataTracker.get(WIDE);
	}

	/** 펜이 돌려 놓아 제자리에서 빨라지는 중인가. */
	public boolean spinning() {
		return dataTracker.get(SPINNING);
	}

	public void spinUp() {
		dataTracker.set(SPINNING, true);
	}

	public int ownerId() {
		return dataTracker.get(OWNER);
	}

	public boolean airborne() {
		return state() == AIR && !struck && !isRemoved();
	}

	/** 지금이 황금 스윗스팟인가. */
	public boolean sweet() {
		return airborne() && ChipConfig.sweet(age, wide());
	}

	/** 바닐라는 투사체가 아닌 엔티티의 처음 속도를 버린다. 양쪽이 같은 포물선을 그리려면 여기서 받아야 한다. */
	@Override
	public void onSpawnPacket(EntitySpawnS2CPacket packet) {
		super.onSpawnPacket(packet);
		setVelocity(packet.getVelocityX(), packet.getVelocityY(), packet.getVelocityZ());
	}

	/** 한 번 맞은 칩은 다시 맞지 않는다. */
	public void markStruck() {
		struck = true;
	}

	/** 함정이나 회수 명령으로 바로 돌아오게 한다. */
	public void comeBack() {
		if (!isRemoved() && state() != RETURNING) {
			dataTracker.set(STATE, (byte) RETURNING);
			stateTicks = 0;
			noClip = true;
		}
	}

	@Override
	public void tick() {
		super.tick();
		boolean client = getWorld().isClient;
		if (!client && (owner == null || owner.isRemoved() || !owner.isAlive() || owner.getWorld() != getWorld() || age > 260)) {
			discard();
			return;
		}
		if (client) {
			System.arraycopy(trail, 0, trail, 1, trail.length - 1);
			trail[0] = getPos();
		}
		stateTicks++;
		switch (state()) {
			case AIR -> fly(client);
			case GROUND -> {
				setVelocity(Vec3d.ZERO);
				if (!client && stateTicks > ChipConfig.GROUND_TICKS) {
					comeBack();
				}
			}
			default -> back(client);
		}
	}

	private void fly(boolean client) {
		boolean sweet = ChipConfig.sweet(age, wide());
		if (client && age == (wide() ? ChipConfig.WIDE_FROM : ChipConfig.SWEET_FROM)) {
			apex.accept(this);
		}
		Vec3d v = getVelocity();
		v = new Vec3d(v.x * ChipConfig.DRAG, v.y - ChipConfig.GRAVITY * (sweet ? ChipConfig.SWEET_GRAVITY : 1.0), v.z * ChipConfig.DRAG);
		if (sweet) {
			// 정점에서는 앞으로 가는 속도도 조금 줄어 조준할 틈이 생긴다
			v = v.multiply(0.94, 1, 0.94);
		}
		if (spinning()) {
			// 회전을 먹은 칩은 떨어지지 않고 그 자리에 떠서 돈다
			v = new Vec3d(v.x * 0.5, 0.02, v.z * 0.5);
		}
		setVelocity(v);
		Vec3d from = getPos(), to = from.add(v);
		BlockHitResult hit = getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
		if (hit.getType() == HitResult.Type.MISS) {
			setPosition(to);
			return;
		}
		Vec3d at = hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.03));
		setPosition(at);
		if (hit.getSide() == Direction.UP) {
			setVelocity(Vec3d.ZERO);
			if (!client) {
				dataTracker.set(STATE, (byte) GROUND);
				stateTicks = 0;
				velocityDirty = true;
				ChipCombat.landed(owner, this);
			}
			return;
		}
		// 벽이나 천장에는 힘없이 튕긴다
		Direction.Axis axis = hit.getSide().getAxis();
		setVelocity(new Vec3d(v.x * (axis == Direction.Axis.X ? -0.45 : 0.8), v.y * (axis == Direction.Axis.Y ? -0.3 : 1), v.z * (axis == Direction.Axis.Z ? -0.45 : 0.8)));
	}

	private void back(boolean client) {
		noClip = true;
		Entity to = client ? getWorld().getEntityById(ownerId()) : owner;
		if (to == null) {
			return;
		}
		Vec3d line = to.getPos().add(0, to.getHeight() * 0.6, 0).subtract(getPos());
		double distance = line.length(), speed = Math.min(distance, Math.min(1.7, 0.18 + 0.13 * stateTicks));
		setVelocity(distance < 1e-3 ? Vec3d.ZERO : line.multiply(speed / distance));
		setPosition(getPos().add(getVelocity()));
		if (client) {
			return;
		}
		for (LivingEntity target : Magnetics.around(owner, getPos().add(0, -0.9, 0), 0.9f, 1.4, false)) {
			if (grazed.add(target)) {
				ChipCombat.graze(owner, target, this);
				MomentumCore.gain(owner, ChipConfig.RETURN_MOMENTUM);
			}
		}
		if (distance < 1.3 || stateTicks > 60) {
			ChipCombat.caught(owner, this);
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
