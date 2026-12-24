package com.trick_casino.block;

import com.trick_casino.entity.DealerEntity;
import com.trick_casino.registry.CasinoBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 테이블의 룰렛. 서버는 등장까지의 시간을, 클라이언트는 원판이 도는 각도를 센다. */
public class DealerTableEntity extends BlockEntity {
	public static final int CALL = 1, REROLL = 2, SUMMON_TICKS = 44;
	/** 화면용: 원판이 돈 바퀴 수와 지금 빠르기, 빛. */
	public float spin, lastSpin, speed = 0.002f, glow, lastGlow;
	private int countdown;
	private boolean hard;
	private int stakes;

	public DealerTableEntity(BlockPos pos, BlockState state) {
		super(CasinoBlocks.TABLE_ENTITY, pos, state);
	}

	public boolean busy() {
		return countdown > 0;
	}

	public void call(boolean hard, int stakes) {
		this.hard = hard;
		this.stakes = stakes;
		countdown = SUMMON_TICKS;
	}

	@Override
	public boolean onSyncedBlockEvent(int type, int data) {
		if (type == CALL || type == REROLL) {
			speed = type == CALL ? 0.075f : 0.05f;
			glow = 1f;
			return true;
		}
		return super.onSyncedBlockEvent(type, data);
	}

	public static void clientTick(World world, BlockPos pos, BlockState state, DealerTableEntity table) {
		table.lastSpin = table.spin;
		table.lastGlow = table.glow;
		table.spin += table.speed;
		table.speed = Math.max(0.002f, table.speed * 0.972f);
		table.glow = Math.max(0f, table.glow - 0.018f);
	}

	public static void serverTick(World world, BlockPos pos, BlockState state, DealerTableEntity table) {
		if (table.countdown > 0 && --table.countdown == 0) {
			ServerWorld server = (ServerWorld) world;
			Vec3d center = Vec3d.ofBottomCenter(pos), best = center.add(0, 1.0, 0);
			// 테이블 둘레에서 설 수 있는 가장 넓은 쪽
			for (Direction side : Direction.Type.HORIZONTAL) {
				BlockPos at = pos.offset(side, 3);
				if (world.getBlockState(at).getCollisionShape(world, at).isEmpty() && world.getBlockState(at.up()).getCollisionShape(world, at.up()).isEmpty() && world.getBlockState(at.up(2)).getCollisionShape(world, at.up(2)).isEmpty() && !world.getBlockState(at.down()).getCollisionShape(world, at.down()).isEmpty()) {
					best = Vec3d.ofBottomCenter(at);
					break;
				}
			}
			var near = world.getClosestPlayer(center.x, center.y, center.z, 32, false);
			float yaw = near == null ? 0 : (float) Math.toDegrees(Math.atan2(near.getZ() - best.z, near.getX() - best.x)) - 90f;
			DealerEntity.summon(server, best, yaw, table.hard).setStakes(table.stakes);
		}
	}
}
