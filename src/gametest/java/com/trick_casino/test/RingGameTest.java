package com.trick_casino.test;

import static com.trick_casino.test.CasinoGameTest.check;
import static com.trick_casino.test.CasinoGameTest.finish;
import static com.trick_casino.test.CasinoGameTest.player;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.CasinoMod;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.item.Finish;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.ring.RingEntity;
import com.trick_casino.ring.RingPlan;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancement.Advancement;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 트릭 배틀 링과 업적. */
public class RingGameTest implements FabricGameTest {
	private static final BlockPos BELL = new BlockPos(4, 1, 4);

	private static boolean has(ServerPlayerEntity player, String name) {
		Advancement advancement = player.getServer().getAdvancementLoader().get(CasinoMod.id("trick/" + name));
		return advancement != null && player.getAdvancementTracker().getProgress(advancement).isDone();
	}

	private static RingEntity ring(TestContext context, ServerPlayerEntity player) {
		context.setBlockState(BELL, CasinoBlocks.DECOR.get("battle_ring"));
		player.getServer().setPvpEnabled(true);
		return (RingEntity) context.getWorld().getBlockEntity(context.getAbsolutePos(BELL));
	}

	private static void press(TestContext context, ServerPlayerEntity player) {
		BlockPos abs = context.getAbsolutePos(BELL);
		context.getBlockState(BELL).onUse(context.getWorld(), player, Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "ringsolo", tickLimit = 260)
	public void soloBoutScoresAndPays(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(CasinoItems.INVITATION_PIECE, 3));
		RingEntity ring = ring(context, player);
		press(context, player);
		check(context, player, ring.state == RingEntity.COUNT && !ring.duel && player.getMainHandStack().getCount() == 1 && RingEntity.of(player) == ring, "a paid solo bout should start, state " + ring.state);
		context.runAtTick(120, () -> {
			player.setStackInHand(Hand.MAIN_HAND, new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE));
			check(context, player, ring.state == RingEntity.ON && ring.foes().size() >= 3, "foes should fill the ring: " + ring.foes().size() + " in state " + ring.state);
			CasinoMob foe = ring.foes().get(0);
			Magnetics.strike(player, foe, 1f, 0, null, 0);
			check(context, player, ring.score[0] == 10 && ring.streak[0] == 1, "one hit is ten points, got " + ring.score[0]);
			Magnetics.strike(player, foe, 5000f, 1f, null, 0);
			check(context, player, !foe.isAlive() && ring.score[0] > 90, "a kill should add more, got " + ring.score[0]);
			int before = ring.score[0];
			MomentumCore.crossover(player, Crossover.CHIP_CARD, player.getPos());
			check(context, player, ring.score[0] >= before + 250, "a combo should add 250, got " + (ring.score[0] - before));
		});
		context.runAtTick(150, () -> {
			// 쓰러져도 죽지 않는다
			ring.score[0] = RingPlan.STARS[2] + 5;
			ring.clock = RingPlan.SOLO_TICKS - 1;
		});
		context.runAtTick(156, () -> {
			check(context, player, ring.state == RingEntity.OVER && ring.stars == 3 && ring.best >= RingPlan.STARS[2] && ring.foes().isEmpty() && RingEntity.of(player) == null, "it should end with three stars: state " + ring.state + " stars " + ring.stars);
			check(context, player, has(player, "ring") && has(player, "ring_3") && !has(player, "ring_5"), "the star achievements should open");
			check(context, player, player.getInventory().count(CasinoItems.INVITATION_PIECE) == 2 && (player.getInventory().count(CasinoItems.GLOVES) + player.getInventory().count(CasinoItems.BAND)) == 1, "three stars pay two pieces and one gear");
			List<ItemEntity> drops = context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(12), e -> true);
			check(context, player, drops.isEmpty(), "ring foes drop nothing: " + drops);
			context.setBlockState(BELL, net.minecraft.block.Blocks.AIR);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "ringfall", tickLimit = 200)
	public void fallingInTheRingIsSafe(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		player.changeGameMode(GameMode.SURVIVAL);
		RingEntity ring = ring(context, player);
		press(context, player);
		context.runAtTick(90, () -> {
			player.timeUntilRegen = 0;
			player.damage(context.getWorld().getDamageSources().genericKill(), 9999);
			check(context, player, player.isAlive() && ring.state == RingEntity.OVER && ring.foes().isEmpty(), "the bout should end without a death, state " + ring.state);
			context.setBlockState(BELL, net.minecraft.block.Blocks.AIR);
			finish(context, player);
		});
	}

