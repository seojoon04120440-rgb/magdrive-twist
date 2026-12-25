package com.trick_casino.test;

import static com.trick_casino.test.CasinoGameTest.check;
import static com.trick_casino.test.CasinoGameTest.finish;
import static com.trick_casino.test.CasinoGameTest.player;

import com.magdrive_twist.combat.Magnetics;
import com.trick_casino.CasinoMod;
import com.trick_casino.boss.GolemMove;
import com.trick_casino.boss.JokerMove;
import com.trick_casino.boss.Marks;
import com.trick_casino.boss.PuppeteerMove;
import com.trick_casino.dungeon.Run;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.CubeGolemEntity;
import com.trick_casino.entity.CubeletEntity;
import com.trick_casino.entity.JokerEntity;
import com.trick_casino.entity.PuppetEntity;
import com.trick_casino.entity.PuppeteerEntity;
import com.trick_casino.item.BossCardItem;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import java.util.List;
import java.util.function.IntUnaryOperator;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;

/** 폐공장, 극장, 조커. */
public class TroupeGameTest implements FabricGameTest {
	private static void moves(TestContext context, CasinoBoss boss, int count, IntUnaryOperator strike, IntUnaryOperator total) {
		ServerPlayerEntity player = player(context, 4, 1);
		context.runAtTick(5, () -> CasinoBoss.summon(boss, context.getAbsolute(new Vec3d(4, 1, 5)), 180, 2));
		int at = 95;
		for (int id = CasinoBoss.FALL + 1; id < count; id++) {
			int move = id;
			context.runAtTick(at, () -> {
				player.changeGameMode(GameMode.SURVIVAL);
				player.setHealth(player.getMaxHealth());
				Vec3d spot = context.getAbsolute(new Vec3d(4, 1, 1)), home = context.getAbsolute(new Vec3d(4, 1, 5));
				player.refreshPositionAndAngles(spot.x, spot.y, spot.z, 0, 0);
				boss.requestTeleport(home.x, home.y, home.z);
				boss.setTarget(player);
				boss.act(move);
			});
			context.runAtTick(at + strike.applyAsInt(id) - 1, () -> check(context, player, boss.isAlive() && boss.action() == move, boss.getType() + " should be in move " + move + " but is in " + boss.action()));
			at += total.applyAsInt(id) + 4;
		}
		context.runAtTick(at, () -> {
			for (int i = 0; i < 50; i++) {
				boss.shaken(10);
			}
			check(context, player, boss.kneeling() && Marks.count(boss) == 0 && Magnetics.isBoss(boss), "it should kneel, is in " + boss.action());
			boss.act(0);
			boss.setHealth(1f);
			boss.timeUntilRegen = 0;
			boss.damage(context.getWorld().getDamageSources().playerAttack(player), 80);
			check(context, player, !boss.isAlive(), "it should fall");
		});
		context.runAtTick(at + 90, () -> {
			Item shard = boss instanceof CubeGolemEntity ? CasinoItems.CUBE_SHARD : boss instanceof PuppeteerEntity ? CasinoItems.PUPPET_SHARD : CasinoItems.JOKER_LACQUER;
			List<ItemStack> loot = context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(40), e -> true).stream().map(ItemEntity::getStack).toList();
			check(context, player, loot.stream().anyMatch(s -> s.isOf(shard)), "the trophy is missing: " + loot);
			context.getWorld().getEntitiesByClass(ItemEntity.class, player.getBoundingBox().expand(40), e -> true).forEach(ItemEntity::discard);
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cubegolem", tickLimit = 1300)
	public void cubeGolemUsesEveryMove(TestContext context) {
		moves(context, new CubeGolemEntity(CasinoEntities.CUBE_GOLEM, context.getWorld()), GolemMove.values().length, id -> GolemMove.byId(id).strike, id -> GolemMove.byId(id).total);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "puppeteer", tickLimit = 1300)
	public void puppeteerUsesEveryMove(TestContext context) {
		moves(context, new PuppeteerEntity(CasinoEntities.PUPPETEER, context.getWorld()), PuppeteerMove.values().length, id -> PuppeteerMove.byId(id).strike, id -> PuppeteerMove.byId(id).total);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "jokerboss", tickLimit = 1500)
	public void jokerUsesEveryMove(TestContext context) {
		moves(context, new JokerEntity(CasinoEntities.JOKER, context.getWorld()), JokerMove.values().length, id -> JokerMove.byId(id).strike, id -> JokerMove.byId(id).total);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "jokertent", tickLimit = 2000)
	public void jokerTentCanBeCleared(TestContext context) {
		CasinoGameTest.explore(context, Run.Kind.JOKER, 0, (player, run) -> {
			check(context, player, run.stages() == 3 && run.stage() == 2, "three rooms expected, in " + run.stage() + " of " + run.stages());
			long chests = java.util.stream.StreamSupport.stream(BlockPos.iterate(run.at.add(-12, 1, 0), run.at.add(33, 1, 120)).spliterator(), false).filter(pos -> run.world.getBlockState(pos).isOf(Blocks.CHEST)).count();
			check(context, player, chests == 4, "one chest backstage and three in the ring, got " + chests);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "altar", tickLimit = 120)
	public void altarsCallTheirBoss(TestContext context) {
		ServerPlayerEntity player = player(context, 1, 6);
		player.changeGameMode(GameMode.SURVIVAL);
		int at = 2;
		for (String name : new String[] {"assembler", "stage_box"}) {
			context.runAtTick(at, () -> {
				BlockPos pos = new BlockPos(4, 1, 7), abs = context.getAbsolutePos(pos);
				context.setBlockState(pos, CasinoBlocks.DECOR.get(name));
				BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(abs), Direction.UP, abs, false);
				var bosses = new Box(abs).expand(12);
				player.setStackInHand(Hand.MAIN_HAND, new ItemStack(CasinoItems.INVITATION_PIECE));
				context.getBlockState(pos).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
				check(context, player, context.getWorld().getEntitiesByClass(CasinoBoss.class, bosses, e -> true).isEmpty(), "the wrong thing should do nothing");
				player.setStackInHand(Hand.MAIN_HAND, new ItemStack(name.equals("assembler") ? CasinoItems.UNSTABLE_CORE : CasinoItems.STAGE_TICKET, 2));
				context.getBlockState(pos).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
				context.getBlockState(pos).onUse(context.getWorld(), player, Hand.MAIN_HAND, hit);
				List<CasinoBoss> found = context.getWorld().getEntitiesByClass(CasinoBoss.class, bosses, e -> true);
				check(context, player, found.size() == 1 && player.getMainHandStack().getCount() == 1 && (name.equals("assembler") ? found.get(0) instanceof CubeGolemEntity : found.get(0) instanceof PuppeteerEntity), "one boss for one offering: " + found);
				found.forEach(LivingEntity::discard);
			});
			at += 20;
		}
		context.runAtTick(at, () -> finish(context, player));
	}

	private static void minion(TestContext context, CasinoMob mob, int action, double z, int until) {
		ServerPlayerEntity player = player(context, 4, 2);
		Vec3d at = context.getAbsolute(new Vec3d(4, 1, z));
		mob.refreshPositionAndAngles(at.x, at.y, at.z, 180, 0);
		context.runAtTick(66, () -> {
			context.getWorld().spawnEntity(mob);
			player.changeGameMode(GameMode.SURVIVAL);
			mob.setTarget(player);
			mob.act(action);
		});
		context.runAtTick(66 + until, () -> {
			check(context, player, player.getHealth() < player.getMaxHealth(), mob.getType() + " action " + action + " should hurt, it is at " + mob.getPos().subtract(player.getPos()));
			finish(context, player);
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "cubelet", tickLimit = 160)
	public void cubeletPounces(TestContext context) {
		minion(context, new CubeletEntity(CasinoEntities.CUBELET, context.getWorld()), CubeletEntity.POUNCE, 5, 24);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "puppetslash", tickLimit = 160)
	public void puppetSlashes(TestContext context) {
		minion(context, new PuppetEntity(CasinoEntities.PUPPET, context.getWorld()), PuppetEntity.SLASH, 3.6, 20);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "puppetdrop", tickLimit = 160)
	public void puppetDrops(TestContext context) {
		minion(context, new PuppetEntity(CasinoEntities.PUPPET, context.getWorld()), PuppetEntity.DROP, 6, 30);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "newcards", tickLimit = 260)
	public void newBossCardsHurtFoesOnly(TestContext context) {
		ServerPlayerEntity player = player(context, 4, 1.5);
		player.changeGameMode(GameMode.SURVIVAL);
		player.setYaw(0);
		player.setPitch(20);
		int at = 2;
		for (BossCardItem.Skill skill : new BossCardItem.Skill[] {BossCardItem.Skill.GOLEM, BossCardItem.Skill.PUPPET, BossCardItem.Skill.JOKER}) {
			MobEntity[] husk = new MobEntity[1];
			context.runAtTick(at, () -> {
				husk[0] = context.spawnMob(EntityType.HUSK, new Vec3d(4, 1, 5));
				husk[0].setAiDisabled(true);
				BossCardItem.play(player, skill);
			});
			context.runAtTick(at + 70, () -> {
				check(context, player, husk[0].getHealth() < husk[0].getMaxHealth() || !husk[0].isAlive(), skill + " should hurt the husk");
				check(context, player, player.getHealth() == player.getMaxHealth(), skill + " should not hurt me");
				husk[0].discard();
			});
			at += 80;
		}
		context.runAtTick(at, () -> finish(context, player));
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "troupedata")
	public void dataIsThere(TestContext context) {
		ServerWorld world = context.getWorld();
		for (String recipe : new String[] {"unstable_core", "stage_ticket", "blueprint", "playbill", "joker_mask"}) {
			context.assertTrue(world.getRecipeManager().get(CasinoMod.id(recipe)).isPresent(), recipe + " recipe should load");
		}
		for (String table : new String[] {"entities/cubelet", "entities/puppet", "entities/cube_golem", "entities/puppeteer", "entities/joker", "chests/factory", "chests/factory_vault", "chests/theatre", "chests/theatre_vault", "chests/joker", "blocks/assembler", "blocks/steel_stairs"}) {
			context.assertTrue(world.getServer().getLootManager().getLootTable(CasinoMod.id(table)) != net.minecraft.loot.LootTable.EMPTY, table + " should load");
		}
		context.complete();
	}

	/** 우리 건물은 한 묶음에서만 나오고, 서로 멀리 떨어진다. */
	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "troupedata")
	public void buildingsKeepTheirDistance(TestContext context) {
		var sets = context.getWorld().getRegistryManager().get(RegistryKeys.STRUCTURE_SET);
		List<net.minecraft.util.Identifier> ours = sets.getIds().stream().filter(id -> id.getNamespace().equals("trick_casino")).toList();
		context.assertTrue(ours.size() == 1, "one shared set expected: " + ours);
		var set = sets.get(ours.get(0));
		var spread = (net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement) set.placement();
		context.assertTrue(set.structures().size() == 3 && spread.getSpacing() >= 64 && spread.getSeparation() >= 32, "three buildings, far apart: " + set.structures().size() + ", " + spread.getSpacing() + "/" + spread.getSeparation());
		context.complete();
	}

	private static void grow(TestContext context, String name, String altar, int offset) {
		ServerWorld world = context.getWorld();
		BlockPos far = context.getAbsolutePos(BlockPos.ORIGIN).add(-400, 0, offset);
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				world.setChunkForced((far.getX() >> 4) + x, (far.getZ() >> 4) + z, true);
			}
		}
		context.runAtTick(60, () -> {
			var key = RegistryKey.of(RegistryKeys.STRUCTURE, CasinoMod.id(name));
			context.assertTrue(world.getRegistryManager().get(RegistryKeys.STRUCTURE).get(key).getValidBiomes().size() > 8, name + " should have biomes");
			world.getServer().getCommandManager().executeWithPrefix(world.getServer().getCommandSource().withWorld(world).withLevel(4), "place structure trick_casino:" + name + " " + far.getX() + " " + far.getY() + " " + far.getZ());
			int altars = 0, ground = world.getTopY(Heightmap.Type.WORLD_SURFACE, far.getX() + 78, far.getZ() + 78), create = 0;
			for (BlockPos pos : BlockPos.iterate(far.getX() - 75, ground - 1, far.getZ() - 75, far.getX() + 75, ground + 16, far.getZ() + 75)) {
				var state = world.getBlockState(pos);
				altars += state.isOf(CasinoBlocks.DECOR.get(altar)) ? 1 : 0;
				create += net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getNamespace().equals("create") ? 1 : 0;
			}
			var area = new Box(far).expand(80, 60, 80);
			int mobs = world.getEntitiesByClass(CasinoMob.class, area, e -> true).size();
			boolean loaded = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("create");
			context.assertTrue(altars == 1 && mobs >= 10, name + ": altars " + altars + ", mobs " + mobs);
			context.assertTrue(loaded ? create > 10 : create == 0, "create " + loaded + " but " + create + " create blocks");
			world.getEntitiesByClass(CasinoMob.class, area, e -> true).forEach(LivingEntity::discard);
			context.complete();
		});
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "zfactory", tickLimit = 200)
	public void theWorldCanGrowAFactory(TestContext context) {
		grow(context, "factory", "assembler", 400);
	}

	@GameTest(templateName = EMPTY_STRUCTURE, batchId = "ztheatre", tickLimit = 200)
	public void theWorldCanGrowATheatre(TestContext context) {
		grow(context, "theatre", "stage_box", -400);
	}
}
