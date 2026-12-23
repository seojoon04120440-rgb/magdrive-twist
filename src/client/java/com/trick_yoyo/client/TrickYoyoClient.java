package com.trick_yoyo.client;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.momentum.Weapon;
import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.YoyoConfig;
import com.trick_yoyo.client.anim.YoyoAnimation;
import com.trick_yoyo.client.fx.YoyoFx;
import com.trick_yoyo.client.gui.YoyoTuneScreen;
import com.trick_yoyo.client.hud.YoyoHud;
import com.trick_yoyo.client.render.TrickYoyoRenderer;
import com.trick_yoyo.client.render.YoyoFeature;
import com.trick_yoyo.client.render.YoyoItemRenderer;
import com.trick_yoyo.client.sound.YoyoSound;
import com.trick_yoyo.combat.YoyoCombat;
import com.trick_yoyo.item.TrickYoyoItem;
import com.trick_yoyo.item.YoyoData;
import com.trick_yoyo.network.ModPackets;
import com.trick_yoyo.network.ModPackets.Fx;
import com.trick_yoyo.registry.ModEntities;
import com.trick_yoyo.registry.ModItems;
import com.trick_yoyo.registry.ModSounds;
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
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;

public class TrickYoyoClient implements ClientModInitializer {
	private static final Map<Integer, YoyoSound> SOUNDS = new HashMap<>();
	private static boolean tuneHeld, ultimateHeld, sleepHeld;
	private static float nextThrow, lastThrow = -1000f, nextLoop;
	private static int combo;

	@Override
	public void onInitializeClient() {
		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.TRICK_YOYO, new YoyoItemRenderer());
		EntityRendererRegistry.register(ModEntities.TRICK_YOYO, TrickYoyoRenderer::new);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new YoyoFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(TrickYoyoMod.id("yoyoer"), 1203, YoyoAnimation::new);
		HudRenderCallback.EVENT.register(YoyoHud::render);
		WorldRenderEvents.AFTER_ENTITIES.register(TrickYoyoRenderer::world);

