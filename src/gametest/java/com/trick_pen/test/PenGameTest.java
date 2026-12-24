package com.trick_pen.test;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.registry.ModItemGroups;
import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.item.BalisongData;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_pen.PenConfig;
import com.trick_pen.TrickPenMod;
import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_pen.item.PenData;
import com.trick_pen.registry.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 트릭 펜과 통합 탭의 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class PenGameTest implements FabricGameTest {
	private static final int PEN = 0, DECK = 1, CHIP = 2, KNIFE = 3;
	/** 막 접속한 플레이어는 60틱 동안 피해를 받지 않는다. */
	private static final int SETTLED = 66;

	private static ServerPlayerEntity player(TestContext context) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 1.6));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		ItemStack pen = new ItemStack(ModItems.TRICK_PEN), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), knife = new ItemStack(com.flipping_balisong.registry.ModItems.FLIPPING_BALISONG);
		new PenData().write(pen);
		new DeckData().write(deck);
		new BalisongData().write(knife);
		player.getInventory().setStack(PEN, pen);
		player.getInventory().setStack(DECK, deck);
		player.getInventory().setStack(CHIP, new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP));
		player.getInventory().setStack(KNIFE, knife);
		player.getInventory().selectedSlot = PEN;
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

	private static PenData data(ServerPlayerEntity player) {
		return PenData.read(player.getInventory().getStack(PEN));
	}

	private static void rpm(ServerPlayerEntity player, float rpm) {
		PenData d = data(player);
		d.rpm = rpm;
		d.write(player.getInventory().getStack(PEN));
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

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "pentab")
	public void oneTabHoldsAllSixInOrder(TestContext context) {
		var world = context.getWorld();
		ItemGroup.DisplayContext display = new ItemGroup.DisplayContext(world.getEnabledFeatures(), true, world.getRegistryManager());
		ItemGroup main = Registries.ITEM_GROUP.get(ModItemGroups.MAIN), combat = Registries.ITEM_GROUP.get(ItemGroups.COMBAT);
		context.assertTrue(main != null && main.getIcon().isOf(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), "the tab icon should be the card deck");
		main.updateEntries(display);
		combat.updateEntries(display);
		List<Item> shown = main.getDisplayStacks().stream().map(ItemStack::getItem).toList();
		List<String> names = shown.stream().map(item -> Registries.ITEM.getId(item).getPath()).toList();
		context.assertTrue(names.size() > 6 && names.subList(0, 6).equals(List.of("magdrive_cube", "cardistry_deck", "trick_chip", "trick_yoyo", "flipping_balisong", "trick_pen")), "wrong order: " + names);
		context.assertTrue(shown.stream().skip(6).allMatch(item -> Registries.ITEM.getId(item).getNamespace().equals("trick_casino")), "only casino things should follow the six weapons: " + names);
		context.assertTrue(combat.getDisplayStacks().stream().noneMatch(stack -> shown.contains(stack.getItem())), "nothing should be left in the combat tab");
		context.assertTrue(Registries.ITEM_GROUP.stream().filter(group -> Registries.ITEM_GROUP.getId(group).getNamespace().matches("magdrive_twist|cardistry_deck|trick_.*|flipping_balisong")).count() == 1, "there should be only one tab");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penitem", tickLimit = 40)
	public void itemAndWeights(TestContext context) {
		ServerPlayerEntity player = player(context);
		ItemStack stack = player.getMainHandStack();
		check(context, player, !stack.isDamageable() && stack.getItem().isFireproof() && stack.getMaxCount() == 1 && stack.getRarity() == Rarity.EPIC && TrickPenMod.MOD_ID.equals("trick_pen"), "the pen should be unbreakable, fireproof and epic");
		stack.getNbt().putInt("modWeight", 99);
		stack.getNbt().putFloat("rpm", Float.NaN);
		check(context, player, data(player).modWeight == PenConfig.HEAVY && data(player).rpm == PenConfig.RPM_IDLE, "nbt should be clamped");
		PenSpinCombatHandler.nextMod(player);
		context.waitAndRun(PenConfig.SWAP_AT + 2, () -> {
			check(context, player, data(player).modWeight == PenConfig.LIGHT, "the weight should cycle, got " + data(player).modWeight);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penflurry", tickLimit = 130)
	public void hittingSpinsItFasterAndHarder(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 5.0), behind = mob(context, EntityType.HUSK, 4, 0.2);
		float[] early = new float[1], late = new float[1];
		for (int t = 1; t <= 90; t++) {
			context.waitAndRun(t, () -> {
				PenSpinCombatHandler.flurry(player);
				target.setVelocity(Vec3d.ZERO);
			});
		}
		context.waitAndRun(16, () -> {
			early[0] = lost(target);
			check(context, player, early[0] > 4 && Magnetics.isLocked(target) && lost(behind) == 0, "the flurry should land in front: " + early[0]);
		});
		context.waitAndRun(74, () -> late[0] = lost(target));
		context.waitAndRun(90, () -> {
			float tail = lost(target) - late[0];
			check(context, player, PenSpinCombatHandler.spin(player) > 0.7f && data(player).comboChain > 12, "it should spin up: " + PenSpinCombatHandler.spin(player) + " chain " + data(player).comboChain);
			check(context, player, tail > early[0] * 1.6f || !target.isAlive() || lost(target) > 95, "a fast pen should hurt much more: " + early[0] + " vs " + tail);
			check(context, player, PenConfig.interval(data(player).rpm) < PenConfig.interval(PenConfig.RPM_IDLE), "a fast pen should strike more often");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penwhiff", tickLimit = 80)
	public void missingKeepsTheLoopGoing(TestContext context) {
		ServerPlayerEntity player = player(context);
		for (int t = 1; t <= 50; t++) {
			context.waitAndRun(t, () -> PenSpinCombatHandler.flurry(player));
		}
		context.waitAndRun(52, () -> {
			check(context, player, PenSpinCombatHandler.spin(player) > 0.25f, "swinging at nothing should still spin it up: " + PenSpinCombatHandler.spin(player));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penwhip", tickLimit = 100)
	public void aFastCatchThrowsInk(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity near = mob(context, EntityType.RAVAGER, 4, 4.6), line = mob(context, EntityType.HUSK, 4, 7.4), side = mob(context, EntityType.HUSK, 1.0, 5.6);
		PenSpinCombatHandler.whip(player);
		float[] before = new float[1];
		context.waitAndRun(PenConfig.WHIP_FIRE + 8, () -> {
			check(context, player, lost(near) == 0 && lost(line) == 0, "a slow pen should not throw ink");
			check(context, player, PenSpinCombatHandler.spin(player) > 0.1f, "but catching it should spin it up");
		});
		context.waitAndRun(30, () -> {
			// 펜을 바꿔 들었다 다시 들면 NBT 의 회전수를 그대로 이어받는다
			player.getInventory().selectedSlot = CHIP;
		});
		context.waitAndRun(33, () -> {
			rpm(player, 800f);
			player.getInventory().selectedSlot = PEN;
			PenSpinCombatHandler.whip(player);
			before[0] = PenSpinCombatHandler.spin(player);
		});
		context.waitAndRun(33 + PenConfig.WHIP_FIRE + 8, () -> {
			check(context, player, lost(near) > 10 && (lost(line) > 10 || !line.isAlive()), "the ink should pierce the line: " + lost(near) + " " + lost(line));
			check(context, player, lost(side) == 0, "the ink should be narrow");
			check(context, player, PenSpinCombatHandler.spin(player) < before[0] - 0.3f, "the ink should cost speed: " + before[0] + " -> " + PenSpinCombatHandler.spin(player));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "pendash", tickLimit = 170)
	public void blinkCutsAndDodges(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.changeGameMode(GameMode.SURVIVAL);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 3.8);
		context.waitAndRun(SETTLED, () -> {
			float health = player.getHealth();
			PenSpinCombatHandler.dash(player);
			check(context, player, player.getVelocity().z > 0.8 && player.velocityModified, "the blink should push forward: " + player.getVelocity());
			check(context, player, !player.damage(player.getDamageSources().mobAttack(target), 6f) && player.getHealth() == health, "the blink should dodge");
		});
		context.waitAndRun(SETTLED + 6, () -> check(context, player, lost(target) > 2, "the blink should cut what it passes: " + lost(target)));
		// 베인 적의 경직이 풀린 뒤
		context.waitAndRun(SETTLED + 50, () -> {
			player.timeUntilRegen = 0;
			float health = player.getHealth();
			player.damage(player.getDamageSources().mobAttack(target), 4f);
			check(context, player, player.getHealth() < health, "the dodge should end");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penchip", tickLimit = 100)
	public void touchedChipsSpinThenRefract(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity a = mob(context, EntityType.RAVAGER, 1.8, 6.6), b = mob(context, EntityType.RAVAGER, 6.2, 6.6);
		ChipCombat.toss(player, player.getInventory().getStack(CHIP));
		context.waitAndRun(5, () -> {
			for (TrickChipEntity chip : ChipCombat.airborne(player)) {
				player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos());
			}
			PenSpinCombatHandler.flurry(player);
		});
		context.waitAndRun(5 + PenConfig.HIT + 2, () -> check(context, player, ChipCombat.airborne(player).stream().anyMatch(TrickChipEntity::spinning), "the chip should be spinning in place"));
		context.waitAndRun(48, () -> {
			check(context, player, ChipCombat.airborne(player).isEmpty(), "the chip should have burst");
			check(context, player, lost(a) > 15 && lost(b) > 15 && lost(a) + lost(b) > 55, "the refracted shards should hit again and again: " + lost(a) + " " + lost(b));
			finish(context, player);
		});
	}

	private static long echoes(TestContext context, ServerPlayerEntity player) {
		return context.getWorld().getEntitiesByClass(PlayingCardEntity.class, new Box(player.getBlockPos()).expand(24), PlayingCardEntity::echo).size();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "pencard", tickLimit = 160)
	public void springsLeaveEchoes(TestContext context) {
		ServerPlayerEntity player = player(context);
		mob(context, EntityType.RAVAGER, 4, 7.4);
		// 쏟다가 펜으로 바꾸면 남은 카드가 잔상으로 나간다
		player.getInventory().selectedSlot = DECK;
		context.waitAndRun(2, () -> FlourishHandler.spring(player, true));
		context.waitAndRun(16, () -> {
			check(context, player, echoes(context, player) == 0, "a plain spring should not echo");
			player.getInventory().selectedSlot = PEN;
		});
		context.waitAndRun(24, () -> check(context, player, echoes(context, player) > 0, "swapping to the pen should leave an echo barrage"));
		// 펜을 치고 곧바로 쏟으면 카드가 두 겹이 된다
		context.waitAndRun(80, () -> {
			check(context, player, echoes(context, player) == 0, "the barrage should end");
			PenSpinCombatHandler.flurry(player);
		});
		context.waitAndRun(82, () -> player.getInventory().selectedSlot = DECK);
		context.waitAndRun(85, () -> FlourishHandler.spring(player, true));
		context.waitAndRun(94, () -> {
			check(context, player, echoes(context, player) > 0, "a spring right after the pen should echo");
			FlourishHandler.spring(player, false);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "pentwin", tickLimit = 80)
	public void penAndBalisongShareTheirSpeed(TestContext context) {
		ServerPlayerEntity player = player(context);
		mob(context, EntityType.RAVAGER, 4, 5.0);
		PenSpinCombatHandler.flurry(player);
		context.waitAndRun(5, () -> player.getInventory().selectedSlot = KNIFE);
		context.waitAndRun(8, () -> {
			check(context, player, !MomentumCore.twin(player), "the twin spin should need both weapons");
			BalisongCombatHandler.slash(player);
			check(context, player, MomentumCore.twin(player), "the twin spin should start");
			check(context, player, BalisongData.read(player.getMainHandStack()).combo == 2, "the pen should hand its step over");
		});
		// 평소에는 7틱 뒤에나 되는 다음 베기가 5틱이면 된다 (2틱까지는 일찍 눌러도 받아 준다)
		context.waitAndRun(12, () -> BalisongCombatHandler.slash(player));
		context.waitAndRun(13, () -> check(context, player, BalisongData.read(player.getMainHandStack()).combo == 0, "the balisong should inherit the haste"));
		// 늘어난 버퍼: 바꿔 들고 20틱이 지나도 콤보가 이어진다
		context.waitAndRun(14, () -> player.getInventory().selectedSlot = PEN);
		context.waitAndRun(34, () -> {
			check(context, player, MomentumCore.carriedStep(player, com.magdrive_twist.momentum.Weapon.PEN) >= 0, "the buffer should be longer than usual");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penstorm", tickLimit = 90)
	public void stormInksEverythingAround(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity front = mob(context, EntityType.RAVAGER, 4, 5.4), side = mob(context, EntityType.RAVAGER, 7.2, 2.4);
		PenSpinCombatHandler.storm(player);
		context.waitAndRun(10, () -> {
			check(context, player, lost(front) == 0, "the storm needs full momentum");
			MomentumCore.gain(player, 100);
			PenSpinCombatHandler.storm(player);
			check(context, player, MomentumCore.momentum(player) == 0, "momentum should be spent");
		});
		context.waitAndRun(10 + PenConfig.STORM_END + 3, () -> {
			check(context, player, lost(front) > 45 && lost(side) > 25, "the storm should be heavy: " + lost(front) + " " + lost(side));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "penfood", tickLimit = 40)
	public void hungryPlayersEat(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		player.getHungerManager().setFoodLevel(10);
		ItemStack pen = player.getMainHandStack();
		check(context, player, pen.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat");
		player.getHungerManager().setFoodLevel(20);
		check(context, player, pen.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.CONSUME, "a full player should spin");
		finish(context, player);
	}
}
