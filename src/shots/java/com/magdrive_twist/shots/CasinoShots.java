package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.trick_casino.boss.DealerMove;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoItems;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;

/** 카지노를 찍는 순서: 몹 세 종, 딜러의 기술, 장비, 건물. */
final class CasinoShots {
	private CasinoShots() {
	}

	private static void server(MinecraftClient c, Runnable run) {
		c.getServer().execute(run);
	}

	private static void mobs(MinecraftClient c, Consumer<CasinoMob> action) {
		server(c, () -> serverPlayer(c).getWorld().getEntitiesByClass(CasinoMob.class, serverPlayer(c).getBoundingBox().expand(60), m -> true).forEach(action));
	}

	private static void clean(MinecraftClient c) {
		mobs(c, m -> m.discard());
		command(c, "kill @e[type=item]");
	}

	private static void go(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
		command(c, "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
	}

	private static void gear(MinecraftClient c, int rarity) {
		server(c, () -> {
			var player = serverPlayer(c);
			GearInventory.of(player).setStack(0, rarity < 0 ? ItemStack.EMPTY : CasinoItems.GLOVES.rolled(GearRarity.byId(rarity), player.getRandom()));
			GearInventory.of(player).setStack(1, rarity < 0 ? ItemStack.EMPTY : CasinoItems.BAND.rolled(GearRarity.byId(rarity), player.getRandom()));
		});
	}

	private static void move(ShotRunner r, int at, int phase, DealerMove move, int ticks, String name) {
		r.at(at, c -> {
			go(c, 0.5, -60, 0.5, 0, 4);
			mobs(c, m -> {
				if (m instanceof DealerEntity dealer) {
					dealer.setHealth(dealer.getMaxHealth() * (phase == 1 ? 1f : phase == 2 ? 0.6f : 0.3f));
					dealer.requestTeleport(0.5, -60, 8.5);
					dealer.setTarget(serverPlayer(c));
					dealer.setYaw(180);
					dealer.bodyYaw = dealer.headYaw = 180;
					dealer.act(move.ordinal());
				} else {
					m.discard();
				}
			});
			r.record(ticks, name);
		});
	}

	private static Vec3d home;

	/** 탐험의 다음 방으로. */
	private static void step(MinecraftClient c, int side, float yaw) {
		server(c, () -> {
			var run = com.trick_casino.dungeon.Dungeons.of(serverPlayer(c));
			if (run.open()) {
				Vec3d next = run.threshold(run.stage(), side);
				serverPlayer(c).networkHandler.requestTeleport(next.x, next.y, next.z, yaw, 4);
			}
		});
	}

	private static void rush(MinecraftClient c) {
		server(c, () -> com.trick_casino.dungeon.Dungeons.of(serverPlayer(c)).rush());
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "advancement grant @s everything", "recipe give @s *", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:saturation infinite 0 true", "forceload add 90 90 160 190"}) {
				command(c, s);
			}
			go(c, 0.5, -60, 0.5, 0, 6);
		});
		r.at(40, c -> {
			c.getServer().getRegistryManager().streamAllRegistries().filter(e -> !e.value().getLifecycle().equals(com.mojang.serialization.Lifecycle.stable())).forEach(e -> System.out.println("LIFECYCLE unstable " + e.key().getValue()));
			System.out.println("LIFECYCLE " + c.getServer().getSaveProperties().getLifecycle() + " " + c.getServer().getWorld(com.trick_casino.dungeon.Dungeons.UNDERGROUND));
			c.getToastManager().clear();
			command(c, "gamemode survival");
			command(c, "item replace entity @s weapon.mainhand with magdrive_twist:magdrive_cube");
			server(c, () -> com.trick_casino.dungeon.Dungeons.start(com.trick_casino.dungeon.Run.Kind.VIP, serverPlayer(c)));
		});
		r.at(100, c -> shot(c, "00_lobby"));
		for (int i = 0; i < 6; i++) {
			int n = i, at = 110 + i * 70;
			r.at(at, c -> step(c, n % 2, n % 2 == 0 ? -12 : 12));
			if (n < 5) {
				r.at(at + 36, c -> shot(c, String.format("1%d_room", n)));
				r.at(at + 38, CasinoShots::rush);
			}
		}
		r.at(485, c -> r.record(64, "20_keeper"));
		int[] vault = {6, 7, 8, 9, 10, 11, 3};
		for (int i = 0; i < vault.length; i++) {
			int n = i;
			r.at(560 + i * 100, c -> {
				server(c, () -> {
					var run = com.trick_casino.dungeon.Dungeons.of(serverPlayer(c));
					run.foes().forEach(foe -> {
						if (!(foe instanceof com.trick_casino.entity.CasinoBoss)) {
							return;
						}
						if (n == 0) {
							home = foe.getPos();
						}
						// 앞 기술에서 멀리 달려갔을 수 있으니 방 가운데로 되돌린다
						foe.refreshPositionAndAngles(home.x, home.y, home.z, 180, 0);
						serverPlayer(c).networkHandler.requestTeleport(home.x, home.y, home.z - 7.5, 0, 0);
						foe.setYaw(180);
						((CasinoMob) foe).setTarget(serverPlayer(c));
						((CasinoMob) foe).act(vault[n]);
					});
				});
				r.record(94, "21_vault_" + n);
			});
		}
		r.at(1270, c -> server(c, () -> {
			var run = com.trick_casino.dungeon.Dungeons.of(serverPlayer(c));
			run.foes().forEach(net.minecraft.entity.LivingEntity::kill);
		}));
		r.at(1372, c -> shot(c, "30_reward"));
		r.at(1380, c -> {
			server(c, () -> com.trick_casino.dungeon.Dungeons.panel(serverPlayer(c)));
			command(c, "time set 15000");
		});
		// 유령 열차
		r.at(1410, c -> {
			go(c, 0.5, -60, 0.5, 0, -4);
			server(c, () -> com.trick_casino.entity.GhostTrainEntity.arrive(serverPlayer(c).getServerWorld(), serverPlayer(c)));
		});
		r.at(1430, c -> {
			go(c, 14, -60, -22, 40, -6);
			r.record(170, "40_train");
		});
		r.at(1610, c -> {
			go(c, 0.5, -60, -4, -20, -4);
		});
		r.at(1632, c -> shot(c, "41_train_stopped"));
		r.at(1636, c -> server(c, () -> com.trick_casino.dungeon.Dungeons.start(com.trick_casino.dungeon.Run.Kind.TRAIN, serverPlayer(c))));
		r.at(1690, c -> r.record(20, "42_car1"));
		for (int i = 0; i < 4; i++) {
			int n = i, at = 1715 + i * 75;
			r.at(at, c -> step(c, 0, 0));
			if (n < 3) {
				r.at(at + 36, c -> shot(c, String.format("5%d_car", n)));
				r.at(at + 38, CasinoShots::rush);
			}
		}
		r.at(1965, c -> r.record(75, "60_conductor"));
		int[] ghost = {6, 7, 8, 9, 11, 3};
		for (int i = 0; i < ghost.length; i++) {
			int n = i;
			r.at(2045 + i * 100, c -> {
				server(c, () -> com.trick_casino.dungeon.Dungeons.of(serverPlayer(c)).foes().forEach(foe -> {
					serverPlayer(c).networkHandler.requestTeleport(foe.getX(), foe.getY(), foe.getZ() - 6, 0, 0);
					foe.setYaw(180);
					((CasinoMob) foe).setTarget(serverPlayer(c));
					((CasinoMob) foe).act(ghost[n]);
				}));
				r.record(94, "61_ghost_" + n);
			});
		}
		r.at(2660, MinecraftClient::scheduleStop);
	}
}
