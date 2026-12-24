package com.trick_casino.dungeon;

import com.trick_casino.CasinoMod;
import com.trick_casino.entity.GhostTrainEntity;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.registry.CasinoSounds;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 지하 VIP층과 유령 열차가 놓이는 곳. 탐험마다 멀리 떨어진 자리를 하나씩 쓴다. 안에서 쓰러져도 물건을 잃지 않고 밖으로 쫓겨난다. */
public final class Dungeons {
	public static final RegistryKey<World> UNDERGROUND = RegistryKey.of(RegistryKeys.WORLD, CasinoMod.id("underground"));
	private static final int APART = 512, HEIGHT = 64;
	private static final List<Run> RUNS = new ArrayList<>();
	/** 오늘 밤에 이미 열차가 왔는가 (며칠째 밤인지). */
	private static long night = -1;

	private Dungeons() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(Dungeons::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			RUNS.clear();
			night = -1;
		});
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			if (entity instanceof ServerPlayerEntity player && of(player) != null) {
				player.setHealth(Math.max(6, player.getMaxHealth() / 2));
				player.extinguish();
				player.sendMessage(Text.translatable("message.trick_casino.thrown_out"), false);
				leave(player);
				return false;
			}
			return true;
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			// 서버가 꺼졌다 켜지면 탐험은 사라진다. 갇히지 않게 돌려보낸다
			if (inside(handler.player.getWorld()) && of(handler.player) == null) {
				server.execute(() -> leave(handler.player));
			}
		});
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> !inside(world) || player.isCreative());
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> inside(world) && !player.isCreative() && player.getStackInHand(hand).getItem() instanceof BlockItem && !(world.getBlockState(hit.getBlockPos()).getBlock() instanceof BlockWithEntity) ? ActionResult.FAIL : ActionResult.PASS);
	}

	public static boolean inside(World world) {
		return world.getRegistryKey().equals(UNDERGROUND);
	}

	public static Run of(PlayerEntity player) {
		for (Run run : RUNS) {
			if (run.has(player)) {
				return run;
			}
		}
		return null;
	}

	/** 탐험을 시작하고 모두 안으로 옮긴다. */
	public static Run start(Run.Kind kind, List<ServerPlayerEntity> players, ServerWorld world, BlockPos base) {
		int slot = 0;
		while (true) {
			int s = slot;
			if (RUNS.stream().noneMatch(run -> run.slot == s)) {
				break;
			}
			slot++;
		}
		Run run = new Run(kind, world, base.add(slot * APART, 0, 0), slot);
		RUNS.add(run);
		Vec3d in = run.entrance();
		for (ServerPlayerEntity player : players) {
			if (of(player) != null) {
				continue;
			}
			NbtCompound home = new NbtCompound();
			home.putString("World", player.getWorld().getRegistryKey().getValue().toString());
			home.putDouble("X", player.getX());
			home.putDouble("Y", player.getY());
			home.putDouble("Z", player.getZ());
			home.putFloat("Yaw", player.getYaw());
			GearInventory.of(player).home = home;
			run.join(player);
			player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, 30, 0, false, false, false));
			player.stopRiding();
			player.fallDistance = 0;
			player.teleport(world, in.x, in.y, in.z, 0f, 0f);
		}
		world.playSound(null, in.x, in.y, in.z, switch (kind) {
			case VIP -> CasinoSounds.LIFT;
			case TRAIN -> CasinoSounds.TRAIN_WHISTLE;
			case JOKER -> CasinoSounds.JOKER_LAUGH;
		}, SoundCategory.AMBIENT, 1.3f, 1f);
		return run;
	}

	/** 게임 안에서 부르는 시작. 지하 세계가 없으면(데이터팩이 꺼졌으면) null. */
	public static Run start(Run.Kind kind, ServerPlayerEntity leader) {
		ServerWorld world = leader.getServer().getWorld(UNDERGROUND);
		if (world == null || of(leader) != null) {
			return null;
		}
		List<ServerPlayerEntity> party = leader.getServerWorld().getEntitiesByClass(ServerPlayerEntity.class, leader.getBoundingBox().expand(7), p -> p.isAlive() && !p.isSpectator());
		return start(kind, party, world, new BlockPos(0, HEIGHT, kind.ordinal() * 4096));
	}

	/** 들어오기 전의 자리로 돌려보낸다. */
	public static void leave(ServerPlayerEntity player) {
		for (Run run : RUNS) {
			run.drop(player.getUuid());
		}
		GearInventory gear = GearInventory.of(player);
		NbtCompound home = gear.home;
		gear.home = null;
		ServerWorld world = home == null ? null : player.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD, new Identifier(home.getString("World"))));
		player.fallDistance = 0;
		if (world == null) {
			ServerWorld over = player.getServer().getOverworld();
			BlockPos spawn = over.getSpawnPos();
			player.teleport(over, spawn.getX() + 0.5, over.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, spawn.getX(), spawn.getZ()), spawn.getZ() + 0.5, 0, 0);
		} else {
			player.teleport(world, home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"), home.getFloat("Yaw"), 0);
		}
	}

	/** 승강기 단추. 첫 방에서는 언제든, 마지막 방에서는 보스를 이긴 뒤에. */
	public static void panel(ServerPlayerEntity player) {
		Run run = of(player);
		if (run == null) {
			if (inside(player.getWorld())) {
				leave(player);
			}
		} else if (run.stage() == 0 || run.finished()) {
			player.getWorld().playSound(null, player.getBlockPos(), CasinoSounds.LIFT, SoundCategory.BLOCKS, 1f, 1.1f);
			leave(player);
		} else {
			player.sendMessage(Text.translatable("message.trick_casino.panel"), true);
		}
	}

	private static void tick(MinecraftServer server) {
		for (Run run : List.copyOf(RUNS)) {
			if (!run.tick()) {
				run.close();
				RUNS.remove(run);
			}
		}
		if (server.getTicks() % 600 == 300) {
			ServerWorld over = server.getOverworld();
			long time = over.getTimeOfDay() % 24000, day = over.getTimeOfDay() / 24000;
			if (time > 13400 && time < 19500 && night != day && over.random.nextInt(100) < 5) {
				List<ServerPlayerEntity> out = over.getPlayers(p -> p.isAlive() && !p.isSpectator() && over.isSkyVisible(p.getBlockPos().up()));
				if (!out.isEmpty() && GhostTrainEntity.arrive(over, out.get(over.random.nextInt(out.size()))) != null) {
					night = day;
				}
			}
		}
	}

	/** 해가 뜰 때까지 남은 틱. 너무 짧지 않게 5분은 준다. */
	public static int untilDawn(World world) {
		long time = world.getTimeOfDay() % 24000;
		return (int) Math.max(6000, 23200 - time);
	}

	public static void limit(Run run, int ticks) {
		run.limit(ticks);
	}

	/** 시험이 끝난 뒤 치우기. */
	public static void end(Run run) {
		run.close();
		RUNS.remove(run);
	}
}
