package com.trick_casino.block;

import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoItems;
import java.util.List;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 슬롯머신. 초대장 조각을 걸고 돌린다. 어떤 것은 슬롯머신인 척하는 잭팟 미믹이다. */
public class SlotMachineBlock extends DecorBlock implements BlockEntityProvider {
	public SlotMachineBlock(Settings settings) {
		super("slot_machine", settings, List.of(new double[] {1, 0, 2, 15, 32, 15}), true);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new SlotMachineEntity(pos, state);
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return type == CasinoBlocks.SLOT_ENTITY ? (w, pos, s, entity) -> ((SlotMachineEntity) entity).tick() : null;
	}

	@Override
	public boolean onSyncedBlockEvent(BlockState state, World world, BlockPos pos, int type, int data) {
		BlockEntity entity = world.getBlockEntity(pos);
		return entity != null && entity.onSyncedBlockEvent(type, data);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (hand != Hand.MAIN_HAND || !(world.getBlockEntity(pos) instanceof SlotMachineEntity slot)) {
			return ActionResult.PASS;
		}
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}
		if (slot.haunted) {
			wake((ServerWorld) world, pos, state, player);
		} else if (slot.spinning()) {
			return ActionResult.SUCCESS;
		} else if (player.getAbilities().creativeMode || player.getInventory().count(CasinoItems.INVITATION_PIECE) > 0) {
			if (!player.getAbilities().creativeMode) {
				player.getInventory().remove(item -> item.isOf(CasinoItems.INVITATION_PIECE), 1, player.getInventory());
			}
			slot.spin(player, world.random.nextInt(SlotMachineEntity.OUTCOMES));
		} else {
			player.sendMessage(Text.translatable("message.trick_casino.slot"), true);
		}
		return ActionResult.SUCCESS;
	}

	@Override
	public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof SlotMachineEntity slot && slot.haunted) {
			wake(server, pos, state, player);
		}
		super.onBreak(world, pos, state, player);
	}

	/** 슬롯머신이 벌떡 일어난다. */
	public static void wake(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player) {
		if (world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
			return;
		}
		world.removeBlock(pos, false);
		JackpotMimicEntity.wake(world, pos, state.get(FACING), player);
	}
}