	/** 시험용 플레이어는 늘 크리에이티브라고 대답해서, 맞을 수 있는 사람은 따로 만든다. */
	private static ServerPlayerEntity plain(TestContext context) {
		ServerPlayerEntity player = new ServerPlayerEntity(context.getWorld().getServer(), context.getWorld(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "rival"));
		context.getWorld().getServer().getPlayerManager().onPlayerConnect(new net.minecraft.network.ClientConnection(net.minecraft.network.NetworkSide.SERVERBOUND), player);
		return player;
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "ringduel", tickLimit = 200)
	public void duelEndsWithAKnockout(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2), rival = plain(context);
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 6));
		rival.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		player.changeGameMode(GameMode.SURVIVAL);
		rival.changeGameMode(GameMode.SURVIVAL);
		RingEntity ring = ring(context, player);
		context.runAtTick(64, () -> {
			press(context, player);
			check(context, player, ring.duel && RingEntity.of(rival) == ring, "two people nearby should duel, state " + ring.state);
		});
		context.runAtTick(140, () -> {
			check(context, player, RingEntity.rivals(player, rival) && ring.foes().isEmpty(), "they should be rivals now, state " + ring.state);
			Magnetics.strike(player, rival, 4f, 1f, null, 0);
			check(context, player, ring.score[0] > 0 && rival.getHealth() < rival.getMaxHealth() && rival.getHealth() > 14, "a softened hit should score, health " + rival.getHealth());
			for (int i = 0; i < 12 && ring.state == RingEntity.ON; i++) {
				Magnetics.strike(player, rival, 20f, 1f, null, 0);
			}
			check(context, player, ring.state == RingEntity.OVER && rival.isAlive() && rival.getHealth() == rival.getMaxHealth() && has(player, "duel") && !has(rival, "duel"), "a knockout should end it safely, state " + ring.state);
			context.setBlockState(BELL, net.minecraft.block.Blocks.AIR);
			rival.getServer().getPlayerManager().remove(rival);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deeds", tickLimit = 60)
	public void combosUnlockTheirLacquers(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		player.changeGameMode(GameMode.SURVIVAL);
		MomentumCore.crossover(player, Crossover.PEN_CARD, player.getPos());
		check(context, player, has(player, "pen_card") && !has(player, "master") && !has(player, "chip_card"), "only the combo I did should open");
		for (Crossover kind : Crossover.values()) {
			MomentumCore.crossover(player, kind, player.getPos());
		}
		check(context, player, has(player, "master"), "all thirteen should make a master");
		for (Finish finish : Finish.values()) {
			if (finish.ordinal() > Finish.CHAMPION.ordinal()) {
				var item = CasinoItems.TRICK_LACQUERS.get(finish.ordinal() - Finish.CHAMPION.ordinal());
				check(context, player, player.getInventory().count(item) == 1, finish + " lacquer should be the reward, has " + player.getInventory().count(item));
			}
		}
		for (String name : new String[] {"root", "ring_5", "one_man_show", "show", "finisher", "mastery_2", "mastery_5", "grand"}) {
			check(context, player, player.getServer().getAdvancementLoader().get(CasinoMod.id("trick/" + name)) != null, name + " should load");
		}
		context.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(1), e -> false);
		finish(context, player);
	}
}
