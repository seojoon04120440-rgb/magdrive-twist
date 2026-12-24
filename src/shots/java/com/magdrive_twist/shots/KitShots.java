package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.magdrive_twist.combat.Magnetics;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.kit.DummyEntity;
import com.trick_casino.kit.Kit;
import com.trick_casino.network.CasinoPackets;
import java.util.Arrays;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.Vec3d;

/** 1.11.0: 진열대, 더미, 자랑 모션, 트릭 도구, 숙련 기술. */
final class KitShots {
	private static final String[] WEAPONS = {"magdrive_twist:magdrive_cube", "cardistry_deck:cardistry_deck", "trick_chip:trick_chip", "trick_yoyo:trick_yoyo", "flipping_balisong:flipping_balisong", "trick_pen:trick_pen"};

	private KitShots() {
	}

	private static void server(MinecraftClient c, Runnable run) {
		c.getServer().execute(run);
	}

	private static void go(MinecraftClient c, double x, double y, double z, float yaw, float pitch) {
		command(c, "tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
	}

	private static void act(MinecraftClient c, Kit.Action action) {
		server(c, () -> Kit.act(serverPlayer(c), action));
	}

	private static void husks(MinecraftClient c, int n, double r) {
		for (int i = 0; i < n; i++) {
			double a = -0.9 + 1.8 * i / Math.max(1, n - 1);
			command(c, String.format(java.util.Locale.ROOT, "summon husk %.2f -60 %.2f {Rotation:[180f,0f],Attributes:[{Name:\"generic.max_health\",Base:300}],Health:300f,PersistenceRequired:1b}", 0.5 + Math.sin(a) * r, 0.5 + Math.cos(a) * r));
		}
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "advancement grant @s everything", "recipe give @s *", "difficulty normal", "effect give @s minecraft:saturation infinite 0 true", "fill -9 -61 -9 9 -61 12 trick_casino:light_marble", "fill -9 -60 12 9 -54 12 trick_casino:noir_damask"}) {
				command(c, s);
			}
			for (int i = 0; i < 6; i++) {
				command(c, "setblock " + (i * 2 - 5) + " -60 5 trick_casino:display_stand{Item:{id:\"" + WEAPONS[i] + "\",Count:1b}}");
			}
			go(c, 0.0, -60, 0.2, 0, 2);
			command(c, "gamemode survival");
		});
		r.at(60, c -> {
			c.getToastManager().clear();
			r.record(110, "01_stands");
		});
		r.at(175, c -> {
			command(c, "fill -9 -60 5 9 -60 5 air");
			command(c, "kill @e[type=item]");
			command(c, "summon trick_casino:training_dummy 0.5 -60 3.6 {Rotation:[180f,0f]}");
			command(c, "item replace entity @s weapon.mainhand with " + WEAPONS[4]);
			go(c, 0.5, -60, 0.9, 0, 6);
		});
		float[] hits = {4.5f, 12, 9, 31, 18, 7, 64, 22, 128};
		for (int i = 0; i < hits.length; i++) {
			int n = i;
			r.at(195 + i * 7, c -> server(c, () -> serverPlayer(c).getWorld().getEntitiesByClass(DummyEntity.class, serverPlayer(c).getBoundingBox().expand(9), e -> true).forEach(e -> Magnetics.strike(serverPlayer(c), e, hits[n], 0, Vec3d.ZERO, 0))));
		}
		r.at(190, c -> r.record(150, "02_dummy"));
		r.at(345, c -> command(c, "kill @e[type=trick_casino:training_dummy]"));
		// 자랑 모션
		for (int i = 0; i < 6; i++) {
			int n = i, at = 350 + i * 145;
			r.at(at, c -> {
				command(c, "item replace entity @s weapon.mainhand with " + WEAPONS[n]);
				go(c, 0.5, -60, 2.5, 180, 0);
			});
			r.at(at + 10, c -> {
				act(c, Kit.Action.SHOW);
				r.record(126, "1" + n + "_show");
			});
		}
		// 표식 카드, 연막, 발판, 조커
		r.at(1230, c -> {
			command(c, "item replace entity @s weapon.mainhand with " + WEAPONS[1]);
			for (String s : new String[] {"mark_card", "smoke_bomb", "joker_card", "step_card"}) {
				command(c, "give @s trick_casino:" + s);
			}
			go(c, 0.5, -60, -4.5, 0, 0);
			husks(c, 3, 6);
		});
		r.at(1250, c -> {
			r.record(60, "20_mark");
			act(c, Kit.Action.MARK);
		});
		r.at(1280, c -> act(c, Kit.Action.MARK));
		r.at(1315, c -> {
			go(c, 0.5, -60, 1.5, 0, 6);
			r.record(20, "21_smoke");
		});
		r.at(1318, c -> act(c, Kit.Action.SMOKE));
		r.at(1337, c -> {
			go(c, 5.5, -60, -3.5, 40, 6);
			r.record(80, "22_decoy");
		});
		r.at(1430, c -> {
			command(c, "tp @e[type=husk] 0 -400 0");
			go(c, 0.5, -60, -3.5, 0, 8);
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		});
		r.at(1440, c -> {
			r.record(60, "23_step");
			c.options.jumpKey.setPressed(true);
		});
		for (int k = 0; k < 2; k++) {
			r.at(1444 + k * 8, c -> c.options.jumpKey.setPressed(false));
			r.at(1449 + k * 8, c -> c.options.jumpKey.setPressed(true));
		}
		r.at(1462, c -> c.options.jumpKey.setPressed(false));
		r.at(1505, c -> {
			c.options.setPerspective(Perspective.FIRST_PERSON);
			husks(c, 4, 4);
			go(c, 0.5, -60, 0.5, 0, 2);
		});
		r.at(1515, c -> {
			r.record(60, "24_joker");
			command(c, "damage @s 200 minecraft:generic");
		});
		// 숙련 기술
		r.at(1580, c -> {
			command(c, "effect give @s minecraft:resistance infinite 4 true");
			server(c, () -> {
				Arrays.fill(GearInventory.of(serverPlayer(c)).mastery, 500);
				CasinoPackets.mastery(serverPlayer(c));
				CasinoPackets.fx(serverPlayer(c).getServerWorld(), CasinoPackets.Fx.LEVEL, serverPlayer(c).getPos().add(0, 0, 3), 3, 4);
			});
			r.record(30, "30_level");
		});
		for (int i = 0; i < 6; i++) {
			int n = i, at = 1615 + i * 110;
			r.at(at, c -> {
				command(c, "tp @e[type=husk] 0 -400 0");
				command(c, "item replace entity @s weapon.mainhand with " + WEAPONS[n]);
				go(c, 0.5, -60, 0.5, 0, 12);
				husks(c, 6, 5);
			});
			r.at(at + 12, c -> {
				server(c, () -> com.trick_casino.kit.MasterySkill.play(serverPlayer(c), com.magdrive_twist.momentum.Weapon.values()[n + 1], true));
				r.record(92, "4" + n + "_skill");
			});
		}
		r.at(2280, c -> shot(c, "99_end"));
		r.at(2290, MinecraftClient::scheduleStop);
	}
}
