package com.trick_casino.kit;

import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 연습용 더미. 부서지지 않고, 가슴의 네온판에 방금 준 피해와 콤보, 콤보가 끝나면 합계를 보여 준다. */
public class DummyEntity extends LivingEntity {
	/** 이만큼 안 맞으면 콤보가 끝난다. */
	public static final int BREAK = 45;
	private static final TrackedData<Float> LAST = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT), TOTAL = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT), FROM = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT);
	/** 맞은 횟수(화면이 흔들림을 넣는 신호)와 이어진 콤보. SHOWN = 합계를 보여 주는 중 */
	private static final TrackedData<Integer> HITS = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.INTEGER), COMBO = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Boolean> SUM = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private int quiet;
	/** 화면용: 기운 정도와 빠르기, 네온이 번쩍이는 정도. */
	public final float[] tilt = new float[2], lastTilt = new float[2], swing = new float[2];
	public float flash, lastFlash, spin, lastSpin, whirl;
	private int seen;

	public DummyEntity(EntityType<? extends DummyEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return LivingEntity.createLivingAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 1000).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1);
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(LAST, 0f);
		dataTracker.startTracking(TOTAL, 0f);
		dataTracker.startTracking(FROM, 0f);
		dataTracker.startTracking(HITS, 0);
		dataTracker.startTracking(COMBO, 0);
		dataTracker.startTracking(SUM, false);
	}

	public int combo() {
		return dataTracker.get(COMBO);
	}

	public float total() {
		return dataTracker.get(TOTAL);
	}

	/** 네온판의 큰 숫자: 때리는 동안은 방금 준 피해, 끝나면 합계. */
	public String number() {
		float v = dataTracker.get(SUM) ? total() : dataTracker.get(LAST);
		return v <= 0 ? "" : v < 10 ? String.format(java.util.Locale.ROOT, "%.1f", v) : Integer.toString(Math.round(Math.min(9999, v)));
	}

	public boolean summing() {
		return dataTracker.get(SUM);
	}

	@Override
	public boolean damage(DamageSource source, float amount) {
		if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (!getWorld().isClient) {
				discard();
			}
			return true;
		}
		if (getWorld().isClient || isRemoved() || amount <= 0 || !(source.getAttacker() instanceof PlayerEntity player)) {
			return false;
		}
		if (timeUntilRegen > 10 && amount <= lastDamageTaken) {
			return false;
		}
		timeUntilRegen = 20;
		lastDamageTaken = amount;
		if (summing()) {
			dataTracker.set(SUM, false);
			dataTracker.set(TOTAL, 0f);
			dataTracker.set(COMBO, 0);
		}
		quiet = 0;
		Vec3d at = source.getPosition() == null ? player.getPos() : source.getPosition();
		dataTracker.set(FROM, (float) Math.toDegrees(Math.atan2(getZ() - at.z, getX() - at.x)) - 90f);
		dataTracker.set(LAST, amount);
		dataTracker.set(TOTAL, total() + amount);
		dataTracker.set(COMBO, combo() + 1);
		dataTracker.set(HITS, dataTracker.get(HITS) + 1);
		getWorld().playSound(null, getX(), getY() + 1, getZ(), CasinoSounds.DUMMY_HIT, SoundCategory.NEUTRAL, 0.8f, 0.9f + random.nextFloat() * 0.2f);
		return true;
	}

	@Override
	public void tick() {
		super.tick();
		if (!getWorld().isClient) {
			if (combo() > 0 && !summing() && ++quiet > BREAK) {
				dataTracker.set(SUM, true);
			}
			return;
		}
		if (seen != dataTracker.get(HITS)) {
			float push = MathHelper.clamp(0.10f + dataTracker.get(LAST) * 0.010f, 0.1f, 0.42f);
			Vec3d dir = Vec3d.fromPolar(0, dataTracker.get(FROM) - bodyYaw);
			if (seen != 0 || age > 2) {
				swing[0] += (float) dir.x * push;
				swing[1] += (float) dir.z * push;
				whirl = Math.min(1.1f, whirl + push * 1.6f);
				flash = 1;
			}
			seen = dataTracker.get(HITS);
		}
		// 용수철: 되돌아오며 몇 번 흔들린다
		for (int i = 0; i < 2; i++) {
			lastTilt[i] = tilt[i];
			swing[i] = (swing[i] - tilt[i] * 0.24f) * 0.88f;
			tilt[i] = MathHelper.clamp(tilt[i] + swing[i], -0.85f, 0.85f);
		}
		lastSpin = spin;
		spin += whirl;
		whirl *= 0.94f;
		if (whirl < 0.12f) {
			// 다 돌면 다시 앞을 본다
			spin += (float) (Math.ceil((spin - 0.4) / (Math.PI * 2)) * Math.PI * 2 - spin) * 0.10f;
		}
		lastFlash = flash;
		flash *= 0.80f;
	}

	/** 빈손으로 웅크리고 우클릭하면 도로 물건이 된다. 그냥 우클릭하면 나를 본다. */
	@Override
	public ActionResult interact(PlayerEntity player, Hand hand) {
		if (hand != Hand.MAIN_HAND || !player.getStackInHand(hand).isEmpty()) {
			return ActionResult.PASS;
		}
		if (!getWorld().isClient) {
			if (player.isSneaking()) {
				if (!player.getAbilities().creativeMode) {
					dropItem(CasinoItems.TRAINING_DUMMY);
				}
				discard();
			} else {
				face(player.getYaw() + 180);
			}
		}
		return ActionResult.success(getWorld().isClient);
	}

	public void face(float yaw) {
		refreshPositionAndAngles(getX(), getY(), getZ(), yaw, 0);
		setBodyYaw(yaw);
		setHeadYaw(yaw);
	}

	@Override
	protected float turnHead(float bodyRotation, float headRotation) {
		prevBodyYaw = prevYaw;
		bodyYaw = getYaw();
		return 0;
	}

	@Override
	public void takeKnockback(double strength, double x, double z) {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void pushAway(net.minecraft.entity.Entity entity) {
	}

	@Override
	public boolean isAffectedBySplashPotions() {
		return false;
	}

	@Override
	public boolean canBreatheInWater() {
		return true;
	}

	@Override
	public ItemStack getPickBlockStack() {
		return new ItemStack(CasinoItems.TRAINING_DUMMY);
	}

	@Override
	public Iterable<ItemStack> getArmorItems() {
		return List.of();
	}

	@Override
	public ItemStack getEquippedStack(EquipmentSlot slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public void equipStack(EquipmentSlot slot, ItemStack stack) {
	}

	@Override
	public Arm getMainArm() {
		return Arm.RIGHT;
	}
}
