package com.trick_casino.kit;

import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Arm;
import net.minecraft.world.World;

/** 연막 속에 남는 가짜 나. 몹이 대신 덤비고, 시간이 다 되거나 맞아 쓰러지면 카드로 흩어진다. */
public class DecoyEntity extends LivingEntity {
	private static final TrackedData<Optional<UUID>> OWNER = DataTracker.registerData(DecoyEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private ItemStack held = ItemStack.EMPTY;

	public DecoyEntity(EntityType<? extends DecoyEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return LivingEntity.createLivingAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 30).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.6);
	}

	void copy(PlayerEntity player) {
		refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0);
		setBodyYaw(player.getYaw());
		setHeadYaw(player.getHeadYaw());
		dataTracker.set(OWNER, Optional.of(player.getUuid()));
		held = player.getMainHandStack().copy();
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(OWNER, Optional.empty());
	}

	public UUID owner() {
		return dataTracker.get(OWNER).orElse(null);
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld() instanceof ServerWorld world && isAlive()) {
			if (age % 10 == 5) {
				// 새로 온 몹도 가짜에게 속는다
				for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, getBoundingBox().expand(16), mob -> mob instanceof net.minecraft.entity.mob.Monster && mob.isAlive() && mob.getTarget() == null)) {
					if (mob.canSee(this)) {
						mob.setTarget(this);
					}
				}
			}
			if (age >= Kit.DECOY) {
				scatter(world);
			}
		}
	}

	/** 카드로 흩어진다. */
	private void scatter(ServerWorld world) {
		CasinoPackets.fx(world, Fx.CARDS, getPos().add(0, 1, 0), 30, 0);
		world.playSound(null, getBlockPos(), CasinoSounds.CARD_VANISH, SoundCategory.PLAYERS, 1f, 1f);
		discard();
	}

	@Override
	public boolean damage(DamageSource source, float amount) {
		return !(source.getAttacker() instanceof ServerPlayerEntity player && player.getUuid().equals(owner())) && super.damage(source, amount);
	}

	@Override
	public void onDeath(DamageSource source) {
		if (getWorld() instanceof ServerWorld world && !isRemoved()) {
			scatter(world);
		}
	}

	@Override
	public Iterable<ItemStack> getArmorItems() {
		return List.of();
	}

	@Override
	public ItemStack getEquippedStack(EquipmentSlot slot) {
		return slot == EquipmentSlot.MAINHAND && held != null ? held : ItemStack.EMPTY;
	}

	@Override
	public void equipStack(EquipmentSlot slot, ItemStack stack) {
		if (slot == EquipmentSlot.MAINHAND) {
			held = stack;
		}
	}

	@Override
	public Arm getMainArm() {
		return Arm.RIGHT;
	}

	@Override
	public boolean shouldSave() {
		return false;
	}
}
