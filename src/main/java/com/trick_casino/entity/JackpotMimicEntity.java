package com.trick_casino.entity;

import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.finish.Finishable;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 잭팟 미믹. 릴을 돌려 나온 그림 셋을 차례로 공격으로 쓰고, 다 쓰면 잠깐 지친다. 해골이 나오면 스스로 터져 버린다. */
public class JackpotMimicEntity extends CasinoMob implements Finishable {
	public static final int WAKE = 1, SPIN = 2, COINS = 3, CARDS = 4, SLAM = 5, DICE = 6, CHARGE = 7, BUST = 8, TIRED = 9, CAUGHT = 10;
	private static final int[] LENGTH = {0, 34, 34, 46, 40, 40, 26, 34, 70, 56, 90};
	private static final TrackedData<Integer> REELS = DataTracker.registerData(JackpotMimicEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int held;
	private boolean struck;
	private int step = 3;
	private float aim;

	public JackpotMimicEntity(EntityType<? extends JackpotMimicEntity> type, World world) {
		super(type, world);
		experiencePoints = 60;
		setPersistent();
		setStepHeight(1.1f);
	}

	public static DefaultAttributeContainer.Builder attributes() {
		return HostileEntity.createHostileAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 220).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30).add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8).add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1).add(EntityAttributes.GENERIC_ARMOR, 6).add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
	}

	public static JackpotMimicEntity wake(ServerWorld world, BlockPos pos, Direction facing, PlayerEntity by) {
		JackpotMimicEntity mimic = new JackpotMimicEntity(CasinoEntities.JACKPOT_MIMIC, world);
		Vec3d at = Vec3d.ofBottomCenter(pos);
		mimic.refreshPositionAndAngles(at.x, at.y, at.z, facing.asRotation(), 0);
		mimic.bodyYaw = mimic.headYaw = facing.asRotation();
		mimic.initialize(world, world.getLocalDifficulty(pos), SpawnReason.TRIGGERED, null, null);
		mimic.act(WAKE);
		if (by != null && !by.isCreative()) {
			mimic.setTarget(by);
		}
		world.spawnEntity(mimic);
		mimic.playSound(CasinoSounds.MIMIC_WAKE, 1.4f, 1f);
		return mimic;
	}

	@Override
	protected void initDataTracker() {
		super.initDataTracker();
		dataTracker.startTracking(REELS, 0);
	}

	/** 릴 i 에 멈춘 그림 0~5 (7, 카드, 칩, 주사위, 별, 해골). */
	public int reel(int i) {
		return dataTracker.get(REELS) >> i * 3 & 7;
	}

	/** 릴 셋 가운데 지금 쓰는 것 (3 = 다 썼다). */
	public int step() {
		return dataTracker.get(REELS) >> 9 & 3;
	}

	private void reels(int a, int b, int c, int step) {
		this.step = step;
		dataTracker.set(REELS, a | b << 3 | c << 6 | step << 9);
	}

	@Override
	protected int length(int action) {
		return LENGTH[Math.min(action, LENGTH.length - 1)];
	}

	@Override
	public boolean damage(DamageSource source, float amount) {
		if (!getWorld().isClient && source.getAttacker() instanceof PlayerEntity) {
			if (action() == WAKE || action() == CAUGHT && !struck) {
				return false;
			}
			amount *= struck ? 1f : action() == TIRED || action() == BUST && actionTicks() > 34 ? 1.1f : 0.7f;
		}
		return super.damage(source, amount);
	}

	@Override
	public boolean kneeling() {
		return isAlive() && action() == TIRED;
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
		// 중간 보스라서 보스보다 크게 들어간다
		damage(getDamageSources().playerAttack(player), getMaxHealth() * share * 3.2f);
		struck = false;
	}

	@Override
	protected float curseChance() {
		return 0.15f;
	}

	@Override
	protected void fight(LivingEntity target, double distance) {
		face(target, 14f);
		if (rest > 0) {
			if (distance > 4) {
				getNavigation().startMovingTo(target, 1.0);
			}
			return;
		}
		getNavigation().stop();
		if (step >= 3) {
			act(SPIN);
			return;
		}
		int symbol = reel(step);
		reels(reel(0), reel(1), reel(2), step);
		act(COINS + symbol);
	}

	@Override
	protected void onAct(int action, int tick) {
		LivingEntity target = getTarget();
		ServerWorld world = (ServerWorld) getWorld();
		getNavigation().stop();
		if (target != null && action != BUST && action != TIRED && action != WAKE && action != CAUGHT && !(action == CHARGE && tick > 10) && !(action == SLAM && tick > 8)) {
			face(target, 16f);
		}
		Vec3d prey = target == null ? ahead(4) : target.getPos();
		int end = length(action);
		switch (action) {
			case SPIN -> {
				if (tick == 1) {
					// 해골은 여섯 번에 한 번보다 조금 드물게, 셋이 다 해골일 수는 없다
					int a = random.nextInt(5), b = random.nextInt(6), c = random.nextInt(6);
					reels(a, b, c, 0);
					playSound(CasinoSounds.SLOT_SPIN, 1.3f, 1.1f);
				}
				if (tick == end - 1) {
					playSound(CasinoSounds.SLOT_STOP, 1.2f, 1f);
					rest = 4;
				}
			}
			case COINS -> {
				if (tick >= 14 && tick <= 38 && tick % 4 == 2) {
					Vec3d to = prey.add(0, 0.8, 0).subtract(getPos().add(0, 0.9, 0)).normalize();
					for (int i = -1; i <= 1; i++) {
						CasinoShot.fire(this, CasinoShot.CHIP, getPos().add(to.multiply(0.9)).add(0, 0.7, 0), to.rotateY((float) Math.toRadians(i * 11 + random.nextInt(9) - 4)).multiply(0.9), 4f, random.nextInt(6));
					}
					playSound(CasinoSounds.CHIP_LAND, 1f, 0.8f + random.nextFloat() * 0.4f);
				}
				done(tick, end, 12);
			}
			case CARDS -> {
				if (tick == 8 || tick == 18) {
					for (int i = 0; i < 4; i++) {
						double a = random.nextDouble() * Math.PI * 2, r = i == 0 ? 0 : 2 + random.nextDouble() * 2.5;
						Marks.place(this, Mark.circle(Mark.Look.CARD, new Vec3d(prey.x + Math.cos(a) * r, prey.y, prey.z + Math.sin(a) * r), 1.6f, 20 + i), 7f, 0.3f);
					}
					playSound(CasinoSounds.DEALER_WINDUP, 1f, 1.3f);
				}
				done(tick, end, 10);
			}
			case SLAM -> {
				if (tick == 8) {
					Marks.place(this, Mark.circle(Mark.Look.CHIP, prey, 3.0f, 22), 10f, 0.8f);
					Vec3d jump = prey.subtract(getPos()).multiply(1, 0, 1);
					double far = Math.min(9, jump.length());
					setVelocity(jump.normalize().multiply(far / 21).add(0, 0.82, 0));
					velocityModified = true;
					playSound(CasinoSounds.GOLEM_RAISE, 1.2f, 1.2f);
				}
				done(tick, end, 14);
			}
			case DICE -> {
				if (tick == 14) {
					for (int i = -1; i <= 1; i += 2) {
						DiceBombEntity dice = new DiceBombEntity(CasinoEntities.DICE_BOMB, world);
						Vec3d at = getPos().add(Vec3d.fromPolar(0, getYaw() + i * 50).multiply(1.4)).add(0, 0.6, 0);
						dice.refreshPositionAndAngles(at.x, at.y, at.z, getYaw(), 0);
						dice.initialize(world, world.getLocalDifficulty(getBlockPos()), SpawnReason.MOB_SUMMONED, null, null);
						dice.setTarget(target);
						if (world.isSpaceEmpty(dice)) {
							world.spawnEntity(dice);
						}
					}
					playSound(CasinoSounds.DICE_HOP, 1.4f, 0.8f);
				}
				done(tick, end, 20);
			}
			case CHARGE -> {
				if (tick == 10) {
					aim = getYaw();
					Marks.place(this, Mark.line(Mark.Look.BLADE, getPos(), aim, 9f, 1.1f, 12), 9f, 0.7f);
				}
				if (tick >= 22 && tick < 26) {
					move(MovementType.SELF, Vec3d.fromPolar(0, aim).multiply(2.2));
				}
				done(tick, end, 12);
			}
			case BUST -> {
				if (tick == 4) {
					Marks.place(this, Mark.circle(Mark.Look.BLAST, getPos(), 4.6f, 30), 12f, 1.0f);
					playSound(CasinoSounds.DICE_FUSE, 1.3f, 0.8f);
				}
				if (tick == 34) {
					CasinoPackets.fx(world, Fx.DICE, getPos().add(0, 1, 0), 6, 4.6f);
					CasinoPackets.fx(world, Fx.CHIPS, getPos().add(0, 1.4, 0), 22, 0);
					dropStack(new ItemStack(Items.GOLD_NUGGET, 5 + random.nextInt(6)));
					super.damage(getDamageSources().explosion(null, null), getMaxHealth() * 0.09f);
				}
				done(tick, end, 10);
			}
			case CAUGHT -> {
				if (tick >= held) {
					rest = 10;
					act(0);
				}
			}
			case TIRED -> {
				if (tick == end - 1) {
					rest = 6;
				}
			}
			default -> {
				if (tick == end - 1) {
					rest = 8;
				}
			}
		}
	}

	/** 공격 하나가 끝났다. 셋을 다 썼으면 지친다. */
	private void done(int tick, int end, int pause) {
		if (tick < end - 1) {
			return;
		}
		reels(reel(0), reel(1), reel(2), step + 1);
		rest = pause;
		if (step >= 3 && isAlive()) {
			act(TIRED);
			playSound(CasinoSounds.MIMIC_TIRED, 1f, 1f);
		}
	}

	@Override
	public void onDeath(DamageSource source) {
		super.onDeath(source);
		if (getWorld() instanceof ServerWorld world) {
			Marks.cancel(this);
			CasinoPackets.fx(world, Fx.CHIPS, getPos().add(0, 1.2, 0), 44, 0);
			world.playSound(null, getBlockPos(), CasinoSounds.SLOT_WIN, getSoundCategory(), 1.5f, 1f);
		}
	}

	@Override
	protected void dropEquipment(DamageSource source, int looting, boolean allowDrops) {
		if (!allowDrops) {
			return;
		}
		dropStack((random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(random.nextInt(100) < 14 ? GearRarity.LEGENDARY : random.nextInt(100) < 55 ? GearRarity.EPIC : GearRarity.RARE, random));
		if (random.nextInt(100) < 18) {
			dropStack(new ItemStack(CasinoItems.ROULETTE_LACQUER));
		}
		if (random.nextInt(100) < 16) {
			dropBossCard(com.trick_casino.item.BossCardItem.Skill.JACKPOT);
		}
		if (random.nextInt(100) < 25) {
			dropTarot();
		}
		if (random.nextInt(100) < 20) {
			dropGear(0.6f);
		}
	}

	@Override
	public boolean handleFallDamage(float distance, float multiplier, DamageSource source) {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return CasinoSounds.GOLEM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return CasinoSounds.GOLEM_DEATH;
	}
}
