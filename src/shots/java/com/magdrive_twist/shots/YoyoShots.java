package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.mobs;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.gui.YoyoTuneScreen;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.network.ModPackets;
import com.trick_yoyo.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;

/** 요요를 찍는 순서. 핫바는 요요, 덱, 칩. */
final class YoyoShots {
	private YoyoShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "tp @s 0.5 -60 0.5 0 8"}) {
				command(c, s);
			}
			give(c, 0);
		});
		r.at(60, c -> clean(c));
		r.at(70, c -> {
			c.inGameHud.getChatHud().clear(true);
			r.record(8, "01_idle");
		});
		r.at(148, c -> r.record(42, "02_gravity"));
		// 콤보 (1인칭)
		reset(r, 195, 0);
		r.at(215, c -> {
			mobs(c);
			r.record(50, "03_combo");
			c.options.attackKey.setPressed(true);
		});
		r.at(250, c -> c.options.attackKey.setPressed(false));
		// 슬립 → 워크 더 독 → 바인드
		reset(r, 285, 2);
		r.at(300, c -> {
			command(c, "tp @s 0.5 -60 0.5 0 24");
			mobs(c);
			r.record(76, "04_sleep");
		});
		press(r, 303, 362, false);
		r.follow(330, 360, c -> c.player.setYaw(c.player.getYaw() + (float) Math.sin((c.player.age) * 0.2) * 3f));
		// 루핑
		reset(r, 395, 1);
		r.at(410, c -> {
			mobs(c);
			c.options.sneakKey.setPressed(true);
		});
		r.at(413, c -> r.record(38, "05_loop"));
		press(r, 414, 416, false);
		r.at(420, c -> c.options.sneakKey.setPressed(false));
		// 스트링 스타
		reset(r, 470, 2);
		r.at(488, c -> {
			mobs(c);
			full(c);
		});
		r.at(496, c -> {
			r.record(48, "06_star");
			ClientPlayNetworking.send(ModPackets.STAR, PacketByteBufs.empty());
		});
		// 칩 → 요요
		reset(r, 565, 0);
		r.at(582, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 2;
			r.record(48, "07_chip_relay");
		});
		press(r, 585, 587, false);
		r.at(590, c -> c.player.getInventory().selectedSlot = 0);
		look(r, 591, 604);
		press(r, 597, 599, true);
		// 요요 → 카드
		reset(r, 650, 3);
		r.at(664, c -> mobs(c));
		r.at(666, c -> c.options.useKey.setPressed(true));
		r.at(680, c -> {
			c.player.getInventory().selectedSlot = 1;
			c.options.useKey.setPressed(false);
			r.record(56, "08_card_curtain");
		});
		press(r, 684, 706, false);
		// 카드 함정 → 요요
		reset(r, 780, 1);
		r.at(784, c -> {
			c.player.getInventory().selectedSlot = 1;
			command(c, "tp @s 0.5 -60 0.5 0 26");
		});
		press(r, 790, 820, false);
		r.at(824, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 0;
		});
		r.at(832, c -> r.record(46, "09_trap_bind"));
		press(r, 834, 862, false);
		// 3인칭
		reset(r, 905, 0);
		r.at(907, c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
		r.at(920, c -> r.record(4, "10_tp_idle"));
		r.at(928, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			mobs(c);
		});
		r.at(936, c -> {
			r.record(48, "11_tp_combo");
			c.options.attackKey.setPressed(true);
		});
		r.at(968, c -> c.options.attackKey.setPressed(false));
		reset(r, 1000, 2);
		r.at(1016, c -> {
			mobs(c);
			full(c);
			r.record(90, "12_tp_sleep_loop_star");
		});
		press(r, 1018, 1040, false);
		r.at(1060, c -> ClientPlayNetworking.send(ModPackets.STAR, PacketByteBufs.empty()));
		// 화면
		r.at(1125, c -> {
			clean(c);
			c.options.setPerspective(Perspective.FIRST_PERSON);
			give(c, 0);
		});
		r.at(1140, c -> c.setScreen(new YoyoTuneScreen(YoyoData.read(c.player.getMainHandStack()))));
		r.at(1165, c -> {
			shot(c, "13_gui");
			if (c.currentScreen instanceof YoyoTuneScreen s) {
				s.keyPressed('4', 0, 0);
				s.mouseClicked(s.width / 2.0 - 80, s.height / 2.0, 0);
				s.mouseReleased(s.width / 2.0 - 90, s.height / 2.0, 0);
			}
		});
		r.at(1200, c -> {
			shot(c, "14_gui_apart");
			if (c.currentScreen instanceof YoyoTuneScreen s) {
				s.keyPressed('3', 0, 0);
				s.keyPressed('B', 0, 0);
			}
		});
		r.at(1225, c -> {
			shot(c, "15_gui_gold");
			c.setScreen(null);
			command(c, "tp @s 0.5 -60 0.5 0 40");
			for (int i = 0; i < 4; i++) {
				command(c, "summon item " + (-0.5 + i * 0.6) + " -59.5 2.4 {Item:{id:\"trick_yoyo:trick_yoyo\",Count:1b,tag:{bearingMode:1,bodyFinish:" + i + "}},PickupDelay:32767}");
				command(c, "item replace entity @s hotbar." + (i + 3) + " with trick_yoyo:trick_yoyo{bearingMode:1,bodyFinish:" + i + "}");
			}
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		r.at(1260, c -> shot(c, "16_dropped"));
		// 칩 크기
		r.at(1264, c -> {
			clean(c);
			command(c, "tp @s 0.5 -60 0.5 0 8");
			give(c, 0);
			c.player.getInventory().selectedSlot = 2;
		});
		r.at(1290, c -> r.record(24, "17_chip"));
		r.at(1318, c -> {
			mobs(c);
			r.record(34, "18_chip_attack");
			c.options.attackKey.setPressed(true);
		});
		r.at(1346, c -> c.options.attackKey.setPressed(false));
		// 서바이벌
		r.at(1360, c -> {
			clean(c);
			for (String s : new String[] {"clear @s", "gamemode survival", "difficulty hard", "item replace entity @s weapon.offhand with minecraft:bread 16"}) {
				command(c, s);
			}
		});
		r.at(1364, c -> give(c, 0));
		r.at(1380, c -> {
			mobs(c);
			mobs(c);
		});
		r.at(1388, c -> {
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(8));
			c.options.attackKey.setPressed(true);
			c.options.useKey.setPressed(true);
		});
		r.at(1450, c -> r.record(16, "19_survival"));
		for (int t = 1390; t <= 1570; t += 30) {
			int at = t;
			r.at(t, c -> System.out.println("[shots] survival t=" + at + " health=" + serverPlayer(c).getHealth() + " food=" + serverPlayer(c).getHungerManager().getFoodLevel() + " bread=" + serverPlayer(c).getOffHandStack().getCount()));
		}
		r.at(1575, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
			clean(c);
			command(c, "gamemode creative");
			command(c, "item replace entity @s weapon.offhand with air");
			c.options.getMainArm().setValue(Arm.LEFT);
			c.options.sendClientSettings();
			give(c, 3);
		});
		r.at(1600, c -> {
			mobs(c);
			r.record(26, "20_left_handed");
		});
		press(r, 1604, 1624, false);
		r.at(1640, MinecraftClient::scheduleStop);
	}

	private static void reset(ShotRunner r, int at, int finish) {
		r.at(at, c -> {
			clean(c);
			command(c, "tp @s 0.5 -60 0.5 0 8");
			give(c, finish);
		});
	}

	private static void clean(MinecraftClient c) {
		command(c, "execute as @e[type=!player] run tp @s 0 -320 0");
		c.getToastManager().clear();
	}

	private static void press(ShotRunner r, int from, int to, boolean attack) {
		r.at(from, c -> (attack ? c.options.attackKey : c.options.useKey).setPressed(true));
		r.at(to, c -> (attack ? c.options.attackKey : c.options.useKey).setPressed(false));
	}

	private static void look(ShotRunner r, int from, int to) {
		r.follow(from, to, c -> {
			for (TrickChipEntity chip : c.world.getEntitiesByClass(TrickChipEntity.class, c.player.getBoundingBox().expand(20), e -> e.state() == TrickChipEntity.AIR)) {
				c.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos().add(0, 0.15, 0));
				return;
			}
		});
	}

	private static void full(MinecraftClient client) {
		client.getServer().execute(() -> MomentumCore.gain(serverPlayer(client), 100));
	}

	private static void give(MinecraftClient client, int finish) {
		client.getServer().execute(() -> {
			ItemStack yoyo = new ItemStack(ModItems.TRICK_YOYO), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), chip = new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP);
			YoyoData d = new YoyoData();
			d.finish = finish;
			d.bearing = YoyoConfig.UNRESPONSIVE;
			d.write(yoyo);
			new DeckData().write(deck);
			ServerPlayerEntity player = serverPlayer(client);
			player.getInventory().selectedSlot = 0;
			player.getInventory().setStack(0, yoyo);
			player.getInventory().setStack(1, deck);
			player.getInventory().setStack(2, chip);
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}
}
