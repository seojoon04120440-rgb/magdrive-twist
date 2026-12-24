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

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "advancement grant @s everything", "recipe give @s *", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:saturation infinite 0 true", "forceload add 90 90 160 190"}) {
				command(c, s);
			}
			go(c, 0.5, -60, 0.5, 0, 6);
		});
		String[] weapons = {"magdrive_twist:magdrive_cube", "cardistry_deck:cardistry_deck", "trick_chip:trick_chip", "trick_yoyo:trick_yoyo", "flipping_balisong:flipping_balisong", "trick_pen:trick_pen"};
		r.at(40, c -> {
			command(c, "gamemode survival");
			gear(c, 3);
			server(c, () -> DealerEntity.summon(serverPlayer(c).getServerWorld(), new Vec3d(0.5, -60, 6.5), 180, false));
		});
		for (int i = 0; i < 6; i++) {
			int n = i, at = 130 + i * 96;
			r.at(at - 12, c -> {
				command(c, "item replace entity @s weapon.mainhand with " + weapons[n]);
				go(c, 0.5, -60, 1.5, 0, 6);
				mobs(c, m -> {
					m.setHealth(m.getMaxHealth());
					m.requestTeleport(0.5, -60, 6.5);
					m.act(DealerMove.STAGGER.ordinal());
				});
			});
			r.at(at - 2, c -> {
				if (n == 0) {
					shot(c, "00_open");
				}
			});
			r.at(at, c -> {
				c.getToastManager().clear();
				server(c, () -> com.trick_casino.finish.Finisher.start(serverPlayer(c)));
				r.record(70, String.format("1%d_finish", n));
			});
		}
		// 맨얼굴
		r.at(720, c -> {
			c.getToastManager().clear();
			go(c, 0.5, -60, 0.5, 0, 0);
			mobs(c, m -> {
				m.requestTeleport(0.5, -60, 7.5);
				m.act(0);
				m.setHealth(m.getMaxHealth() * 0.6f);
			});
		});
		r.at(790, c -> mobs(c, m -> m.setHealth(m.getMaxHealth() * 0.3f)));
		r.at(862, c -> {
			go(c, 0.5, -60, 1.5, 0, 0);
			mobs(c, m -> {
				m.requestTeleport(0.5, -60, 6.0);
				m.act(0);
				m.setHealth(3);
				m.timeUntilRegen = 0;
				m.damage(m.getWorld().getDamageSources().playerAttack(serverPlayer(c)), 60);
			});
			r.record(96, "20_unmask");
		});
		String[] names = {"21_hands", "22_table", "23_wire"};
		DealerMove[] moves = {DealerMove.HANDS, DealerMove.TABLE, DealerMove.WIRE};
		for (int i = 0; i < 3; i++) {
			int n = i;
			r.at(965 + i * 140, c -> {
				go(c, 0.5, -60, 0.5, 0, 8);
				mobs(c, m -> {
					if (m instanceof DealerEntity) {
						m.requestTeleport(0.5, -60, 8.0);
						m.act(moves[n].ordinal());
					} else {
						m.discard();
					}
				});
				r.record(moves[n].total + 4, names[n]);
			});
		}
		r.at(1390, c -> {
			clean(c);
			command(c, "gamemode survival");
			for (int i = 0; i < 5; i++) {
				command(c, "summon minecraft:husk " + (-2 + i) + " -60 " + (6 + i % 2) + " {NoAI:1b}");
			}
			command(c, "item replace entity @s weapon.mainhand with trick_casino:boss_card_hands");
			go(c, 0.5, -60, 0.5, 0, 8);
		});
		r.at(1410, c -> {
			server(c, () -> com.trick_casino.item.BossCardItem.play(serverPlayer(c), com.trick_casino.item.BossCardItem.Skill.HANDS));
			r.record(44, "30_card_hands");
		});
		r.at(1460, c -> {
			command(c, "item replace entity @s weapon.mainhand with trick_casino:golden_invitation");
			command(c, "kill @e[type=husk]");
		});
		r.at(1464, c -> c.getToastManager().clear());
		r.at(1466, c -> c.setScreen(new com.trick_casino.client.gui.StakeScreen(0b01010)));
		r.at(1490, c -> shot(c, "40_stakes"));
		r.at(1492, c -> {
			c.setScreen(null);
			server(c, () -> {
				var player = serverPlayer(c);
				GearInventory.of(player).setStack(0, CasinoItems.GLOVES.cursed(player.getRandom()));
				GearInventory.of(player).setStack(2, new ItemStack(CasinoItems.TAROTS.get(5)));
				for (int i = 0; i < 8; i++) {
					player.getInventory().setStack(9 + i, new ItemStack(CasinoItems.TAROTS.get(i)));
				}
				for (int i = 0; i < 5; i++) {
					player.getInventory().setStack(18 + i, new ItemStack(CasinoItems.BOSS_CARDS.get(i)));
				}
				CasinoPackets.openGear(player);
			});
		});
		r.at(1510, c -> shot(c, "41_gear"));
		r.at(1512, c -> {
			c.setScreen(null);
			command(c, "item replace entity @s weapon.mainhand with trick_casino:tarot_death");
		});
		r.at(1530, c -> shot(c, "42_tarot_hand"));
		r.at(1540, MinecraftClient::scheduleStop);
	}
}
