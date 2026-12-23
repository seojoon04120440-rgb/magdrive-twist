package com.cardistry_deck.client;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.client.anim.CardistryAnimation;
import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.client.gui.DeckCustomScreen;
import com.cardistry_deck.client.hud.DeckHud;
import com.cardistry_deck.client.render.CardTrapRenderer;
import com.cardistry_deck.client.render.DeckFeature;
import com.cardistry_deck.client.render.DeckItemRenderer;
import com.cardistry_deck.client.render.PlayingCardRenderer;
import com.cardistry_deck.client.sound.SpringSound;
import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.cardistry_deck.item.CardistryDeckItem;
import com.cardistry_deck.item.DeckData;
import com.cardistry_deck.network.ModPackets;
import com.cardistry_deck.network.ModPackets.Fx;
import com.cardistry_deck.registry.ModEntities;
import com.cardistry_deck.registry.ModItems;
import com.cardistry_deck.registry.ModSounds;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.momentum.Weapon;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;

public class CardistryDeckClient implements ClientModInitializer {
	private static final Map<Integer, SpringSound> SPRING_SOUNDS = new HashMap<>();
	private static boolean customHeld, ultimateHeld, springHeld;
	private static float nextSwing, lastSwing = -1000f;
	private static int combo;

	@Override
	public void onInitializeClient() {
		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.CARDISTRY_DECK, new DeckItemRenderer());
		EntityRendererRegistry.register(ModEntities.PLAYING_CARD, PlayingCardRenderer::new);
		EntityRendererRegistry.register(ModEntities.CARD_TRAP, CardTrapRenderer::new);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new DeckFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(CardistryDeckMod.id("cardist"), 1201, CardistryAnimation::new);
		HudRenderCallback.EVENT.register(DeckHud::render);
		WorldRenderEvents.AFTER_ENTITIES.register(CardFx::render);

