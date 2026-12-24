package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.mobs;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.registry.ModItemGroups;
import com.flipping_balisong.item.BalisongData;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_pen.item.PenData;
import com.trick_pen.network.ModPackets;
import com.trick_pen.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;

/** 펜을 찍는 순서. 핫바는 펜, 발리송, 덱, 칩. */
final class PenShots {
	private PenShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "tp @s 0.5 -60 0.5 0 8"}) {
				command(c, s);
			}
			give(c, 1, 110);
		});
		r.at(60, PenShots::clean);
		r.at(66, c -> c.inGameHud.getChatHud().clear(true));
		r.at(70, c -> r.record(24, "01_idle_thumb"));
		r.at(96, c -> r.record(28, "02_idle_sonic"));
		r.at(150, c -> r.record(30, "03_idle_charge"));
		// 연타: 점점 빨라진다
		reset(r, 200, 1, 110);
		r.at(220, c -> {
			mobs(c);
			r.record(56, "04_flurry");
			c.options.attackKey.setPressed(true);
		});
		r.at(276, c -> c.options.attackKey.setPressed(false));
		// 회전이 오른 채로 캐치 & 윕
		reset(r, 300, 2, 880);
		r.at(312, c -> mobs(c));
		r.at(316, c -> r.record(28, "05_whip"));
		press(r, 318, 320, false);
		// 느릴 때의 캐치
		reset(r, 370, 0, 110);
		r.at(388, c -> r.record(14, "06_catch"));
		press(r, 389, 391, false);
		// 블링크 스핀
		reset(r, 420, 0, 600);
		r.at(434, c -> {
			mobs(c);
			c.options.sneakKey.setPressed(true);
		});
		r.at(437, c -> r.record(18, "07_dash"));
		press(r, 438, 440, false);
		r.at(443, c -> c.options.sneakKey.setPressed(false));
		r.at(470, c -> {
			clean(c);
			command(c, "tp @s 0.5 -60 0.5 0 8");
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			c.options.sneakKey.setPressed(true);
		});
		r.at(483, c -> r.record(18, "08_tp_dash"));
		press(r, 484, 486, false);
		r.at(490, c -> c.options.sneakKey.setPressed(false));
		// 무게 추 바꾸기
		r.at(520, c -> c.options.setPerspective(Perspective.FIRST_PERSON));
		reset(r, 521, 1, 110);
		r.at(540, c -> {
			r.record(18, "09_swap");
			ClientPlayNetworking.send(ModPackets.MOD, PacketByteBufs.empty());
			com.trick_pen.client.ClientPen.of(c.player).start(c.player, com.trick_pen.combat.PenSpinCombatHandler.SWAP);
		});
		// 잉크 스톰
		reset(r, 570, 1, 110);
		r.at(584, c -> {
			mobs(c);
			full(c);
		});
		r.at(596, c -> r.record(5, "10_ready_glow"));
		r.at(604, c -> {
			r.record(48, "11_storm");
			ClientPlayNetworking.send(ModPackets.STORM, PacketByteBufs.empty());
		});
		// 펜 → 칩
		reset(r, 680, 1, 400);
		r.at(696, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 3;
			r.record(44, "12_pen_chip");
		});
		press(r, 699, 701, false);
		r.at(703, c -> c.player.getInventory().selectedSlot = 0);
		r.follow(704, 712, c -> {
			for (TrickChipEntity chip : c.world.getEntitiesByClass(TrickChipEntity.class, c.player.getBoundingBox().expand(20), e -> e.state() == TrickChipEntity.AIR)) {
				c.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos().add(0, 0.15, 0));
				return;
			}
		});
		press(r, 707, 709, true);
		// 카드 스프링 → 펜: 잔상 연사
		reset(r, 770, 1, 300);
		r.at(774, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 2;
		});
		press(r, 782, 800, false);
		r.at(798, c -> {
			r.record(32, "13_card_echo");
			c.player.getInventory().selectedSlot = 0;
		});
		press(r, 806, 826, true);
		// 펜 ↔ 발리송
		reset(r, 860, 1, 600);
		r.at(872, c -> {
			mobs(c);
			r.record(50, "14_twin");
			c.options.attackKey.setPressed(true);
		});
		r.at(884, c -> c.player.getInventory().selectedSlot = 1);
		r.at(902, c -> c.player.getInventory().selectedSlot = 0);
		r.at(920, c -> c.options.attackKey.setPressed(false));
		// 3인칭
		reset(r, 950, 2, 110);
		r.at(952, c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
		r.at(966, c -> r.record(26, "15_tp_idle"));
		r.at(1000, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			mobs(c);
		});
		r.at(1006, c -> {
			r.record(34, "16_tp_flurry");
			c.options.attackKey.setPressed(true);
		});
		r.at(1034, c -> c.options.attackKey.setPressed(false));
		press(r, 1036, 1038, false);
		r.at(1040, c -> r.record(24, "17_tp_whip"));
		r.at(1080, c -> full(c));
		r.at(1084, c -> {
			r.record(46, "18_tp_storm");
			ClientPlayNetworking.send(ModPackets.STORM, PacketByteBufs.empty());
		});
		// 바닥, 탭
		r.at(1150, c -> {
			clean(c);
			c.options.setPerspective(Perspective.FIRST_PERSON);
			command(c, "tp @s 0.5 -60 0.5 0 40");
			for (int i = 0; i < 3; i++) {
				command(c, "summon item " + (-0.2 + i * 0.7) + " -59.5 2.4 {Item:{id:\"trick_pen:trick_pen\",Count:1b,tag:{modWeight:" + i + "}},PickupDelay:32767}");
				command(c, "item replace entity @s hotbar." + (i + 5) + " with trick_pen:trick_pen{modWeight:" + i + "}");
			}
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		r.at(1180, c -> {
			shot(c, "19_dropped");
			c.setScreen(new CreativeInventoryScreen(c.player, c.player.networkHandler.getEnabledFeatures(), true));
		});
		r.at(1190, c -> tab(c));
		r.at(1200, c -> shot(c, "20_tab"));
		// 서바이벌: 어려움 허스크 열둘과 싸우며 먹기
		r.at(1210, c -> {
			c.setScreen(null);
			clean(c);
			for (String s : new String[] {"tp @s 0.5 -60 0.5 0 8", "clear @s", "gamemode survival", "difficulty hard", "item replace entity @s weapon.offhand with minecraft:bread 16"}) {
				command(c, s);
			}
		});
		r.at(1214, c -> give(c, 1, 110));
		r.at(1230, c -> {
			mobs(c);
			mobs(c);
		});
		r.at(1238, c -> {
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(8));
			c.options.attackKey.setPressed(true);
			c.options.useKey.setPressed(true);
		});
		r.at(1300, c -> r.record(16, "21_survival"));
		for (int t = 1240; t <= 1420; t += 30) {
			int at = t;
			r.at(t, c -> System.out.println("[shots] survival t=" + at + " health=" + serverPlayer(c).getHealth() + " food=" + serverPlayer(c).getHungerManager().getFoodLevel() + " bread=" + serverPlayer(c).getOffHandStack().getCount()));
		}
		r.at(1425, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
			clean(c);
			command(c, "gamemode creative");
			command(c, "item replace entity @s weapon.offhand with air");
			c.options.getMainArm().setValue(Arm.LEFT);
			c.options.sendClientSettings();
			give(c, 2, 500);
		});
		r.at(1450, c -> {
			mobs(c);
			r.record(20, "22_left_handed");
		});
		press(r, 1454, 1468, true);
		r.at(1485, MinecraftClient::scheduleStop);
	}

	/** 크리에이티브 화면을 우리 탭으로 넘긴다. */
	private static void tab(MinecraftClient c) {
		ItemGroup group = Registries.ITEM_GROUP.get(ModItemGroups.MAIN);
		if (c.currentScreen instanceof CreativeInventoryScreen screen) {
			try {
				for (var method : screen.getClass().getMethods()) {
					if (method.getParameterCount() == 0 && method.getName().matches("fabric_nextPage|switchToNextPage")) {
						method.invoke(screen);
					}
				}
				for (var method : CreativeInventoryScreen.class.getDeclaredMethods()) {
					if (method.getReturnType() == void.class && method.getParameterCount() == 1 && method.getParameterTypes()[0] == ItemGroup.class) {
						method.setAccessible(true);
						method.invoke(screen, group);
					}
				}
			} catch (ReflectiveOperationException e) {
				System.out.println("[shots] tab: " + e.getClass().getSimpleName() + " " + e.getMessage());
			}
		}
	}

	private static void reset(ShotRunner r, int at, int mod, float rpm) {
		r.at(at, c -> {
			clean(c);
			command(c, "tp @s 0.5 -60 0.5 0 8");
			give(c, mod, rpm);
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

	private static void full(MinecraftClient client) {
		client.getServer().execute(() -> MomentumCore.gain(serverPlayer(client), 100));
	}

	/** 펜을 잠깐 내려놓았다가 새것으로 바꿔야 서버가 적어 둔 회전수를 다시 읽는다. */
	private static void give(MinecraftClient client, int mod, float rpm) {
		client.getServer().execute(() -> {
			ItemStack pen = new ItemStack(ModItems.TRICK_PEN), knife = new ItemStack(com.flipping_balisong.registry.ModItems.FLIPPING_BALISONG), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), chip = new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP);
			PenData d = new PenData();
			d.modWeight = mod;
			d.rpm = rpm;
			d.write(pen);
			new BalisongData().write(knife);
			new DeckData().write(deck);
			ServerPlayerEntity player = serverPlayer(client);
			com.trick_pen.combat.PenSpinCombatHandler.forget(player);
			ItemStack[] all = {pen, knife, deck, chip};
			for (int i = 0; i < all.length; i++) {
				player.getInventory().setStack(i, all[i]);
			}
			player.getInventory().selectedSlot = 0;
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}
}
