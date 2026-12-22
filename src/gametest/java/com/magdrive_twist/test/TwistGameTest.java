package com.magdrive_twist.test;

import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.combat.TwistCombat;
import com.magdrive_twist.cube.CfopTimeline;
import com.magdrive_twist.cube.CubeState;
import com.magdrive_twist.cube.SolveScript;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.TuningStats;
import com.magdrive_twist.registry.ModItems;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.CreeperEntity;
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

/** 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class TwistGameTest implements FabricGameTest {
	private static ServerPlayerEntity player(TestContext context, Consumer<CubeData> setup) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 2));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		ItemStack stack = new ItemStack(ModItems.MAGDRIVE_CUBE);
		CubeData d = new CubeData();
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

	private static boolean hurt(MobEntity mob) {
		return mob.getHealth() < mob.getMaxHealth();
	}

	private static CubeData data(ServerPlayerEntity player) {
		return CubeData.read(player.getMainHandStack());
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

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "solver")
	public void theSolveIsGenuineCfop(TestContext context) {
		int[] end = SolveScript.STAGE_END;
		CubeState scrambled = SolveScript.state(0);
		context.assertTrue(!scrambled.crossSolved() && !scrambled.solved(), "a full charge should be a scrambled cube");
		CubeState cube = scrambled.copy();
		for (int i = 0; i < SolveScript.LENGTH; i++) {
			cube.apply(SolveScript.MOVES.get(i));
			if (i + 1 == end[1]) {
				context.assertTrue(cube.crossSolved() && !cube.firstTwoLayersSolved(), "cross should be solved after stage 1");
			} else if (i + 1 == end[2]) {
				context.assertTrue(cube.firstTwoLayersSolved() && !cube.lastLayerOriented(), "two layers should be solved after stage 2");
			} else if (i + 1 == end[3]) {
				context.assertTrue(cube.lastLayerOriented() && !cube.solved(), "last layer should be oriented after stage 3");
			}
		}
		context.assertTrue(cube.solved(), "cube should be solved after stage 4");
		context.assertTrue(SolveScript.progressForCharge(0) == SolveScript.LENGTH && SolveScript.progressForCharge(100) == 0, "charge should map to scramble");
		context.assertTrue(CfopTimeline.solveProgress(CfopTimeline.TOTAL) == SolveScript.LENGTH, "timeline should end solved");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "stats")
	public void gearsTradeOff(TestContext context) {
		TuningStats loose = TuningStats.of(1, 1, 0, false, 0), tight = TuningStats.of(12, 1, 0, false, 0), wide = TuningStats.of(1, 6, 2, false, 0), silk = TuningStats.of(12, 1, 0, false, 1);
		context.assertTrue(tight.damage() > loose.damage() && tight.pierce() > loose.pierce() && tight.hitstop() > loose.hitstop() && tight.attacksPerSecond() < loose.attacksPerSecond(), "tension should trade speed for power");
		context.assertTrue(wide.halfArc() > loose.halfArc() && wide.range() > loose.range() && wide.cornerCut() > 0 && wide.precision() < loose.precision(), "travel should trade precision for coverage");
		context.assertTrue(silk.attacksPerSecond() < tight.attacksPerSecond(), "dry should be faster than silk");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "tune")
	public void tuningIsClampedAndStored(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.cfopCharge = 40);
		CubeData wanted = new CubeData();
		wanted.tensionGear = 99;
		wanted.travelGear = -3;
		wanted.cornerRod = 2;
		wanted.edgeRepulsion = true;
		wanted.lubeMode = 1;
		TwistCombat.tune(player, wanted);
		CubeData d = data(player);
		check(context, player, d.tensionGear == 12 && d.travelGear == 1 && d.cornerRod == 2 && d.edgeRepulsion && d.lubeMode == 1, "tuning should be clamped into range");
		check(context, player, d.cfopCharge == 40, "tuning must not touch the charge");
		ItemStack stack = player.getMainHandStack();
		check(context, player, !stack.isDamageable() && stack.getItem().isFireproof() && stack.getMaxCount() == 1, "cube should be unbreakable and fireproof");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "arc", tickLimit = 60)
	public void travelWidensTheArc(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.travelGear = 1);
		MobEntity front = husk(context, 4, 4.4), side = husk(context, 6.4, 2.4), far = husk(context, 4, 7.7);
		TwistCombat.twist(player);
		context.waitAndRun(5, () -> {
			check(context, player, hurt(front), "front target should be hurt");
			check(context, player, !hurt(side) && !hurt(far), "narrow travel should miss the side and far targets");
			check(context, player, data(player).twistCombo == 1 && data(player).cfopCharge == TwistConfig.CHARGE_PER_HIT, "combo and charge should advance, charge " + data(player).cfopCharge);
			CubeData wide = data(player);
			wide.travelGear = 6;
			TwistCombat.tune(player, wide);
		});
		context.waitAndRun(16, () -> TwistCombat.twist(player));
		context.waitAndRun(21, () -> {
			check(context, player, hurt(side), "wide travel should reach the side target");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "silk", tickLimit = 60)
	public void silkSlowsAndChains(TestContext context) {
		ServerPlayerEntity player = player(context, d -> {
			d.travelGear = 1;
			d.lubeMode = TwistConfig.LUBE_SILK;
		});
		MobEntity front = husk(context, 4, 4.4), behind = husk(context, 5.5, 7.2);
		TwistCombat.twist(player);
		context.waitAndRun(5, () -> {
			check(context, player, hurt(front) && front.hasStatusEffect(StatusEffects.SLOWNESS), "silk should slow the target");
			check(context, player, hurt(behind), "silk should chain to a target out of reach");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "edge", tickLimit = 60)
	public void edgeRepulsionScatters(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.edgeRepulsion = true);
		MobEntity a = husk(context, 4, 4.2), b = husk(context, 5.6, 4.6);
		b.setAiDisabled(false);
		double before = a.distanceTo(b);
		TwistCombat.twist(player);
		context.waitAndRun(9, () -> {
			check(context, player, hurt(a) && hurt(b), "both should be hurt");
			check(context, player, a.distanceTo(b) > before + 0.4, "repulsion should scatter them: " + before + " -> " + a.distanceTo(b));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "lock", tickLimit = 120)
	public void pulledMobsCannotStrikeBack(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.cornerRod = 0);
		MobEntity hit = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 4.6)), pulled = context.spawnMob(EntityType.HUSK, new Vec3d(4.6, 1, 7));
		CreeperEntity creeper = context.spawnMob(EntityType.CREEPER, new Vec3d(3.2, 1, 4.4));
		MobEntity victim = context.spawnMob(EntityType.PIG, new Vec3d(1, 1, 1));
		victim.setAiDisabled(true);
		TwistCombat.twist(player);
		context.waitAndRun(4, () -> {
			check(context, player, Magnetics.isLocked(hit) && Magnetics.isLocked(pulled) && Magnetics.isLocked(creeper), "hit and pulled mobs should be locked");
			check(context, player, creeper.getFuseSpeed() < 0, "a locked creeper should not be ignited");
			check(context, player, !victim.damage(context.getWorld().getDamageSources().mobAttack(hit), 2f), "a locked mob should not deal damage");
		});
		int hold = TuningStats.of(5, 3, 0, false, 0).lockTicks();
		context.waitAndRun(hold + 8, () -> {
			check(context, player, !Magnetics.isLocked(hit) && !Magnetics.isLocked(pulled), "the lock should wear off");
			check(context, player, victim.damage(context.getWorld().getDamageSources().mobAttack(hit), 2f), "a released mob should deal damage again");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "bystander", tickLimit = 60)
	public void bystandersAreSpared(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.travelGear = 6);
		MobEntity foe = husk(context, 4, 4.4);
		MobEntity pig = context.spawnMob(EntityType.PIG, new Vec3d(5.6, 1, 4));
		pig.setAiDisabled(true);
		TwistCombat.twist(player);
		context.waitAndRun(5, () -> {
			check(context, player, hurt(foe) && !hurt(pig), "a sweep should spare livestock that is not aimed at");
			foe.discard();
			pig.refreshPositionAndAngles(foe.getX(), pig.getY(), foe.getZ(), 0, 0);
			player.setPitch(28);
		});
		context.waitAndRun(16, () -> TwistCombat.twist(player));
		context.waitAndRun(21, () -> {
			check(context, player, hurt(pig), "livestock that is aimed at should be hit");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "offhand")
	public void offHandFoodTakesTheRightClick(TestContext context) {
		ServerPlayerEntity player = player(context, d -> {
		});
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		ItemStack cube = player.getMainHandStack();
		player.getHungerManager().setFoodLevel(10);
		check(context, player, cube.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat the off-hand food");
		player.getHungerManager().setFoodLevel(20);
		check(context, player, cube.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.CONSUME && player.isUsingItem(), "a full player should inspect the cube");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cfop", tickLimit = 80)
	public void cfopRunsAllStages(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.cfopCharge = 100);
		MobEntity a = context.spawnMob(EntityType.RAVAGER, new Vec3d(4, 1, 5.5));
		a.setAiDisabled(true);
		MobEntity b = husk(context, 6, 4), c = husk(context, 2, 4);
		TwistCombat.startCfop(player);
		check(context, player, data(player).cfopStage == 1, "stage should start at 1");
		int[] seen = new int[5];
		for (int t = 1; t < CfopTimeline.TOTAL; t++) {
			context.waitAndRun(t, () -> seen[data(player).cfopStage]++);
		}
		context.waitAndRun(CfopTimeline.TOTAL + 3, () -> {
			CubeData d = data(player);
			check(context, player, seen[1] > 0 && seen[2] > 0 && seen[3] > 0 && seen[4] > 0, "all four stages should be stored on the stack");
			check(context, player, d.cfopStage == 0 && d.cfopCharge == 0 && d.cfopTicks == 0, "the ultimate should end and spend the charge");
			check(context, player, !b.isAlive() && !c.isAlive(), "small targets should be finished");
			check(context, player, a.getMaxHealth() - a.getHealth() > 20, "a big target should take all stages, lost " + (a.getMaxHealth() - a.getHealth()));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cfopdeny")
	public void cfopNeedsFullCharge(TestContext context) {
		ServerPlayerEntity player = player(context, d -> d.cfopCharge = 99);
		TwistCombat.startCfop(player);
		check(context, player, data(player).cfopStage == 0 && data(player).cfopCharge == 99, "99% should not start the ultimate");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "recipe")
	public void fallbackRecipeWithoutCreate(TestContext context) {
		var recipes = context.getWorld().getServer().getRecipeManager();
		if (FabricLoader.getInstance().isModLoaded("create")) {
			var mechanical = recipes.get(MagDriveTwistMod.id("magdrive_cube_mechanical"));
			context.assertTrue(mechanical.isPresent() && recipes.get(MagDriveTwistMod.id("magdrive_cube_fallback")).isEmpty(), "with create only the mechanical recipe should load");
			context.assertTrue(mechanical.get().getOutput(context.getWorld().getRegistryManager()).isOf(ModItems.MAGDRIVE_CUBE), "mechanical recipe should make the cube");
			context.assertTrue(mechanical.get().getIngredients().stream().noneMatch(i -> i.isEmpty() || i.getMatchingStacks().length == 0), "every ingredient should exist");
			MagDriveTwistMod.LOGGER.info("[test] create mechanical recipe ok");
			context.complete();
			return;
		}
		context.assertTrue(recipes.get(MagDriveTwistMod.id("magdrive_cube_mechanical")).isEmpty(), "create recipe should be skipped without create");
		var recipe = recipes.get(MagDriveTwistMod.id("magdrive_cube_fallback"));
		context.assertTrue(recipe.isPresent(), "fallback recipe missing");
		context.assertTrue(recipe.get().getIngredients().get(1).test(new ItemStack(Items.IRON_INGOT)), "c:ingots/iron should contain iron ingots");
		context.assertTrue(recipe.get().getOutput(context.getWorld().getRegistryManager()).isOf(ModItems.MAGDRIVE_CUBE), "recipe should make the cube");
		context.complete();
	}
}
