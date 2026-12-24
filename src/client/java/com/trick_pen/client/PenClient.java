package com.trick_pen.client;

import com.magdrive_twist.client.render.GamePainter;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.momentum.Weapon;
import com.trick_pen.PenConfig;
import com.trick_pen.TrickPenMod;
import com.trick_pen.client.anim.PenAnimation;
import com.trick_pen.client.fx.PenFx;
import com.trick_pen.client.render.PenFeature;
import com.trick_pen.client.render.PenItemRenderer;
import com.trick_pen.client.sound.PenSound;
import com.trick_pen.combat.PenSpinCombatHandler;
import com.trick_pen.item.PenData;
import com.trick_pen.item.TrickPenItem;
import com.trick_pen.network.ModPackets;
import com.trick_pen.network.ModPackets.Fx;
import com.trick_pen.registry.ModItems;
import com.trick_pen.registry.ModSounds;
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
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.math.Vec3d;

public class PenClient implements ClientModInitializer {
	private static final Map<Integer, PenSound> SOUNDS = new HashMap<>();
	private static boolean tuneHeld, ultimateHeld;
	private static float nextFlurry, lastFlurry = -1000f, nextWhip, nextDash, nextSwap;
	private static int combo;

	@Override
	public void onInitializeClient() {
		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.TRICK_PEN, GamePainter.finished(new PenItemRenderer()));
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new PenFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(TrickPenMod.id("spinner"), 1205, PenAnimation::new);

		TrickPenItem.whipped = PenClient::whipped;
		TrickPenItem.dashed = PenClient::dashed;
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(PenClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(PenClient::reset));
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			int owner = buf.readVarInt(), mod = buf.readByte();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float a = buf.readFloat(), b = buf.readFloat();
			int count = buf.readByte();
			List<Vec3d> points = new ArrayList<>(Math.max(0, count));
			for (int i = 0; i < count; i++) {
				points.add(pos.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
			}
			client.execute(() -> PenFx.play(fx, owner, mod, pos, a, b, points));
		});
	}

	// ---- 입력 ----------------------------------------------------------------

	private static boolean busy(float now, float next) {
		return now < next && next - now < 60f;
	}

	private static void begin(ClientPlayerEntity player, int move) {
		PenFx.play(Fx.START, player.getId(), PenData.read(player.getMainHandStack()).modWeight, player.getPos(), move, 0, List.of());
	}

	/** 좌클릭. true 를 돌려주면 바닐라 공격과 블록 캐기가 취소된다. 누르고 있으면 연타가 이어지고, 헛쳐도 끊기지 않는다. */
	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !TrickPenItem.isHeld(player)) {
			return false;
		}
		float now = ClientCube.now();
		if (ClientPen.of(player).storming() || busy(now, nextFlurry)) {
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.PEN);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastFlurry > PenConfig.COMBO_RESET_TICKS || now < lastFlurry) {
			combo = 0;
		}
		ClientPlayNetworking.send(ModPackets.FLURRY, PacketByteBufs.empty());
		begin(player, combo);
		player.playSound(ModSounds.PEN_PASS, 0.8f, PenSpinCombatHandler.passPitch(combo));
		int interval = PenConfig.interval(PenData.read(player.getMainHandStack()).rpm);
		nextFlurry = now + (ClientMomentum.twin() ? PenConfig.hasten(interval) : interval);
		lastFlurry = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.PEN, combo);
		return true;
	}

	/** 누르고 있으면 바닐라가 4틱마다 다시 부른다. */
	private static void whipped() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		float now = ClientCube.now();
		if (player == null || ClientPen.of(player).storming() || busy(now, nextWhip) || busy(now, nextFlurry - 3f)) {
			return;
		}
		boolean wave = PenSpinCombatHandler.canWhip(PenData.read(player.getMainHandStack()).rpm);
		begin(player, wave ? PenSpinCombatHandler.WHIP : PenSpinCombatHandler.CATCH);
		player.playSound(ModSounds.PEN_PASS, 0.8f, 1.2f);
		nextWhip = now + (wave ? PenConfig.WHIP_COOLDOWN : PenConfig.WHIP_CATCH + 6);
		nextFlurry = now + (wave ? PenConfig.WHIP_FIRE + 3 : PenConfig.WHIP_CATCH + 1);
		ClientMomentum.attacked(Weapon.PEN, combo);
	}

	private static void dashed() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		float now = ClientCube.now();
		if (player == null || ClientPen.of(player).storming() || busy(now, nextDash)) {
			return;
		}
		begin(player, PenSpinCombatHandler.DASH);
		player.playSound(ModSounds.PEN_DASH, 0.9f, 1f);
		nextDash = now + PenConfig.DASH_COOLDOWN[PenData.read(player.getMainHandStack()).modWeight];
		nextFlurry = now + 2;
		ClientMomentum.attacked(Weapon.PEN, combo);
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientPen.prune(client);
		sounds(client);
		boolean tune = MagDriveTwistClient.pressed(client, MagDriveTwistClient.tuneKey()), ultimate = MagDriveTwistClient.pressed(client, MagDriveTwistClient.ultimateKey());
		if (client.currentScreen == null && TrickPenItem.isHeld(player) && !player.isSpectator() && !ClientPen.of(player).storming()) {
			float now = ClientCube.now();
			if (tune && !tuneHeld && !busy(now, nextSwap) && !busy(now, nextFlurry)) {
				ClientPlayNetworking.send(ModPackets.MOD, PacketByteBufs.empty());
				begin(player, PenSpinCombatHandler.SWAP);
				player.playSound(ModSounds.PEN_MOD, 0.7f, 1f);
				nextSwap = now + PenConfig.SWAP_TICKS;
			}
			if (ultimate && !ultimateHeld) {
				if (ClientMomentum.momentum >= 100) {
					ClientPlayNetworking.send(ModPackets.STORM, PacketByteBufs.empty());
					combo = 0;
				} else {
					WeaponSense.denied(player);
				}
			}
		}
		tuneHeld = tune;
		ultimateHeld = ultimate;
	}

	/** 도는 소리는 빨리 돌리고 있는 사람마다 하나씩 붙는다. */
	private static void sounds(MinecraftClient client) {
		SOUNDS.values().removeIf(PenSound::isDone);
		PenSound.playing = SOUNDS.size();
		for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
			if (!SOUNDS.containsKey(player.getId()) && PenSound.wants(player)) {
				PenSound sound = new PenSound(player);
				SOUNDS.put(player.getId(), sound);
				client.getSoundManager().play(sound);
			}
		}
	}

	private static void reset() {
		ClientPen.clear();
		SOUNDS.clear();
		combo = 0;
		nextFlurry = nextWhip = nextDash = nextSwap = 0;
		lastFlurry = -1000f;
	}
}
