package com.cardistry_deck.test;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.registry.ModItems;
import com.magdrive_twist.combat.Magnetics;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 카드 덱의 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class DeckGameTest implements FabricGameTest {
	private static ServerPlayerEntity player(TestContext context, Consumer<DeckData> setup) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 1.2));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		ItemStack stack = new ItemStack(ModItems.CARDISTRY_DECK);
		DeckData d = new DeckData();
		setup.accept(d);
		d.write(stack);
		player.setStackInHand(Hand.MAIN_HAND, stack);
		return player;
	}

	private static MobEntity husk(TestContext context, double x, double z) {
		MobEntity mob = context.spawnMob(EntityType.HUSK, new Vec3d(x, 1, z));
		mob.setAiDisabled(true);
		return mob;
	}

	/** 무거워서 밀리지 않고 체력이 많은 표적. */
	private static MobEntity dummy(TestContext context, double x, double z) {
		MobEntity ravager = context.spawnMob(EntityType.RAVAGER, new Vec3d(x, 1, z));
		ravager.setAiDisabled(true);
		return ravager;
	}

	private static float lost(MobEntity mob) {
		return mob.getMaxHealth() - mob.getHealth();
	}

	private static DeckData data(ServerPlayerEntity player) {
		return DeckData.read(player.getMainHandStack());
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

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckdata")
	public void settingsAreClampedAndStored(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.flourishCharge = 40);
		DeckData wanted = new DeckData();
		wanted.backDesign = 77;
		wanted.springTension = -4;
		FlourishHandler.customize(player, wanted);
		DeckData d = data(player);
		check(context, player, d.backDesign == DeckConfig.SKINS - 1 && d.springTension == 1 && d.flourishCharge == 40, "settings should be clamped and keep the charge");
		ItemStack stack = player.getMainHandStack();
		check(context, player, !stack.isDamageable() && stack.getItem().isFireproof() && stack.getMaxCount() == 1, "deck should be unbreakable and fireproof");
		var recipe = context.getWorld().getServer().getRecipeManager().get(CardistryDeckMod.id("cardistry_deck"));
		check(context, player, recipe.isPresent() && recipe.get().getOutput(context.getWorld().getRegistryManager()).isOf(ModItems.CARDISTRY_DECK), "recipe should make the deck");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckcombo", tickLimit = 80)
	public void comboHitsManyAndLocksThem(TestContext context) {
		ServerPlayerEntity player = player(context, d -> {
		});
		MobEntity a = dummy(context, 4, 3.6), b = husk(context, 6.4, 2.6), c = husk(context, 1.4, 2.8);
		FlourishHandler.attack(player);
		context.waitAndRun(4, () -> {
			check(context, player, lost(a) > 0 && lost(b) > 0 && lost(c) > 0, "the fan should cut everything in front: " + lost(a) + " " + lost(b) + " " + lost(c));
			check(context, player, Magnetics.isLocked(b) && data(player).comboStep == 1 && data(player).flourishCharge > 0, "targets should be locked and the combo should advance");
		});
		float[] first = new float[1];
		context.waitAndRun(10, () -> FlourishHandler.attack(player));
		context.waitAndRun(14, () -> first[0] = lost(a));
		context.waitAndRun(18, () -> check(context, player, lost(a) > first[0], "the packet cross should hit twice: " + first[0] + " " + lost(a)));
		context.waitAndRun(22, () -> FlourishHandler.attack(player));
		context.waitAndRun(29, () -> {
			check(context, player, data(player).comboStep == 0, "the combo should come back around");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckspring", tickLimit = 120)
	public void springFiresAndReleases(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.springTension = 1);
		MobEntity target = dummy(context, 4, 6.4);
		FlourishHandler.spring(player, true);
		boolean[] flying = new boolean[1];
		Box area = player.getBoundingBox().expand(12);
		for (int t = 4; t < 22; t++) {
			context.waitAndRun(t, () -> flying[0] |= !context.getWorld().getEntitiesByClass(PlayingCardEntity.class, area, e -> true).isEmpty());
		}
		float[] before = new float[1];
		context.waitAndRun(24, () -> {
			check(context, player, flying[0], "cards should be in the air");
			check(context, player, data(player).isSpringing && data(player).springTicks > 15, "spring ticks should be stored, " + data(player).springTicks);
			check(context, player, lost(target) > 5, "cards should hit the target, lost " + lost(target));
			before[0] = lost(target);
			FlourishHandler.spring(player, false);
			check(context, player, !data(player).isSpringing && data(player).springTicks == 0, "release should stop the spring");
		});
		context.waitAndRun(24 + DeckConfig.SNAKE_TICKS + 4, () -> {
			check(context, player, lost(target) > before[0] + 6, "the anaconda should bite: " + before[0] + " -> " + lost(target));
			check(context, player, !player.isUsingItem(), "the spring should not slow the player down");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "decktrap", tickLimit = 200)
	public void landedCardsBecomeTraps(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.springTension = 1);
		player.setPitch(60);
		FlourishHandler.spring(player, true);
		Box area = player.getBoundingBox().expand(12);
		boolean[] seen = new boolean[1];
		for (int t = 4; t < 40; t++) {
			context.waitAndRun(t, () -> seen[0] |= !context.getWorld().getEntitiesByClass(CardTrapEntity.class, area, e -> true).isEmpty());
		}
		context.waitAndRun(40, () -> {
			check(context, player, seen[0], "some cards should stick in the ground");
			player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
		});
		context.waitAndRun(62, () -> check(context, player, context.getWorld().getEntitiesByClass(CardTrapEntity.class, area, e -> e.active()).isEmpty() && context.getWorld().getEntitiesByClass(PlayingCardEntity.class, area, e -> true).isEmpty(), "flying cards should be gone and traps should have stopped cutting"));
		context.waitAndRun(44 + DeckConfig.TRAP_LINGER, () -> {
			check(context, player, context.getWorld().getEntitiesByClass(CardTrapEntity.class, area, e -> true).isEmpty(), "the cards on the floor should be cleaned up");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckcut", tickLimit = 60)
	public void cutCancelStopsFireAndPushes(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.backDesign = 2);
		MobEntity near = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 3));
		FlourishHandler.spring(player, true);
		double[] at = new double[1];
		context.waitAndRun(8, () -> {
			at[0] = near.getZ();
			FlourishHandler.attack(player);
			check(context, player, !data(player).isSpringing, "the cut should stop the spring");
			check(context, player, near.hasStatusEffect(StatusEffects.SLOWNESS) && near.getHealth() < near.getMaxHealth(), "black tiger should slow the target");
		});
		context.waitAndRun(18, () -> {
			check(context, player, !near.isAlive() || near.getZ() > at[0] + 0.8, "the curtain should push enemies away: " + at[0] + " -> " + near.getZ());
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckfood")
	public void hungryPlayersEatFromTheOffHand(TestContext context) {
		ServerPlayerEntity player = player(context, d -> {
		});
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		ItemStack deck = player.getMainHandStack();
		player.getHungerManager().setFoodLevel(10);
		check(context, player, deck.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat");
		player.getHungerManager().setFoodLevel(18);
		check(context, player, deck.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.CONSUME, "bread should not be wasted at 18 food");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "decksybil", tickLimit = 90)
	public void sybilGathersAndBursts(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.flourishCharge = 100);
		MobEntity big = dummy(context, 4, 5.4), side = context.spawnMob(EntityType.HUSK, new Vec3d(7.3, 1, 5));
		Vec3d center = player.getPos().add(0, 0, DeckConfig.SYBIL_DISTANCE);
		double before = side.getPos().distanceTo(center);
		FlourishHandler.startSybil(player);
		context.waitAndRun(DeckConfig.SYBIL_FIRST - 2, () -> {
			check(context, player, data(player).flourishCharge == 0, "the charge should be spent");
			check(context, player, side.getPos().distanceTo(center) < before - 0.8, "enemies should be drawn in: " + before + " -> " + side.getPos().distanceTo(center));
			check(context, player, lost(big) == 0, "nothing should burst before the first packet");
		});
		float[] steps = new float[1];
		context.waitAndRun(DeckConfig.SYBIL_FIRST + 5, () -> steps[0] = lost(big));
		context.waitAndRun(DeckConfig.SYBIL_TOTAL + 3, () -> {
			check(context, player, steps[0] > 0 && lost(big) > steps[0] + 15, "packets should burst one after another: " + steps[0] + " -> " + lost(big));
			check(context, player, !side.isAlive(), "a small target should be finished");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "deckready", tickLimit = 40)
	public void readyIsAnnouncedOnce(TestContext context) {
		ServerPlayerEntity player = player(context, d -> {
			d.flourishCharge = 97;
			d.backDesign = DeckConfig.GOLD;
		});
		husk(context, 4, 3.4);
		FlourishHandler.startSybil(player);
		check(context, player, data(player).flourishCharge == 97, "97% should not start the ultimate");
		FlourishHandler.attack(player);
		context.waitAndRun(5, () -> {
			check(context, player, data(player).flourishCharge == 100 && data(player).readyNotified, "a full charge should be announced");
			finish(context, player);
		});
	}
}