		CardistryDeckItem.openCustomizer = () -> openCustomizer(MinecraftClient.getInstance());
		CardistryDeckItem.requestSpring = CardistryDeckClient::requestSpring;
		PlayingCardEntity.landed = CardFx::landed;
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(CardistryDeckClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(CardistryDeckClient::reset));
		registerPackets();
	}

	private static void registerPackets() {
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.SYNC, (client, handler, buf, sender) -> {
			int id = buf.readVarInt();
			DeckData data = DeckData.readAll(buf);
			client.execute(() -> {
				ClientDeck.byId(id).data = data;
				if (client.player != null && client.player.getId() == id && client.currentScreen instanceof DeckCustomScreen screen) {
					screen.synced(data);
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			int owner = buf.readVarInt();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float yaw = buf.readFloat(), pitch = buf.readFloat(), a = buf.readFloat(), b = buf.readFloat();
			int count = buf.readByte();
			List<Vec3d> points = new ArrayList<>(Math.max(0, count));
			for (int i = 0; i < count; i++) {
				points.add(pos.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
			}
			client.execute(() -> CardFx.play(fx, owner, pos, yaw, pitch, a, b, points));
		});
	}

	// ---- 입력 ---------------------------------------------------------------

	/** 좌클릭. true 를 돌려주면 바닐라 공격과 블록 캐기가 취소된다. 누르고 있으면 콤보가 이어진다. */
	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !CardistryDeckItem.isHeld(player)) {
			return false;
		}
		ClientDeck deck = ClientDeck.of(player);
		float now = ClientCube.now();
		if (deck.flourishing() || now < nextSwing && nextSwing - now < 40f) {
			return true;
		}
		DeckData d = DeckData.read(player.getMainHandStack());
		if (d.isSpringing) {
			// 컷 캔슬
			ClientPlayNetworking.send(ModPackets.FLOURISH, PacketByteBufs.empty());
			CardFx.play(Fx.CUT, player.getId(), player.getPos(), player.getYaw(), player.getPitch(), d.springCharge(), 0, List.of());
			player.playSound(ModSounds.CARD_CURTAIN, 1f, 1f);
			nextSwing = now + DeckConfig.CUT_TICKS;
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.CARD);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastSwing > DeckConfig.COMBO_RESET_TICKS || now < lastSwing) {
			combo = 0;
		}
		int ticks = DeckConfig.ticks(combo, d.backDesign);
		ClientPlayNetworking.send(ModPackets.FLOURISH, PacketByteBufs.empty());
		CardFx.play(Fx.SWING, player.getId(), player.getPos(), player.getYaw(), player.getPitch(), combo, ticks, List.of());
		player.playSound(FlourishHandler.swingSound(combo), 0.9f, FlourishHandler.swingPitch(combo));
		nextSwing = now + ticks;
		lastSwing = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.CARD, combo);
		return true;
	}

	/** 우클릭이 상자나 문에 쓰이지 않고 덱까지 왔을 때만 불린다. 누르고 있으면 바닐라가 4틱마다 다시 부른다. 좌클릭을 함께 누르고 있으면 콤보가 먼저다. */
	private static void requestSpring() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null && !client.options.attackKey.isPressed() && !client.player.isSpectator() && !ClientDeck.of(client.player).flourishing() && ClientCube.now() >= nextSwing - 3f) {
			springHeld = true;
			ClientPlayNetworking.send(ModPackets.SPRING, hold(true));
		}
	}

	private static PacketByteBuf hold(boolean hold) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(hold);
		return buf;
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientDeck.prune(client);
		CardFx.tick(client.world);
		DeckHud.tick(player);
		sounds(client);

		if (springHeld && (!client.options.useKey.isPressed() || client.currentScreen != null || !CardistryDeckItem.isHeld(player))) {
			springHeld = false;
			ClientPlayNetworking.send(ModPackets.SPRING, hold(false));
		}
		boolean custom = MagDriveTwistClient.pressed(client, MagDriveTwistClient.tuneKey()), ultimate = MagDriveTwistClient.pressed(client, MagDriveTwistClient.ultimateKey());
		if (client.currentScreen == null && CardistryDeckItem.isHeld(player) && !player.isSpectator()) {
			if (custom && !customHeld) {
				openCustomizer(client);
			}
			if (ultimate && !ultimateHeld && !ClientDeck.of(player).flourishing()) {
				if (DeckData.read(player.getMainHandStack()).flourishCharge >= 100) {
					ClientPlayNetworking.send(ModPackets.SYBIL, PacketByteBufs.empty());
					combo = 0;
				} else {
					DeckHud.denied();
				}
			}
		}
		customHeld = custom;
		ultimateHeld = ultimate;
	}

	/** 스프링 소리는 쏟고 있는 사람마다 하나씩 붙는다. */
	private static void sounds(MinecraftClient client) {
		SPRING_SOUNDS.values().removeIf(SpringSound::isDone);
		SpringSound.playing = SPRING_SOUNDS.size();
		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (CardistryDeckItem.isHeld(player) && DeckData.read(player.getMainHandStack()).isSpringing && !SPRING_SOUNDS.containsKey(player.getId())) {
				ClientDeck.of(player).data.isSpringing = true;
				SpringSound sound = new SpringSound(player);
				SPRING_SOUNDS.put(player.getId(), sound);
				client.getSoundManager().play(sound);
			}
		}
	}

	private static void openCustomizer(MinecraftClient client) {
		if (client.player != null && client.currentScreen == null && CardistryDeckItem.isHeld(client.player) && !ClientDeck.of(client.player).flourishing()) {
			client.setScreen(new DeckCustomScreen(DeckData.read(client.player.getMainHandStack())));
		}
	}

	public static boolean isCustomizing(Entity player) {
		MinecraftClient client = MinecraftClient.getInstance();
		return player == client.player && client.currentScreen instanceof DeckCustomScreen;
	}

	public static boolean isCustomKey(int key, int scan) {
		return MagDriveTwistClient.isTuneKey(key, scan);
	}

	public static String ultimateKeyText() {
		return MagDriveTwistClient.cfopKeyText();
	}

	public static void sendSettings(DeckData data) {
		PacketByteBuf buf = PacketByteBufs.create();
		data.writeSettings(buf);
		ClientPlayNetworking.send(ModPackets.SETTINGS, buf);
	}

	private static void reset() {
		ClientDeck.clear();
		CardFx.clear();
		DeckHud.clear();
		SPRING_SOUNDS.clear();
		combo = 0;
		nextSwing = 0;
		lastSwing = -1000f;
		springHeld = false;
	}
}
