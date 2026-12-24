package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.finish.Finishable;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 딜러 다음에 나온 보스들의 공통 몸체: 등장 → 판이 바뀜 → 자세가 무너짐 → 피니시 → 쓰러짐. 기술은 저마다 정한다. */
public abstract class CasinoBoss extends CasinoMob implements Finishable {
	/** 모든 보스가 같이 쓰는 동작 번호. */
	public static final int INTRO = 1, SHIFT = 2, STAGGER = 3, CAUGHT = 4, FALL = 5;
	private static final TrackedData<Byte> PHASE = DataTracker.registerData(CasinoBoss.class, TrackedDataHandlerRegistry.BYTE);
	private static final BossBar.Color[] COLORS = {BossBar.Color.BLUE, BossBar.Color.YELLOW, BossBar.Color.RED, BossBar.Color.PURPLE};
	protected final ServerBossBar bar;
	/** 마지막 기술, 피니시에 붙잡힌 시간, 무너진 뒤 버티는 시간. */
	protected int last;
	private int held, steady, alone;
	private float poise;
	private boolean struck;
	protected Vec3d home;
	protected float aim;
	/** 난이도: 깊은 곳일수록, 위험한 문을 많이 고를수록 오른다. 0 이 보통. */
	protected int tier;

	protected CasinoBoss(EntityType<? extends CasinoBoss> type, World world) {
		super(type, world);
		experiencePoints = 160;
		setPersistent();
		setStepHeight(1.1f);
		bar = new ServerBossBar(getType().getName(), BossBar.Color.BLUE, BossBar.Style.NOTCHED_6);
	}

