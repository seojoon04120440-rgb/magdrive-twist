package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.shot;

import net.minecraft.client.MinecraftClient;

/** 건물 셋을 멀리서 본 모습: 정면의 큰 상징물이 멀리서도 그려지는지. */
final class FarShots {
	private FarShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			c.options.getViewDistance().setValue(20);
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "weather clear", "gamemode spectator", "forceload add -80 0 100 90", "tp @s 20 -20 -60 0 15"}) {
				command(c, s);
			}
		});
		r.at(120, c -> {
			command(c, "place template trick_casino:theatre_1 -70 -61 0");
			command(c, "place template trick_casino:casino_1 0 -61 0");
			command(c, "place template trick_casino:factory_1 60 -61 0");
		});
		int[] back = {60, 215, 270};
		for (int i = 0; i < 3; i++) {
			int n = i;
			r.at(180 + i * 260, c -> command(c, "tp @s 20 " + (-30 + n * 12) + " " + -back[n] + " 0 " + (n == 0 ? 12 : 10)));
			r.at(430 + i * 260, c -> shot(c, "0" + n + "_" + back[n]));
		}
		r.at(960, MinecraftClient::scheduleStop);
	}
}
