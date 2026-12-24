package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.mobs;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import com.cardistry_deck.item.DeckData;
import com.flipping_balisong.item.BalisongData;
import com.flipping_balisong.network.ModPackets;
import com.flipping_balisong.registry.ModItems;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.momentum.MomentumCore;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_yoyo.item.YoyoData;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.command.argument.EntityAnchorArgumentType;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;

/** 발리송을 찍는 순서. 핫바는 발리송, 덱, 칩, 요요, 큐브. */
final class BalisongShots {
	private BalisongShots() {
	}

	static void write(ShotRunner r) {
		r.at(20, c -> {
			for (String s : new String[] {"time set 3000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamerule announceAdvancements false", "tp @s 0.5 -60 0.5 0 8"}) {
				command(c, s);
			}
			give(c, 0);
		});
		r.at(60, c -> clean(c));
		r.at(66, c -> c.inGameHud.getChatHud().clear(true));
		r.at(70, c -> r.record(60, "01_idle_rollover"));
		r.at(140, c -> r.record(50, "02_idle_fanning"));
		// 콤보
		reset(r, 200, 0);
		r.at(220, c -> {
			mobs(c);
			r.record(50, "03_combo");
			c.options.attackKey.setPressed(true);
		});
		r.at(256, c -> c.options.attackKey.setPressed(false));
		// 패링: 허스크가 때리게 두고 받아친다
		reset(r, 290, 1);
		r.at(300, c -> {
			command(c, "gamemode survival");
			command(c, "difficulty normal");
			command(c, "summon minecraft:husk 0.5 -60 2.6 {Attributes:[{Name:\"generic.max_health\",Base:200}],Health:200f,Rotation:[180f,0f],Silent:1b}");
			command(c, "summon minecraft:husk 1.9 -60 3.2 {Attributes:[{Name:\"generic.max_health\",Base:200}],Health:200f,Rotation:[180f,0f],Silent:1b}");
			r.record(50, "04_parry");
		});
		press(r, 304, 330, false);
		press(r, 331, 345, true);
		// 화살 튕기기
		r.at(360, c -> {
			clean(c);
			command(c, "gamemode creative");
			command(c, "tp @s 0.5 -60 0.5 0 0");
			r.record(20, "05_arrow");
		});
		press(r, 362, 364, false);
		r.at(362, c -> c.getServer().execute(() -> {
			ServerPlayerEntity player = serverPlayer(c);
			ArrowEntity arrow = new ArrowEntity(player.getWorld(), player.getX() + 0.2, player.getEyeY(), player.getZ() + 9);
			arrow.setVelocity(0, 0.06, -1.6);
			player.getWorld().spawnEntity(arrow);
		}));
		// 스냅 윕
		reset(r, 400, 2);
		r.at(414, c -> {
			mobs(c);
			c.options.sneakKey.setPressed(true);
		});
		r.at(417, c -> r.record(26, "06_whip"));
		press(r, 418, 420, false);
		r.at(424, c -> c.options.sneakKey.setPressed(false));
		// 마감 바꾸기
		reset(r, 460, 2);
		r.at(476, c -> {
			r.record(20, "07_finish");
			ClientPlayNetworking.send(ModPackets.FINISH, PacketByteBufs.empty());
			com.flipping_balisong.client.ClientBalisong.of(c.player).start(c.player, com.flipping_balisong.combat.BalisongCombatHandler.SWAP);
		});
		// 블레이드 스톰
		reset(r, 510, 0);
		r.at(520, c -> {
			mobs(c);
			full(c);
		});
		r.at(532, c -> r.record(8, "08_ready_glow"));
		r.at(544, c -> {
			r.record(46, "09_storm");
			ClientPlayNetworking.send(ModPackets.STORM, PacketByteBufs.empty());
		});
		// 칩 → 발리송
		reset(r, 610, 0);
		r.at(626, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 2;
			r.record(40, "10_chip_cut");
		});
		press(r, 629, 631, false);
		r.at(633, c -> c.player.getInventory().selectedSlot = 0);
		r.follow(634, 641, c -> {
			for (TrickChipEntity chip : c.world.getEntitiesByClass(TrickChipEntity.class, c.player.getBoundingBox().expand(20), e -> e.state() == TrickChipEntity.AIR)) {
				c.player.lookAt(EntityAnchorArgumentType.EntityAnchor.EYES, chip.getPos().add(0, 0.15, 0));
				return;
			}
		});
		press(r, 637, 639, true);
		// 카드 → 발리송
		reset(r, 690, 1);
		r.at(694, c -> {
			c.player.getInventory().selectedSlot = 1;
			command(c, "tp @s 0.5 -60 0.5 0 48");
		});
		press(r, 700, 728, false);
		r.at(732, c -> {
			command(c, "tp @s 0.5 -60 0.5 0 10");
			mobs(c);
			c.player.getInventory().selectedSlot = 0;
		});
		r.at(744, c -> {
			r.record(44, "11_card_wrap");
			c.options.attackKey.setPressed(true);
		});
		r.at(770, c -> c.options.attackKey.setPressed(false));
		// 요요 → 발리송
		reset(r, 830, 0);
		r.at(844, c -> {
			mobs(c);
			c.player.getInventory().selectedSlot = 3;
		});
		press(r, 850, 872, false);
		r.at(880, c -> {
			c.player.getInventory().selectedSlot = 0;
			r.record(34, "12_yoyo_snap");
		});
		press(r, 882, 902, true);
		// 3인칭
		reset(r, 930, 0);
		r.at(932, c -> c.options.setPerspective(Perspective.THIRD_PERSON_FRONT));
		r.at(946, c -> r.record(30, "13_tp_idle"));
		r.at(980, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			mobs(c);
		});
		r.at(988, c -> {
			r.record(40, "14_tp_combo");
			c.options.attackKey.setPressed(true);
		});
		r.at(1016, c -> c.options.attackKey.setPressed(false));
		reset(r, 1040, 3);
		r.at(1050, c -> {
			mobs(c);
			full(c);
		});
		r.at(1064, c -> {
			r.record(44, "15_tp_storm");
			ClientPlayNetworking.send(ModPackets.STORM, PacketByteBufs.empty());
		});
		// 나머지 네 무기: 게이지 없이 빛으로 찬 것을 본다
		r.at(1125, c -> {
			clean(c);
			c.options.setPerspective(Perspective.FIRST_PERSON);
			give(c, 0);
			full(c);
		});
		for (int i = 1; i <= 4; i++) {
			int slot = i;
			r.at(1140 + i * 30, c -> {
				full(c);
				c.player.getInventory().selectedSlot = slot;
			});
			r.at(1140 + i * 30 + 18, c -> r.record(6, "16_glow_" + slot));
		}
		// 바닥과 인벤토리
		r.at(1300, c -> {
			command(c, "tp @s 0.5 -60 0.5 0 40");
			for (int i = 0; i < 4; i++) {
				command(c, "summon item " + (-0.5 + i * 0.6) + " -59.5 2.4 {Item:{id:\"flipping_balisong:flipping_balisong\",Count:1b,tag:{bladeFinish:" + i + "}},PickupDelay:32767}");
				command(c, "item replace entity @s hotbar." + (i + 5) + " with flipping_balisong:flipping_balisong{bladeFinish:" + i + "}");
			}
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		r.at(1330, c -> {
			shot(c, "17_dropped");
			c.setScreen(new InventoryScreen(c.player));
		});
		r.at(1345, c -> shot(c, "18_inventory"));
		// 서바이벌: 어려움 허스크 열둘과 싸우며 먹기
		r.at(1360, c -> {
			c.setScreen(null);
			clean(c);
			for (String s : new String[] {"tp @s 0.5 -60 0.5 0 8", "clear @s", "gamemode survival", "difficulty hard", "item replace entity @s weapon.offhand with minecraft:bread 16"}) {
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
			give(c, 2);
		});
		r.at(1600, c -> {
			mobs(c);
			r.record(26, "20_left_handed");
		});
		press(r, 1604, 1622, true);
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

	private static void full(MinecraftClient client) {
		client.getServer().execute(() -> MomentumCore.gain(serverPlayer(client), 100));
	}

	private static void give(MinecraftClient client, int finish) {
		client.getServer().execute(() -> {
			ItemStack knife = new ItemStack(ModItems.FLIPPING_BALISONG), deck = new ItemStack(com.cardistry_deck.registry.ModItems.CARDISTRY_DECK), chip = new ItemStack(com.trick_chip.registry.ModItems.TRICK_CHIP), yoyo = new ItemStack(com.trick_yoyo.registry.ModItems.TRICK_YOYO), cube = new ItemStack(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE);
			BalisongData d = new BalisongData();
			d.finish = finish;
			d.write(knife);
			DeckData c = new DeckData();
			c.flourishCharge = 100;
			c.write(deck);
			new YoyoData().write(yoyo);
			CubeData q = new CubeData();
			q.cfopCharge = 100;
			q.write(cube);
			ServerPlayerEntity player = serverPlayer(client);
			ItemStack[] all = {knife, deck, chip, yoyo, cube};
			for (int i = 0; i < all.length; i++) {
				player.getInventory().setStack(i, all[i]);
			}
			player.getInventory().selectedSlot = 0;
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}
}
