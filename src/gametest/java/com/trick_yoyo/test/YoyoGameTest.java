package com.trick_yoyo.test;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.entity.TrickYoyoEntity;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.registry.ModItems;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 요요의 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class YoyoGameTest implements FabricGameTest {
	private static final int YOYO = 0, DECK = 1, CHIP = 2;

	private static ServerPlayerEntity player(TestContext context, int bearing) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 1.2));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		ItemStack yoyo = new ItemStack(ModItems.TRICK_YOYO), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK);
		YoyoData d = new YoyoData();
		d.bearing = bearing;
		d.write(yoyo);
		DeckData c = new DeckData();
		c.springTension = 1;
		c.write(deck);
		player.getInventory().setStack(YOYO, yoyo);
		player.getInventory().setStack(DECK, deck);
		player.getInventory().setStack(CHIP, new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP));
		player.getInventory().selectedSlot = YOYO;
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

	private static List<TrickYoyoEntity> yoyos(TestContext context, ServerPlayerEntity player) {
		return context.getWorld().getEntitiesByClass(TrickYoyoEntity.class, player.getBoundingBox().expand(20), e -> e.ownerId() == player.getId());
	}

	private static YoyoData data(ServerPlayerEntity player) {
		return YoyoData.read(player.getInventory().getStack(YOYO));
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

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyorecipe")
	public void everyWeaponHasOneRecipe(TestContext context) {
		String kind = FabricLoader.getInstance().isModLoaded("create") ? "_mechanical" : "_fallback", other = kind.equals("_mechanical") ? "_fallback" : "_mechanical";
		String[][] all = {{"cardistry_deck", "cardistry_deck"}, {"trick_chip", "trick_chip"}, {"trick_yoyo", "trick_yoyo"}, {"flipping_balisong", "flipping_balisong"}, {"trick_pen", "trick_pen"}, {"magdrive_twist", "magdrive_cube"}};
		var recipes = context.getWorld().getServer().getRecipeManager();
		for (String[] w : all) {
			var recipe = recipes.get(new Identifier(w[0], w[1] + kind));
			context.assertTrue(recipe.isPresent() && net.minecraft.registry.Registries.ITEM.getId(recipe.get().getOutput(context.getWorld().getRegistryManager()).getItem()).equals(new Identifier(w[0], w[1])), "recipe missing: " + w[1] + kind);
			context.assertTrue(recipe.get().getIngredients().stream().allMatch(i -> i.isEmpty() || i.getMatchingStacks().length > 0 && !i.getMatchingStacks()[0].isOf(Items.BARRIER)), "recipe has an unknown ingredient: " + w[1]);
			context.assertTrue(recipes.get(new Identifier(w[0], w[1] + other)).isEmpty(), "only one recipe should load: " + w[1] + other);
		}
		ItemStack stack = new ItemStack(ModItems.TRICK_YOYO);
		context.assertTrue(!stack.isDamageable() && stack.getItem().isFireproof() && stack.getMaxCount() == 1 && TrickYoyoMod.MOD_ID.equals("trick_yoyo"), "yoyo should be unbreakable and fireproof");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyocombo", tickLimit = 90)
	public void comboGoesOutAndComesBack(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		MobEntity far = mob(context, EntityType.RAVAGER, 4, 6), side = mob(context, EntityType.HUSK, 7.4, 2.6);
		YoyoCombat.attack(player);
		float[] at = new float[3];
		context.waitAndRun(6, () -> {
			check(context, player, yoyos(context, player).size() == 1 && data(player).entity != null, "the yoyo should be out");
			at[0] = lost(far);
			check(context, player, at[0] > 3 && lost(side) == 0 && Magnetics.isLocked(far), "the pass should reach ahead only: " + at[0] + " " + lost(side));
		});
		context.waitAndRun(13, () -> {
			at[1] = lost(far);
			check(context, player, at[1] > at[0] + 2, "it should hit again on the way back: " + at[0] + " -> " + at[1]);
			check(context, player, yoyos(context, player).isEmpty() && data(player).entity == null && data(player).rpm > 1000, "it should be back in the hand and still spinning, rpm " + data(player).rpm);
			YoyoCombat.attack(player);
		});
		context.waitAndRun(27, () -> {
			check(context, player, lost(side) > 3, "the side throw should sweep the flank, lost " + lost(side));
			at[2] = lost(far);
			YoyoCombat.attack(player);
		});
		context.waitAndRun(50, () -> {
			check(context, player, lost(far) > at[2] + 8, "the breakaway should slam: " + at[2] + " -> " + lost(far));
			check(context, player, data(player).combo == 0 && YoyoCombat.move(player) == YoyoCombat.NONE, "the combo should come around");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyosleep", tickLimit = 120)
	public void sleeperWalksTheDogAndBinds(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 5);
		player.setPitch(24);
		YoyoCombat.sleep(player, true);
		float[] before = new float[1];
		context.waitAndRun(30, () -> {
			check(context, player, data(player).sleeping && yoyos(context, player).size() == 1, "the yoyo should sleep at the end of the string");
			check(context, player, lost(target) > 8 && target.hasStatusEffect(StatusEffects.SLOWNESS), "walking the dog should grind and slow, lost " + lost(target));
			check(context, player, !player.isUsingItem(), "sleeping should not slow the player down");
			before[0] = lost(target);
			YoyoCombat.sleep(player, false);
		});
		context.waitAndRun(42, () -> {
			check(context, player, lost(target) > before[0] + 6, "the bind should burst: " + before[0] + " -> " + lost(target));
			check(context, player, !data(player).sleeping && yoyos(context, player).isEmpty(), "the bind should bring it home");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyoloop", tickLimit = 70)
	public void loopingGathersAndCharges(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.RESPONSIVE);
		MobEntity a = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 6.6)), b = context.spawnMob(EntityType.HUSK, new Vec3d(7.4, 1, 3.4));
		double da = a.distanceTo(player), db = b.distanceTo(player);
		YoyoCombat.loop(player);
		context.waitAndRun(34, () -> {
			check(context, player, (!a.isAlive() || a.distanceTo(player) < da - 1) && (!b.isAlive() || b.distanceTo(player) < db - 0.3), "looping should gather: " + da + " -> " + a.distanceTo(player) + ", " + db + " -> " + b.distanceTo(player));
			check(context, player, lost(a) > 6 && MomentumCore.momentum(player) > 12, "looping should hit and charge: " + lost(a) + " " + MomentumCore.momentum(player));
			check(context, player, YoyoCombat.move(player) == YoyoCombat.NONE, "looping should end");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyochip", tickLimit = 80)
	public void chipBecomesARelay(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		MobEntity a = mob(context, EntityType.RAVAGER, 1.6, 6.4), b = mob(context, EntityType.RAVAGER, 6.4, 6.4);
		player.setPitch(-10);
		// 요요가 지나갈 길 위에 칩을 띄운다
		com.trick_chip.combat.ChipCombat.toss(player, player.getInventory().getStack(CHIP));
		context.waitAndRun(9, () -> {
			for (TrickChipEntity chip : com.trick_chip.combat.ChipCombat.airborne(player)) {
				player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos());
			}
			YoyoCombat.attack(player);
		});
		boolean[] relay = new boolean[1];
		for (int t = 10; t < 24; t++) {
			context.waitAndRun(t, () -> relay[0] |= YoyoCombat.move(player) == YoyoCombat.RELAY);
		}
		context.waitAndRun(40, () -> {
			check(context, player, relay[0], "touching the chip should turn it into a relay");
			check(context, player, lost(a) > 14 && lost(b) > 14, "chip and yoyo should both reach them: " + lost(a) + " " + lost(b));
			check(context, player, YoyoCombat.move(player) == YoyoCombat.NONE, "the yoyo should come home");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyocard", tickLimit = 160)
	public void cardsMakeACurtain(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 6.8);
		YoyoCombat.sleep(player, true);
		context.waitAndRun(14, () -> player.getInventory().selectedSlot = DECK);
		float[] momentum = new float[1];
		context.waitAndRun(16, () -> {
			check(context, player, YoyoCombat.move(player) == YoyoCombat.SLEEP && yoyos(context, player).size() == 1, "the yoyo should keep spinning after a swap");
			momentum[0] = MomentumCore.momentum(player);
			player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, YoyoCombat.position(player));
			FlourishHandler.spring(player, true);
		});
		context.waitAndRun(34, () -> {
			FlourishHandler.spring(player, false);
			check(context, player, MomentumCore.momentum(player) >= momentum[0] + 14, "the cards should be caught by the sleeper: " + momentum[0] + " -> " + MomentumCore.momentum(player));
			check(context, player, lost(target) > 5, "the curtain should cut, lost " + lost(target));
		});
		context.waitAndRun(130, () -> {
			check(context, player, yoyos(context, player).isEmpty(), "the yoyo should come back by itself");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyotrap", tickLimit = 160)
	public void walkingOverCardsLoadsTheBind(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		player.getInventory().selectedSlot = DECK;
		player.setPitch(38);
		context.waitAndRun(2, () -> FlourishHandler.spring(player, true));
		context.waitAndRun(34, () -> player.getInventory().selectedSlot = YOYO);
		float[] before = new float[1];
		int[] cards = new int[1];
		context.waitAndRun(46, () -> {
			List<CardTrapEntity> traps = context.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(12), e -> true);
			cards[0] = traps.size();
			check(context, player, !traps.isEmpty(), "there should be cards on the floor");
			player.lookAt(net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor.EYES, traps.get(0).getPos());
			before[0] = MomentumCore.momentum(player);
			YoyoCombat.sleep(player, true);
		});
		context.waitAndRun(72, () -> {
			check(context, player, context.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(12), e -> true).size() < cards[0], "the yoyo should swallow cards");
			YoyoCombat.sleep(player, false);
		});
		context.waitAndRun(84, () -> {
			check(context, player, MomentumCore.momentum(player) >= before[0] + 13, "the bind should count as a crossover: " + before[0] + " -> " + MomentumCore.momentum(player));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyostar", tickLimit = 90)
	public void stringStarBindsEverything(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		MobEntity big = mob(context, EntityType.RAVAGER, 4, 5.6), small = context.spawnMob(EntityType.HUSK, new Vec3d(6.8, 1, 6.6));
		YoyoCombat.star(player);
		context.waitAndRun(3, () -> {
			check(context, player, YoyoCombat.move(player) == YoyoCombat.NONE, "the star needs full momentum");
			MomentumCore.gain(player, 100);
			YoyoCombat.star(player);
			check(context, player, MomentumCore.momentum(player) == 0, "momentum should be spent");
		});
		context.waitAndRun(3 + YoyoConfig.STAR_BIND + 3, () -> check(context, player, lost(big) > 34 && !small.isAlive(), "the star should be heavy: " + lost(big)));
		context.waitAndRun(3 + YoyoConfig.STAR_TOTAL + 3, () -> {
			check(context, player, yoyos(context, player).isEmpty() && YoyoCombat.move(player) == YoyoCombat.NONE, "the yoyo should be home");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "yoyofood", tickLimit = 40)
	public void hungryPlayersEatAndTuningSticks(TestContext context) {
		ServerPlayerEntity player = player(context, YoyoConfig.UNRESPONSIVE);
		YoyoCombat.tune(player, 0, 77);
		check(context, player, data(player).bearing == YoyoConfig.RESPONSIVE && data(player).finish == YoyoConfig.FINISHES - 1, "tuning should be clamped and stored");
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		player.getHungerManager().setFoodLevel(10);
		ItemStack yoyo = player.getMainHandStack();
		check(context, player, yoyo.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat");
		player.getHungerManager().setFoodLevel(20);
		check(context, player, yoyo.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.CONSUME, "a full player should throw");
		finish(context, player);
	}
}
