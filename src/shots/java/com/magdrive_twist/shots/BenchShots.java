package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.registry.CasinoEntities;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** 장면마다 한 프레임이 얼마나 걸리는지 잰다. 고치기 전과 뒤를 같은 자리에서 견준다. */
final class BenchShots {
	private static long frames, spent, began, entities, entered;
	private static int at = 20;

	private BenchShots() {
	}

	private static void scene(ShotRunner r, String name, java.util.function.Consumer<MinecraftClient> set, int wait, java.util.function.Consumer<MinecraftClient> clear) {
		r.at(at, set);
		r.at(at + wait, c -> {
			frames = entities = 0;
			began = System.nanoTime();
		});
		r.at(at + wait + 80, c -> {
			spent = System.nanoTime() - began;
			System.out.printf("[bench] %-14s %6.1f ms/frame, models %6.1f ms, server tick %5.1f ms, seen %s%n", name, spent / 1e6 / Math.max(1, frames), entities / 1e6 / Math.max(1, frames), c.getServer().getTickTime(), c.worldRenderer.getEntitiesDebugString());
			shot(c, "bench_" + name);
		});
		r.at(at + wait + 84, clear);
		at += wait + 90;
	}

	private static void go(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
		command(c, "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
	}

	private static void boss(ShotRunner r, String name, java.util.function.Function<MinecraftClient, CasinoBoss> make) {
		scene(r, name, c -> {
			command(c, "gamemode survival");
			go(c, -100, -60, -100, 0, 0);
			c.getServer().execute(() -> CasinoBoss.summon(make.apply(c), new Vec3d(-100, -60, -93), 180, 0).setAiDisabled(true));
		}, 100, c -> {
			command(c, "kill @e[type=!player]");
			command(c, "gamemode spectator");
		});
	}

	static void write(ShotRunner r) {
		WorldRenderEvents.START.register(context -> frames++);
		WorldRenderEvents.BEFORE_ENTITIES.register(context -> entered = System.nanoTime());
		WorldRenderEvents.AFTER_ENTITIES.register(context -> entities += System.nanoTime() - entered);
		r.at(5, c -> {
			c.options.getViewDistance().setValue(8);
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "weather clear", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "gamemode spectator", "forceload add -110 -110 -90 -90", "forceload add 0 0 45 90"}) {
				command(c, s);
			}
			go(c, -100, -60, -100, 0, 0);
		});
		scene(r, "empty", c -> { }, 80, c -> { });
		scene(r, "golems", c -> {
			for (int i = -1; i <= 1; i++) {
				command(c, "summon trick_casino:chip_golem " + (-100 + i * 3) + " -60 -93 {NoAI:1b,Rotation:[180f,0f]}");
			}
		}, 40, c -> command(c, "kill @e[type=!player]"));
		scene(r, "troop", c -> {
			for (int i = 0; i < 12; i++) {
				command(c, "summon trick_casino:" + new String[] {"card_soldier", "cubelet", "puppet"}[i % 3] + " " + (-105 + i % 6 * 2) + " -60 " + (-92 + i / 6 * 3) + " {NoAI:1b,Rotation:[180f,0f]}");
			}
		}, 40, c -> command(c, "kill @e[type=!player]"));
		boss(r, "cube_golem", c -> new com.trick_casino.entity.CubeGolemEntity(CasinoEntities.CUBE_GOLEM, serverPlayer(c).getWorld()));
		boss(r, "joker", c -> new com.trick_casino.entity.JokerEntity(CasinoEntities.JOKER, serverPlayer(c).getWorld()));
		scene(r, "ring", c -> {
			command(c, "setblock -100 -60 -100 trick_casino:battle_ring");
			command(c, "gamemode survival");
			go(c, -100, -60, -106, 0, -5);
			c.getServer().execute(() -> {
				if (serverPlayer(c).getWorld().getBlockEntity(new net.minecraft.util.math.BlockPos(-100, -60, -100)) instanceof com.trick_casino.ring.RingEntity ring) {
					ring.start(serverPlayer(c), null);
				}
			});
		}, 200, c -> {
			command(c, "setblock -100 -60 -100 air");
			command(c, "gamemode spectator");
		});
		String[] places = {"casino_1", "factory_1", "theatre_1"};
		for (String place : places) {
			scene(r, place + "_out", c -> {
				command(c, "kill @e[type=!player]");
				command(c, "place template trick_casino:" + place + " 0 -61 0");
				go(c, 20, -52, -30, 0, 5);
			}, 240, c -> { });
			scene(r, place + "_in", c -> go(c, 20, -57, 20, 0, 0), 60, c -> { });
		}
		r.at(at + 5, MinecraftClient::scheduleStop);
	}
}
