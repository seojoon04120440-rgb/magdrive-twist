package com.trick_casino.entity;

import com.magdrive_twist.combat.Magnetics;
import com.trick_casino.gear.Affix;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearItem;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.registry.CasinoItems;
import java.util.EnumSet;
import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/** 카지노 몹의 공통 몸체: 이름 붙은 동작 하나씩, 자석에 잡히면 하던 동작을 놓친다, 죽으면 장비를 떨어뜨린다. */
public abstract class CasinoMob extends HostileEntity {
	public static final RegistryKey<Structure> CASINO = RegistryKey.of(RegistryKeys.STRUCTURE, com.trick_casino.CasinoMod.id("casino"));
	/** 우리 몹이 밝아도 나오는 건물들: 카지노, 폐공장, 극장. */
	private static final java.util.List<RegistryKey<Structure>> PLACES = java.util.List.of(CASINO, RegistryKey.of(RegistryKeys.STRUCTURE, com.trick_casino.CasinoMod.id("factory")), RegistryKey.of(RegistryKeys.STRUCTURE, com.trick_casino.CasinoMod.id("theatre")));
	/** 아래 8비트 = 동작 번호, 위 = 몇 번째 동작인지. 같은 동작을 잇달아 해도 화면이 다시 시작한다. */
	private static final TrackedData<Integer> ACTION = DataTracker.registerData(CasinoMob.class, TrackedDataHandlerRegistry.INTEGER);
	protected static final TrackedData<Integer> LOOK = DataTracker.registerData(CasinoMob.class, TrackedDataHandlerRegistry.INTEGER);

	private int actionTicks;
	private int clientStart;
	protected int rest;

	protected CasinoMob(EntityType<? extends HostileEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(ACTION, 0);
		dataTracker.startTracking(LOOK, 0);
	}

