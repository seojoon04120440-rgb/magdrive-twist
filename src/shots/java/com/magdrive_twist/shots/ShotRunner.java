package com.magdrive_twist.shots;

import com.magdrive_twist.client.gui.TensionDialScreen;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.network.ModPackets;
import com.magdrive_twist.registry.ModItems;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

/** 개발용: 평지 월드를 만들고 정해진 순서대로 움직이며 화면을 찍은 뒤 게임을 끈다. 배포 jar 에는 들어가지 않는다. */
public class ShotRunner implements ClientModInitializer {
	private final TreeMap<Integer, Consumer<MinecraftClient>> script = new TreeMap<>();
	private int time = -1, title;
	private int recordUntil = -1;
	private String recordName = "";
	private boolean creating;
	/** 참이면 평지 대신 보통 월드(구조물 포함). */
	static boolean wild;

	@Override
	public void onInitializeClient() {
		// SHOTS=cube 면 큐브, deck 이면 카드 덱, chip 이면 트릭 칩과 연계, yoyo 면 요요, balisong 이면 발리송, pen 이면 펜, 아니면 카지노를 찍는다
		String what = System.getenv("SHOTS");
		if ("cube".equals(what)) {
			write();
		} else if ("deck".equals(what)) {
			DeckShots.write(this);
		} else if ("chip".equals(what)) {
			ChipShots.write(this);
		} else if ("yoyo".equals(what)) {
			YoyoShots.write(this);
		} else if ("balisong".equals(what)) {
			BalisongShots.write(this);
		} else if ("pen".equals(what)) {
			PenShots.write(this);
		} else if ("wild".equals(what)) {
			WildShots.write(this);
		} else {
			BenchShots.write(this);
		}
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void write() {
		at(20, c -> {
			command(c, "time set 3000");
			command(c, "gamerule doDaylightCycle false");
			command(c, "gamerule doMobSpawning false");
			command(c, "gamerule doWeatherCycle false");
			command(c, "weather clear");
			command(c, "gamerule announceAdvancements false");
			command(c, "tp @s 0.5 -60 0.5 0 8");
			give(c, 0, 5, 3, 0);
			c.inGameHud.getChatHud().clear(true);
		});
		at(70, c -> {
			c.inGameHud.getChatHud().clear(true);
			shot(c, "01_fp_idle");
		});
		// 손장난과 1인칭 공격
		at(90, c -> {
			mobs(c);
			record(80, "02_fp_attack");
			c.options.attackKey.setPressed(true);
		});
		at(150, c -> c.options.attackKey.setPressed(false));
		at(190, c -> {
			command(c, "kill @e[type=!player]");
			c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
		});
		at(215, c -> shot(c, "03_tp_idle_front"));
		at(218, c -> c.options.setPerspective(Perspective.THIRD_PERSON_BACK));
		at(224, c -> shot(c, "04_tp_idle_back"));
		at(230, c -> c.options.sneakKey.setPressed(true));
		at(242, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
		});
		at(246, c -> {
			shot(c, "05_tp_sneak");
			c.options.sneakKey.setPressed(false);
		});
		at(262, c -> {
			record(44, "06_tp_attack");
			c.options.attackKey.setPressed(true);
		});
		at(300, c -> c.options.attackKey.setPressed(false));
		// 우클릭 인스펙션
		at(320, c -> {
			command(c, "kill @e[type=!player]");
			c.options.setPerspective(Perspective.FIRST_PERSON);
			c.options.useKey.setPressed(true);
		});
		at(350, c -> shot(c, "07_fp_inspect"));
		at(352, c -> c.options.useKey.setPressed(false));
		// 궁극기 1인칭
		at(380, c -> {
			give(c, 100, 8, 4, 1);
			mobs(c);
		});
		at(420, c -> shot(c, "08_fp_scrambled"));
		at(424, c -> {
			record(44, "09_fp_cfop");
			ClientPlayNetworking.send(ModPackets.CFOP, PacketByteBufs.empty());
		});
		at(640, c -> {
			command(c, "kill @e[type=!player]");
			c.options.setPerspective(Perspective.FIRST_PERSON);
			give(c, 48, 9, 6, 1);
			mobs(c);
		});
		at(670, c -> {
			record(40, "11_fp_silk");
			c.options.attackKey.setPressed(true);
		});
		at(705, c -> c.options.attackKey.setPressed(false));
		at(730, c -> c.setScreen(new TensionDialScreen(CubeData.read(c.player.getMainHandStack()))));
		at(770, c -> shot(c, "12_gui"));
		at(772, c -> {
			if (c.currentScreen instanceof TensionDialScreen s) {
				s.mouseScrolled(0, 0, 1);
				s.mouseScrolled(0, 0, 1);
				s.mouseClicked(s.width / 2.0 + 130, s.height / 2.0 - 51, 0);
			}
		});
		at(795, c -> shot(c, "13_gui_changed"));
		at(800, c -> c.setScreen(new InventoryScreen(c.player)));
		at(815, c -> shot(c, "14_inventory"));
		at(820, c -> {
			c.setScreen(null);
			command(c, "tp @s 0.5 -60 0.5 0 40");
			command(c, "summon item 0.5 -59.5 2.6 {Item:{id:\"magdrive_twist:magdrive_cube\",Count:1b,tag:{cfopCharge:60}},PickupDelay:32767}");
			command(c, "item replace entity @s weapon.mainhand with air");
		});
		at(850, c -> shot(c, "15_dropped"));
		// 서바이벌: 빵을 먹으면서 여섯 마리와 싸운다
		at(860, c -> {
			command(c, "kill @e[type=!player]");
			command(c, "gamemode survival");
			command(c, "difficulty hard");
			command(c, "tp @s 0.5 -60 0.5 0 8");
			command(c, "item replace entity @s weapon.offhand with minecraft:bread 16");
			give(c, 0, 5, 4, 0);
			c.getServer().execute(() -> serverPlayer(c).getHungerManager().setFoodLevel(8));
		});
		at(885, c -> shot(c, "16_offhand"));
		at(890, c -> {
			mobs(c);
			mobs(c);
		});
		at(900, c -> {
			record(60, "17_survival");
			c.options.attackKey.setPressed(true);
			c.options.useKey.setPressed(true);
		});
		for (int t = 900; t <= 1100; t += 20) {
			at(t + 1, c -> System.out.println("[shots] survival t=" + time + " health=" + serverPlayer(c).getHealth() + " food=" + serverPlayer(c).getHungerManager().getFoodLevel() + " bread=" + serverPlayer(c).getOffHandStack().getCount()));
		}
		at(1010, c -> {
			c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
			record(30, "18_survival_tp");
		});
		at(1105, c -> {
			c.options.attackKey.setPressed(false);
			c.options.useKey.setPressed(false);
			command(c, "kill @e[type=!player]");
			command(c, "gamemode creative");
			command(c, "item replace entity @s weapon.offhand with air");
			c.options.setPerspective(Perspective.FIRST_PERSON);
			c.options.getMainArm().setValue(Arm.LEFT);
			c.options.sendClientSettings();
			give(c, 30, 5, 3, 0);
		});
		at(1150, c -> shot(c, "19_left_handed"));
		at(1160, MinecraftClient::scheduleStop);
	}

