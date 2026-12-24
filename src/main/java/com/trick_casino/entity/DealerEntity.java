package com.trick_casino.entity;

import com.trick_casino.boss.DealerMove;
import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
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
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 보스 딜러. 카드 → 칩 → 올인(발리송과 큐브)의 세 판. 모든 기술은 바닥에 먼저 보인다. */
public class DealerEntity extends CasinoMob {
	private static final TrackedData<Byte> STATE = DataTracker.registerData(DealerEntity.class, TrackedDataHandlerRegistry.BYTE);
	private static final float HEALTH = 600, HARD_HEALTH = 900, POISE = 160;
	/** 여섯 무기는 연타가 빨라서, 한 판이 2분쯤 가도록 받는 피해를 줄인다. */
	private static final float TAKEN = 0.6f, HARD_TAKEN = 0.55f;
	private final ServerBossBar bar = new ServerBossBar(Text.translatable("entity.trick_casino.dealer"), BossBar.Color.BLUE, BossBar.Style.NOTCHED_6);
	private DealerMove last = DealerMove.NONE;
	private int chain, alone, steady;
	private float poise, aim;
	private Vec3d home;

	public DealerEntity(EntityType<? extends DealerEntity> type, World world) {
		super(type, world);
		experiencePoints = 180;
		setPersistent();
		setStepHeight(1.1f);
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, HEALTH).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1).add(EntityAttributes.GENERIC_ARMOR, 4).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48);
	}

	/** 테이블 앞에 등장시킨다. */
	public static DealerEntity summon(ServerWorld world, Vec3d at, float yaw, boolean hard) {
		DealerEntity dealer = new DealerEntity(CasinoEntities.DEALER, world);
		dealer.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
		dealer.bodyYaw = dealer.headYaw = yaw;
		dealer.home = at;
		dealer.setHard(hard);
		dealer.setHealth(dealer.getMaxHealth());
		dealer.initialize(world, world.getLocalDifficulty(dealer.getBlockPos()), SpawnReason.EVENT, null, null);
		dealer.act(DealerMove.BOW.ordinal());
		world.spawnEntity(dealer);
		dealer.playSound(CasinoSounds.DEALER_BOW, 1.4f, 1f);
		CasinoPackets.fx(world, Fx.CARDS, at.add(0, 1.3, 0), 40, 4);
		return dealer;
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(STATE, (byte) 1);
	}

	/** 지금 몇 번째 판인가 1~3. */
	public int phase() {
		return dataTracker.get(STATE) & 3;
	}

	public boolean hard() {
		return (dataTracker.get(STATE) & 4) != 0;
	}

	public DealerMove move() {
		return DealerMove.byId(action());
	}

	private void setHard(boolean hard) {
		dataTracker.set(STATE, (byte) (phase() | (hard ? 4 : 0)));
		getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(hard ? HARD_HEALTH : HEALTH);
		bar.setName(Text.translatable(hard ? "entity.trick_casino.dealer.hard" : "entity.trick_casino.dealer"));
	}

	private void setPhase(int phase) {
		dataTracker.set(STATE, (byte) (phase | (hard() ? 4 : 0)));
		bar.setColor(phase == 1 ? BossBar.Color.BLUE : phase == 2 ? BossBar.Color.YELLOW : BossBar.Color.RED);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putByte("State", dataTracker.get(STATE));
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		if (nbt.contains("State")) {
			dataTracker.set(STATE, nbt.getByte("State"));
			setPhase(MathHelper.clamp(phase(), 1, 3));
			bar.setName(Text.translatable(hard() ? "entity.trick_casino.dealer.hard" : "entity.trick_casino.dealer"));
		}
	}

	// ---- 맞기 ------------------------------------------------------------------

	@Override
	public boolean damage(DamageSource source, float amount) {
		if (getWorld().isClient) {
			return super.damage(source, amount);
		}
		DealerMove move = move();
		if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			if (move == DealerMove.BOW || move == DealerMove.SHIFT || !(source.getAttacker() instanceof PlayerEntity)) {
				return false;
			}
			amount *= hard() ? HARD_TAKEN : TAKEN;
			if (move == DealerMove.STAGGER) {
				amount *= 1.4f;
			}
			// 한 번에 판을 건너뛰지 않는다
			float floor = phase() == 1 ? getMaxHealth() * 0.66f : phase() == 2 ? getMaxHealth() * 0.33f : 0;
			amount = Math.min(amount, Math.max(1f, getHealth() - floor + 1f) * 1.6f);
		}
		boolean hurt = super.damage(source, amount);
		if (hurt && isAlive()) {
			shaken(Math.min(amount, 8f) * 0.9f);
		}
		return hurt;
	}

	/** 자세가 흔들린다. 다 차면 무너져서 한동안 무방비가 된다. */
	public void shaken(float amount) {
		DealerMove move = move();
		if (steady > 0 || move == DealerMove.STAGGER || move == DealerMove.SHIFT || move == DealerMove.BOW || !isAlive()) {
			return;
		}
		poise += amount;
		if (poise >= (hard() ? POISE * 1.5f : POISE)) {
			poise = 0;
			steady = 220;
			chain = 0;
			Marks.cancel(this);
			setNoGravity(false);
			act(DealerMove.STAGGER.ordinal());
			playSound(CasinoSounds.DEALER_BREAK, 1.4f, 1f);
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.BREAK, getPos().add(0, 1.5, 0), 0, 0);
		}
	}

	// ---- 싸우기 -----------------------------------------------------------------

	@Override
	protected int length(int action) {
		return DealerMove.byId(action).total;
	}

	@Override
	protected void mobTick() {
		if (home == null) {
			home = getPos();
		}
		steady = Math.max(0, steady - 1);
		poise = Math.max(0, poise - 0.05f);
		bar.setPercent(getHealth() / getMaxHealth());
		int wanted = getHealth() <= getMaxHealth() * 0.33f ? 3 : getHealth() <= getMaxHealth() * 0.66f ? 2 : 1;
		DealerMove move = move();
		if (wanted > phase() && move != DealerMove.SHIFT) {
			setPhase(phase() + 1);
			chain = 0;
			Marks.cancel(this);
			act(DealerMove.SHIFT.ordinal());
			playSound(CasinoSounds.DEALER_SHIFT, 1.6f, 1f);
		}
		super.mobTick();
		// 상대가 모두 사라지면 판을 접는다
		if (age % 20 == 0) {
			boolean anyone = !getWorld().getEntitiesByClass(PlayerEntity.class, getBoundingBox().expand(40), p -> p.isAlive() && !p.isSpectator()).isEmpty();
			alone = anyone ? 0 : alone + 1;
			if (alone >= 12) {
				CasinoPackets.fx((ServerWorld) getWorld(), Fx.CARDS, getPos().add(0, 1.3, 0), 40, 4);
				dropStack(new ItemStack(hard() ? CasinoItems.GOLDEN_INVITATION : CasinoItems.INVITATION));
				discard();
			}
		}
	}

	private int tempo(int ticks) {
		return Math.round(ticks * (hard() ? 0.62f : 1f) * (phase() == 3 ? 0.75f : 1f));
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		face(target, 16f);
		// 5~6 블록을 두고 옆으로 돈다
		if (distance > 7) {
			getNavigation().startMovingTo(target, 1.15);
		} else if (age % 16 == 0) {
			Vec3d to = target.getPos().subtract(getPos()).multiply(1, 0, 1).normalize(), side = to.rotateY((float) (Math.PI / 2 * ((age / 90) % 2 == 0 ? 1 : -1)));
			Vec3d goal = getPos().add(side.multiply(3)).add(to.multiply(distance < 4 ? -2.5 : 0.5));
			getNavigation().startMovingTo(goal.x, goal.y, goal.z, 0.9);
		}
		if (rest > 0) {
			return;
		}
		DealerMove move = pick(distance);
		last = move;
		chain = move == DealerMove.DASH ? (hard() ? 4 : 3) : 0;
		getNavigation().stop();
		act(move.ordinal());
	}

	private DealerMove pick(double distance) {
		List<DealerMove> pool = new ArrayList<>();
		if (distance < 2.4) {
			pool.add(DealerMove.SLASH);
			pool.add(DealerMove.SLASH);
			pool.add(DealerMove.VANISH);
		}
		switch (phase()) {
			case 1 -> pool.addAll(List.of(DealerMove.FAN, DealerMove.FAN, DealerMove.RAIN, DealerMove.RAIN, DealerMove.VANISH));
			case 2 -> pool.addAll(List.of(DealerMove.DROP, DealerMove.DROP, DealerMove.ROLL, DealerMove.ROLL, DealerMove.FAN, DealerMove.CALL));
			default -> pool.addAll(List.of(DealerMove.DASH, DealerMove.DASH, DealerMove.SPIN, DealerMove.SPIN, DealerMove.RAIN, DealerMove.DROP));
		}
		pool.removeIf(move -> move == last || move == DealerMove.CALL && minions() >= (hard() ? 5 : 3));
		return pool.isEmpty() ? DealerMove.FAN : pool.get(random.nextInt(pool.size()));
	}

	private int minions() {
		return getWorld().getEntitiesByClass(CasinoMob.class, getBoundingBox().expand(24), mob -> mob != this && mob.isAlive()).size();
	}

	private float power(float damage) {
		return damage * (hard() ? 1.45f : 1f);
	}

	private static float yawTo(Vec3d from, Vec3d to) {
		return (float) Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90f;
	}

	/** 그 자리 근처의 바닥. */
	private Vec3d floor(Vec3d at) {
		BlockPos.Mutable pos = BlockPos.ofFloored(at.x, at.y + 1.2, at.z).mutableCopy();
		for (int i = 0; i < 7; i++) {
			if (getWorld().getBlockState(pos.down()).isSideSolidFullSquare(getWorld(), pos.down(), Direction.UP)) {
				return new Vec3d(at.x, pos.getY(), at.z);
			}
			pos.move(Direction.DOWN);
		}
		return new Vec3d(at.x, getY(), at.z);
	}

	private boolean fits(Vec3d at) {
		return getWorld().isSpaceEmpty(this, getBoundingBox().offset(at.subtract(getPos())).contract(0.05)) && !getWorld().getBlockState(BlockPos.ofFloored(at).down()).getCollisionShape(getWorld(), BlockPos.ofFloored(at).down()).isEmpty();
	}

	@Override
	protected void onAct(int id, int tick) {
		DealerMove move = DealerMove.byId(id);
		LivingEntity target = getTarget();
		ServerWorld world = (ServerWorld) getWorld();
		getNavigation().stop();
		if (target != null && tick < move.strike * 0.6f && move != DealerMove.SPIN && move != DealerMove.DASH && move != DealerMove.SHIFT) {
			face(target, 18f);
		}
		Vec3d prey = target == null ? ahead(5) : target.getPos();
		switch (move) {
			case FAN -> {
				if (tick == 4) {
					playSound(CasinoSounds.DEALER_WINDUP, 1f, 1.1f);
				}
				if (tick == 13) {
					aim = getYaw();
					Marks.place(this, Mark.cone(Mark.Look.AIM, getPos(), aim, 11f, 37f, 9), 0, 0);
				}
				if (tick == move.strike) {
					int n = hard() ? 5 : 3;
					for (int i = -n; i <= n; i++) {
						Vec3d dir = Vec3d.fromPolar(0, aim + i * 36f / n), from = getPos().add(dir.multiply(0.8)).add(0, 1.15, 0);
						CasinoShot.fire(this, CasinoShot.CARD, from, dir.multiply(0.95).add(0, -0.03, 0), power(6), 100 + i * 7);
					}
					playSound(CasinoSounds.CARD_THROW, 1.4f, 0.9f);
				}
				finish(tick, move, 14);
			}
			case RAIN -> {
				if (tick == 6 || tick == 18 || hard() && tick == 30) {
					Marks.place(this, Mark.circle(Mark.Look.CARD, floor(prey), 1.7f, 22), power(8), 0.3f);
					for (int i = 0; i < (hard() ? 6 : 4); i++) {
						double a = random.nextDouble() * Math.PI * 2, r = 2.4 + random.nextDouble() * 4.2;
						Marks.place(this, Mark.circle(Mark.Look.CARD, floor(prey.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.7f, 22 + i * 2), power(8), 0.3f);
					}
					playSound(CasinoSounds.DEALER_WINDUP, 1f, 1.25f);
				}
				finish(tick, move, 12);
			}
			case VANISH -> {
				if (tick == move.strike) {
					vanish(world, prey, 5.5 + random.nextDouble() * 2);
				}
				finish(tick, move, 4);
			}
			case DROP -> {
				if (tick == 10) {
					Marks.place(this, Mark.circle(Mark.Look.CHIP, floor(prey), 3.4f, move.strike - 10), power(13), 0.9f);
					playSound(CasinoSounds.CHIP_FALL, 1.2f, 1f);
				}
				if (tick == 24 || hard() && tick == 32) {
					// 피한 자리로 작은 칩이 한 번 더
					Marks.place(this, Mark.circle(Mark.Look.CHIP, floor(prey), 2.0f, 20), power(9), 0.5f);
				}
				finish(tick, move, 14);
			}
			case ROLL -> {
				if (tick == 12) {
					aim = getYaw();
					for (int i = -1; i <= 1; i++) {
						Marks.place(this, Mark.line(Mark.Look.AIM, getPos(), aim + i * 24, 17, 0.95f, move.strike - 12), 0, 0);
					}
				}
				if (tick == move.strike || hard() && tick == move.strike + 14) {
					for (int i = -1; i <= 1; i++) {
						float yaw = aim + i * 24 + (tick == move.strike ? 0 : 12);
						if (tick != move.strike && i == 1) {
							continue;
						}
						Vec3d dir = Vec3d.fromPolar(0, yaw);
						CasinoShot.fire(this, CasinoShot.ROLLER, getPos().add(dir.multiply(1)).add(0, 0.62, 0), dir.multiply(0.82), power(9), i + 3);
					}
					playSound(CasinoSounds.CHIP_ROLL, 1.4f, 0.95f);
				}
				finish(tick, move, 12);
			}
			case CALL -> {
				if (tick == move.strike) {
					playSound(CasinoSounds.FINGER_SNAP, 1.4f, 1f);
					for (int i = 0; i < (hard() ? 3 : 2); i++) {
						Vec3d at = floor(getPos().add(Vec3d.fromPolar(0, getYaw() + 90 + 180 * i + random.nextInt(50)).multiply(2.6)));
						CasinoMob helper = random.nextInt(3) == 0 ? new DiceBombEntity(CasinoEntities.DICE_BOMB, world) : new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world);
						helper.refreshPositionAndAngles(at.x, at.y, at.z, getYaw(), 0);
						helper.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null, null);
						helper.setTarget(target);
						if (world.isSpaceEmpty(helper)) {
							world.spawnEntity(helper);
							CasinoPackets.fx(world, Fx.CARDS, at.add(0, 0.8, 0), 12, 4);
						}
					}
				}
				finish(tick, move, 20);
			}
			case DASH -> {
				float length = 9.5f;
				if (tick == 1) {
					aim = yawTo(getPos(), prey);
					setYaw(aim);
					bodyYaw = aim;
					Marks.place(this, Mark.line(Mark.Look.BLADE, getPos(), aim, length, 1.05f, move.strike), power(9), 0.45f);
					playSound(CasinoSounds.KNIFE_OPEN, 1.2f, 1f);
				}
				if (tick == move.strike) {
					CasinoPackets.fx(world, Fx.DASH, getPos().add(0, 1.1, 0), aim, length);
				}
				if (tick >= move.strike && tick < move.strike + 3) {
					move(MovementType.SELF, Vec3d.fromPolar(0, aim).multiply(length / 3));
				}
				if (tick == 26 && --chain > 0) {
					act(DealerMove.DASH.ordinal());
				} else {
					finish(tick, move, 22);
				}
			}
			case SPIN -> {
				if (tick == 1) {
					aim = getYaw();
					playSound(CasinoSounds.CUBE_RISE, 1.3f, 1f);
				}
				if (tick >= 10 && tick <= 90 && (tick - 10) % 20 == 0) {
					int turn = (tick - 10) / 20;
					for (int side = 0; side < 2; side++) {
						Marks.place(this, Mark.cone(Mark.Look.CUBE, floor(getPos()), aim + turn * 90 + side * 180, 12.5f, 45f, hard() ? 17 : 20), power(10), 0.35f);
					}
				}
				finish(tick, move, 24);
			}
			case SLASH -> {
				if (tick == 2) {
					playSound(CasinoSounds.KNIFE_OPEN, 1f, 1.1f);
				}
				if (tick == 4) {
					Marks.place(this, Mark.cone(Mark.Look.BLADE, getPos(), getYaw(), 4.2f, 75f, move.strike - 4), power(8), 0.9f);
				}
				finish(tick, move, 8);
			}
			case SHIFT -> {
				if (tick == move.strike) {
					CasinoPackets.fx(world, Fx.PHASE, getPos(), phase(), 0);
					Marks.hurt(world, this, Mark.circle(Mark.Look.SLAM, getPos(), 7f, 0), 2f, 1.5f);
					if (phase() == 3) {
						playSound(CasinoSounds.DEALER_ALL_IN, 1.6f, 1f);
					}
				}
				finish(tick, move, 6);
			}
			case STAGGER -> finish(tick, move, 6);
			default -> {
			}
		}
	}

	private void finish(int tick, DealerMove move, int pause) {
		if (tick >= move.total - 1) {
			rest = Math.max(4, tempo(pause));
		}
	}

	private void vanish(ServerWorld world, Vec3d prey, double radius) {
		CasinoPackets.fx(world, Fx.CARDS, getPos().add(0, 1.3, 0), 34, 4);
		playSound(CasinoSounds.CARD_VANISH, 1.3f, 1f);
		for (int i = 0; i < 24; i++) {
			double a = random.nextDouble() * Math.PI * 2;
			Vec3d at = floor(prey.add(Math.cos(a) * radius, 0, Math.sin(a) * radius));
			if (at.squaredDistanceTo(getPos()) > 9 && Math.abs(at.y - prey.y) < 4 && at.squaredDistanceTo(home) < 26 * 26 && fits(at)) {
				requestTeleport(at.x, at.y, at.z);
				setYaw(yawTo(at, prey));
				bodyYaw = headYaw = getYaw();
				break;
			}
		}
		CasinoPackets.fx(world, Fx.CARDS, getPos().add(0, 1.3, 0), 34, 4);
	}

	// ---- 끝 --------------------------------------------------------------------

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			Marks.cancel(this);
			act(DealerMove.FALL.ordinal());
			playSound(CasinoSounds.DEALER_FALL, 1.6f, 1f);
			for (CasinoMob mob : world.getEntitiesByClass(CasinoMob.class, getBoundingBox().expand(24), m -> m != this && m.isAlive() && !(m instanceof DealerEntity))) {
				mob.kill();
			}
		}
	}

	/** 무릎을 꿇고 카드 더미로 무너질 때까지 남아 있는다. */
	@Override
	protected void updatePostDeath() {
		if (++deathTime >= DealerMove.FALL.total && !getWorld().isClient) {
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.CARDS, getPos().add(0, 0.9, 0), 70, 4);
			CasinoPackets.fx((ServerWorld) getWorld(), Fx.CHIPS, getPos().add(0, 0.9, 0), 30, 0);
			remove(RemovalReason.KILLED);
		}
	}

	@Override
	protected void dropEquipment(DamageSource source, int looting, boolean allowDrops) {
		if (!allowDrops) {
			return;
		}
		// 하나는 영웅 이상, 어려움은 하나가 전설로 확정된다
		dropStack(CasinoItems.GLOVES.rolled(random.nextInt(100) < (hard() ? 100 : 30) ? GearRarity.LEGENDARY : GearRarity.EPIC, random));
		dropGear(hard() ? 1f : 0.55f);
		if (hard()) {
			dropGear(1f);
		}
		if (random.nextInt(100) < (hard() ? 60 : 22)) {
			dropStack(new ItemStack(CasinoItems.ALL_IN_LACQUER));
		}
		if (!hard()) {
			dropStack(new ItemStack(CasinoItems.GOLDEN_INVITATION));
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
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.DEALER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.DEALER_HURT;
	}
}
