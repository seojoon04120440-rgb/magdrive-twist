package com.trick_casino.kit;

import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.combat.Magnetics;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** 표식 카드. 벽이나 바닥이나 몹에 꽂히고, 아무것도 없으면 허공에 멈춘다. 주인이 다시 부르면 이 자리로 온다. */
public class MarkCardEntity extends Entity {
	public static final int FLYING = 0, STUCK = 1;
	private static final int LIFE = 1200, FLIGHT = 18;
	private static final TrackedData<Byte> MODE = DataTracker.registerData(MarkCardEntity.class, TrackedDataHandlerRegistry.BYTE), SKIN = DataTracker.registerData(MarkCardEntity.class, TrackedDataHandlerRegistry.BYTE);
	private ServerPlayerEntity owner;
	private LivingEntity host;
	/** 꽂힌 면의 바깥 방향. */
	private Vec3d normal = new Vec3d(0, 1, 0);

	public MarkCardEntity(EntityType<? extends MarkCardEntity> type, World world) {
		super(type, world);
		setNoGravity(true);
	}

	MarkCardEntity(ServerPlayerEntity owner, Vec3d from, Vec3d velocity) {
		this(CasinoEntities.MARK_CARD, owner.getWorld());
		this.owner = owner;
		refreshPositionAndAngles(from.x, from.y, from.z, owner.getYaw(), owner.getPitch());
		setVelocity(velocity);
		for (int i = 0; i < owner.getInventory().size(); i++) {
			ItemStack stack = owner.getInventory().getStack(i);
			if (stack.getItem() instanceof CardistryDeckItem) {
				dataTracker.set(SKIN, (byte) DeckData.read(stack).backDesign);
				break;
			}
		}
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(MODE, (byte) FLYING);
		dataTracker.startTracking(SKIN, (byte) 0);
	}

	public boolean stuck() {
		return dataTracker.get(MODE) != FLYING;
	}

	public int skin() {
		return dataTracker.get(SKIN);
	}

	LivingEntity host() {
		return host != null && host.isAlive() ? host : null;
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			if (!stuck()) {
				setPosition(getPos().add(getVelocity()));
			}
			return;
		}
		if (owner == null || owner.isRemoved() || owner.getWorld() != getWorld() || age > LIFE) {
			discard();
			return;
		}
		if (stuck()) {
			if (host() != null) {
				setPosition(host.getX(), host.getY() + host.getHeight() * 0.62, host.getZ());
			}
			return;
		}
		Vec3d from = getPos(), to = from.add(getVelocity());
		HitResult wall = getWorld().raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
		if (wall.getType() != HitResult.Type.MISS) {
			to = wall.getPos();
		}
		EntityHitResult foe = ProjectileUtil.getEntityCollision(getWorld(), this, from, to, new Box(from, to).expand(1), e -> e instanceof LivingEntity living && Magnetics.canHurt(owner, living), 0.35f);
		if (foe != null) {
			host = (LivingEntity) foe.getEntity();
			Magnetics.strike(owner, host, 4, 0.3f, null, 0);
			Magnetics.lock(owner, host, 10);
			stick(host.getPos().add(0, host.getHeight() * 0.62, 0), null);
		} else if (wall instanceof BlockHitResult block && wall.getType() != HitResult.Type.MISS) {
			stick(to.add(Vec3d.of(block.getSide().getVector()).multiply(0.03)), Vec3d.of(block.getSide().getVector()));
		} else {
			setPosition(to);
			if (age >= FLIGHT) {
				stick(to, null);
			}
		}
	}

	private void stick(Vec3d at, Vec3d side) {
		setPosition(at);
		setVelocity(Vec3d.ZERO);
		velocityDirty = true;
		normal = side == null ? Vec3d.ZERO : side;
		dataTracker.set(MODE, (byte) STUCK);
		getWorld().playSound(null, at.x, at.y, at.z, CasinoSounds.CARD_STAB, SoundCategory.PLAYERS, 0.8f, 1.25f);
	}

	/** 주인이 설 자리. 몸이 들어갈 틈이 없으면 null. */
	Vec3d landing(ServerPlayerEntity player) {
		Vec3d base = getPos();
		if (host() != null) {
			Vec3d behind = Vec3d.fromPolar(0, host.bodyYaw).multiply(-(host.getWidth() / 2 + 1.1));
			for (float turn : new float[] {0, 50, -50, 100, -100, 180}) {
				Vec3d at = fit(player, host.getPos().add(behind.rotateY((float) Math.toRadians(turn))));
				if (at != null) {
					return at;
				}
			}
			return null;
		}
		Vec3d at = fit(player, base.add(normal.multiply(0.42)).add(0, normal.y > 0.5 ? -0.4 : normal.y < -0.5 ? -1.5 : -0.9, 0));
		if (at != null) {
			return at;
		}
		// 좁은 틈: 던진 사람 쪽으로 조금씩 물러난다
		Vec3d back = player.getPos().add(0, 0.9, 0).subtract(base).normalize();
		for (int i = 1; i <= 6 && at == null; i++) {
			at = fit(player, base.add(back.multiply(i * 0.4)).add(0, -0.9, 0));
		}
		return at;
	}

	private Vec3d fit(ServerPlayerEntity player, Vec3d at) {
		for (float dy : new float[] {0, 0.3f, 0.6f, -0.3f, 1f, -0.6f, 1.4f, -1f}) {
			Box box = player.getDimensions(EntityPose.STANDING).getBoxAt(at.x, at.y + dy, at.z);
			if (getWorld().isSpaceEmpty(player, box.contract(0.01))) {
				return at.add(0, dy, 0);
			}
		}
		return null;
	}

	@Override
	public boolean shouldRender(double distance) {
		return distance < 96 * 96;
	}

	@Override
	public boolean shouldSave() {
		return false;
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
	}
}