	/** 같은 틱에 여러 번 적으면 차례로 한다. */
	void at(int tick, Consumer<MinecraftClient> action) {
		script.merge(tick, action, Consumer::andThen);
	}

	/** from 부터 to 까지 매 틱 한다. */
	void follow(int from, int to, Consumer<MinecraftClient> action) {
		for (int t = from; t <= to; t++) {
			at(t, action);
		}
	}

	private void tick(MinecraftClient client) {
		if (client.player == null || client.world == null) {
			client.options.pauseOnLostFocus = false;
			if (client.currentScreen instanceof TitleScreen && !creating && ++title > 20) {
				creating = true;
				System.out.println("[shots] creating world");
				client.createIntegratedServerLoader().createAndStart("shots", new LevelInfo("shots", GameMode.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), DataConfiguration.SAFE_MODE),
						new GeneratorOptions(17L, wild, false), registries -> registries.get(RegistryKeys.WORLD_PRESET).entryOf(wild ? WorldPresets.DEFAULT : WorldPresets.FLAT).value().createDimensionsRegistryHolder());
			}
			return;
		}
		if (time < 0 && client.currentScreen != null) {
			return;
		}
		time++;
		Consumer<MinecraftClient> action = script.get(time);
		if (action != null) {
			System.out.println("[shots] t=" + time);
			action.accept(client);
		}
		if (time <= recordUntil) {
			shot(client, recordName + String.format("_%03d", recordUntil - (recordUntil - time)));
		}
	}

	void record(int ticks, String name) {
		recordUntil = time + ticks;
		recordName = name;
	}

	static void command(MinecraftClient client, String command) {
		client.getServer().execute(() -> client.getServer().getCommandManager().executeWithPrefix(serverPlayer(client).getCommandSource().withLevel(4).withSilent(), command));
	}

	static ServerPlayerEntity serverPlayer(MinecraftClient client) {
		return client.getServer().getPlayerManager().getPlayerList().get(0);
	}

	private static void give(MinecraftClient client, int charge, int tension, int travel, int lube) {
		client.getServer().execute(() -> {
			ItemStack stack = new ItemStack(ModItems.MAGDRIVE_CUBE);
			CubeData d = new CubeData();
			d.cfopCharge = charge;
			d.tensionGear = tension;
			d.travelGear = travel;
			d.lubeMode = lube;
			d.write(stack);
			ServerPlayerEntity player = serverPlayer(client);
			player.getInventory().selectedSlot = 0;
			player.getInventory().setStack(0, stack);
			player.playerScreenHandler.sendContentUpdates();
		});
		client.player.getInventory().selectedSlot = 0;
	}

	static void mobs(MinecraftClient client) {
		double[][] at = {{0.5, 3.4}, {2.4, 3.8}, {-1.6, 4.2}, {3.6, 6}, {-3.4, 6.4}, {0.8, 7}};
		for (double[] p : at) {
			command(client, "summon minecraft:husk " + p[0] + " -60 " + p[1] + " {NoAI:0b,Attributes:[{Name:\"generic.max_health\",Base:200}],Health:200f,Rotation:[180f,0f],Silent:1b}");
		}
	}

	static void shot(MinecraftClient client, String name) {
		ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png", client.getFramebuffer(), text -> {
		});
	}
}