	public static DefaultAttributeContainer.Builder stats(double health, double speed) {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, health).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, speed).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1).add(EntityAttributes.GENERIC_ARMOR, 4).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48);
	}

	/** 등장시킨다. */
	public static <T extends CasinoBoss> T summon(T boss, Vec3d at, float yaw, int tier) {
		ServerWorld world = (ServerWorld) boss.getWorld();
		boss.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
		boss.bodyYaw = boss.headYaw = yaw;
		((CasinoBoss) boss).home = at;
		((CasinoBoss) boss).tier = tier;
		boss.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(boss.getMaxHealth() * (1 + 0.08 * tier));
		boss.setHealth(boss.getMaxHealth());
		boss.initialize(world, world.getLocalDifficulty(boss.getBlockPos()), SpawnReason.EVENT, null, null);
		boss.act(INTRO);
		world.spawnEntity(boss);
		boss.playSound(((CasinoBoss) boss).introSound(), 1.6f, 1f);
		return boss;
	}

	// ---- 저마다 다른 것 -----------------------------------------------------------

	/** 판의 수, 자세의 크기, 받는 피해의 배율. */
	protected abstract int phases();

	protected float sturdy() {
		return 150;
	}

	protected float taken() {
		return 0.6f;
	}

	/** 음악 번호 (CasinoSounds.MUSIC). */
	public abstract int tune();

	protected abstract SoundEvent introSound();

	protected abstract int pick(double distance);

	/** 기술의 매 틱. */
	protected abstract void attack(int action, int tick, LivingEntity target, Vec3d prey, ServerWorld world);

	/** 쓰러진 자리에 남기는 것. */
	protected abstract void loot(DamageSource source, int looting);

	/** 쉬는 틱. */
	protected int pause(int action) {
		return 14;
	}

	/** 쓰는 동안 상대를 따라 도는가. */
	protected boolean tracks(int action, int tick) {
		return true;
	}

	/** 둘레를 도는 거리. */
	protected double spacing() {
		return 6;
	}

	/** 이 기술을 쓰는 동안 받는 피해의 덤. */
	protected float exposed() {
		return 1f;
	}

	// ---- 상태 ------------------------------------------------------------------

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(PHASE, (byte) 1);
	}

	public int phase() {
		return dataTracker.get(PHASE);
	}

	private void setPhase(int phase) {
		dataTracker.set(PHASE, (byte) phase);
		bar.setColor(COLORS[MathHelper.clamp(phases() == 2 ? (phase - 1) * 2 : phase - 1, 0, 3)]);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putByte("Phase", (byte) phase());
		nbt.putInt("Tier", tier);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		if (nbt.contains("Phase")) {
			setPhase(MathHelper.clamp(nbt.getByte("Phase"), 1, phases()));
			tier = nbt.getInt("Tier");
		}
	}

	private float floorOf(int phase) {
		return getMaxHealth() * Math.max(0, 1f - phase / (float) phases());
	}

	// ---- 맞기 ------------------------------------------------------------------

	@Override
	public boolean damage(DamageSource source, float amount) {
		if (getWorld().isClient) {
			return super.damage(source, amount);
		}
		int action = action();
		if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (action == INTRO || action == SHIFT || action == CAUGHT && !struck || !(source.getAttacker() instanceof PlayerEntity)) {
				return false;
			}
			if (!struck) {
				amount *= taken() * (action == STAGGER ? 1.4f : exposed());
			}
			// 한 번에 판을 건너뛰지 않는다
			amount = Math.min(amount, Math.max(1f, getHealth() - floorOf(phase()) + 1f) * 1.6f);
		}
		boolean hurt = super.damage(source, amount);
		if (hurt && isAlive()) {
			shaken(Math.min(amount, 8f) * 0.9f);
		}
		return hurt;
	}

	/** 자세가 흔들린다. 다 차면 무릎을 꿇는다. */
	public void shaken(float amount) {
		int action = action();
		if (steady > 0 || action > 0 && action <= FALL || !isAlive()) {
			return;
		}
		poise += amount;
		if (poise >= sturdy()) {
			poise = 0;
			steady = 220;
			Marks.cancel(this);
			setNoGravity(false);
			act(STAGGER);
			playSound(CasinoSounds.DEALER_BREAK, 1.4f, 0.9f);
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.BREAK, getPos().add(0, getHeight() * 0.6, 0), 0, 0);
		}
	}

	@Override
	public boolean kneeling() {
		return isAlive() && action() == STAGGER;
	}

	@Override
	public void caught(int ticks) {
		held = ticks;
		Marks.cancel(this);
		act(CAUGHT);
	}

	@Override
	public void finished(ServerPlayerEntity player, float share, boolean last) {
		struck = true;
		timeUntilRegen = 0;
		damage(getDamageSources().playerAttack(player), getMaxHealth() * share * 1.12f);
		struck = false;
	}

	// ---- 싸우기 -----------------------------------------------------------------

	@Override
	protected void mobTick() {
		if (home == null) {
			home = getPos();
		}
		steady = Math.max(0, steady - 1);
		poise = Math.max(0, poise - 0.05f);
		bar.setPercent(getHealth() / getMaxHealth());
		if (phase() < phases() && getHealth() <= floorOf(phase()) && action() != SHIFT && action() != CAUGHT) {
			setPhase(phase() + 1);
			Marks.cancel(this);
			setNoGravity(false);
			act(SHIFT);
			playSound(CasinoSounds.DEALER_SHIFT, 1.6f, 0.9f);
		}
		super.mobTick();
		if (age % 20 == 0) {
			alone = getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(44), p -> p.isAlive() && !p.isSpectator()).isEmpty() ? alone + 1 : 0;
			if (alone >= 15 && leaves()) {
				discard();
			}
		}
	}

	/** 상대가 없으면 사라지는가. */
	protected boolean leaves() {
		return true;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		face(target, 16f);
		double keep = spacing();
		if (distance > keep + 1.5) {
			getNavigation().startMovingTo(target, 1.15);
		} else if (age % 16 == 0) {
			Vec3d to = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize(), side = to.rotateY((float) (Math.PI / 2 * ((age / 90) % 2 == 0 ? 1 : -1)));
			Vec3d goal = getPos().add(side.multiply(3)).add(to.multiply(distance < keep - 2 ? -2.5 : 0.5));
			getNavigation().startMovingTo(goal.x, goal.y, goal.z, 0.9);
		}
		if (rest > 0) {
			return;
		}
		int next = pick(distance);
		for (int i = 0; i < 6 && next == last; i++) {
			next = pick(distance);
		}
		last = next;
		getNavigation().stop();
		act(next);
	}

	@Override
	protected void onAct(int action, int tick) {
		LivingEntity target = getTarget();
		ServerWorld world = (ServerWorld) getWorld();
		getNavigation().stop();
		if (action > FALL && target != null && tracks(action, tick)) {
			face(target, 16f);
		}
		switch (action) {
			case INTRO, STAGGER, FALL -> {
			}
			case SHIFT -> {
				if (tick == 30) {
					CasinoPackets.fx(world, Fx.PHASE, getPos(), phase() == phases() ? 3 : phase(), 0);
					Marks.hurt(world, this, Mark.circle(Mark.Look.SLAM, getPos(), 6f, 0), 2f, 1.4f);
				}
			}
			case CAUGHT -> {
				if (tick >= held) {
					rest = 14;
					act(0);
				}
			}
			default -> attack(action, tick, target, target == null ? ahead(5) : target.getPos(), world);
		}
		if (action() == action && tick >= length(action) - 1) {
			rest = Math.max(4, Math.round(pause(action) * (phase() == phases() ? 0.7f : 1f)));
		}
	}

	protected float power(float damage) {
		return damage * (1f + 0.10f * tier);
	}

	protected static float yawTo(Vec3d from, Vec3d to) {
		return (float) Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90f;
	}

	/** 그 자리 근처의 바닥. */
	protected Vec3d floor(Vec3d at) {
		BlockPos.Mutable pos = BlockPos.ofFloored(at.x, at.y + 1.2, at.z).mutableCopy();
		for (int i = 0; i < 7; i++) {
			if (getWorld().getBlockState(pos.down()).isSideSolidFullSquare(getWorld(), pos.down(), Direction.UP)) {
				return new Vec3d(at.x, pos.getY(), at.z);
			}
			pos.move(Direction.DOWN);
		}
		return new Vec3d(at.x, getY(), at.z);
	}

	protected boolean fits(Vec3d at) {
		return getWorld().isSpaceEmpty(this, getBoundingBox().offset(at.subtract(getPos())).contract(0.05)) && !getWorld().getBlockState(BlockPos.ofFloored(at).down()).getCollisionShape(getWorld(), BlockPos.ofFloored(at).down()).isEmpty();
	}

	/** 둘레의 사람을 끌어당긴다. 달리면 겨우 벗어날 만큼. */
	protected void drag(ServerWorld world, double range, double strength) {
		for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(range), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
			Vec3d pull = getPos().subtract(player.getPos()).multiply(1, 0, 1);
			double far = pull.length();
			if (far > 1.5) {
				Vec3d v = pull.normalize().multiply(strength * (1 + 0.6 * Math.max(0, 1 - far / range)));
				player.addVelocity(v.x, 0, v.z);
				player.velocityModified = true;
			}
		}
	}

	/** 보스마다 같은 몫: 장비 둘, 타로, 저주받은 것도 가끔. */
	protected void treasure(int tier, float bonus) {
		dropStack((random.nextBoolean() ? com.trick_casino.registry.CasinoItems.GLOVES : com.trick_casino.registry.CasinoItems.BAND).rolled(random.nextInt(100) < 50 + tier * 12 ? com.trick_casino.gear.GearRarity.LEGENDARY : com.trick_casino.gear.GearRarity.EPIC, random));
		dropGear(bonus + tier * 0.1f);
		if (random.nextInt(100) < 50 + tier * 8) {
			dropTarot();
		}
	}

	/** 부하를 부른다. */
	protected void call(ServerWorld world, LivingEntity target, CasinoMob helper, Vec3d at) {
		helper.refreshPositionAndAngles(at.x, at.y, at.z, getYaw(), 0);
		helper.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null, null);
		helper.setTarget(target);
		if (world.isSpaceEmpty(helper)) {
			world.spawnEntity(helper);
			CasinoPackets.fx(world, Fx.CARDS, at.add(0, 0.8, 0), 12, 4);
		}
	}

	protected int minions() {
		return getWorld().getEntitiesByClass(CasinoMob.class, getBoundingBox().expand(24), mob -> mob != this && mob.isAlive()).size();
	}

	// ---- 끝 --------------------------------------------------------------------

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			Marks.cancel(this);
			act(FALL);
			playSound(CasinoSounds.DEALER_FALL, 1.6f, 0.9f);
			world.getEntitiesByClass(CasinoMob.class, getBoundingBox().expand(26), m -> m != this && m.isAlive() && !(m instanceof CasinoBoss) && !(m instanceof DealerEntity)).forEach(LivingEntity::kill);
		}
	}

	@Override
	protected void updatePostDeath() {
		if (++deathTime >= length(FALL) && !getWorld().isClient) {
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.CARDS, getPos().add(0, 0.9, 0), 40, 4);
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.CHIPS, getPos().add(0, 1.2, 0), 40, 0);
			remove(Entity.RemovalReason.KILLED);
		}
	}

	@Override
	protected void dropEquipment(DamageSource source, int looting, boolean allowDrops) {
		if (allowDrops) {
			loot(source, looting);
		}
	}

	@Override
	public void onStartedTrackingBy(ServerPlayerEntity player) {
		super.onStartedTrackingBy(player);
		bar.addPlayer(player);
	}

	@Override
	public void onStoppedTrackingBy(ServerPlayerEntity player) {
		super.onStoppedTrackingBy(player);
		bar.removePlayer(player);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canUsePortals() {
		return false;
	}

	@Override
	public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean canImmediatelyDespawn(double distance) {
		return false;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return getHurtSound(null);
	}
}
