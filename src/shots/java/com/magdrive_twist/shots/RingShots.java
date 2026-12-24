package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.trick_casino.ring.RingEntity;
import com.trick_casino.ring.RingPlan;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.option.Perspective;

/** 2.0.0: 배틀 링, 새 도색, 업적 화면. */
final class RingShots {
	private static final String[] WEAPONS = {"magdrive_twist:magdrive_cube", "cardistry_deck:cardistry_deck", "trick_chip:trick_chip", "trick_yoyo:trick_yoyo", "flipping_balisong:flipping_balisong", "trick_pen:trick_pen"};

	private RingShots() {
	}

	private static void go(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
		command(c, "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
	}

	private static void ring(MinecraftClient c, java.util.function.Consumer<RingEntity> run) {
		c.getServer().execute(() -> {
			if (serverPlayer(c).getWorld().getBlockEntity(new net.minecraft.util.math.BlockPos(0, -60, 0)) instanceof RingEntity ring) {
				run.accept(ring);
			}
		});
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 13200", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "advancement grant @s everything", "recipe give @s *", "difficulty normal", "effect give @s minecraft:saturation infinite 0 true", "effect give @s minecraft:resistance infinite 3 true", "fill -14 -61 -14 14 -61 14 trick_casino:dark_marble", "fill -8 -61 -8 8 -61 8 trick_casino:deco_floor", "setblock 0 -60 0 trick_casino:battle_ring"}) {
				command(c, s);
			}
			go(c, 0.5, -60, -4.5, 0, -8);
			command(c, "gamemode survival");
			command(c, "clear @s");
			command(c, "item replace entity @s weapon.mainhand with " + WEAPONS[0]);
			for (int i = 1; i < 6; i++) {
				command(c, "item replace entity @s hotbar." + i + " with " + WEAPONS[i]);
			}
		});
		r.at(60, c -> {
			c.getToastManager().clear();
			shot(c, "00_idle");
		});
		r.at(64, c -> {
			ring(c, ring -> ring.start(serverPlayer(c), null));
			r.record(120, "01_start");
		});
		r.at(186, c -> {
			go(c, 0.5, -60, -5.5, 0, 4);
			c.options.attackKey.setPressed(true);
			r.record(420, "02_fight");
		});
		for (int i = 1; i < 6; i++) {
			int n = i;
			r.at(186 + i * 70, c -> {
				c.player.getInventory().selectedSlot = n;
				go(c, 0.5 + 4.5 * Math.sin(n * 1.1), -60, 0.5 - 4.5 * Math.cos(n * 1.1), n * 63f, 4);
			});
		}
		r.at(610, c -> {
			c.options.attackKey.setPressed(false);
			ring(c, ring -> {
				ring.score[0] = RingPlan.STARS[4] + 1240;
				ring.clock = RingPlan.SOLO_TICKS - 65;
			});
			go(c, 0.5, -60, -6.5, 0, -22);
			r.record(170, "03_finish");
		});
		r.at(790, c -> {
			go(c, 11, -53, -13, 38, 24);
			ring(c, ring -> ring.start(serverPlayer(c), null));
			command(c, "tp @s 9 -55 -11 40 18");
		});
		r.at(860, c -> shot(c, "04_wide"));
		r.at(866, c -> ring(c, ring -> ring.clock = RingPlan.SOLO_TICKS - 2));
		// 새 도색: 큐브, 발리송, 요요에 하나씩
		r.at(900, c -> {
			command(c, "time set 5000");
			command(c, "fill -9 -60 24 9 -53 24 trick_casino:noir_damask");
			for (int i = 0; i < 15; i++) {
				command(c, "setblock " + (i % 8 * 2 - 7) + " " + (i < 8 ? -60 : -57) + " 23 trick_casino:display_stand{Item:{id:\"" + WEAPONS[new int[] {0, 4, 3, 2, 5, 0, 4, 3}[i % 8]] + "\",Count:1b,tag:{Finish:" + (9 + i) + "}}}");
			}
			go(c, 0.5, -59, 14.5, 0, -6);
		});
		r.at(940, c -> r.record(60, "10_lacquers"));
		r.at(1005, c -> {
			go(c, -4, -60, 20.5, 0, 0);
			r.record(20, "11_close");
		});
		r.at(1030, c -> c.setScreen(new AdvancementsScreen(c.player.networkHandler.getAdvancementHandler())));
		r.at(1036, c -> {
			// 트릭 웨폰 탭을 고른다
			var root = c.player.networkHandler.getAdvancementHandler().getManager().get(new net.minecraft.util.Identifier("trick_casino", "trick/root"));
			c.player.networkHandler.getAdvancementHandler().selectTab(root, true);
		});
		r.at(1046, c -> shot(c, "20_deeds"));
		r.at(1052, c -> {
			c.setScreen(null);
			c.options.setPerspective(Perspective.FIRST_PERSON);
			command(c, "advancement revoke @s everything");
		});
		r.at(1060, c -> c.getServer().execute(() -> com.magdrive_twist.momentum.MomentumCore.crossover(serverPlayer(c), com.magdrive_twist.momentum.Crossover.CARD_YOYO, serverPlayer(c).getPos().add(0, 1, 2))));
		r.at(1080, c -> shot(c, "21_toast"));
		r.at(1090, MinecraftClient::scheduleStop);
	}
}
