package com.trick_casino.block;

import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** 슬롯머신의 릴. 서버가 결과를 먼저 정하고, 화면은 거기에 맞춰 멈춘다. */
public class SlotMachineEntity extends BlockEntity {
	public static final int SPIN_TICKS = 46, SYMBOLS = 6;
	/** 결과 가짓수: 0~9 셋이 같음, 나머지는 꽝이거나 둘만 같음. */
	public static final int OUTCOMES = 40;
	private static final int SEVEN = 0, CARD = 1, CHIP = 2, DICE = 3, STAR = 4, SKULL = 5;
	/** 잭팟 미믹인가. 건물을 지을 때 정해지고 화면에는 알리지 않는다. */
	public boolean haunted;
	/** 화면용: 릴 셋의 각도(그림 단위)와 손잡이. */
	public final float[] reel = {0, 1, 2}, last = {0, 1, 2};
	public int[] stop = {0, 1, 2};
	public int spin = -1;
	private UUID player;

	public SlotMachineEntity(BlockPos pos, BlockState state) {
		super(CasinoBlocks.SLOT_ENTITY, pos, state);
	}

	public boolean spinning() {
		return spin >= 0;
	}

	public void spin(PlayerEntity by, int outcome) {
		player = by.getUuid();
		int a, b, c;
		if (outcome < 10) {
			// 7 하나, 카드 둘, 칩 셋, 주사위 하나, 별 둘, 해골 하나
			a = b = c = new int[] {SEVEN, CARD, CARD, CHIP, CHIP, CHIP, DICE, STAR, STAR, SKULL}[outcome];
		} else {
			a = outcome % SYMBOLS;
			b = outcome % 3 == 0 ? a : (a + 1 + outcome % 4) % SYMBOLS;
			c = (b + 1 + outcome % 5) % SYMBOLS;
			if (c == a && b == a) {
				c = (a + 1) % SYMBOLS;
			}
		}
		stop = new int[] {a, b, c};
		spin = 0;
		world.addSyncedBlockEvent(pos, getCachedState().getBlock(), 1, a + b * SYMBOLS + c * SYMBOLS * SYMBOLS);
		world.playSound(null, pos, CasinoSounds.SLOT_SPIN, SoundCategory.BLOCKS, 0.9f, 1f);
	}

	@Override
	public boolean onSyncedBlockEvent(int type, int data) {
		if (type == 1) {
			stop = new int[] {data % SYMBOLS, data / SYMBOLS % SYMBOLS, data / SYMBOLS / SYMBOLS % SYMBOLS};
			spin = 0;
			return true;
		}
		return false;
	}

	public void tick() {
		for (int i = 0; i < 3; i++) {
			last[i] = reel[i];
		}
		if (spin < 0) {
			return;
		}
		spin++;
		for (int i = 0; i < 3; i++) {
			// 왼쪽부터 차례로 멈춘다
			int end = 22 + i * 9;
			if (spin < end - 6) {
				reel[i] += 0.55f;
			} else {
				float goal = stop[i], from = reel[i] % SYMBOLS;
				while (goal < from) {
					goal += SYMBOLS;
				}
				reel[i] = from + (goal - from) * (spin >= end ? 1f : 0.45f);
				last[i] = Math.min(last[i] % SYMBOLS, reel[i]);
			}
		}
		if (spin >= SPIN_TICKS) {
			spin = -1;
			if (world instanceof ServerWorld server) {
				pay(server);
			}
		}
	}

	private void pay(ServerWorld server) {
		Direction front = getCachedState().get(DecorBlock.FACING);
		Vec3d out = Vec3d.ofCenter(pos).add(front.getOffsetX() * 0.8, 0.2, front.getOffsetZ() * 0.8);
		boolean all = stop[0] == stop[1] && stop[1] == stop[2], two = !all && (stop[0] == stop[1] || stop[1] == stop[2]);
		if (!all) {
			server.playSound(null, pos, CasinoSounds.SLOT_STOP, SoundCategory.BLOCKS, 0.8f, two ? 1.15f : 0.9f);
			if (two) {
				drop(server, out, new ItemStack(Items.GOLD_NUGGET, 4 + server.random.nextInt(5)));
			}
			return;
		}
		server.playSound(null, pos, CasinoSounds.SLOT_WIN, SoundCategory.BLOCKS, 1.2f, 1f);
		CasinoPackets.fx(server, CasinoPackets.Fx.CHIPS, out.add(0, 0.6, 0), 16, 0);
		switch (stop[0]) {
			case SEVEN -> drop(server, out, (server.random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(server.random.nextInt(4) == 0 ? GearRarity.LEGENDARY : GearRarity.EPIC, server.random));
			case CARD -> drop(server, out, new ItemStack(CasinoItems.INVITATION_PIECE, 4));
			case CHIP -> drop(server, out, new ItemStack(Items.GOLD_INGOT, 3 + server.random.nextInt(5)));
			case DICE -> {
				DiceBombEntity dice = new DiceBombEntity(CasinoEntities.DICE_BOMB, server);
				dice.refreshPositionAndAngles(out.x, out.y, out.z, front.asRotation(), 0);
				dice.initialize(server, server.getLocalDifficulty(pos), SpawnReason.MOB_SUMMONED, null, null);
				server.spawnEntity(dice);
			}
			case STAR -> {
				PlayerEntity by = player == null ? null : server.getPlayerByUuid(player);
				if (by != null) {
					by.addExperience(60);
					by.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 200, 1));
					by.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 2400, 0));
				}
			}
			default -> SlotMachineBlock.wake(server, pos, getCachedState(), player == null ? null : server.getPlayerByUuid(player));
		}
	}

	private void drop(ServerWorld server, Vec3d at, ItemStack stack) {
		var item = new net.minecraft.entity.ItemEntity(server, at.x, at.y, at.z, stack);
		Direction front = getCachedState().get(DecorBlock.FACING);
		item.setVelocity(front.getOffsetX() * 0.12, 0.18, front.getOffsetZ() * 0.12);
		server.spawnEntity(item);
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		if (haunted) {
			nbt.putBoolean("Haunted", true);
		}
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		haunted = nbt.getBoolean("Haunted");
	}

}
