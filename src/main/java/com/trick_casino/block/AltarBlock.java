package com.trick_casino.block;

import com.trick_casino.CasinoMod;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import java.util.List;
import java.util.function.Function;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** 보스를 부르는 자리: 폐공장의 조립대와 극장의 인형극 상자. 맞는 물건을 넣으면 그 앞에 보스가 나온다. */
public class AltarBlock extends DecorBlock {
	private final String key;
	private final Function<ServerWorld, CasinoBoss> boss;

	/** @param key 넣을 물건의 이름 (trick_casino:) */
	public AltarBlock(String name, Settings settings, List<double[]> boxes, String key, Function<ServerWorld, CasinoBoss> boss) {
		super(name, settings, boxes, true);
		this.key = key;
		this.boss = boss;
	}

	/** 보스를 불러낸다. 어려움 난이도에서는 한 단계 더 세다. */
	public CasinoBoss call(ServerWorld world, BlockPos pos, BlockState state) {
		CasinoBoss made = boss.apply(world);
		Vec3d front = Vec3d.of(state.get(FACING).getVector()), base = Vec3d.ofBottomCenter(pos), at = base.add(front.multiply(4));
		for (double far = 4.5; far > 1.5; far -= 0.5) {
			Vec3d spot = base.add(front.multiply(far));
			if (world.isSpaceEmpty(made, made.getDimensions(made.getPose()).getBoxAt(spot).contract(0.02))) {
				at = spot;
				break;
			}
		}
		CasinoPackets.fx(world, Fx.INVITE, base.add(0, 1, 0), 0, 0);
		CasinoPackets.fx(world, Fx.BREAK, at.add(0, 1.5, 0), 0, 0);
		return CasinoBoss.summon(made, at, state.get(FACING).asRotation(), world.getDifficulty() == Difficulty.HARD ? 1 : 0);
	}

	@Override
	public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
		if (hand != Hand.MAIN_HAND) {
			return ActionResult.PASS;
		}
		if (!(world instanceof ServerWorld server)) {
			return ActionResult.SUCCESS;
		}
		ItemStack stack = player.getMainHandStack();
		if (!stack.isOf(Registries.ITEM.get(CasinoMod.id(key)))) {
			player.sendMessage(Text.translatable("message.trick_casino." + name), true);
		} else if (world.getDifficulty() == Difficulty.PEACEFUL) {
			player.sendMessage(Text.translatable("message.trick_casino.peaceful"), true);
		} else if (!world.getEntitiesByClass(CasinoBoss.class, new Box(pos).expand(40), CasinoBoss::isAlive).isEmpty()) {
			player.sendMessage(Text.translatable("message.trick_casino.altar_busy"), true);
		} else {
			call(server, pos, state);
			if (!player.getAbilities().creativeMode) {
				stack.decrement(1);
			}
		}
		return ActionResult.SUCCESS;
	}
}
