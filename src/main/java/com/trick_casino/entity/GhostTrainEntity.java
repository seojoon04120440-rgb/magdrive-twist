package com.trick_casino.entity;

import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.dungeon.Run;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

/** 밤하늘에서 미끄러져 내려와 멈추는 유령 열차. 엔티티는 타는 문 자리에 가만히 있고, 열차가 오가는 것은 화면에서 그린다. */
public class GhostTrainEntity extends Entity {
	/** 오는 데, 기다리는 데, 떠나는 데 걸리는 틱. */
	public static final int ARRIVE = 150, WAIT = 1400, LEAVE = 170;
	/** 기다리기 시작한 뒤 지난 틱이 아니라 전체 나이. 늦게 본 사람도 같은 자리를 본다. */
	private static final TrackedData<Integer> CLOCK = DataTracker.registerData(GhostTrainEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private int clock;
	/** 화면용 시계. */
	public int shown;

	public GhostTrainEntity(EntityType<? extends GhostTrainEntity> type, World world) {
		super(type, world);
		noClip = true;
		ignoreCameraFrustum = true;
	}

	/** 플레이어 옆에 세운다. 자리가 마땅치 않으면 null. */
	public static GhostTrainEntity arrive(ServerWorld world, ServerPlayerEntity player) {
		if (world.getDifficulty() == Difficulty.PEACEFUL || !world.getEntitiesByClass(GhostTrainEntity.class, player.getBoundingBox().expand(160), e -> true).isEmpty()) {
			return null;
		}
		float yaw = Math.round((player.getYaw() + 90) / 90f) * 90f;
		Vec3d along = Vec3d.fromPolar(0, yaw), side = Vec3d.fromPolar(0, yaw - 90), stop = player.getPos().add(side.multiply(7));
		int top = world.getBottomY();
		for (int i = -14; i <= 26; i += 2) {
			Vec3d p = stop.subtract(along.multiply(i - 6));
			top = Math.max(top, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(p.x), (int) Math.floor(p.z)));
		}
		// 산비탈처럼 너무 높이 떠야 하면 그만둔다
		if (top > player.getY() + 7) {
			return null;
		}
		GhostTrainEntity train = new GhostTrainEntity(CasinoEntities.GHOST_TRAIN, world);
		train.refreshPositionAndAngles(stop.x, Math.max(top, player.getY() - 1) + 0.15, stop.z, yaw, 0);
		world.spawnEntity(train);
		train.playSound(CasinoSounds.TRAIN_WHISTLE, 4f, 1f);
		return train;
	}

	@Override
	protected void initDataTracker() {
		dataTracker.startTracking(CLOCK, 0);
	}

	public boolean waiting() {
		int t = getWorld().isClient ? shown : clock;
		return t >= ARRIVE && t < ARRIVE + WAIT;
	}

	@Override
	public void tick() {
		super.tick();
		if (getWorld().isClient) {
			shown = Math.abs(dataTracker.get(CLOCK) - shown) > 30 ? dataTracker.get(CLOCK) : shown + 1;
			return;
		}
		clock++;
		if (clock % 20 == 0) {
			dataTracker.set(CLOCK, clock);
		}
		if (clock == 20 || clock == ARRIVE - 50) {
			playSound(CasinoSounds.TRAIN_ROLL, 3f, 1f);
		}
		if (clock == ARRIVE - 30) {
			playSound(CasinoSounds.TRAIN_BRAKE, 2.4f, 1f);
		}
		if (clock == ARRIVE + WAIT - 200 || clock == ARRIVE + WAIT) {
			playSound(CasinoSounds.TRAIN_WHISTLE, 3f, 1f);
		}
		// 해가 뜨면 서둘러 떠난다
		long time = getWorld().getTimeOfDay() % 24000;
		if (waiting() && time > 23000) {
			depart();
		}
		if (clock > ARRIVE + WAIT + LEAVE) {
			discard();
		}
	}

	private void depart() {
		clock = ARRIVE + WAIT;
		dataTracker.set(CLOCK, clock);
		playSound(CasinoSounds.TRAIN_WHISTLE, 3f, 1.05f);
	}

	@Override
	public ActionResult interact(PlayerEntity player, Hand hand) {
		if (!waiting() || hand != Hand.MAIN_HAND) {
			return ActionResult.PASS;
		}
		if (player instanceof ServerPlayerEntity rider) {
			int left = Dungeons.untilDawn(getWorld());
			Run run = Dungeons.start(Run.Kind.TRAIN, rider);
			if (run == null) {
				rider.sendMessage(Text.translatable("message.trick_casino.no_underground"), true);
			} else {
				Dungeons.limit(run, left);
				depart();
			}
		}
		return ActionResult.success(getWorld().isClient);
	}

	@Override
	public boolean canHit() {
		return waiting();
	}

	@Override
	public boolean shouldRender(double distance) {
		return distance < 220 * 220;
	}

	@Override
	protected void readCustomDataFromNbt(NbtCompound nbt) {
		clock = nbt.getInt("Clock");
		dataTracker.set(CLOCK, clock);
	}

	@Override
	protected void writeCustomDataToNbt(NbtCompound nbt) {
		nbt.putInt("Clock", clock);
	}

	/** 지금 멈춰 설 자리에서 얼마나 떨어져 있는가 {앞뒤, 높이}. 앞에서 내려와 앞으로 떠난다. */
	public static float[] offset(float t) {
		if (t < ARRIVE) {
			float k = 1 - Math.max(0, t) / ARRIVE;
			return new float[] {-150 * k * k, 46 * k * k * k};
		}
		if (t > ARRIVE + WAIT) {
			float k = Math.min(1, (t - ARRIVE - WAIT) / LEAVE);
			return new float[] {190 * k * k * k, 60 * k * k * k * k};
		}
		return new float[] {0, 0};
	}

	public BlockPos stop() {
		return getBlockPos();
	}
}
