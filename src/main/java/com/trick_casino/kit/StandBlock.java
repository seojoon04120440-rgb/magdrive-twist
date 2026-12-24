package com.trick_casino.kit;

import com.trick_casino.block.DecorBlock;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 무기 진열대. 우클릭으로 올리고 내린다. 올려 둔 무기는 혼자 묘기를 부린다. */
public class StandBlock extends DecorBlock implements BlockEntityProvider {
	public StandBlock(Settings settings) {
		super("display_stand", settings, List.of(new double[] {1, 0, 1, 15, 3, 15}, new double[] {3.5, 3, 3.5, 12.5, 14, 12.5}, new double[] {1.5, 14, 1.5, 14.5, 17, 14.5}), true);
	}

	@Override
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
		return new Stand(pos, state);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (!(world.getBlockEntity(pos) instanceof Stand stand)) {
			return ActionResult.PASS;
		}
		ItemStack held = player.getStackInHand(hand);
		if (hand != Hand.MAIN_HAND || held.isEmpty() && stand.stack.isEmpty()) {
			return ActionResult.PASS;
		}
		if (!world.isClient) {
			ItemStack before = stand.stack;
			stand.put(held.isEmpty() ? ItemStack.EMPTY : held.split(1));
			if (!before.isEmpty()) {
				if (player.getStackInHand(hand).isEmpty()) {
					player.setStackInHand(hand, before);
				} else {
					player.getInventory().offerOrDrop(before);
				}
			}
			world.playSound(null, pos, stand.stack.isEmpty() ? CasinoSounds.CHIP_LAND : CasinoSounds.GEAR_WEAR, SoundCategory.BLOCKS, 0.8f, 1.1f);
		}
		return ActionResult.success(world.isClient);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
		if (!state.isOf(next.getBlock()) && world.getBlockEntity(pos) instanceof Stand stand && !stand.stack.isEmpty()) {
			ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, stand.stack);
			stand.stack = ItemStack.EMPTY;
		}
		super.onStateReplaced(state, world, pos, next, moved);
	}

	/** 올려 둔 물건 하나. */
	public static class Stand extends BlockEntity {
		public ItemStack stack = ItemStack.EMPTY;

		public Stand(BlockPos pos, BlockState state) {
			super(CasinoBlocks.STAND_ENTITY, pos, state);
		}

		void put(ItemStack stack) {
			this.stack = stack;
			markDirty();
			if (world != null) {
				world.updateListeners(pos, getCachedState(), getCachedState(), 3);
			}
		}

		@Override
		protected void writeNbt(NbtCompound nbt) {
			super.writeNbt(nbt);
			nbt.put("Item", stack.writeNbt(new NbtCompound()));
		}

		@Override
		public void readNbt(NbtCompound nbt) {
			super.readNbt(nbt);
			stack = ItemStack.fromNbt(nbt.getCompound("Item"));
		}

		@Override
		public Packet<ClientPlayPacketListener> toUpdatePacket() {
			return BlockEntityUpdateS2CPacket.create(this);
		}

		@Override
		public NbtCompound toInitialChunkDataNbt() {
			return createNbt();
		}
	}
}
