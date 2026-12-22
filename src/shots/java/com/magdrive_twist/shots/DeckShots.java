package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.mobs;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.cardistry_deck.client.gui.DeckCustomScreen;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.network.ModPackets;
import com.cardistry_deck.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;

/** 카드 덱 화면 찍는 순서. */
final class DeckShots {
	private DeckShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "tp @s 0.5 -60 0.5 0 8"}) {
				command(c, s);
			}
			give(c, 0, 3, 3);
		});
		r.at(70, c -> {
			c.inGameHud.getChatHud().clear(true);
			shot(c, "01_fp_idle");
		});
		r.at(90, c -> {
			mobs(c);
			r.record(70, "02_fp_attack");
			c.options.attackKey.setPressed(true);
		});
		r.at(140, c -> c.options.attackKey.setPressed(false));
		// 스프링 → 아나콘다
		r.at(180, c -> {
			command(c, "kill @e[type=!player]");
			give(c, 30, 0, 2);
			mobs(c);
		});
		r.at(200, c -> {
			r.record(76, "03_fp_spring");
			c.options.useKey.setPressed(true);
		});
		r.at(250, c -> c.options.useKey.setPressed(false));
		// 스프링 → 컷 캔슬
		r.at(300, c -> {
			command(c, "kill @e[type=!player]");
			give(c, 30, 1, 5);
			mobs(c);
		});
		r.at(320, c -> {
			r.record(44, "04_fp_cut");
			c.options.useKey.setPressed(true);
		});
		r.at(340, c -> c.options.attackKey.setPressed(true));
		r.at(343, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
		});
		// 궁극기
		r.at(390, c -> {
			command(c, "kill @e[type=!player]");
			give(c, 100, 3, 3);
			mobs(c);
		});
		r.at(420, c -> shot(c, "05_fp_full"));
		r.at(424, c -> {
			r.record(60, "06_fp_sybil");
			ClientPlayNetworking.send(ModPackets.SYBIL, PacketByteBufs.empty());
		});
		// 3인칭
		r.at(510, c -> {
			command(c, "kill @e[type=!player]");
			give(c, 60, 1, 3);
			c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
		});
		r.at(540, c -> shot(c, "07_tp_idle_front"));
		r.at(544, c -> c.options.setPerspective(Perspective.THIRD_PERSON_BACK));
		r.at(548, c -> {
			shot(c, "08_tp_idle_back");
			mobs(c);
		});
		r.at(560, c -> {
			r.record(50, "09_tp_attack");
			c.options.attackKey.setPressed(true);
		});
		r.at(596, c -> c.options.attackKey.setPressed(false));
		r.at(630, c -> {
			give(c, 60, 3, 3);
			r.record(60, "10_tp_spring");
			c.options.useKey.setPressed(true);
		});
		r.at(670, c -> c.options.useKey.setPressed(false));
		r.at(720, c -> {
			command(c, "kill @e[type=!player]");
			give(c, 100, 2, 3);
			mobs(c);
		});
		r.at(740, c -> {
			r.record(50, "11_tp_sybil");
			ClientPlayNetworking.send(ModPackets.SYBIL, PacketByteBufs.empty());
		});
		// 화면
		r.at(820, c -> {
			command(c, "kill @e[type=!player]");
			c.options.setPerspective(Perspective.FIRST_PERSON);
			give(c, 40, 3, 3);
		});
		r.at(850, c -> c.setScreen(new DeckCustomScreen(DeckData.read(c.player.getMainHandStack()))));
		r.at(890, c -> shot(c, "12_gui"));
		r.at(892, c -> {
			if (c.currentScreen instanceof DeckCustomScreen s) {
				s.mouseScrolled(0, 0, 1);
				s.mouseScrolled(0, 0, 1);
				s.keyPressed('1', 0, 0);
			}
		});
		r.at(915, c -> shot(c, "13_gui_changed"));
		r.at(918, c -> {
			c.setScreen(null);
			for (int i = 0; i < 4; i++) {
				command(c, "item replace entity @s hotbar." + (i + 1) + " with cardistry_deck:cardistry_deck{backDesign:" + i + "}");
			}
			command(c, "item replace entity @s hotbar.5 with magdrive_twist:magdrive_cube");
		});
		r.at(930, c -> c.setScreen(new InventoryScreen(c.player)));
		r.at(945, c -> shot(c, "14_inventory"));
		r.at(950, c -> {
			c.setScreen(null);
			command(c, "tp @s 0.5 -60 0.5 0 40");
			command(c, "summon item 0.5 -59.5 2.4 {Item:{id:\"cardistry_deck:cardistry_deck\",Count:1b,tag:{backDesign:3}},PickupDelay:32767}");
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		r.at(980, c -> shot(c, "15_dropped"));
		// 서바이벌: 왼손에 빵을 들고 여섯 마리와 싸운다
		r.at(990, c -> {
			for (String s : new String[] {"kill @e[type=!player]", "gamemode survival", "difficulty hard", "tp @s 0.5 -60 0.5 0 8", "item replace entity @s weapon.offhand with minecraft:bread 16"}) {
				command(c, s);
			}
			give(c, 0, 0, 3);
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(18));
		});
		r.at(1015, c -> shot(c, "16_offhand"));
		r.at(1018, c -> {
			mobs(c);
			mobs(c);
		});
		r.at(1030, c -> {
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(8));
			c.options.attackKey.setPressed(true);
			c.options.useKey.setPressed(true);
		});
		r.at(1062, c -> r.record(24, "17_survival"));
		for (int t = 1030; t <= 1230; t += 20) {
			int at = t;
			r.at(t + 1, c -> System.out.println("[shots] survival t=" + at + " health=" + serverPlayer(c).getHealth() + " food=" + serverPlayer(c).getHungerManager().getFoodLevel() + " bread=" + serverPlayer(c).getOffHandStack().getCount()));
		}
		r.at(1235, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
			command(c, "kill @e[type=!player]");
			command(c, "gamemode creative");
			c.options.getMainArm().setValue(Arm.LEFT);
			c.options.sendClientSettings();
			give(c, 30, 3, 3);
		});
		r.at(1270, c -> shot(c, "18_left_handed_offhand"));
		r.at(1280, MinecraftClient::scheduleStop);
	}

	private static void give(MinecraftClient client, int charge, int back, int tension) {
		client.getServer().execute(() -> {
			ItemStack stack = new ItemStack(ModItems.CARDISTRY_DECK);
			DeckData d = new DeckData();
			d.flourishCharge = charge;
			d.backDesign = back;
			d.springTension = tension;
			d.readyNotified = charge >= 100;
			d.write(stack);
			ServerPlayerEntity player = serverPlayer(client);
			player.getInventory().selectedSlot = 0;
			player.getInventory().setStack(0, stack);
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}
}
