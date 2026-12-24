package com.trick_casino.test;

import com.magdrive_twist.combat.Magnetics;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.CasinoMod;
import com.trick_casino.block.DealerTableEntity;
import com.trick_casino.block.LandmarkBlock;
import com.trick_casino.block.SlotMachineEntity;
import com.trick_casino.boss.DealerMove;
import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Marks;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.dungeon.Run;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.ConductorEntity;
import com.trick_casino.entity.VaultKeeperEntity;
import com.trick_casino.finish.FinishPlan;
import com.trick_casino.finish.Finisher;
import com.trick_casino.gear.Affix;
import com.trick_casino.gear.Curse;
import com.trick_casino.gear.GearData;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearItem;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.gear.Tarot;
import com.trick_casino.gear.TarotEffects;
import com.trick_casino.gear.TarotItem;
import com.trick_casino.item.BossCardItem;
import com.trick_casino.item.Finish;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import java.util.HashSet;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

/** 버려진 카지노의 서버 자동 테스트. */
public class CasinoGameTest implements FabricGameTest {
	private static final int SETTLED = 66;

	private static void floor(TestContext context) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				context.setBlockState(new BlockPos(x, 0, z), Blocks.STONE);
			}
		}
	}

	private static ServerPlayerEntity player(TestContext context, double x, double z) {
		floor(context);
		ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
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
		// 남은 몹이 옆 시험의 플레이어를 찾아가지 않게 치운다
		context.getWorld().getEntitiesByClass(MobEntity.class, player.getBoundingBox().expand(24), mob -> mob instanceof CasinoMob).forEach(LivingEntity::discard);
		player.getServer().getPlayerManager().remove(player);
		context.complete();
	}

	private static ItemStack gear(GearItem item, GearRarity rarity, GearData.Option... options) {
		ItemStack stack = new ItemStack(item);
		new GearData(rarity, List.of(options)).write(stack);
		return stack;
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "gearroll")
	public void rollsStayInRange(TestContext context) {
		var random = context.getWorld().random;
		int[] seen = new int[4];
		for (int i = 0; i < 2000; i++) {
			GearRarity rarity = GearRarity.roll(random, i % 2 == 0 ? 0f : 1f);
			seen[rarity.ordinal()]++;
			ItemStack stack = CasinoItems.GLOVES.rolled(rarity, random);
			GearData data = GearData.read(stack);
			var kinds = new HashSet<Affix>();
			for (GearData.Option option : data.options()) {
				kinds.add(option.affix());
				context.assertTrue(option.value() >= option.affix().min && option.value() <= option.affix().max, "out of range: " + option);
			}
			context.assertTrue(data.rarity() == rarity && data.options().size() == rarity.options && kinds.size() == rarity.options, "wrong options: " + data);
		}
		context.assertTrue(seen[0] > 0 && seen[1] > 0 && seen[2] > 0 && seen[3] > 0 && seen[0] > seen[3] / 2, "rarities look wrong");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "gearwear", tickLimit = 40)
	public void wearingChangesStats(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		GearInventory gear = GearInventory.of(player);
		player.setStackInHand(Hand.MAIN_HAND, gear(CasinoItems.GLOVES, GearRarity.EPIC, new GearData.Option(Affix.HEALTH, 8), new GearData.Option(Affix.LINK, 10), new GearData.Option(Affix.POWER, 15)));
		player.getMainHandStack().use(player.getWorld(), player, Hand.MAIN_HAND);
		check(context, player, gear.rarity(0) == 2 && gear.total(Affix.HEALTH) == 8 && player.getMaxHealth() == 28f, "gloves should add 8 health, got " + player.getMaxHealth());
		player.setStackInHand(Hand.MAIN_HAND, gear(CasinoItems.BAND, GearRarity.COMMON, new GearData.Option(Affix.SPEED, 12)));
		player.getMainHandStack().use(player.getWorld(), player, Hand.MAIN_HAND);
		check(context, player, gear.total(Affix.SPEED) == 12 && gear.total(Affix.LINK) == 10, "both slots should add up");
		// 저장과 불러오기
		NbtCompound nbt = new NbtCompound();
		player.writeCustomDataToNbt(nbt);
		gear.setStack(0, ItemStack.EMPTY);
		check(context, player, player.getMaxHealth() == 20f, "taking it off should remove the health");
		gear.read(nbt);
		check(context, player, gear.rarity(0) == 2 && player.getMaxHealth() == 28f, "gear should survive a save");
		// 피해 15% 증가
		MobEntity a = context.spawnMob(EntityType.HUSK, new Vec3d(3, 1, 5)), b = context.spawnMob(EntityType.HUSK, new Vec3d(5, 1, 5));
		a.setAiDisabled(true);
		b.setAiDisabled(true);
		MomentumCore.spend(player);
		Magnetics.strike(player, a, 8f, 1f, null, 0);
		gear.setStack(0, ItemStack.EMPTY);
		MomentumCore.spend(player);
		Magnetics.strike(player, b, 8f, 1f, null, 0);
		float strong = a.getMaxHealth() - a.getHealth(), plain = b.getMaxHealth() - b.getHealth();
		check(context, player, strong > plain * 1.1f && strong < plain * 1.2f, "15% more damage expected: " + strong + " vs " + plain);
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "gearlegend", tickLimit = 60)
	public void legendaryGlovesThrowCards(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1.5);
		GearInventory.of(player).setStack(0, gear(CasinoItems.GLOVES, GearRarity.LEGENDARY));
		MobEntity husk = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 5));
		husk.setAiDisabled(true);
		for (int i = 0; i < 10; i++) {
			husk.setHealth(husk.getMaxHealth());
			Magnetics.strike(player, husk, 1f, 0f, null, 0);
		}
		int cards = context.getWorld().getEntitiesByClass(com.cardistry_deck.entity.PlayingCardEntity.class, player.getBoundingBox().expand(8), e -> true).size();
		check(context, player, cards == 7, "ten hits should throw seven cards, got " + cards);
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "soldier", tickLimit = 220)
	public void soldierStabsButNotWhileHeld(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		CardSoldierEntity soldier = new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, context.getWorld());
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 4));
		soldier.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		context.runAtTick(SETTLED, () -> {
			context.getWorld().spawnEntity(soldier);
			player.changeGameMode(GameMode.SURVIVAL);
			soldier.setTarget(player);
			soldier.act(CardSoldierEntity.THRUST);
		});
		// 찌르기 직전에 자석에 잡히면 헛손질이 된다
		context.runAtTick(SETTLED + 8, () -> Magnetics.lock(player, soldier, 30));
		context.runAtTick(SETTLED + 34, () -> check(context, player, player.getHealth() == player.getMaxHealth() && soldier.action() == 0, "a held soldier should not hurt: health " + player.getHealth() + "/" + player.getMaxHealth() + " action " + soldier.action() + " locked " + Magnetics.isLocked(soldier) + " hurt by " + player.getRecentDamageSource()));
		context.runAtTick(SETTLED + 130, () -> {
			check(context, player, player.getHealth() < player.getMaxHealth(), "a free soldier should hurt");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "golem", tickLimit = 160)
	public void golemSlamsWhatItMarked(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		ChipGolemEntity golem = new ChipGolemEntity(CasinoEntities.CHIP_GOLEM, context.getWorld());
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, 4.6));
		golem.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		context.runAtTick(SETTLED, () -> {
			context.getWorld().spawnEntity(golem);
			player.changeGameMode(GameMode.SURVIVAL);
			golem.setTarget(player);
			golem.act(ChipGolemEntity.SLAM);
		});
		context.runAtTick(SETTLED + 10, () -> check(context, player, Marks.count(golem) == 1 && player.getHealth() == player.getMaxHealth(), "the floor should warn first"));
		context.runAtTick(SETTLED + 30, () -> {
			check(context, player, player.getHealth() < player.getMaxHealth(), "the slam should land");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "dice", tickLimit = 120)
	public void diceBombHurtsItsFriendsNotTheWorld(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 1);
		DiceBombEntity dice = new DiceBombEntity(CasinoEntities.DICE_BOMB, context.getWorld());
		Vec3d at = context.getAbsolute(new Vec3d(5, 1, 5));
		dice.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
		context.getWorld().spawnEntity(dice);
		MobEntity husk = context.spawnMob(EntityType.HUSK, new Vec3d(6, 1, 6));
		husk.setAiDisabled(true);
		dice.act(DiceBombEntity.FUSE);
		context.runAtTick(DiceBombEntity.FUSE_TICKS + 12, () -> {
			check(context, player, dice.isRemoved(), "it should explode");
			check(context, player, husk.getHealth() < husk.getMaxHealth(), "other mobs should be hurt");
			context.checkBlock(new BlockPos(5, 0, 5), block -> block == Blocks.STONE, "the floor should survive");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "invite", tickLimit = 120)
	public void invitationCallsTheDealer(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 4);
		BlockPos table = new BlockPos(4, 1, 4), abs = context.getAbsolutePos(table);
		context.setBlockState(table, CasinoBlocks.DEALER_TABLE.getDefaultState());
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(CasinoItems.INVITATION, 2));
		BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false);
		ActionResult first = context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit), second = context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		check(context, player, first.isAccepted() && second.isAccepted() && player.getMainHandStack().getCount() == 1, "only one invitation should be used");
		context.runAtTick(DealerTableEntity.SUMMON_TICKS + 6, () -> {
			List<DealerEntity> dealers = dealers(context);
			check(context, player, dealers.size() == 1 && dealers.get(0).move() == DealerMove.BOW && !dealers.get(0).hard(), "one dealer should be bowing");
			check(context, player, !dealers.get(0).damage(context.getWorld().getDamageSources().playerAttack(player), 10), "he should be safe while bowing");
			dealers.get(0).discard();
			finish(context, player);
		});
	}

	private static List<DealerEntity> dealers(TestContext context) {
		return context.getWorld().getEntitiesByClass(DealerEntity.class, new net.minecraft.util.math.Box(context.getAbsolutePos(new BlockPos(4, 1, 4))).expand(20), e -> true);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "phases", tickLimit = 420)
	public void dealerHasThreePhasesAndDropsLegends(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 1);
		ServerWorld world = context.getWorld();
		DealerEntity dealer = DealerEntity.summon(world, context.getAbsolute(new Vec3d(5, 1, 5)), 0, true);
		float full = dealer.getMaxHealth();
		check(context, player, full > 700 && dealer.phase() == 1 && Magnetics.isBoss(dealer) && !Magnetics.lock(player, dealer, 20), "a hard dealer should be tough and unlockable");
		context.runAtTick(76, () -> {
			// 한 방으로 판을 건너뛸 수 없다
			dealer.damage(world.getDamageSources().playerAttack(player), 5000);
			check(context, player, dealer.isAlive() && dealer.getHealth() > full * 0.3f, "one hit should not skip a phase: " + dealer.getHealth());
			dealer.setHealth(full * 0.6f);
		});
		context.runAtTick(80, () -> check(context, player, dealer.phase() == 2 && dealer.move() == DealerMove.SHIFT, "phase two should begin"));
		context.runAtTick(160, () -> dealer.setHealth(full * 0.3f));
		context.runAtTick(164, () -> check(context, player, dealer.phase() == 3, "phase three should begin"));
		context.runAtTick(250, () -> {
			// 많이 맞은 사람에게는 맨얼굴을 보여 주지 않는다
			for (int i = 0; i <= DealerEntity.GRACE; i++) {
				dealer.touched();
			}
			dealer.setHealth(1f);
			dealer.damage(world.getDamageSources().playerAttack(player), 50);
			check(context, player, !dealer.isAlive(), "he should fall");
		});
		context.runAtTick(330, () -> {
			check(context, player, dealer.isRemoved(), "he should scatter");
			List<ItemStack> loot = world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(24), e -> true).stream().map(ItemEntity::getStack).toList();
			long gear = loot.stream().filter(s -> s.getItem() instanceof GearItem).count(), legends = loot.stream().filter(s -> s.getItem() instanceof GearItem && GearData.read(s).rarity() == GearRarity.LEGENDARY).count();
			check(context, player, gear == 3 && legends >= 1, "hard mode should drop three pieces with a legendary: " + loot);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "moves", tickLimit = 1700)
	public void everyMoveRuns(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		DealerEntity dealer = DealerEntity.summon(context.getWorld(), context.getAbsolute(new Vec3d(4, 1, 5)), 180, true);
		DealerMove[] moves = {DealerMove.FAN, DealerMove.RAIN, DealerMove.VANISH, DealerMove.DROP, DealerMove.ROLL, DealerMove.CALL, DealerMove.DASH, DealerMove.SPIN, DealerMove.SLASH, DealerMove.HANDS, DealerMove.TABLE, DealerMove.WIRE};
		context.runAtTick(72, () -> player.changeGameMode(GameMode.SURVIVAL));
		int at = 80;
		for (DealerMove move : moves) {
			context.runAtTick(at, () -> {
				player.setHealth(player.getMaxHealth());
				Vec3d spot = context.getAbsolute(new Vec3d(4, 1, 1)), home = context.getAbsolute(new Vec3d(4, 1, 5));
				player.refreshPositionAndAngles(spot.x, spot.y, spot.z, 0, 0);
				dealer.requestTeleport(home.x, home.y, home.z);
				dealer.setTarget(player);
				dealer.act(move.ordinal());
			});
			context.runAtTick(at + move.strike - 2, () -> check(context, player, dealer.isAlive() && dealer.move() == move, "he should be in " + move + " but is in " + dealer.move()));
			at += move.total + 14;
		}
		context.runAtTick(at + 10, () -> {
			// 자세가 무너지면 예고도 거둔다
			for (int i = 0; i < 40; i++) {
				dealer.shaken(10);
			}
			check(context, player, dealer.move() == DealerMove.STAGGER && Marks.count(dealer) == 0, "he should stagger, is in " + dealer.move());
			context.getWorld().getEntitiesByClass(CasinoMob.class, dealer.getBoundingBox().expand(24), e -> true).forEach(LivingEntity::discard);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "unmask", tickLimit = 420)
	public void cleanFightUnmasksTheDealer(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 1);
		ServerWorld world = context.getWorld();
		DealerEntity dealer = DealerEntity.summon(world, context.getAbsolute(new Vec3d(5, 1, 5)), 0, false).setStakes(0b10011);
		float full = dealer.getMaxHealth();
		context.runAtTick(74, () -> dealer.setHealth(full * 0.6f));
		context.runAtTick(150, () -> dealer.setHealth(full * 0.3f));
		context.runAtTick(230, () -> {
			check(context, player, dealer.phase() == 3 && dealer.cracked(), "the mask should crack when he hardly lands a hit");
			dealer.setHealth(4f);
			dealer.damage(world.getDamageSources().playerAttack(player), 60);
			check(context, player, dealer.isAlive() && dealer.phase() == 4 && dealer.move() == DealerMove.UNMASK, "he should unmask instead of dying: phase " + dealer.phase() + " " + dealer.move());
			NbtCompound nbt = new NbtCompound();
			dealer.writeCustomDataToNbt(nbt);
			check(context, player, nbt.getByte("Phase") == 4 && nbt.getInt("Stakes") == 0b10011, "the fourth hand and the stakes should be saved: " + nbt);
		});
		context.runAtTick(330, () -> {
			check(context, player, dealer.getHealth() > full * 0.35f, "he should win back health, has " + dealer.getHealth());
			dealer.act(0);
			dealer.setHealth(1f);
			dealer.damage(world.getDamageSources().playerAttack(player), 60);
			check(context, player, !dealer.isAlive(), "the true form should fall for good");
		});
		context.runAtTick(405, () -> {
			List<ItemStack> loot = world.getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(24), e -> true).stream().map(ItemEntity::getStack).toList();
			check(context, player, loot.stream().anyMatch(i -> i.isOf(CasinoItems.HOUSE_LACQUER)) && loot.stream().anyMatch(i -> i.isOf(CasinoItems.BOSS_CARDS.get(BossCardItem.Skill.HANDS.ordinal()))) && loot.stream().anyMatch(i -> i.getItem() instanceof TarotItem) && loot.stream().anyMatch(i -> GearData.read(i).curse() != null), "the unmasked loot is missing: " + loot);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "finisher", tickLimit = 260)
	public void finisherOnlyWorksOnAKneelingBoss(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE));
		DealerEntity dealer = DealerEntity.summon(context.getWorld(), context.getAbsolute(new Vec3d(4, 1, 5)), 180, false);
		float[] health = new float[1];
		context.runAtTick(76, () -> {
			player.changeGameMode(GameMode.SURVIVAL);
			dealer.act(0);
			check(context, player, !Finisher.start(player), "a standing boss cannot be caught");
			dealer.act(DealerMove.STAGGER.ordinal());
			health[0] = dealer.getHealth();
			check(context, player, Finisher.start(player) && dealer.move() == DealerMove.CAUGHT && Finisher.running(player), "a kneeling boss should be caught");
		});
		context.runAtTick(100, () -> {
			player.damage(context.getWorld().getDamageSources().mobAttack(dealer), 15);
			check(context, player, player.getHealth() >= player.getMaxHealth(), "nothing should hurt during a finisher: " + player.getHealth());
			check(context, player, !Magnetics.strike(player, dealer, 20, 1, null, 0), "ordinary hits should wait");
		});
		context.runAtTick(76 + FinishPlan.CUBE.total + 12, () -> {
			float lost = (health[0] - dealer.getHealth()) / dealer.getMaxHealth();
			check(context, player, lost > 0.08f && lost < 0.13f, "it should take about a tenth of his health, took " + lost);
			check(context, player, !Finisher.running(player) && dealer.move() != DealerMove.CAUGHT, "both should be free again");
			dealer.discard();
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "curse", tickLimit = 40)
	public void cursedGearIsStrongAndCruel(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		var random = context.getWorld().random;
		for (int i = 0; i < 300; i++) {
			GearData data = GearData.read(CasinoItems.BAND.cursed(random));
			check(context, player, data.curse() != null && data.options().size() == 4 && data.options().stream().allMatch(o -> o.value() >= o.affix().max && o.value() <= Math.round(o.affix().max * GearData.CURSED_PEAK)), "cursed options should beat the normal peak: " + data);
		}
		ItemStack glass = new ItemStack(CasinoItems.GLOVES);
		new GearData(GearRarity.LEGENDARY, List.of(new GearData.Option(Affix.POWER, 24)), Curse.FRAIL).write(glass);
		GearInventory gear = GearInventory.of(player);
		gear.setStack(0, glass);
		check(context, player, player.getMaxHealth() == 10f && gear.total(Affix.POWER) == 24 && gear.look(0) == 7, "half the health, all of the power: " + player.getMaxHealth());
		gear.setStack(0, ItemStack.EMPTY);
		check(context, player, player.getMaxHealth() == 20f && !gear.cursed(Curse.FRAIL), "the curse should leave with the gloves");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "tarot", tickLimit = 160)
	public void tarotChangesTheRules(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 2);
		ItemStack cube = new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK);
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(CasinoItems.TAROTS.get(Tarot.FOOL.ordinal())));
		player.getMainHandStack().use(player.getWorld(), player, Hand.MAIN_HAND);
		GearInventory gear = GearInventory.of(player);
		check(context, player, gear.tarot() == Tarot.FOOL, "the card should be worn");
		MobEntity husk = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 5));
		husk.setAiDisabled(true);
		float[] hits = new float[4];
		// 틱마다 한 대: 큐브, 큐브, 카드, 그리고 매달린 사나이
		for (int i = 0; i < 3; i++) {
			int n = i;
			context.runAtTick(5 + i * 3, () -> {
				player.setStackInHand(Hand.MAIN_HAND, n < 2 ? cube : deck);
				husk.setHealth(20);
				MomentumCore.spend(player);
				Magnetics.strike(player, husk, 5, 1, null, 0);
				hits[n] = 20 - husk.getHealth();
			});
		}
		context.runAtTick(20, () -> {
			check(context, player, hits[0] > hits[1] * 1.8f && hits[2] > hits[1] * 1.8f, "the first hit after a swap should double: " + hits[0] + " " + hits[1] + " " + hits[2]);
			gear.setStack(GearInventory.TAROT, new ItemStack(CasinoItems.TAROTS.get(Tarot.HANGED.ordinal())));
			player.changeGameMode(GameMode.SURVIVAL);
			player.damage(context.getWorld().getDamageSources().fall(), 12);
			check(context, player, player.getHealth() == player.getMaxHealth(), "the hanged man should not mind a fall");
			// 시험용 플레이어는 스스로 시간이 흐르지 않아서 맞은 흔적이 남아 있다
			player.hurtTime = 0;
			gear.setStack(GearInventory.TAROT, new ItemStack(CasinoItems.TAROTS.get(Tarot.HERMIT.ordinal())));
		});
		context.runAtTick(24 + TarotEffects.STILL + 26, () -> {
			check(context, player, TarotEffects.hidden(player) && player.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.INVISIBILITY), "the hermit should vanish when still");
			husk.setHealth(20);
			MomentumCore.spend(player);
			Magnetics.strike(player, husk, 5, 1, null, 0);
			check(context, player, 20 - husk.getHealth() > hits[1] * 2.7f && !TarotEffects.hidden(player), "the ambush should triple: " + (20 - husk.getHealth()));
			// 탑: 쓰러진 자리가 터져 옆의 몹이 다친다
			gear.setStack(GearInventory.TAROT, new ItemStack(CasinoItems.TAROTS.get(Tarot.TOWER.ordinal())));
			MobEntity near = context.spawnMob(EntityType.HUSK, new Vec3d(5.5, 1, 5));
			near.setAiDisabled(true);
			husk.setHealth(1);
			Magnetics.strike(player, husk, 5, 1, null, 0);
			check(context, player, !husk.isAlive() && near.getHealth() < near.getMaxHealth(), "the tower should burst");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "bosscard", tickLimit = 60)
	public void bossCardsHurtFoesOnly(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1.5);
		player.changeGameMode(GameMode.SURVIVAL);
		player.setYaw(0);
		MobEntity husk = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 4.6));
		husk.setAiDisabled(true);
		BossCardItem.play(player, BossCardItem.Skill.HANDS);
		check(context, player, Marks.count(player) == 4, "four hands should be marked");
		context.runAtTick(40, () -> {
			check(context, player, husk.getHealth() < husk.getMaxHealth() || !husk.isAlive(), "the hands should hurt the husk");
			check(context, player, player.getHealth() == player.getMaxHealth(), "but not me");
			finish(context, player);
		});
	}

	/** 방마다 몹을 치우고 문을 골라 끝까지 간다. */
	private static void explore(TestContext context, Run.Kind kind, int side, java.util.function.BiConsumer<ServerPlayerEntity, Run> end) {
		ServerPlayerEntity player = player(context, 4, 4);
		Vec3d home = player.getPos();
		BlockPos base = context.getAbsolutePos(new BlockPos(0, 0, 0)).add(3000, 60, kind == Run.Kind.VIP ? 3000 : 6000);
		Run run = Dungeons.start(kind, List.of(player), context.getWorld(), base);
		check(context, player, run.has(player) && player.getPos().distanceTo(home) > 1000 && run.stage() == 0, "the player should be taken inside");
		int[] seen = {0};
		boolean[] over = {false};
		context.runAtEveryTick(() -> {
			if (over[0]) {
				return;
			}
			if (run.finished()) {
				over[0] = true;
				end.accept(player, run);
				Dungeons.panel(player);
				check(context, player, !run.has(player) && player.getPos().distanceTo(home) < 2, "the panel should lead home");
				Dungeons.end(run);
				finish(context, player);
				return;
			}
			if (!run.foes().isEmpty()) {
				seen[0] += (int) run.foes().stream().filter(LivingEntity::isAlive).count();
				run.foes().forEach(foe -> {
					check(context, player, foe.getY() >= base.getY(), foe.getType() + " fell out of the room");
					foe.kill();
				});
				return;
			}
			if (run.open()) {
				Vec3d next = run.threshold(run.stage(), side);
				player.refreshPositionAndAngles(next.x, next.y, next.z, 0, 0);
			}
		});
		context.runAtTick(1990, () -> check(context, player, false, "stuck in room " + run.stage() + "/" + run.stages() + " after " + seen[0] + " foes"));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "vip", tickLimit = 2000)
	public void vipFloorCanBeCleared(TestContext context) {
		explore(context, Run.Kind.VIP, 1, (player, run) -> {
			check(context, player, run.stages() == 7 && run.stage() == 6 && run.risk() == 6, "every red door should count: " + run.risk() + " in room " + run.stage());
			long chests = java.util.stream.StreamSupport.stream(BlockPos.iterate(run.at.add(-6, 1, 0), run.at.add(27, 1, 190)).spliterator(), false).filter(pos -> run.world.getBlockState(pos).isOf(Blocks.CHEST)).count();
			check(context, player, chests >= 8, "five rooms and a boss should leave chests, got " + chests);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "train", tickLimit = 2000)
	public void ghostTrainCanBeCleared(TestContext context) {
		explore(context, Run.Kind.TRAIN, 0, (player, run) -> check(context, player, run.stages() == 5 && run.stage() == 4 && run.risk() == 0, "five cars expected"));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "thrown", tickLimit = 60)
	public void fallingInsideOnlyThrowsYouOut(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 4);
		player.changeGameMode(GameMode.SURVIVAL);
		player.getInventory().setStack(3, new ItemStack(CasinoItems.VIP_CARD, 2));
		Vec3d home = player.getPos();
		Run run = Dungeons.start(Run.Kind.TRAIN, List.of(player), context.getWorld(), context.getAbsolutePos(new BlockPos(0, 0, 0)).add(3000, 60, 9000));
		context.runAtTick(30, () -> {
			player.timeUntilRegen = 0;
			player.damage(context.getWorld().getDamageSources().genericKill(), 9999);
			check(context, player, player.isAlive() && !run.has(player) && player.getPos().distanceTo(home) < 2 && player.getInventory().count(CasinoItems.VIP_CARD) == 2, "they should be thrown out alive with their things");
			Dungeons.end(run);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "bossmoves", tickLimit = 1500)
	public void newBossesUseEveryMove(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		List<CasinoBoss> bosses = List.of(new VaultKeeperEntity(CasinoEntities.VAULT_KEEPER, context.getWorld()), new ConductorEntity(CasinoEntities.CONDUCTOR, context.getWorld()));
		int at = 5;
		for (int b = 0; b < 2; b++) {
			CasinoBoss boss = bosses.get(b);
			context.runAtTick(at, () -> CasinoBoss.summon(boss, context.getAbsolute(new Vec3d(4, 1, 5)), 180, 2));
			at += 75;
			for (int id = CasinoBoss.FALL + 1; id < (b == 0 ? com.trick_casino.boss.VaultMove.values().length : com.trick_casino.boss.ConductorMove.values().length); id++) {
				int move = id, strike = b == 0 ? com.trick_casino.boss.VaultMove.byId(id).strike : com.trick_casino.boss.ConductorMove.byId(id).strike, total = b == 0 ? com.trick_casino.boss.VaultMove.byId(id).total : com.trick_casino.boss.ConductorMove.byId(id).total;
				context.runAtTick(at, () -> {
					player.changeGameMode(GameMode.SURVIVAL);
					player.setHealth(player.getMaxHealth());
					Vec3d spot = context.getAbsolute(new Vec3d(4, 1, 1)), home = context.getAbsolute(new Vec3d(4, 1, 5));
					player.refreshPositionAndAngles(spot.x, spot.y, spot.z, 0, 0);
					boss.requestTeleport(home.x, home.y, home.z);
					boss.setTarget(player);
					boss.act(move);
				});
				context.runAtTick(at + strike - 1, () -> check(context, player, boss.isAlive() && boss.action() == move, boss.getType() + " should be in move " + move + " but is in " + boss.action()));
				at += total + 4;
			}
			int done = at;
			context.runAtTick(done, () -> {
				for (int i = 0; i < 40; i++) {
					boss.shaken(10);
				}
				check(context, player, boss.kneeling() && Marks.count(boss) == 0 && Magnetics.isBoss(boss), "it should kneel, is in " + boss.action());
				boss.discard();
			});
			at += 6;
		}
		context.runAtTick(at + 4, () -> finish(context, player));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "marks")
	public void marksCoverTheRightPlaces(TestContext context) {
		Vec3d o = new Vec3d(0, 0, 0);
		Mark cone = Mark.cone(Mark.Look.AIM, o, 0, 10, 45, 10), line = Mark.line(Mark.Look.AIM, o, -90, 10, 1, 10), circle = Mark.circle(Mark.Look.AIM, o, 3, 10);
		context.assertTrue(cone.covers(new Vec3d(2, 0, 5), .3f) && !cone.covers(new Vec3d(6, 0, 1), .3f) && !cone.covers(new Vec3d(0, 0, -4), .3f), "cone");
		context.assertTrue(line.covers(new Vec3d(8, 0, .5), .3f) && !line.covers(new Vec3d(8, 0, 2), .3f) && !line.covers(new Vec3d(-3, 0, 0), .3f), "line");
		context.assertTrue(circle.covers(new Vec3d(3, 0, 0), .3f) && !circle.covers(new Vec3d(3.5, 0, 0), .3f) && !circle.covers(new Vec3d(1, 5, 0), .3f), "circle");
		context.complete();
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "reroll", tickLimit = 40)
	public void rerollCostsPieces(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 4);
		BlockPos table = new BlockPos(4, 1, 4), abs = context.getAbsolutePos(table);
		context.setBlockState(table, CasinoBlocks.DEALER_TABLE.getDefaultState());
		player.changeGameMode(GameMode.SURVIVAL);
		player.setStackInHand(Hand.MAIN_HAND, CasinoItems.BAND.rolled(GearRarity.LEGENDARY, context.getWorld().random));
		player.getInventory().setStack(5, new ItemStack(CasinoItems.INVITATION_PIECE, 6));
		String before = player.getMainHandStack().getNbt().toString();
		BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false);
		context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		String after = player.getMainHandStack().getNbt().toString();
		check(context, player, !before.equals(after) && player.getInventory().count(CasinoItems.INVITATION_PIECE) == 2 && GearData.read(player.getMainHandStack()).options().size() == 4, "a reroll should cost four pieces");
		context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
		check(context, player, after.equals(player.getMainHandStack().getNbt().toString()) && player.getInventory().count(CasinoItems.INVITATION_PIECE) == 2, "it should not roll without enough pieces");
		// 도색: 왼손의 무기에 입히고, 다시 쓰면 벗겨진다
		player.setStackInHand(Hand.OFF_HAND, new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE));
		player.setStackInHand(Hand.MAIN_HAND, new ItemStack(CasinoItems.ALL_IN_LACQUER));
		player.getMainHandStack().use(player.getWorld(), player, Hand.MAIN_HAND);
		check(context, player, Finish.of(player.getOffHandStack()) == Finish.ALL_IN, "the lacquer should stick");
		finish(context, player);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "worldgen")
	public void casinoIsRegisteredAndFilled(TestContext context) {
		ServerWorld world = context.getWorld();
		for (int i = 1; i <= 2; i++) {
			var template = world.getStructureTemplateManager().getTemplate(CasinoMod.id("casino_" + i));
			context.assertTrue(template.isPresent() && template.get().getSize().getZ() == 80, "casino_" + i + " should load");
		}
		var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
		context.assertTrue(structures.get(CasinoMob.CASINO) != null && structures.getEntry(CasinoMob.CASINO).get().isIn(com.trick_casino.item.FlyerItem.CASINOS), "the structure should be registered and tagged");
		context.assertTrue(structures.get(CasinoMob.CASINO).getValidBiomes().size() > 8, "it should have biomes");
		int gear = 0, things = 0;
		for (String table : new String[] {"chests/casino_common", "chests/casino_vault"}) {
			for (int i = 0; i < 60; i++) {
				var parameters = new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, Vec3d.ZERO).build(LootContextTypes.CHEST);
				for (ItemStack stack : world.getServer().getLootManager().getLootTable(CasinoMod.id(table)).generateLoot(parameters)) {
					things++;
					if (stack.getItem() instanceof GearItem item) {
						gear++;
						context.assertTrue(!GearData.rolled(stack) && stack.getNbt().contains("Rarity"), "chest gear should only know its rarity");
					}
				}
			}
		}
		context.assertTrue(gear > 50 && things > 500, "chests look empty: " + gear + " of " + things);
		for (String recipe : new String[] {"invitation", "flyer"}) {
			context.assertTrue(world.getRecipeManager().get(CasinoMod.id(recipe)).isPresent(), recipe + " recipe should load");
		}
		for (String entity : new String[] {"card_soldier", "chip_golem", "dice_bomb", "dealer", "jackpot_mimic"}) {
			context.assertTrue(world.getServer().getLootManager().getLootTable(CasinoMod.id("entities/" + entity)) != net.minecraft.loot.LootTable.EMPTY, entity + " loot should load");
		}
		context.complete();
	}

	/** 지형 생성이 쓰는 길 그대로 (직소 구조물) 세워 본다. */
	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "zplace", tickLimit = 200)
	public void theWorldCanGrowACasino(TestContext context) {
		ServerWorld world = context.getWorld();
		BlockPos far = context.getAbsolutePos(BlockPos.ORIGIN).add(400, 0, 400);
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				world.setChunkForced((far.getX() >> 4) + x, (far.getZ() >> 4) + z, true);
			}
		}
		context.runAtTick(60, () -> {
			world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withWorld(world).withLevel(4), "place structure trick_casino:casino " + far.getX() + " " + far.getY() + " " + far.getZ());
			var area = new net.minecraft.util.math.Box(far).expand(85, 60, 85);
			int tables = 0, ground = world.getTopY(net.minecraft.world.Heightmap.Type.WORLD_SURFACE, far.getX() + 86, far.getZ() + 86);
			BlockPos table = null;
			for (BlockPos pos : BlockPos.iterate(far.getX() - 85, ground - 3, far.getZ() - 85, far.getX() + 85, ground + 4, far.getZ() + 85)) {
				if (world.getBlockState(pos).isOf(CasinoBlocks.DEALER_TABLE)) {
					tables++;
					table = pos.toImmutable();
				}
			}
			int mobs = world.getEntitiesByClass(CasinoMob.class, area, e -> true).size();
			context.assertTrue(tables == 1 && table.getY() == ground, "one table should stand on the ground: " + tables + " at " + table + ", ground " + ground);
			context.assertTrue(mobs == 17, "seventeen mobs should live inside, got " + mobs);
			context.assertTrue(world.getBlockEntity(table) instanceof DealerTableEntity, "the table should work");
			int slots = 0, haunted = 0, marks = 0, create = 0;
			for (BlockPos pos : BlockPos.iterate(far.getX() - 85, ground - 1, far.getZ() - 85, far.getX() + 85, ground + 24, far.getZ() + 85)) {
				var entity = world.getBlockEntity(pos);
				create += net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(pos).getBlock()).getNamespace().equals("create") ? 1 : 0;
				if (entity instanceof SlotMachineEntity slot) {
					slots++;
					haunted += slot.haunted ? 1 : 0;
				} else if (entity instanceof LandmarkBlock.Landmark) {
					marks++;
				}
			}
			context.assertTrue(slots > 20 && haunted == 2 && marks == 8, "slots " + slots + ", mimics " + haunted + ", landmarks " + marks);
			boolean loaded = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("create");
			context.assertTrue(loaded ? create > 20 : create == 0, "create " + loaded + " but " + create + " create blocks");
			world.getEntitiesByClass(CasinoMob.class, area, e -> true).forEach(LivingEntity::discard);
			context.complete();
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "mimic", tickLimit = 700)
	public void hauntedSlotWakesAndFights(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		ServerWorld world = context.getWorld();
		BlockPos at = new BlockPos(4, 1, 5), abs = context.getAbsolutePos(at);
		context.setBlockState(at, CasinoBlocks.SLOT_MACHINE.getDefaultState());
		((SlotMachineEntity) world.getBlockEntity(abs)).haunted = true;
		context.getBlockState(at).onUse(world, player, Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(abs), Direction.NORTH, abs, false));
		List<JackpotMimicEntity> found = world.getEntitiesByClass(JackpotMimicEntity.class, player.getBoundingBox().expand(12), e -> true);
		check(context, player, found.size() == 1 && context.getBlockState(at).isAir(), "the slot should stand up");
		JackpotMimicEntity mimic = found.get(0);
		check(context, player, Magnetics.isBoss(mimic) && !mimic.damage(world.getDamageSources().playerAttack(player), 10), "it should be safe while waking");
		var seen = new HashSet<Integer>();
		for (int t = 40; t < 560; t++) {
			context.runAtTick(t, () -> {
				if (player.interactionManager.getGameMode() == GameMode.CREATIVE) {
					player.changeGameMode(GameMode.SURVIVAL);
				}
				player.setHealth(20);
				Vec3d spot = context.getAbsolute(new Vec3d(4, 1, 1));
				player.refreshPositionAndAngles(spot.x, spot.y, spot.z, 0, 0);
				mimic.setTarget(player);
				if (mimic.isAlive()) {
					mimic.setHealth(mimic.getMaxHealth());
					seen.add(mimic.action());
				}
			});
		}
		context.runAtTick(570, () -> {
			check(context, player, seen.contains(JackpotMimicEntity.SPIN) && seen.contains(JackpotMimicEntity.TIRED) && seen.size() >= 5, "it should spin, attack and tire: " + seen);
			mimic.act(0);
			for (int i = 0; i < 60 && mimic.isAlive(); i++) {
				mimic.timeUntilRegen = 0;
				mimic.damage(world.getDamageSources().playerAttack(player), 30);
			}
			check(context, player, !mimic.isAlive(), "it should die");
			long gear = world.getEntitiesByClass(ItemEntity.class, mimic.getBoundingBox().expand(12), e -> e.getStack().getItem() instanceof GearItem).size();
			check(context, player, gear >= 1, "it should drop gear, got " + gear);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "slots", tickLimit = 200)
	public void slotMachinePays(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1);
		BlockPos at = new BlockPos(4, 1, 5), abs = context.getAbsolutePos(at);
		context.setBlockState(at, CasinoBlocks.SLOT_MACHINE.getDefaultState());
		SlotMachineEntity slot = (SlotMachineEntity) context.getWorld().getBlockEntity(abs);
		slot.spin(player, 1);
		context.runAtTick(SlotMachineEntity.SPIN_TICKS + 4, () -> {
			int pieces = context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(10), e -> e.getStack().isOf(CasinoItems.INVITATION_PIECE)).stream().mapToInt(e -> e.getStack().getCount()).sum();
			check(context, player, !slot.spinning() && pieces == 4 && slot.reel[0] % 6 == 1 && slot.reel[2] % 6 == 1, "three cards should pay four pieces, got " + pieces);
			slot.spin(player, 0);
		});
		context.runAtTick(SlotMachineEntity.SPIN_TICKS * 2 + 12, () -> {
			check(context, player, context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(10), e -> e.getStack().getItem() instanceof GearItem).size() == 1, "three sevens should pay gear");
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "fuse", tickLimit = 40)
	public void threePiecesBecomeOne(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 4);
		var random = context.getWorld().random;
		BlockPos table = new BlockPos(4, 1, 4), abs = context.getAbsolutePos(table);
		context.setBlockState(table, CasinoBlocks.DEALER_TABLE.getDefaultState());
		player.setSneaking(true);
		BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false);
		int rose = 0;
		for (int i = 0; i < 60; i++) {
			player.getInventory().clear();
			player.setStackInHand(Hand.MAIN_HAND, CasinoItems.GLOVES.rolled(GearRarity.COMMON, random));
			player.getInventory().setStack(3, CasinoItems.BAND.rolled(GearRarity.COMMON, random));
			player.getInventory().setStack(4, CasinoItems.BAND.rolled(GearRarity.RARE, random));
			context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
			check(context, player, player.getInventory().getStack(3).getItem() instanceof GearItem, "two commons are not enough");
			player.getInventory().setStack(5, CasinoItems.GLOVES.rolled(GearRarity.COMMON, random));
			context.getBlockState(table).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
			GearData made = GearData.read(player.getMainHandStack());
			check(context, player, player.getInventory().getStack(3).isEmpty() && player.getInventory().getStack(5).isEmpty() && !player.getInventory().getStack(4).isEmpty() && made.options().size() == made.rarity().options, "three commons should become one");
			rose += made.rarity() == GearRarity.RARE ? 1 : 0;
		}
		check(context, player, rose > 12 && rose < 55, "about half should rise, got " + rose);
		finish(context, player);
	}
}
