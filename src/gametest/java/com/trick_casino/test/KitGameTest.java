package com.trick_casino.test;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.CasinoMod;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.kit.DecoyEntity;
import com.trick_casino.kit.DummyEntity;
import com.trick_casino.kit.Kit;
import com.trick_casino.kit.Mastery;
import com.trick_casino.kit.MasterySkill;
import com.trick_casino.kit.Show;
import com.trick_casino.kit.ShowPlan;
import com.trick_casino.kit.StandBlock;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HuskEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 트릭 도구, 더미, 진열대, 자랑 모션, 숙련도의 서버 자동 테스트. */
public class KitGameTest implements FabricGameTest {
	private static final List<Item> WEAPONS = List.of(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE, com.cardistry_deck.registry.ModItems.CARDISTRY_DECK, com.trick_chip.registry.ModItems.TRICK_CHIP, com.trick_yoyo.registry.ModItems.TRICK_YOYO, com.flipping_balisong.registry.ModItems.FLIPPING_BALISONG, com.trick_pen.registry.ModItems.TRICK_PEN);

	private static ServerPlayerEntity player(TestContext context, double x, double z) {
		for (int i = 0; i < 64; i++) {
			context.setBlockState(new BlockPos(i % 8, 0, i / 8), Blocks.STONE);
		}
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
		player.changeGameMode(GameMode.SURVIVAL);
		Vec3d at = context.getAbsolute(new Vec3d(x, 1, z));
		player.refreshPositionAndAngles(at.x, at.y, at.z, 0f, 0f);
		return player;
	}

	private static void check(TestContext context, ServerPlayerEntity player, boolean ok, String message) {
		if (!ok) {
			player.getServer().getPlayerManager().remove(player);
		}
		context.assertTrue(ok, message);
	}

	private static void finish(TestContext context, ServerPlayerEntity player) {
		context.getWorld().getEntitiesByClass(LivingEntity.class, player.getBoundingBox().expand(24), e -> e instanceof HuskEntity || e instanceof DummyEntity || e instanceof DecoyEntity).forEach(LivingEntity::discard);
		player.getServer().getPlayerManager().remove(player);
		context.complete();
	}