	@Override
	public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason reason, EntityData data, NbtCompound nbt) {
		dataTracker.set(LOOK, random.nextInt(1024));
		return super.initialize(world, difficulty, reason, data, nbt);
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(2, new FightGoal());
		goalSelector.add(6, new WanderAroundFarGoal(this, 0.8));
		goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 10f));
		goalSelector.add(8, new LookAroundGoal(this));
		targetSelector.add(1, new RevengeGoal(this, CasinoMob.class));
		targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
	}

	/** 겉모습을 정하는 숫자. */
	public int look() {
		return dataTracker.get(LOOK);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putInt("Look", look());
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		if (nbt.contains("Look")) {
			dataTracker.set(LOOK, nbt.getInt("Look"));
		}
	}

	// ---- 동작 ------------------------------------------------------------------

	public int action() {
		return dataTracker.get(ACTION) & 255;
	}

	/** 서버: 동작을 시작한 뒤 지난 틱. */
	public int actionTicks() {
		return actionTicks;
	}

	/** 클라이언트: 화면에 그릴 동작의 시간. */
	public float actionTime(float delta) {
		return age - clientStart + delta;
	}

	public void act(int id) {
		int now = dataTracker.get(ACTION);
		if (id == 0 && (now & 255) == 0) {
			return;
		}
		actionTicks = 0;
		dataTracker.set(ACTION, ((now >> 8) + 1 & 0xFFFF) << 8 | id);
	}

	@Override
	public void onTrackedDataSet(TrackedData<?> data) {
		super.onTrackedDataSet(data);
		if (ACTION.equals(data) && getWorld().isClient) {
			clientStart = age;
		}
	}

	/** 동작이 몇 틱짜리인가. */
	protected abstract int length(int action);

	/** 동작의 매 틱 (1부터). */
	protected abstract void onAct(int action, int tick);

	/** 동작이 없을 때, 적이 있으면 매 틱. */
	protected abstract void fight(LivingEntity target, double distance);

	@Override
	protected void mobTick() {
		super.mobTick();
		rest = Math.max(0, rest - 1);
		int action = action();
		if (action != 0) {
			actionTicks++;
			onAct(action, actionTicks);
			if (action() == action && actionTicks >= length(action)) {
				act(0);
			}
		}
	}

	@Override
	public void tick() {
		if (!getWorld().isClient && action() != 0 && Magnetics.isLocked(this)) {
			interrupted(action());
			act(0);
			rest = Math.max(rest, 12);
		}
		super.tick();
		if (!getWorld().isClient && age % 20 == 5 && staged() && com.trick_casino.ring.RingEntity.orphan(this)) {
			discard();
		}
	}

	/** 배틀 링이 불러낸 몹. 아무것도 떨어뜨리지 않는다. */
	public boolean staged() {
		return getCommandTags().contains(com.trick_casino.ring.RingEntity.TAG);
	}

	@Override
	protected void drop(DamageSource source) {
		if (!staged()) {
			super.drop(source);
		}
	}

	/** 자석에 잡혀 동작이 끊겼다. */
	protected void interrupted(int action) {
		com.trick_casino.boss.Marks.cancel(this);
	}

	private final class FightGoal extends Goal {
		FightGoal() {
			setControls(EnumSet.of(Control.MOVE, Control.LOOK));
		}

		@Override
		public boolean canStart() {
			return getTarget() != null && getTarget().isAlive();
		}

		@Override
		public boolean shouldRunEveryTick() {
			return true;
		}

		@Override
		public void stop() {
			getNavigation().stop();
		}

		@Override
		public void tick() {
			LivingEntity target = getTarget();
			if (target != null && action() == 0) {
				fight(target, flat(target));
			}
		}
	}

	/** 수평 거리 (몸 두께를 뺀). */
	public double flat(LivingEntity target) {
		return Math.max(0, Math.hypot(target.getX() - getX(), target.getZ() - getZ()) - target.getWidth() / 2 - getWidth() / 2);
	}

	/** 몸과 고개를 대상 쪽으로 돌린다. */
	protected void face(LivingEntity target, float speed) {
		getLookControl().lookAt(target, 30f, 30f);
		float want = (float) Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90f;
		float turn = net.minecraft.util.math.MathHelper.clamp(net.minecraft.util.math.MathHelper.wrapDegrees(want - getYaw()), -speed, speed);
		setYaw(getYaw() + turn);
		bodyYaw = getYaw();
	}

	protected Vec3d ahead(double distance) {
		return getPos().add(Vec3d.fromPolar(0, getYaw()).multiply(distance));
	}

	// ---- 나타나기와 전리품 ----------------------------------------------------------

	/** 밤이나 어두운 곳, 그리고 버려진 카지노 안이라면 밝아도 나온다. */
	public static boolean canAppear(EntityType<? extends HostileEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
		if (world.getDifficulty() == Difficulty.PEACEFUL || !canMobSpawn(type, world, reason, pos, random)) {
			return false;
		}
		return isSpawnDark(world, pos, random) || inCasino(world, pos);
	}

	public static boolean inCasino(ServerWorldAccess world, BlockPos pos) {
		for (RegistryKey<Structure> place : PLACES) {
			if (world.toServerWorld().getStructureAccessor().getStructureContaining(pos, place).hasChildren()) {
				return true;
			}
		}
		return false;
	}

	/** 장비가 나올 확률과 등급의 덤. */
	protected float gearChance() {
		return 0.09f;
	}

	protected float gearBonus() {
		return 0f;
	}

	@Override
	protected void dropEquipment(DamageSource source, int looting, boolean allowDrops) {
		super.dropEquipment(source, looting, allowDrops);
		if (allowDrops && source.getAttacker() instanceof ServerPlayerEntity player) {
			float luck = GearInventory.of(player).total(Affix.LUCK) / 100f;
			if (random.nextFloat() < gearChance() * (1 + luck) + 0.01f * looting) {
				dropGear(gearBonus() + luck * 0.25f);
			}
			if (random.nextFloat() < tarotChance() * (1 + luck)) {
				dropTarot();
			}
		}
	}

	/** 타로 카드가 나올 확률, 떨어진 장비가 저주받았을 확률. */
	protected float tarotChance() {
		return 0.015f;
	}

	protected float curseChance() {
		return 0.06f;
	}

	protected void dropTarot() {
		dropStack(new net.minecraft.item.ItemStack(CasinoItems.TAROTS.get(random.nextInt(CasinoItems.TAROTS.size()))));
	}

	protected void dropBossCard(com.trick_casino.item.BossCardItem.Skill... skills) {
		dropStack(new net.minecraft.item.ItemStack(CasinoItems.BOSS_CARDS.get(skills[random.nextInt(skills.length)].ordinal())));
	}

	protected void dropGear(float bonus) {
		GearItem item = random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND;
		if (random.nextFloat() < curseChance()) {
			dropStack(item.cursed(random));
			return;
		}
		dropStack(item.rolled(GearRarity.roll(random, bonus), random));
	}
}
