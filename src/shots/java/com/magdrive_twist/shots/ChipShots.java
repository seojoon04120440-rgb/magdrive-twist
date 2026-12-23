package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.mobs;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.cardistry_deck.client.gui.DeckCustomScreen;
import com.cardistry_deck.entity.CardTrapEntity;
import com.cardistry_deck.item.DeckData;
import com.magdrive_twist.client.gui.TensionDialScreen;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.network.ModPackets;
import com.trick_chip.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3d;

/** 트릭 칩과 세 무기 연계를 찍는 순서. 핫바는 칩, 덱, 큐브. */
final class ChipShots {
	private ChipShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "tp @s 0.5 -60 0.5 0 8"}) {
				command(c, s);
			}
			give(c, 0);
		});
		r.at(68, c -> {
			c.inGameHud.getChatHud().clear(true);
			r.record(12, "01_fp_idle");
		});
		r.at(90, c -> {
			mobs(c);
			r.record(44, "02_fp_attack");
			c.options.attackKey.setPressed(true);
		});
		r.at(124, c -> c.options.attackKey.setPressed(false));
		// 토스 → 정점에서 스냅
		reset(r, 150, 0);
		r.at(170, c -> {
			mobs(c);
			r.record(46, "03_fp_toss");
		});
		press(r, 172, 175, false);
		look(r, 176, 192);
		press(r, 190, 192, true);
		// 세 개 → 연쇄
		reset(r, 225, 1);
		r.at(245, c -> {
			mobs(c);
			r.record(48, "04_fp_chain");
		});
		press(r, 247, 261, false);
		look(r, 262, 266);
		press(r, 264, 266, true);
		// CHIP → CARD
		reset(r, 300, 0);
		r.at(320, c -> {
			mobs(c);
			r.record(44, "05_fp_chip_card");
		});
		press(r, 322, 324, false);
		r.at(326, c -> c.player.getInventory().selectedSlot = 1);
		look(r, 327, 346);
		press(r, 333, 335, true);
		// CARD → CUBE
		reset(r, 375, 0);
		r.at(394, c -> c.player.getInventory().selectedSlot = 1);
		r.at(396, c -> command(c, "tp @s 0.5 -60 0.5 0 26"));
		press(r, 400, 432, false);
		r.at(436, c -> {
			mobs(c);
			r.record(44, "06_fp_card_cube");
		});
		r.at(446, c -> c.player.getInventory().selectedSlot = 2);
		press(r, 450, 452, true);
		// CUBE → CHIP
		reset(r, 490, 3);
		r.at(508, c -> c.player.getInventory().selectedSlot = 2);
		r.at(512, c -> {
			mobs(c);
			r.record(44, "07_fp_cube_chip");
		});
		press(r, 514, 516, true);
		r.at(522, c -> c.player.getInventory().selectedSlot = 0);
		press(r, 525, 527, false);
		look(r, 528, 548);
		press(r, 540, 542, true);
		// 올인
		reset(r, 570, 4);
		r.at(588, c -> {
			mobs(c);
			full(c);
		});
		r.at(596, c -> {
			r.record(48, "08_fp_all_in");
			ClientPlayNetworking.send(ModPackets.ALL_IN, PacketByteBufs.empty());
		});
		// 도미노: 카드 함정 위로 떨어지는 칩
		reset(r, 660, 5);
		r.at(676, c -> c.player.getInventory().selectedSlot = 1);
		r.at(678, c -> command(c, "tp @s 0.5 -60 0.5 0 24"));
		press(r, 682, 714, false);
		r.at(718, c -> {
			c.player.getInventory().selectedSlot = 0;
			mobs(c);
		});
		// 함정 하나의 바로 위에 칩을 띄운다
		r.at(728, c -> {
			r.record(48, "09_fp_domino");
			c.getServer().execute(() -> {
				ServerPlayerEntity player = serverPlayer(c);
				for (CardTrapEntity trap : player.getWorld().getEntitiesByClass(CardTrapEntity.class, player.getBoundingBox().expand(12), e -> true)) {
					player.getWorld().spawnEntity(new TrickChipEntity(player.getWorld(), player, trap.getPos().add(0, 0.6, 0), new Vec3d(0, 0.25, 0), 5, false));
					return;
				}
			});
		});
		// 3인칭
		reset(r, 800, 0);
		r.at(802, c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
		r.at(812, c -> r.record(8, "10_tp_idle_front"));
		r.at(834, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			mobs(c);
		});
		r.at(844, c -> {
			r.record(42, "11_tp_attack");
			c.options.attackKey.setPressed(true);
		});
		r.at(876, c -> c.options.attackKey.setPressed(false));
		reset(r, 895, 3);
		r.at(915, c -> {
			mobs(c);
			full(c);
			r.record(54, "12_tp_toss_all_in");
		});
		press(r, 917, 919, false);
		r.at(926, c -> {
			ClientPlayNetworking.send(ModPackets.ALL_IN, PacketByteBufs.empty());
		});
		// 왼손 칩 + 덱, 큐브
		reset(r, 985, 0);
		r.at(988, c -> {
			c.options.setPerspective(Perspective.FIRST_PERSON);
			command(c, "item replace entity @s weapon.offhand with trick_chip:trick_chip");
			c.player.getInventory().selectedSlot = 1;
		});
		r.at(1015, c -> r.record(4, "13_offhand_deck"));
		r.at(1020, c -> c.player.getInventory().selectedSlot = 2);
		r.at(1040, c -> r.record(4, "14_offhand_cube"));
		// CFOP 컷인
		r.at(1046, c -> {
			mobs(c);
			cube(c, 100);
		});
		r.at(1064, c -> {
			r.record(42, "15_fp_cfop");
			ClientPlayNetworking.send(com.magdrive_twist.network.ModPackets.CFOP, PacketByteBufs.empty());
		});
		// 화면들
		r.at(1140, c -> command(c, "kill @e[type=!player]"));
		r.at(1142, c -> c.setScreen(new TensionDialScreen(CubeData.read(c.player.getMainHandStack()))));
		r.at(1170, c -> shot(c, "16_gui_cube"));
		r.at(1172, c -> {
			if (c.currentScreen instanceof TensionDialScreen s) {
				for (int x = 30; x < 180; x += 8) {
					s.mouseClicked(s.width / 2.0 + x, s.height / 2.0 - 22, 0);
				}
			}
		});
		r.at(1190, c -> shot(c, "17_gui_cube_preset"));
		r.at(1192, c -> {
			c.setScreen(null);
			c.player.getInventory().selectedSlot = 1;
		});
		r.at(1200, c -> c.setScreen(new DeckCustomScreen(DeckData.read(c.player.getMainHandStack()))));
		r.at(1230, c -> {
			shot(c, "18_gui_deck");
			if (c.currentScreen instanceof DeckCustomScreen s) {
				s.keyPressed('6', 0, 0);
			}
		});
		r.at(1250, c -> {
			shot(c, "19_gui_deck_holo");
			c.setScreen(null);
			command(c, "item replace entity @s weapon.offhand with air");
		});
		r.at(1275, c -> shot(c, "20_fp_deck_holo"));
		r.at(1277, c -> {
			mobs(c);
			r.record(36, "21_fp_holo_spring");
			c.options.useKey.setPressed(true);
		});
		r.at(1300, c -> c.options.useKey.setPressed(false));
		r.at(1325, c -> {
			clean(c);
			for (int i = 0; i < 6; i++) {
				command(c, "item replace entity @s inventory." + i + " with cardistry_deck:cardistry_deck{backDesign:" + i + "}");
			}
		});
		r.at(1330, c -> c.setScreen(new InventoryScreen(c.player)));
		r.at(1345, c -> shot(c, "22_inventory"));
		r.at(1350, c -> {
			c.setScreen(null);
			command(c, "tp @s 0.5 -60 0.5 0 40");
			for (int i = 0; i < 6; i++) {
				command(c, "summon item " + (-0.75 + i * 0.5) + " -59.5 2.4 {Item:{id:\"trick_chip:trick_chip\",Count:1b,tag:{chipSkin:" + i + "}},PickupDelay:32767}");
			}
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		r.at(1385, c -> shot(c, "23_dropped"));
		// 서바이벌: 왼손에 빵을 들고 싸운다
		r.at(1390, c -> {
			clean(c);
			for (String s : new String[] {"clear @s", "gamemode survival", "difficulty hard", "tp @s 0.5 -60 0.5 0 8", "item replace entity @s weapon.offhand with minecraft:bread 16"}) {
				command(c, s);
			}
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(18));
		});
		r.at(1394, c -> give(c, 0));
		r.at(1410, c -> {
			mobs(c);
			mobs(c);
		});
		r.at(1420, c -> {
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(8));
			c.options.attackKey.setPressed(true);
			c.options.useKey.setPressed(true);
		});
		r.at(1500, c -> r.record(16, "24_survival"));
		for (int t = 1420; t <= 1600; t += 20) {
			int at = t;
			r.at(t + 1, c -> System.out.println("[shots] survival t=" + at + " health=" + serverPlayer(c).getHealth() + " food=" + serverPlayer(c).getHungerManager().getFoodLevel() + " bread=" + serverPlayer(c).getOffHandStack().getCount()));
		}
		r.at(1605, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
			clean(c);
			command(c, "gamemode creative");
			c.options.getMainArm().setValue(Arm.LEFT);
			c.options.sendClientSettings();
			give(c, 1);
		});
		r.at(1640, c -> r.record(3, "25_left_handed"));
		r.at(1650, MinecraftClient::scheduleStop);
	}

	/** 적과 칩을 치우고 뒷면이 back 인 덱과 함께 다시 준다. */
	private static void reset(ShotRunner r, int at, int back) {
		r.at(at, c -> {
			clean(c);
			command(c, "tp @s 0.5 -60 0.5 0 8");
			give(c, back);
		});
	}

	/** 죽는 연기와 떨어진 물건이 화면에 남지 않게 아래로 치운다. */
	private static void clean(MinecraftClient c) {
		command(c, "execute as @e[type=!player] run tp @s 0 -320 0");
		c.getToastManager().clear();
	}

	private static void press(ShotRunner r, int from, int to, boolean attack) {
		r.at(from, c -> (attack ? c.options.attackKey : c.options.useKey).setPressed(true));
		r.at(to, c -> (attack ? c.options.attackKey : c.options.useKey).setPressed(false));
	}

	/** 떠 있는 칩을 눈으로 따라간다. */
	private static void look(ShotRunner r, int from, int to) {
		r.follow(from, to, c -> {
			for (TrickChipEntity chip : c.world.getEntitiesByClass(TrickChipEntity.class, c.player.getBoundingBox().expand(20), e -> e.state() == TrickChipEntity.AIR)) {
				c.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos().add(0, 0.15, 0));
				c.player.setPitch(c.player.getPitch() + 3f);
				return;
			}
		});
	}

	private static void full(MinecraftClient client) {
		client.getServer().execute(() -> MomentumCore.gain(serverPlayer(client), 100));
	}

	private static void cube(MinecraftClient client, int charge) {
		client.getServer().execute(() -> {
			ItemStack stack = serverPlayer(client).getInventory().getStack(2);
			CubeData d = CubeData.read(stack);
			d.cfopCharge = charge;
			d.write(stack);
		});
	}

	private static void give(MinecraftClient client, int back) {
		client.getServer().execute(() -> {
			ItemStack chip = new ItemStack(ModItems.TRICK_CHIP), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), cube = new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE);
			chip.getOrCreateNbt().putInt("chipSkin", back);
			DeckData d = new DeckData();
			d.backDesign = back;
			d.write(deck);
			CubeData q = new CubeData();
			q.edgeRepulsion = true;
			q.write(cube);
			ServerPlayerEntity player = serverPlayer(client);
			player.getInventory().selectedSlot = 0;
			player.getInventory().setStack(0, chip);
			player.getInventory().setStack(1, deck);
			player.getInventory().setStack(2, cube);
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}
}
