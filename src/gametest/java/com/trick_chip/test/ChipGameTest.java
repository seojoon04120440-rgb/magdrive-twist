package com.trick_chip.test;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.combat.TwistCombat;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.ChipConfig;
import com.trick_chip.TrickChipMod;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.item.ChipData;
import com.trick_chip.registry.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 트릭 칩과 세 무기 연계의 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class ChipGameTest implements FabricGameTest {
	private static final int CHIP = 0, DECK = 1, CUBE = 2;

	/** 핫바에 칩, 덱, 큐브를 차례로 든 플레이어. */
	private static ServerPlayerEntity player(TestContext context, int back) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 1.2));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		ItemStack deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), cube = new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE), chip = new ItemStack(ModItems.TRICK_CHIP);
		DeckData d = new DeckData();
		d.backDesign = back;
		d.springTension = 1;
		d.write(deck);
		CubeData c = new CubeData();
		c.edgeRepulsion = true;
		c.write(cube);
		chip.getOrCreateNbt().putInt("chipSkin", back);
		player.getInventory().setStack(CHIP, chip);
		player.getInventory().setStack(DECK, deck);
		player.getInventory().setStack(CUBE, cube);
		player.getInventory().selectedSlot = CHIP;
		return player;
	}

	private static MobEntity mob(TestContext context, EntityType<? extends MobEntity> type, double x, double z) {
		MobEntity mob = context.spawnMob(type, new Vec3d(x, 1, z));
		mob.setAiDisabled(true);
		return mob;
	}

	private static float lost(MobEntity mob) {
		return mob.getMaxHealth() - mob.getHealth();
	}

	private static void lookAtChip(ServerPlayerEntity player) {
		List<TrickChipEntity> chips = ChipCombat.airborne(player);
		if (!chips.isEmpty()) {
			player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chips.get(0).getPos().add(0, 0.15, 0));
		}
	}

	private static List<TrickChipEntity> chips(TestContext context, ServerPlayerEntity player) {
		return context.getWorld().getEntitiesByClass(TrickChipEntity.class, player.getBoundingBox().expand(20), e -> e.ownerId() == player.getId());
	}

	private static void check(TestContext context, ServerPlayerEntity player, boolean ok, String message) {
		if (!ok) {
			player.getServer().getPlayerManager().remove(player);
		}
		context.assertTrue(ok, message);
	}

	private static void finish(TestContext context, ServerPlayerEntity player) {
		player.getServer().getPlayerManager().remove(player);
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipcombo", tickLimit = 60)
	public void snapComboHits(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		MobEntity near = mob(context, EntityType.RAVAGER, 4, 4), side = mob(context, EntityType.HUSK, 5.6, 2.6);
		var recipe = context.getWorld().getServer().getRecipeManager().get(TrickChipMod.id("trick_chip"));
		check(context, player, recipe.isPresent() && recipe.get().getOutput(context.getWorld().getRegistryManager()).isOf(ModItems.TRICK_CHIP), "recipe should make the chip");
		ItemStack stack = player.getMainHandStack();
		check(context, player, !stack.isDamageable() && stack.getItem().isFireproof(), "chip should be unbreakable and fireproof");
		ChipCombat.snap(player);
		float[] first = new float[1];
		context.waitAndRun(4, () -> {
			first[0] = lost(near);
			check(context, player, lost(near) > 0 && lost(side) > 0 && Magnetics.isLocked(near), "the snap should hit and lock: " + lost(near) + " " + lost(side));
			check(context, player, ChipData.combo(stack) == 1 && MomentumCore.momentum(player) > 0, "combo and momentum should rise");
		});
		context.waitAndRun(8, () -> ChipCombat.snap(player));
		context.waitAndRun(17, () -> ChipCombat.snap(player));
		context.waitAndRun(26, () -> {
			check(context, player, lost(near) > first[0] * 2 && ChipData.combo(stack) == 0, "all three hits should land: " + first[0] + " -> " + lost(near));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipsweet", tickLimit = 80)
	public void sweetSpotSplitsAndChains(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		MobEntity a = mob(context, EntityType.RAVAGER, 2.2, 6), b = mob(context, EntityType.RAVAGER, 5.8, 6);
		ChipCombat.toss(player, player.getMainHandStack());
		context.waitAndRun(6, () -> ChipCombat.toss(player, player.getMainHandStack()));
		context.waitAndRun(12, () -> {
			check(context, player, chips(context, player).size() == 2, "two chips should be in the air");
			lookAtChip(player);
			check(context, player, ChipCombat.airborne(player).get(0).sweet(), "the first chip should be at its apex");
			ChipCombat.snap(player);
		});
		context.waitAndRun(17, () -> check(context, player, ChipCombat.airborne(player).isEmpty(), "the second chip should chain right after the first"));
		context.waitAndRun(28, () -> {
			check(context, player, lost(a) > 8 && lost(b) > 8, "both split chips should ricochet: " + lost(a) + " " + lost(b));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipground", tickLimit = 140)
	public void chipLandsAndComesBack(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		player.setPitch(30);
		for (int i = 0; i < 4; i++) {
			context.waitAndRun(1 + i * 6, () -> ChipCombat.toss(player, player.getMainHandStack()));
		}
		context.waitAndRun(21, () -> check(context, player, chips(context, player).size() == ChipConfig.MAX_CHIPS, "only three chips may be out, " + chips(context, player).size()));
		boolean[] ground = new boolean[1];
		for (int t = 30; t < 90; t++) {
			context.waitAndRun(t, () -> ground[0] |= chips(context, player).stream().anyMatch(c -> c.state() == TrickChipEntity.GROUND));
		}
		context.waitAndRun(125, () -> {
			check(context, player, ground[0], "a chip should rest on the ground");
			check(context, player, chips(context, player).isEmpty(), "every chip should come back");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipcard", tickLimit = 80)
	public void cardsSplitTheChipFourWays(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		MobEntity a = mob(context, EntityType.RAVAGER, 1.6, 6), b = mob(context, EntityType.RAVAGER, 6.4, 6);
		ChipCombat.toss(player, player.getMainHandStack());
		float[] before = new float[1];
		context.waitAndRun(8, () -> {
			player.getInventory().selectedSlot = DECK;
			before[0] = MomentumCore.momentum(player);
		});
		context.waitAndRun(11, () -> {
			lookAtChip(player);
			FlourishHandler.attack(player);
		});
		context.waitAndRun(20, () -> check(context, player, ChipCombat.airborne(player).isEmpty() && MomentumCore.momentum(player) >= before[0] + 14, "the fan cut should burst the chip: " + ChipCombat.airborne(player).size() + " " + before[0] + " -> " + MomentumCore.momentum(player)));
		context.waitAndRun(30, () -> {
			check(context, player, lost(a) > 12 && lost(b) > 12, "four chips should storm both: " + lost(a) + " " + lost(b));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cardcube", tickLimit = 120)
	public void trapsBecomeAnchors(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		player.getInventory().selectedSlot = DECK;
		player.setPitch(48);
		context.waitAndRun(2, () -> FlourishHandler.spring(player, true));
		MobEntity[] far = new MobEntity[1];
		double[] before = new double[1];
		Vec3d[] center = new Vec3d[1];
		context.waitAndRun(34, () -> player.getInventory().selectedSlot = CUBE);
		context.waitAndRun(48, () -> {
			List<CardTrapEntity> traps = context.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(12), e -> true);
			check(context, player, !traps.isEmpty(), "cards should stay on the floor after the deck is put away");
			center[0] = traps.get(0).getPos();
			far[0] = context.spawnMob(EntityType.HUSK, new Vec3d(7.4, 1, 6.6));
			before[0] = far[0].getPos().distanceTo(center[0]);
			player.setPitch(0);
			TwistCombat.twist(player);
		});
		context.waitAndRun(64, () -> {
			check(context, player, context.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(6), e -> true).isEmpty(), "the cards should be used up");
			check(context, player, far[0].getPos().distanceTo(center[0]) < before[0] - 1, "the anchors should pull: " + before[0] + " -> " + far[0].getPos().distanceTo(center[0]));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cubechip", tickLimit = 60)
	public void pulseMakesTheTossWideAndCarriesTheCombo(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		player.getInventory().selectedSlot = CUBE;
		mob(context, EntityType.RAVAGER, 4, 3.6);
		context.waitAndRun(2, () -> TwistCombat.twist(player));
		context.waitAndRun(9, () -> {
			check(context, player, MomentumCore.inPulse(player), "the edge magnets should pulse on hit");
			player.getInventory().selectedSlot = CHIP;
		});
		context.waitAndRun(11, () -> {
			check(context, player, MomentumCore.carriedStep(player, Weapon.CHIP) == 1, "the combo should carry over, " + MomentumCore.carriedStep(player, Weapon.CHIP));
			ChipCombat.toss(player, player.getMainHandStack());
			check(context, player, chips(context, player).size() == 1 && chips(context, player).get(0).wide(), "a toss during the pulse should have the wide sweet spot");
			ChipCombat.snap(player);
			check(context, player, ChipData.combo(player.getMainHandStack()) == 2, "the snap should continue from the second step");
		});
		context.waitAndRun(16, () -> finish(context, player));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipdomino", tickLimit = 160)
	public void landingOnTrapsSetsOffDominoes(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		player.getInventory().selectedSlot = DECK;
		player.setPitch(38);
		context.waitAndRun(2, () -> FlourishHandler.spring(player, true));
		context.waitAndRun(34, () -> player.getInventory().selectedSlot = CHIP);
		Vec3d[] at = new Vec3d[1];
		context.waitAndRun(46, () -> {
			List<CardTrapEntity> traps = context.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(12), e -> true);
			check(context, player, !traps.isEmpty(), "there should be traps");
			at[0] = traps.get(0).getPos();
			// 함정 바로 위에서 떨어뜨린다
			TrickChipEntity chip = new TrickChipEntity(context.getWorld(), player, at[0].add(0, 1, 0), Vec3d.ZERO, 0, false);
			context.getWorld().spawnEntity(chip);
			MobEntity target = context.spawnMob(EntityType.RAVAGER, new Vec3d(4, 1, 4));
			target.setAiDisabled(true);
			target.refreshPositionAndAngles(at[0].x, at[0].y, at[0].z, 0, 0);
			context.waitAndRun(30, () -> {
				check(context, player, lost(target) > 3, "the domino should blow up under the target, lost " + lost(target));
				finish(context, player);
			});
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipallin", tickLimit = 80)
	public void allInSpendsMomentum(TestContext context) {
		ServerPlayerEntity player = player(context, 3);
		MobEntity a = mob(context, EntityType.RAVAGER, 2.2, 6), b = mob(context, EntityType.RAVAGER, 5.8, 6);
		ChipCombat.allIn(player);
		context.waitAndRun(ChipConfig.ALL_IN_THROW + 2, () -> {
			check(context, player, chips(context, player).isEmpty(), "all in needs full momentum");
			MomentumCore.gain(player, 100);
			ChipCombat.allIn(player);
			check(context, player, MomentumCore.momentum(player) == 0, "momentum should be spent");
		});
		context.waitAndRun(ChipConfig.ALL_IN_THROW * 2 + 5, () -> check(context, player, chips(context, player).size() == 3, "three chips should rise"));
		context.waitAndRun(60, () -> {
			check(context, player, lost(a) + lost(b) > 100, "the storm should be heavy: " + lost(a) + " " + lost(b));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "chipoffhand", tickLimit = 40)
	public void offHandTossAndFood(TestContext context) {
		ServerPlayerEntity player = player(context, 0);
		ItemStack chip = player.getMainHandStack();
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		player.getHungerManager().setFoodLevel(10);
		check(context, player, chip.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat");
		player.setStackInHand(Hand.OFF_HAND, chip.copy());
		player.getInventory().selectedSlot = CUBE;
		player.setSneaking(true);
		check(context, player, player.getMainHandStack().use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "sneaking should pass the click to the off hand");
		player.getOffHandStack().use(context.getWorld(), player, Hand.OFF_HAND);
		context.waitAndRun(2, () -> {
			check(context, player, chips(context, player).size() == 1, "the off hand should toss a chip");
			finish(context, player);
		});
	}
}