	private static HuskEntity husk(TestContext context, double x, double z, boolean brain) {
		HuskEntity husk = new HuskEntity(EntityType.HUSK, context.getWorld());
		Vec3d at = context.getAbsolute(new Vec3d(x, 1, z));
		husk.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		husk.setBodyYaw(180);
		husk.setAiDisabled(!brain);
		husk.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH).setBaseValue(400);
		husk.setHealth(400);
		context.getWorld().spawnEntity(husk);
		return husk;
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitmark", tickLimit = 120)
	public void markCardBlinksToWallsAndMobs(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1.5);
		for (int x = 0; x < 8; x++) {
			for (int y = 1; y < 5; y++) {
				context.setBlockState(new BlockPos(x, y, 7), Blocks.STONE);
			}
		}
		Kit.act(player, Kit.Action.MARK);
		check(context, player, Kit.marked(player) == null, "no card, no throw");
		player.getInventory().setStack(20, new ItemStack(CasinoItems.MARK_CARD));
		Kit.act(player, Kit.Action.MARK);
		check(context, player, Kit.marked(player) != null, "the card should fly");
		context.runAtTick(12, () -> {
			check(context, player, Kit.marked(player).stuck(), "the card should stick in the wall");
			Kit.act(player, Kit.Action.MARK);
			Vec3d at = context.getRelative(player.getPos());
			check(context, player, at.z > 5.5 && at.z < 6.8 && Math.abs(at.x - 4) < 0.6 && Kit.marked(player) == null, "should stand by the wall: " + at);
			check(context, player, context.getWorld().isSpaceEmpty(player), "should not be inside a block");
			Vec3d back = context.getAbsolute(new Vec3d(4, 1, 0.7));
			player.refreshPositionAndAngles(back.x, back.y, back.z, 0, 0);
		});
		context.runAtTick(56, () -> {
			husk(context, 4, 4, false);
			Kit.act(player, Kit.Action.MARK);
		});
		context.runAtTick(66, () -> {
			Kit.act(player, Kit.Action.MARK);
			Vec3d at = context.getRelative(player.getPos());
			check(context, player, at.z > 4.6 && at.z < 6.5, "should land behind the mob: " + at);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitsmoke", tickLimit = 160)
	public void smokeLeavesADecoy(TestContext context) {
		ServerPlayerEntity player = player(context, 2, 2);
		HuskEntity husk = husk(context, 5, 5, false);
		husk.setTarget(player);
		player.getInventory().setStack(9, new ItemStack(CasinoItems.SMOKE_BOMB, 2));
		Kit.act(player, Kit.Action.SMOKE);
		check(context, player, husk.getTarget() instanceof DecoyEntity && Kit.vanished(player) && player.getInventory().getStack(9).getCount() == 1, "the mob should fall for the decoy");
		husk.setTarget(player);
		check(context, player, husk.getTarget() instanceof DecoyEntity, "a hidden player cannot be targeted");
		context.runAtTick(5, () -> {
			float first = Kit.damage(player, husk), second = Kit.damage(player, husk);
			check(context, player, first > 1.9f && second < 1.1f && !Kit.vanished(player), "the first hit is an ambush: " + first + ", " + second);
		});
		context.runAtTick(Kit.DECOY + 10, () -> {
			check(context, player, context.getWorld().getEntitiesByClass(DecoyEntity.class, player.getBoundingBox().expand(20), e -> true).isEmpty(), "the decoy should scatter");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitjoker", tickLimit = 40)
	public void jokerDiesInstead(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 4);
		HuskEntity husk = husk(context, 4, 6, false);
		var source = context.getWorld().getDamageSources().generic();
		player.getInventory().setStack(12, new ItemStack(CasinoItems.JOKER_CARD));
		player.setHealth(1);
		check(context, player, !ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(player, source, 50) && player.getHealth() >= 6 && !Kit.has(player, CasinoItems.JOKER_CARD), "the joker should save me once");
		check(context, player, husk.getHealth() < 380, "the cards should hurt foes: " + husk.getHealth());
		check(context, player, ServerLivingEntityEvents.ALLOW_DEATH.invoker().allowDeath(player, source, 50), "only once");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitstep", tickLimit = 40)
	public void twoStepsInTheAir(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 4);
		player.setOnGround(false);
		check(context, player, !Kit.step(player), "needs the card");
		player.getInventory().setStack(12, new ItemStack(CasinoItems.STEP_CARD));
		player.fallDistance = 9;
		check(context, player, Kit.step(player) && player.fallDistance == 0 && Kit.step(player) && !Kit.step(player), "exactly two steps");
		player.setOnGround(true);
		context.runAtTick(4, () -> {
			player.setOnGround(false);
			check(context, player, Kit.step(player), "landing should refill the steps");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitdummy", tickLimit = 140)
	public void dummyCountsDamage(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		DummyEntity dummy = new DummyEntity(CasinoEntities.TRAINING_DUMMY, context.getWorld());
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 4));
		dummy.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		context.getWorld().spawnEntity(dummy);
		check(context, player, Magnetics.canHurt(player, dummy) && Magnetics.isFoe(player, dummy), "area attacks should reach it");
		for (int i = 0; i < 3; i++) {
			check(context, player, Magnetics.strike(player, dummy, 10, 0, new Vec3d(1, 1, 1), 0), "it should be hit");
		}
		check(context, player, dummy.combo() == 3 && dummy.total() >= 30 && !dummy.number().isEmpty() && !dummy.summing(), "three hits: " + dummy.combo() + " " + dummy.total());
		context.runAtTick(20, () -> check(context, player, dummy.isAlive() && dummy.getPos().distanceTo(at) < 0.2, "it should stay put"));
		context.runAtTick(DummyEntity.BREAK + 20, () -> {
			check(context, player, dummy.summing() && dummy.number().equals(Integer.toString(Math.round(dummy.total()))), "then it shows the total");
			Magnetics.strike(player, dummy, 4, 0, null, 0);
			check(context, player, dummy.combo() == 1 && dummy.total() < 6, "a new combo starts over");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitshow", tickLimit = 400)
	public void flourishGivesShowtime(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 4);
		check(context, player, !Show.start(player), "needs a weapon");
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(WEAPONS.get(4)));
		player.setOnGround(true);
		check(context, player, Show.start(player) && Show.running(player), "it should start");
		context.runAtTick(20, () -> {
			player.setPosition(player.getPos().add(1.5, 0, 0));
		});
		context.runAtTick(24, () -> {
			check(context, player, !Show.running(player) && !Show.showtime(player), "moving should break it");
			player.setOnGround(true);
			check(context, player, Show.start(player), "again");
		});
		context.runAtTick(24 + ShowPlan.BALISONG.total + 4, () -> {
			HuskEntity husk = husk(context, 1, 1, false);
			check(context, player, !Show.running(player) && Show.showtime(player) && Math.abs(Kit.damage(player, husk) - 1.2f) < 0.01f, "it should end in showtime");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitmastery", tickLimit = 1000)
	public void everyMasterySkillHurts(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		GearInventory gear = GearInventory.of(player);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(WEAPONS.get(0)));
		check(context, player, !MasterySkill.use(player), "locked at first");
		HuskEntity weak = husk(context, 4, 6, false);
		weak.setHealth(1);
		Magnetics.strike(player, weak, 10, 0, null, 0);
		check(context, player, gear.mastery[0] == 20 && Mastery.level(player, Weapon.CUBE) == 1, "a tough kill is worth more: " + gear.mastery[0]);
		Mastery.add(player, Weapon.CUBE, 30);
		check(context, player, Mastery.level(player, Weapon.CUBE) == 2 && MasterySkill.use(player) && !MasterySkill.use(player), "it opens at two and then rests");
		NbtCompound saved = new NbtCompound();
		gear.write(saved);
		GearInventory other = new GearInventory(player);
		other.read(saved);
		check(context, player, other.mastery[0] == 50, "points should be saved");
		for (int i = 0; i < 6; i++) {
			int n = i, at = 60 + i * 140;
			HuskEntity[] foe = new HuskEntity[1];
			context.runAtTick(at, () -> {
				player.setStackInHand(Hand.MAIN_HAND, new ItemStack(WEAPONS.get(n)));
				player.setYaw(0);
				player.setPitch(20);
				foe[0] = husk(context, 4, 3.6, false);
				check(context, player, MasterySkill.play(player, Weapon.values()[n + 1], true), "it should play");
			});
			context.runAtTick(at + 130, () -> {
				check(context, player, foe[0].getHealth() < 398, Weapon.values()[n + 1] + " should hurt");
				foe[0].discard();
			});
		}
		context.runAtTick(60 + 6 * 140, () -> finish(context, player));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "kitstand", tickLimit = 40)
	public void standHoldsAndDrops(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		BlockPos at = new BlockPos(4, 1, 4), abs = context.getAbsolutePos(at);
		context.setBlockState(at, CasinoBlocks.DECOR.get("display_stand").getDefaultState());
		StandBlock.Stand stand = (StandBlock.Stand) context.getWorld().getBlockEntity(abs);
		BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(WEAPONS.get(3)));
		context.getBlockState(at).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		check(context, player, stand.stack.isOf(WEAPONS.get(3)) && player.getMainHandStack().isEmpty(), "it should hold the yoyo");
		context.getBlockState(at).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		check(context, player, stand.stack.isEmpty() && player.getMainHandStack().isOf(WEAPONS.get(3)), "and give it back");
		context.getBlockState(at).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		context.setBlockState(at, Blocks.AIR);
		check(context, player, !context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(8), e -> e.getStack().isOf(WEAPONS.get(3))).isEmpty(), "breaking it should drop the yoyo");
		for (String name : new String[] {"mark_card", "smoke_bomb", "joker_card", "step_card", "training_dummy", "display_stand"}) {
			check(context, player, context.getWorld().getRecipeManager().get(CasinoMod.id(name)).isPresent(), "recipe: " + name);
		}
		finish(context, player);
	}
}
