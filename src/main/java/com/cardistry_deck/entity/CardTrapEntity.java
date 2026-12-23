package com.cardistry_deck.entity;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.registry.ModEntities;
import com.magdrive_twist.combat.Magnetics;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

/** 바닥에 꽂힌 카드 무더기. 0.4초 동안 밟은 적을 늦추고 벤다. */
public class CardTrapEntity extends Entity {
	private static final TrackedData<Byte> SKIN = DataTracker.registerData(CardTrapEntity.class, TrackedDataHandlerRegistry.BYTE);
	private ServerPlayerEntity owner;

	public CardTrapEntity(EntityType<? extends CardTrapEntity> type, World world) {
		super(type, world);
		noClip = true;
		setNoGravity(true);
	}

	public CardTrapEntity(World world, ServerPlayerEntity owner, double x, double y, double z, int skin) {
		this(ModEntities.CARD_TRAP, world);
		this.owner = owner;
		refreshPositionAndAngles(x, y, z, world.random.nextFloat() * 360f, 0);
		dataTracker.set(SKIN, (byte) skin);
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(SKIN, (byte) 0);
	}

	public int skin() {
		return dataTracker.get(SKIN);
	}

	/** 아직 베는 중인가. 그 뒤로는 연계 재료로만 남는다. */
	public boolean active() {
		return age <= DeckConfig.TRAP_TICKS;
	}

	public ServerPlayerEntity owner() {
		return owner;
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			return;
		}
		if (owner == null || owner.isRemoved() || !owner.isAlive() || age > DeckConfig.TRAP_LINGER) {
			discard();
			return;
		}
		if (active() && age % 4 == 2) {
			for (LivingEntity target : Magnetics.around(owner, getPos(), DeckConfig.TRAP_RADIUS, 1.2, false)) {
				target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 14, 1, false, false, true), owner);
				Magnetics.strike(owner, target, DeckConfig.TRAP_DAMAGE, 0f, null, 0, FlourishHandler.CARD_DAMAGE);
			}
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
		return distance < 64 * 64;
	}
}
