package com.flipping_balisong.test;

import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.item.DeckData;
import com.flipping_balisong.BalisongConfig;
import com.flipping_balisong.BalisongMod;
import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.item.BalisongData;
import com.flipping_balisong.registry.ModItems;
import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.item.YoyoData;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ArrowEntity;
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

/** 발리송의 서버 자동 테스트. 배포 jar 에는 들어가지 않는다. */
public class BalisongGameTest implements FabricGameTest {
	private static final int KNIFE = 0, DECK = 1, CHIP = 2, YOYO = 3;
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
		ItemStack knife = new ItemStack(ModItems.FLIPPING_BALISONG), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), yoyo = new ItemStack(com.trick_yoyo.registry.ModItems.TRICK_YOYO);
		new BalisongData().write(knife);
		DeckData c = new DeckData();
		c.springTension = 1;
		c.write(deck);
		new YoyoData().write(yoyo);
		player.getInventory().setStack(KNIFE, knife);
		player.getInventory().setStack(DECK, deck);
		player.getInventory().setStack(CHIP, new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP));
		player.getInventory().setStack(YOYO, yoyo);
		player.getInventory().selectedSlot = KNIFE;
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

	private static BalisongData data(ServerPlayerEntity player) {
		return BalisongData.read(player.getInventory().getStack(KNIFE));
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

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongitem")
	public void itemAndFinishes(TestContext context) {
		ServerPlayerEntity player = player(context);
		ItemStack stack = player.getMainHandStack();
		check(context, player, !stack.isDamageable() && stack.getItem().isFireproof() && stack.getMaxCount() == 1 && BalisongMod.MOD_ID.equals("flipping_balisong"), "the balisong should be unbreakable and fireproof");
		stack.getNbt().putInt("bladeFinish", 99);
		check(context, player, data(player).finish == BalisongConfig.FINISHES - 1, "finish should be clamped");
		BalisongCombatHandler.nextFinish(player);
		context.waitAndRun(BalisongConfig.SWAP_AT + 2, () -> {
			check(context, player, data(player).finish == 0, "the finish should cycle, got " + data(player).finish);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongcombo", tickLimit = 60)
	public void threeSlashesEndInAnIcepick(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 5.0), behind = mob(context, EntityType.HUSK, 4, 0.2);
		float[] at = new float[2];
		double[] z = {player.getZ()};
		BalisongCombatHandler.slash(player);
		check(context, player, data(player).combo == 1 && data(player).flipAngle == 360f, "nbt should follow the combo");
		context.waitAndRun(5, () -> {
			at[0] = lost(target);
			check(context, player, at[0] > 3 && Magnetics.isLocked(target) && lost(behind) == 0, "the first slash should land in front: " + at[0]);
		});
		context.waitAndRun(8, () -> BalisongCombatHandler.slash(player));
		context.waitAndRun(13, () -> {
			at[1] = lost(target);
			check(context, player, at[1] > at[0] + 3, "the second slash should land: " + at[1]);
		});
		context.waitAndRun(16, () -> BalisongCombatHandler.slash(player));
		context.waitAndRun(24, () -> {
			check(context, player, lost(target) - at[1] > (at[1] - at[0]) * 1.6f, "the icepick should be much heavier: " + at[1] + " -> " + lost(target));
			check(context, player, data(player).combo == 0, "the combo should wrap");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongparry", tickLimit = 170)
	public void parryCancelsMeleeAndPaysBack(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.changeGameMode(GameMode.SURVIVAL);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 4.6);
		context.waitAndRun(SETTLED, () -> {
			float health = player.getHealth();
			player.damage(player.getDamageSources().mobAttack(target), 4f);
			check(context, player, player.getHealth() < health, "an unguarded hit should hurt");
			player.setHealth(20f);
			player.timeUntilRegen = 0;
		});
		float[] before = new float[1];
		context.waitAndRun(SETTLED + 4, () -> {
			before[0] = MomentumCore.momentum(player);
			BalisongCombatHandler.guard(player);
			check(context, player, data(player).parry == BalisongConfig.PARRY_WINDOW, "the window should be written to nbt");
			check(context, player, !player.damage(player.getDamageSources().mobAttack(target), 9f) && player.getHealth() == 20f, "the parry should cancel the hit");
			check(context, player, MomentumCore.momentum(player) >= before[0] + BalisongConfig.PARRY_MOMENTUM - 0.5f && Magnetics.isLocked(target), "the parry should pay momentum and stagger");
			float paid = MomentumCore.momentum(player);
			player.damage(player.getDamageSources().mobAttack(target), 9f);
			check(context, player, player.getHealth() == 20f && MomentumCore.momentum(player) == paid, "the same window should pay only once");
		});
		context.waitAndRun(SETTLED + 6, () -> BalisongCombatHandler.slash(player));
		context.waitAndRun(SETTLED + 12, () -> check(context, player, lost(target) > BalisongConfig.DAMAGE[0] * 1.2f, "the riposte should hit harder: " + lost(target)));
		// 휘청이던 적이 다시 움직인 뒤
		context.waitAndRun(SETTLED + 62, () -> {
			player.setHealth(20f);
			player.timeUntilRegen = 0;
			player.damage(player.getDamageSources().mobAttack(target), 4f);
			check(context, player, player.getHealth() < 20f && data(player).parry == 0, "the window should close");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongarrow", tickLimit = 140)
	public void parryTurnsArrowsAround(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.changeGameMode(GameMode.SURVIVAL);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 7.2);
		context.waitAndRun(SETTLED, () -> {
			BalisongCombatHandler.guard(player);
			ArrowEntity arrow = new ArrowEntity(context.getWorld(), target);
			arrow.setPosition(player.getEyePos().add(0, 0, 3.2));
			arrow.setVelocity(0, 0, -1.1);
			context.getWorld().spawnEntity(arrow);
		});
		context.waitAndRun(SETTLED + 12, () -> {
			check(context, player, player.getHealth() == 20f, "the arrow should not hurt");
			check(context, player, MomentumCore.momentum(player) >= BalisongConfig.PARRY_MOMENTUM - 1f, "the arrow should count as a parry");
			check(context, player, lost(target) > 1, "the arrow should fly back into the shooter, lost " + lost(target));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongwhip", tickLimit = 60)
	public void whipReachesFarAndStaysNarrow(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity near = mob(context, EntityType.RAVAGER, 4, 4.4), far = mob(context, EntityType.IRON_GOLEM, 7.4, 6.8), line = mob(context, EntityType.HUSK, 4, 7.4), side = mob(context, EntityType.HUSK, 1.2, 5.6);
		BalisongCombatHandler.whip(player);
		context.waitAndRun(18, () -> {
			check(context, player, lost(near) > 5 && (lost(line) > 5 || !line.isAlive()), "the wave should pierce the whole line: " + lost(near) + " " + lost(line));
			check(context, player, lost(side) == 0 && lost(far) == 0, "the wave should be narrow and spare golems");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongchip", tickLimit = 80)
	public void cuttingAChipMultipliesIt(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity a = mob(context, EntityType.RAVAGER, 1.8, 6.6), b = mob(context, EntityType.RAVAGER, 6.2, 6.6);
		ChipCombat.toss(player, player.getInventory().getStack(CHIP));
		context.waitAndRun(6, () -> {
			for (TrickChipEntity chip : ChipCombat.airborne(player)) {
				player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos());
			}
			BalisongCombatHandler.slash(player);
		});
		context.waitAndRun(40, () -> {
			check(context, player, ChipCombat.airborne(player).isEmpty(), "the chip should be cut");
			check(context, player, lost(a) + lost(b) > 40 && lost(a) > 8 && lost(b) > 8, "the shards should bounce many times: " + lost(a) + " " + lost(b));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongcard", tickLimit = 160)
	public void cardsWrapTheBlade(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.getInventory().selectedSlot = DECK;
		player.setPitch(52);
		context.waitAndRun(2, () -> FlourishHandler.spring(player, true));
		context.waitAndRun(34, () -> player.getInventory().selectedSlot = KNIFE);
		MobEntity[] target = new MobEntity[1];
		float[] hit = new float[1];
		context.waitAndRun(48, () -> {
			player.setPitch(0);
			// 원래 사거리(3.4)로는 닿지 않는 자리
			target[0] = mob(context, EntityType.HUSK, 4, 1.6 + 4.6);
			BalisongCombatHandler.slash(player);
			check(context, player, BalisongCombatHandler.wrapped(player) > 0, "floor cards should wrap the blade");
		});
		context.waitAndRun(54, () -> {
			hit[0] = lost(target[0]);
			check(context, player, hit[0] > 2, "the wrapped blade should reach farther: " + hit[0]);
			check(context, player, BalisongCombatHandler.isBleeding(target[0]) && target[0].hasStatusEffect(StatusEffects.SLOWNESS), "it should bleed and slow");
		});
		context.waitAndRun(80, () -> {
			check(context, player, lost(target[0]) > hit[0] + 1.5f, "bleeding should keep hurting: " + hit[0] + " -> " + lost(target[0]));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongyoyo", tickLimit = 160)
	public void icepickFinishesWhatTheYoyoPulled(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity target = mob(context, EntityType.RAVAGER, 4, 5.2);
		player.getInventory().selectedSlot = YOYO;
		YoyoCombat.sleep(player, true);
		context.waitAndRun(22, () -> YoyoCombat.sleep(player, false));
		float[] at = new float[1];
		context.waitAndRun(34, () -> {
			check(context, player, YoyoCombat.pulled(player, target), "the bind should mark what it pulled");
			player.getInventory().selectedSlot = KNIFE;
		});
		// 요요가 넘겨준 단계에서 이어 두 번 베면 아이스픽이다
		context.waitAndRun(36, () -> BalisongCombatHandler.slash(player));
		context.waitAndRun(43, () -> {
			at[0] = lost(target);
			check(context, player, data(player).combo == 2, "the yoyo should hand its step over: " + data(player).combo);
			BalisongCombatHandler.slash(player);
		});
		context.waitAndRun(51, () -> {
			check(context, player, lost(target) - at[0] > BalisongConfig.DAMAGE[2] + BalisongConfig.SNAP_DAMAGE * 0.4f, "the snap should add damage: " + at[0] + " -> " + lost(target));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongstorm", tickLimit = 80)
	public void stormCutsEverythingAround(TestContext context) {
		ServerPlayerEntity player = player(context);
		MobEntity front = mob(context, EntityType.RAVAGER, 4, 5.4), side = mob(context, EntityType.RAVAGER, 7.2, 2.4);
		BalisongCombatHandler.storm(player);
		context.waitAndRun(10, () -> {
			check(context, player, lost(front) == 0, "the storm needs full momentum");
			MomentumCore.gain(player, 100);
			BalisongCombatHandler.storm(player);
			check(context, player, MomentumCore.momentum(player) == 0, "momentum should be spent");
		});
		context.waitAndRun(10 + BalisongConfig.STORM_STAB + 3, () -> {
			check(context, player, lost(front) > 45 && lost(side) > 25, "the storm should be heavy: " + lost(front) + " " + lost(side));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "balisongfood", tickLimit = 40)
	public void hungryPlayersEat(TestContext context) {
		ServerPlayerEntity player = player(context);
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.BREAD));
		player.getHungerManager().setFoodLevel(10);
		ItemStack knife = player.getMainHandStack();
		check(context, player, knife.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.PASS, "a hungry player should eat");
		player.getHungerManager().setFoodLevel(20);
		check(context, player, knife.use(context.getWorld(), player, Hand.MAIN_HAND).getResult() == ActionResult.CONSUME && data(player).parry > 0, "a full player should parry");
		finish(context, player);
	}
}
