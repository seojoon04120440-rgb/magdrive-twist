package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.magdrive_twist.momentum.MomentumCore;
import com.trick_casino.boss.DealerMove;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoItems;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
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

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "gamerule doMobLoot false", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:saturation infinite 0 true"}) {
				command(c, s);
			}
			go(c, 0.5, -60, 0.5, 0, 6);
		});
		// 줄 서기
		r.at(50, c -> {
			c.inGameHud.getChatHud().clear(true);
			command(c, "summon trick_casino:card_soldier -2.6 -60 4.4 {NoAI:1b,Silent:1b,Rotation:[165f,0f],Look:12}");
			command(c, "summon trick_casino:card_soldier -1.1 -60 4.0 {NoAI:1b,Silent:1b,Rotation:[172f,0f],Look:77}");
			command(c, "summon trick_casino:dice_bomb 0.4 -60 3.6 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
			command(c, "summon trick_casino:chip_golem 2.3 -60 5.0 {NoAI:1b,Silent:1b,Rotation:[195f,0f],Look:3}");
		});
		r.at(75, c -> shot(c, "01_mobs"));
		r.at(80, CasinoShots::clean);
		r.at(82, c -> {
			command(c, "gamemode survival");
			command(c, "summon trick_casino:card_soldier -1.0 -60 3.4 {Look:0,Rotation:[180f,0f]}");
			command(c, "summon trick_casino:card_soldier 2.6 -60 7.0 {Look:128,Rotation:[180f,0f]}");
		});
		r.at(100, c -> {
			mobs(c, m -> m.act(((CardSoldierEntity) m).red() ? CardSoldierEntity.TOSS : CardSoldierEntity.THRUST));
			r.record(34, "02_soldiers");
		});
		r.at(140, c -> {
			clean(c);
			go(c, 0.5, -60, 0.5, 0, 12);
			command(c, "summon trick_casino:chip_golem 0.5 -60 5.2 {Look:4,Rotation:[180f,0f]}");
		});
		r.at(160, c -> {
			mobs(c, m -> m.act(ChipGolemEntity.SLAM));
			r.record(44, "03_golem");
		});
		r.at(210, c -> {
			clean(c);
			go(c, 0.5, -60, 0.5, 0, 14);
			command(c, "summon trick_casino:dice_bomb 0.5 -60 7.5 {Rotation:[180f,0f]}");
		});
		r.at(216, c -> r.record(100, "04_dice"));
		// 딜러
		r.at(330, c -> {
			clean(c);
			command(c, "effect give @s minecraft:instant_health 1 4 true");
			go(c, 0.5, -60, 0.5, 0, 0);
			command(c, "setblock 0 -60 12 trick_casino:dealer_table");
			server(c, () -> DealerEntity.summon(serverPlayer(c).getServerWorld(), new Vec3d(0.5, -60, 5.5), 180, false));
			r.record(70, "05_bow");
		});
		move(r, 410, 1, DealerMove.FAN, 40, "06_fan");
		move(r, 470, 1, DealerMove.RAIN, 60, "07_rain");
		move(r, 540, 1, DealerMove.VANISH, 24, "08_vanish");
		r.at(575, c -> mobs(c, m -> m.setHealth(m.getMaxHealth() * 0.6f)));
		r.at(577, c -> {
			go(c, 0.5, -60, 0.5, 0, 0);
			mobs(c, m -> m.requestTeleport(0.5, -60, 7.5));
			r.record(60, "09_shift");
		});
		move(r, 650, 2, DealerMove.DROP, 60, "10_drop");
		move(r, 720, 2, DealerMove.ROLL, 50, "11_roll");
		move(r, 780, 2, DealerMove.CALL, 44, "12_call");
		r.at(830, c -> mobs(c, m -> m.setHealth(m.getMaxHealth() * 0.3f)));
		move(r, 910, 3, DealerMove.DASH, 50, "13_dash");
		move(r, 975, 3, DealerMove.SPIN, 100, "14_spin");
		move(r, 1090, 3, DealerMove.STAGGER, 40, "15_stagger");
		r.at(1140, c -> {
			go(c, 0.5, -60, 0.5, 0, 6);
			mobs(c, m -> {
				m.requestTeleport(0.5, -60, 6.5);
				m.setHealth(1);
				m.damage(m.getWorld().getDamageSources().playerAttack(serverPlayer(c)), 60);
			});
			r.record(70, "16_fall");
		});
		// 장비: 등급별 아이템, 손, 화면
		r.at(1230, c -> {
			clean(c);
			command(c, "gamemode creative");
			command(c, "setblock 0 -60 12 air");
			go(c, 0.5, -60, 0.5, 0, 8);
			gear(c, 3);
			command(c, "item replace entity @s hotbar.0 with magdrive_twist:magdrive_cube");
			command(c, "item replace entity @s hotbar.1 with cardistry_deck:cardistry_deck{Finish:1}");
			command(c, "item replace entity @s hotbar.2 with flipping_balisong:flipping_balisong{Finish:2}");
			command(c, "item replace entity @s hotbar.3 with magdrive_twist:magdrive_cube{Finish:1}");
			command(c, "item replace entity @s hotbar.4 with trick_yoyo:trick_yoyo{Finish:2}");
			for (int i = 0; i < 4; i++) {
				command(c, "item replace entity @s hotbar." + (i + 5) + " with trick_casino:" + (i % 2 == 0 ? "gloves" : "band") + "{Rarity:" + i + "}");
			}
			c.player.getInventory().selectedSlot = 0;
		});
		r.at(1260, c -> shot(c, "17_gloves_cube"));
		r.at(1262, c -> c.player.getInventory().selectedSlot = 1);
		r.at(1285, c -> shot(c, "18_gloves_deck"));
		r.at(1287, c -> c.player.getInventory().selectedSlot = 2);
		r.at(1310, c -> shot(c, "19_gloves_knife"));
		r.at(1312, c -> c.player.getInventory().selectedSlot = 3);
		r.at(1335, c -> shot(c, "20_all_in_cube"));
		r.at(1337, c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
		r.at(1360, c -> shot(c, "21_tp_gloves"));
		r.at(1364, c -> {
			c.options.setPerspective(Perspective.FIRST_PERSON);
			server(c, () -> CasinoPackets.openGear(serverPlayer(c)));
		});
		r.at(1376, c -> shot(c, "22_screen"));
		r.at(1380, c -> c.setScreen(new CreativeInventoryScreen(c.player, c.player.networkHandler.getEnabledFeatures(), true)));
		r.at(1390, CasinoShots::tab);
		r.at(1402, c -> shot(c, "23_tab"));
		r.at(1406, c -> c.setScreen(null));
		// 테이블과 떨어진 물건
		r.at(1410, c -> {
			command(c, "setblock 0 -60 3 trick_casino:dealer_table");
			go(c, 0.5, -60, 1.0, 0, 38);
			String[] items = {"invitation", "golden_invitation", "invitation_piece", "flyer", "all_in_lacquer"};
			for (int i = 0; i < items.length; i++) {
				command(c, "summon item " + (-1.7 + i * 1.1) + " -59.4 4.6 {Item:{id:\"trick_casino:" + items[i] + "\",Count:1b},PickupDelay:32767}");
			}
		});
		r.at(1440, c -> shot(c, "24_table"));
		// 건물
		r.at(1450, c -> {
			command(c, "setblock 0 -60 3 air");
			command(c, "kill @e[type=item]");
			command(c, "forceload add 90 90 140 170");
			command(c, "gamemode spectator");
			go(c, 118.5, -50, 72, 0, 12);
		});
		r.at(1500, c -> command(c, "place template trick_casino:casino_1 100 -61 100"));
		r.at(1560, c -> {
			c.options.hudHidden = true;
			shot(c, "25_front");
			go(c, 80, -30, 80, -40, 30);
		});
		r.at(1600, c -> {
			shot(c, "26_above");
			go(c, 118.5, -56, 104, 0, 8);
		});
		r.at(1650, c -> {
			shot(c, "27_hall");
			go(c, 131, -56, 126, 40, 14);
		});
		r.at(1690, c -> {
			shot(c, "28_tables");
			go(c, 118.5, -55, 140, 0, 14);
		});
		r.at(1730, c -> {
			shot(c, "29_boss_room");
			command(c, "time set 18000");
			go(c, 112, -55, 80, -15, 2);
		});
		r.at(1790, c -> {
			shot(c, "30_night");
			c.options.hudHidden = false;
		});
		r.at(1800, MinecraftClient::scheduleStop);
	}

	private static void tab(MinecraftClient c) {
		try {
			if (c.currentScreen instanceof CreativeInventoryScreen screen) {
				for (int page = 0; page < 4; page++) {
					var group = Registries.ITEM_GROUP.get(com.cardistry_deck.registry.ModItemGroups.MAIN);
					var set = List.of(CreativeInventoryScreen.class.getDeclaredMethods()).stream().filter(m -> m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.item.ItemGroup.class && m.getReturnType() == void.class).findFirst().orElseThrow();
					set.setAccessible(true);
					set.invoke(screen, group);
					break;
				}
			}
		} catch (ReflectiveOperationException e) {
			throw new RuntimeException(e);
		}
	}
}