		TrickYoyoItem.requestSleep = TrickYoyoClient::requestSleep;
		TrickYoyoItem.looped = TrickYoyoClient::looped;
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(TrickYoyoClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(TrickYoyoClient::reset));
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			int owner = buf.readVarInt(), finish = buf.readByte();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float a = buf.readFloat(), b = buf.readFloat();
			int count = buf.readByte();
			List<Vec3d> points = new ArrayList<>(Math.max(0, count));
			for (int i = 0; i < count; i++) {
				points.add(pos.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
			}
			client.execute(() -> YoyoFx.play(fx, owner, finish, pos, a, b, points));
		});
	}

	// ---- 입력 ----------------------------------------------------------------

	private static void begin(ClientPlayerEntity player, int move, float speed) {
		YoyoFx.play(Fx.START, player.getId(), YoyoData.read(player.getMainHandStack()).finish, player.getPos(), move, speed, List.of());
	}

	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !TrickYoyoItem.isHeld(player)) {
			return false;
		}
		float now = ClientCube.now();
		ClientYoyo yoyo = ClientYoyo.of(player);
		if (yoyo.move == YoyoCombat.SLEEP) {
			if (yoyo.clock > 6f) {
				ClientPlayNetworking.send(ModPackets.THROW, PacketByteBufs.empty());
				sleepHeld = false;
				nextThrow = now + YoyoConfig.BIND_TICKS;
			}
			return true;
		}
		if (yoyo.busy() || now < nextThrow && nextThrow - now < 60f) {
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.YOYO);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastThrow > YoyoConfig.COMBO_RESET_TICKS || now < lastThrow) {
			combo = 0;
		}
		int bearing = YoyoData.read(player.getMainHandStack()).bearing;
		ClientPlayNetworking.send(ModPackets.THROW, PacketByteBufs.empty());
		begin(player, combo, TrickYoyoItem.speed(bearing));
		player.playSound(ModSounds.YOYO_THROW, 0.8f, YoyoCombat.throwPitch(combo));
		nextThrow = now + YoyoConfig.interval(combo, bearing);
		lastThrow = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.YOYO, combo);
		return true;
	}

	/** 우클릭이 상자나 문에 쓰이지 않고 요요까지 왔을 때만 불린다. */
	private static void requestSleep() {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		if (player == null || client.options.attackKey.isPressed() || player.isSpectator()) {
			return;
		}
		ClientYoyo yoyo = ClientYoyo.of(player);
		float now = ClientCube.now();
		if (yoyo.busy() || yoyo.move == YoyoCombat.SLEEP || now < nextThrow - 2f && nextThrow - now < 60f) {
			return;
		}
		sleepHeld = true;
		ClientPlayNetworking.send(ModPackets.SLEEP, hold(true));
		begin(player, YoyoCombat.SLEEP, 1f);
		player.playSound(ModSounds.YOYO_THROW, 0.8f, 0.94f);
		nextThrow = now + 6f;
		ClientMomentum.attacked(Weapon.YOYO, 1);
	}

	private static void looped() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		float now = ClientCube.now();
		if (player == null || ClientYoyo.of(player).busy() || now < nextThrow - 2f && nextThrow - now < 60f || now < nextLoop && nextLoop - now < 100f) {
			return;
		}
		begin(player, YoyoCombat.LOOP, 1f);
		player.playSound(ModSounds.YOYO_LOOPING, 0.9f, 1f);
		nextThrow = now + YoyoConfig.LOOP_WINDUP + YoyoConfig.LOOP_TICKS;
		nextLoop = nextThrow + YoyoConfig.LOOP_REST;
		ClientMomentum.attacked(Weapon.YOYO, 1);
	}

	private static PacketByteBuf hold(boolean hold) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBoolean(hold);
		return buf;
	}

	public static void sendTuning(YoyoData data) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(data.bearing);
		buf.writeByte(data.finish);
		ClientPlayNetworking.send(ModPackets.TUNE, buf);
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientYoyo.prune(client);
		ClientYoyo.of(player).tick(player);
		YoyoFx.tick(client);
		YoyoHud.tick();
		sounds(client);
		boolean held = TrickYoyoItem.isHeld(player) && !player.isSpectator();
		if (sleepHeld && (!client.options.useKey.isPressed() || client.currentScreen != null || !held)) {
			sleepHeld = false;
			// 무기를 바꾼 것이면 요요는 그 자리에서 더 돈다. 되받으라는 신호를 보내지 않는다
			if (held) {
				ClientPlayNetworking.send(ModPackets.SLEEP, hold(false));
			}
		}
		boolean tune = MagDriveTwistClient.pressed(client, MagDriveTwistClient.tuneKey()), ultimate = MagDriveTwistClient.pressed(client, MagDriveTwistClient.ultimateKey());
		if (client.currentScreen == null && held) {
			ClientYoyo yoyo = ClientYoyo.of(player);
			if (tune && !tuneHeld && yoyo.move == YoyoCombat.NONE) {
				client.setScreen(new YoyoTuneScreen(YoyoData.read(player.getMainHandStack())));
			}
			if (ultimate && !ultimateHeld && !yoyo.busy()) {
				if (ClientMomentum.momentum >= 100) {
					ClientPlayNetworking.send(ModPackets.STAR, PacketByteBufs.empty());
					combo = 0;
				} else {
					YoyoHud.denied();
				}
			}
		}
		tuneHeld = tune;
		ultimateHeld = ultimate;
	}

	private static void sounds(MinecraftClient client) {
		SOUNDS.values().removeIf(YoyoSound::isDone);
		YoyoSound.playing = SOUNDS.size();
		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (YoyoSound.wants(ClientYoyo.of(player)) && !SOUNDS.containsKey(player.getId())) {
				YoyoSound sound = new YoyoSound(player);
				SOUNDS.put(player.getId(), sound);
				client.getSoundManager().play(sound);
			}
		}
	}

	private static void reset() {
		ClientYoyo.clear();
		SOUNDS.clear();
		combo = 0;
		nextThrow = nextLoop = 0;
		lastThrow = -1000f;
		sleepHeld = false;
	}
}
