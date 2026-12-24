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
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "difficulty normal", "effect give @s minecraft:resistance infinite 4 true", "effect give @s minecraft:saturation infinite 0 true", "forceload add 90 90 160 190"}) {
				command(c, s);
			}
			go(c, 0.5, -60, 0.5, 0, 6);
		});
		// 가구 줄 세우기
		r.at(40, c -> {
			String[] names = com.trick_casino.client.render.Decor.NAMES;
			for (int i = 0; i < names.length; i++) {
				command(c, "setblock " + (-9 + i % 7 * 3) + " -60 " + (5 + i / 7 * 4) + " trick_casino:" + names[i]);
			}
			go(c, 0.5, -55, -3, 0, 24);
		});
		r.at(75, c -> shot(c, "01_furniture"));
		// 미믹
		r.at(80, c -> {
			command(c, "fill -12 -60 3 14 -57 26 air");
			command(c, "gamemode survival");
			command(c, "setblock 0 -60 6 trick_casino:slot_machine{Haunted:1b}");
			command(c, "setblock 3 -60 6 trick_casino:slot_machine");
			command(c, "give @s trick_casino:invitation_piece 9");
			go(c, 0.5, -60, 1.5, 0, 8);
		});
		r.at(100, c -> {
			server(c, () -> ((com.trick_casino.block.SlotMachineEntity) serverPlayer(c).getWorld().getBlockEntity(new net.minecraft.util.math.BlockPos(3, -60, 6))).spin(serverPlayer(c), 1));
			go(c, 3.0, -60, 3.6, 0, 6);
			r.record(56, "02_slot");
		});
		r.at(160, c -> {
			go(c, 0.5, -60, 1.0, 0, 6);
			server(c, () -> com.trick_casino.block.SlotMachineBlock.wake(serverPlayer(c).getServerWorld(), new net.minecraft.util.math.BlockPos(0, -60, 6), com.trick_casino.registry.CasinoBlocks.SLOT_MACHINE.getDefaultState(), serverPlayer(c)));
			r.record(330, "03_mimic");
		});
		r.at(500, c -> mobs(c, m -> {
			m.act(0);
			m.setHealth(1);
			m.timeUntilRegen = 0;
			m.damage(m.getWorld().getDamageSources().playerAttack(serverPlayer(c)), 99);
		}));
		r.at(501, c -> r.record(30, "04_mimic_dies"));
		r.at(540, c -> {
			clean(c);
			command(c, "gamemode creative");
			c.setScreen(new CreativeInventoryScreen(c.player, c.player.networkHandler.getEnabledFeatures(), true));
		});
		r.at(550, PenShots::tab);
		r.at(562, c -> shot(c, "05_tab"));
		r.at(564, c -> ((CreativeInventoryScreen) c.currentScreen).mouseScrolled(100, 100, -5));
		r.at(574, c -> shot(c, "06_tab_furniture"));
		r.at(578, c -> c.setScreen(null));
		// 건물
		r.at(580, c -> {
			command(c, "gamemode spectator");
			go(c, 122.5, -46, 74, 0, 4);
		});
		r.at(610, c -> command(c, "place template trick_casino:casino_1 100 -61 100"));
		double[][] views = {{122.5, -51, 72, 0, -4}, {84, -30, 80, -38, 20}, {122.5, -58, 97, 0, -8}, {122.5, -57.5, 108.5, 0, -4}, {122.5, -52, 118.5, 0, 6}, {136, -51, 146, 140, 12}, {104.5, -58.4, 130, -120, 8}, {135.2, -58.4, 116.5, -30, 6}, {122.5, -57.5, 141, 0, -4}, {122.5, -57, 153, 0, 4}, {122.5, -50, 177, 180, 30}, {112, -58, 112, 150, 4}, {110, -51, 128, -90, 6}, {135, -58, 141.6, -15, 5}, {122.5, -58, 126, 0, -40}};
		for (int i = 0; i < views.length; i++) {
			double[] v = views[i];
			int index = i;
			r.at(660 + i * 24, c -> {
				c.options.hudHidden = true;
				go(c, v[0], v[1], v[2], (float) v[3], (float) v[4]);
			});
			r.at(682 + i * 24, c -> shot(c, String.format("1%02d_hall", index)));
		}
		r.at(1030, c -> {
			command(c, "time set 18000");
			go(c, 112, -56, 78, -24, -6);
		});
		r.at(1070, c -> r.record(110, "20_night"));
		r.at(1190, c -> {
			command(c, "gamemode survival");
			c.options.hudHidden = false;
			go(c, 122.5, -60, 150.5, 0, 0);
			mobs(c, m -> m.discard());
			server(c, () -> DealerEntity.summon(serverPlayer(c).getServerWorld(), new Vec3d(122.5, -60, 160.5), 180, false));
			r.record(60, "21_boss_room");
		});
		r.at(1262, c -> {
			mobs(c, m -> {
				m.setHealth(m.getMaxHealth() * 0.3f);
				m.requestTeleport(122.5, -60, 160.5);
			});
		});
		r.at(1400, c -> {
			go(c, 122.5, -60, 152.5, 0, 0);
			mobs(c, m -> {
				m.requestTeleport(122.5, -60, 161.5);
				m.act(DealerMove.SPIN.ordinal());
			});
			r.record(60, "22_boss_spin");
		});
		r.at(1470, MinecraftClient::scheduleStop);
	}
}
