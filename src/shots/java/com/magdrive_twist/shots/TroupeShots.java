package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.trick_casino.boss.GolemMove;
import com.trick_casino.boss.JokerMove;
import com.trick_casino.boss.PuppeteerMove;
import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.dungeon.Run;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.registry.CasinoEntities;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/** 1.12.0: 폐공장과 큐브 골렘, 극장과 인형술사, 조커의 천막. */
final class TroupeShots {
	private static Vec3d home = Vec3d.ZERO;

	private TroupeShots() {
	}

	private static void server(MinecraftClient c, Runnable run) {
		c.getServer().execute(run);
	}

	private static void go(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
		command(c, "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
	}

	/** 자리를 잡고 두 번 찍는다. */
	private static int view(ShotRunner r, int at, String name, double x, double y, double z, float yaw, float pitch) {
		r.at(at, c -> go(c, x, y, z, yaw, pitch));
		r.at(at + 24, c -> shot(c, name));
		return at + 28;
	}

	private static CasinoBoss boss(MinecraftClient c) {
		var found = serverPlayer(c).getWorld().getEntitiesByClass(CasinoBoss.class, serverPlayer(c).getBoundingBox().expand(48), e -> e.isAlive());
		return found.isEmpty() ? null : found.get(0);
	}

	/** 보스의 기술을 차례로 녹화한다. */
	private static int fight(ShotRunner r, int at, String name, int count, IntUnaryOperator total, double back) {
		for (int id = CasinoBoss.FALL + 1; id < count + 1; id++) {
			int move = id == count ? CasinoBoss.STAGGER : id, long_ = id == count ? 40 : Math.min(150, total.applyAsInt(id) + 8);
			r.at(at, c -> {
				server(c, () -> {
					CasinoBoss boss = boss(c);
					if (boss == null) {
						return;
					}
					boss.refreshPositionAndAngles(home.x, home.y, home.z, 180, 0);
					serverPlayer(c).networkHandler.requestTeleport(home.x + 0.8, home.y, home.z - back, 5, 0);
					boss.setYaw(180);
					boss.setTarget(serverPlayer(c));
					boss.act(move);
				});
				r.record(long_, name + String.format("_%02d", move));
			});
			at += long_ + 5;
		}
		return at;
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "advancement grant @s everything", "recipe give @s *", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:saturation infinite 0 true", "forceload add 0 30 150 115"}) {
				command(c, s);
			}
			go(c, 19.5, -56, 18, 0, -6);
		});
		r.at(60, c -> {
			c.getToastManager().clear();
			command(c, "place template trick_casino:factory_1 0 -61 40");
			command(c, "place template trick_casino:theatre_1 90 -61 40");
			command(c, "gamemode spectator");
			command(c, "item replace entity @s weapon.mainhand with magdrive_twist:magdrive_cube");
		});
		int at = 110;
		at = view(r, at, "00_factory", 19.5, -54, 14, 0, -4);
		at = view(r, at, "01_factory_side", -22, -48, 22, -38, 10);
		at = view(r, at, "02_line", 19.5, -58, 50, 0, 0);
		at = view(r, at, "03_line_low", 30, -58.5, 78, 150, 0);
		at = view(r, at, "04_arena", 19.5, -57, 80, 0, 0);
		int mobs = at;
		r.at(mobs, c -> {
			command(c, "kill @e[type=trick_casino:cubelet]");
			command(c, "gamemode survival");
			go(c, 19.5, -60, 56, 0, 6);
			for (int i = -1; i <= 1; i++) {
				command(c, "summon trick_casino:cubelet " + (19.5 + i * 1.6) + " -60 62 {Rotation:[180f,0f]}");
			}
		});
		r.at(mobs + 6, c -> r.record(60, "05_cubelet"));
		at = mobs + 72;
		r.at(at, c -> {
			command(c, "kill @e[type=trick_casino:cubelet]");
			command(c, "kill @e[type=item]");
			go(c, 19.5, -60, 84, 0, 0);
			home = new Vec3d(19.5, -60, 91.5);
			server(c, () -> CasinoBoss.summon(new com.trick_casino.entity.CubeGolemEntity(CasinoEntities.CUBE_GOLEM, serverPlayer(c).getWorld()), home, 180, 0));
			r.record(60, "10_golem");
		});
		at = fight(r, at + 90, "10_golem", GolemMove.values().length, id -> GolemMove.byId(id).total, 8);
		r.at(at, c -> {
			server(c, () -> boss(c).discard());
			command(c, "gamemode spectator");
		});
		at = view(r, at + 4, "20_theatre", 110.5, -54, 14, 0, -4);
		at = view(r, at, "21_lobby", 110.5, -58.5, 48, 25, -4);
		at = view(r, at, "22_hall", 110.5, -58, 57, 0, -8);
		at = view(r, at, "23_balcony", 100, -52, 58, -30, 6);
		at = view(r, at, "24_stage", 110.5, -57, 86, 0, -6);
		int dolls = at;
		r.at(dolls, c -> {
			command(c, "kill @e[type=trick_casino:puppet]");
			command(c, "gamemode survival");
			go(c, 110.5, -59, 88, 0, 4);
			for (int i = -1; i <= 1; i++) {
				command(c, "summon trick_casino:puppet " + (110.5 + i * 1.8) + " -59 94 {Rotation:[180f,0f]}");
			}
		});
		r.at(dolls + 6, c -> r.record(70, "25_puppet"));
		at = dolls + 82;
		r.at(at, c -> {
			command(c, "kill @e[type=trick_casino:puppet]");
			command(c, "kill @e[type=item]");
			go(c, 110.5, -59, 85, 0, 0);
			home = new Vec3d(110.5, -59, 92.5);
			server(c, () -> CasinoBoss.summon(new com.trick_casino.entity.PuppeteerEntity(CasinoEntities.PUPPETEER, serverPlayer(c).getWorld()), home, 180, 0));
			r.record(60, "30_puppeteer");
		});
		at = fight(r, at + 90, "30_puppeteer", PuppeteerMove.values().length, id -> PuppeteerMove.byId(id).total, 7);
		r.at(at, c -> server(c, () -> {
			boss(c).discard();
			Dungeons.start(Run.Kind.JOKER, serverPlayer(c));
		}));
		r.at(at + 60, c -> shot(c, "40_tent"));
		for (int i = 0; i < 2; i++) {
			r.at(at + 66 + i * 70, c -> server(c, () -> {
				var run = Dungeons.of(serverPlayer(c));
				if (run.open()) {
					Vec3d next = run.threshold(run.stage(), 0);
					serverPlayer(c).networkHandler.requestTeleport(next.x, next.y, next.z, 0, 2);
				}
			}));
		}
		r.at(at + 104, c -> shot(c, "41_backstage"));
		r.at(at + 108, c -> server(c, () -> Dungeons.of(serverPlayer(c)).rush()));
		at += 175;
		r.at(at, c -> r.record(80, "50_joker"));
		r.at(at + 84, c -> server(c, () -> home = boss(c) == null ? home : boss(c).getPos()));
		at = fight(r, at + 90, "50_joker", JokerMove.values().length, id -> JokerMove.byId(id).total, 7.5);
		r.at(at, c -> server(c, () -> Dungeons.of(serverPlayer(c)).foes().forEach(net.minecraft.entity.LivingEntity::kill)));
		r.at(at + 110, c -> shot(c, "60_reward"));
		r.at(at + 116, MinecraftClient::scheduleStop);
	}
}
