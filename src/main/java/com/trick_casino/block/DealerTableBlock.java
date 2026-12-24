package com.trick_casino.block;

import com.trick_casino.entity.DealerEntity;
import com.trick_casino.gear.GearData;
import com.trick_casino.gear.GearItem;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** 딜러 테이블. 초대장을 놓으면 딜러가 오고, 장비를 들고 조각을 걸면 옵션을 다시 굴린다. */
public class DealerTableBlock extends BlockWithEntity {
	private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(3, 0, 3, 13, 12, 13), createCuboidShape(0, 12, 0, 16, 15, 16));

	public DealerTableBlock(Settings settings) {
		super(settings);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new DealerTableEntity(pos, state);
	}

	@Override
	public BlockRenderType getRenderType(BlockState state) {
		return BlockRenderType.INVISIBLE;
	}

	@Override
	public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
		return SHAPE;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
		return checkType(type, CasinoBlocks.TABLE_ENTITY, world.isClient ? DealerTableEntity::clientTick : DealerTableEntity::serverTick);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (hand != Hand.MAIN_HAND) {
			return ActionResult.PASS;
		}
		if (world.isClient) {
			return ActionResult.SUCCESS;
		}
		ItemStack stack = player.getMainHandStack();
		if (!(world.getBlockEntity(pos) instanceof DealerTableEntity table)) {
			return ActionResult.PASS;
		}
		if (stack.isOf(CasinoItems.INVITATION) || stack.isOf(CasinoItems.GOLDEN_INVITATION)) {
			if (world.getDifficulty() == Difficulty.PEACEFUL) {
				player.sendMessage(Text.translatable("message.trick_casino.peaceful"), true);
			} else if (table.busy() || !world.getEntitiesByClass(DealerEntity.class, new Box(pos).expand(48), DealerEntity::isAlive).isEmpty()) {
				player.sendMessage(Text.translatable("message.trick_casino.busy"), true);
			} else {
				table.call(stack.isOf(CasinoItems.GOLDEN_INVITATION));
				if (!player.getAbilities().creativeMode) {
					stack.decrement(1);
				}
				world.addSyncedBlockEvent(pos, state.getBlock(), DealerTableEntity.CALL, 0);
				world.playSound(null, pos, CasinoSounds.TABLE_SPIN, SoundCategory.BLOCKS, 1.3f, 1f);
				CasinoPackets.fx((ServerWorld) world, CasinoPackets.Fx.INVITE, Vec3d.ofBottomCenter(pos).add(0, 1, 0), 0, 0);
			}
			return ActionResult.SUCCESS;
		}
		if (stack.getItem() instanceof GearItem && GearData.rolled(stack)) {
			reroll((ServerWorld) world, pos, state, player, stack);
			return ActionResult.SUCCESS;
		}
		player.sendMessage(Text.translatable("message.trick_casino.table"), true);
		return ActionResult.SUCCESS;
	}

	/** 조각을 걸고 옵션을 다시 굴린다. 등급은 그대로다. */
	private static void reroll(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player, ItemStack stack) {
		GearData data = GearData.read(stack);
		int price = data.rarity().ordinal() + 1;
		if (!player.getAbilities().creativeMode) {
			if (player.getInventory().count(CasinoItems.INVITATION_PIECE) < price) {
				player.sendMessage(Text.translatable("message.trick_casino.price", price), true);
				return;
			}
			player.getInventory().remove(item -> item.isOf(CasinoItems.INVITATION_PIECE), price, player.getInventory());
		}
		GearData.roll(data.rarity(), world.random).write(stack);
		world.addSyncedBlockEvent(pos, state.getBlock(), DealerTableEntity.REROLL, 0);
		world.playSound(null, pos, CasinoSounds.GEAR_REROLL, SoundCategory.BLOCKS, 1.1f, 1f);
		CasinoPackets.fx(world, CasinoPackets.Fx.REROLL, Vec3d.ofBottomCenter(pos).add(0, 1.05, 0), data.rarity().ordinal(), 0);
		player.sendMessage(Text.translatable("message.trick_casino.rerolled"), true);
	}
}
