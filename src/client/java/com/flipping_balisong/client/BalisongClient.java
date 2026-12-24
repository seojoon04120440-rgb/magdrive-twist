package com.flipping_balisong.client;

import com.magdrive_twist.client.render.GamePainter;
import com.flipping_balisong.BalisongConfig;
import com.flipping_balisong.BalisongMod;
import com.flipping_balisong.client.anim.BalisongAnimation;
import com.flipping_balisong.client.fx.BalisongFx;
import com.flipping_balisong.client.render.BalisongFeature;
import com.flipping_balisong.client.render.BalisongItemRenderer;
import com.flipping_balisong.combat.BalisongCombatHandler;
import com.flipping_balisong.item.BalisongData;
import com.flipping_balisong.item.FlippingBalisongItem;
import com.flipping_balisong.network.ModPackets;
import com.flipping_balisong.network.ModPackets.Fx;
import com.flipping_balisong.registry.ModItems;
import com.flipping_balisong.registry.ModSounds;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.momentum.Weapon;
import com.trick_pen.PenConfig;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.math.Vec3d;

public class BalisongClient implements ClientModInitializer {
	private static boolean tuneHeld, ultimateHeld;
	private static float nextSlash, lastSlash = -1000f, nextGuard, nextWhip, nextSwap;
	private static int combo;

	@Override
	public void onInitializeClient() {
		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.FLIPPING_BALISONG, GamePainter.finished(new BalisongItemRenderer()));
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new BalisongFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(BalisongMod.id("flipper"), 1204, BalisongAnimation::new);

		FlippingBalisongItem.guarded = BalisongClient::guarded;
		FlippingBalisongItem.whipped = BalisongClient::whipped;
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(BalisongClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(BalisongClient::reset));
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
			client.execute(() -> {
				if (fx == Fx.CLASH && client.player != null && client.player.getId() == owner) {
					// 받아 낸 직후에는 바로 되받아칠 수 있다
					nextSlash = nextGuard = ClientCube.now();
				}
				BalisongFx.play(fx, owner, finish, pos, a, b, points);
			});
		});
	}

	// ---- 입력 ----------------------------------------------------------------

	private static boolean busy(float now, float next) {
		return now < next && next - now < 60f;
	}

	private static void begin(ClientPlayerEntity player, int move) {
		BalisongFx.play(Fx.START, player.getId(), BalisongData.read(player.getMainHandStack()).finish, player.getPos(), move, 0, List.of());
	}

	/** 좌클릭. true 를 돌려주면 바닐라 공격과 블록 캐기가 취소된다. 누르고 있으면 콤보가 이어진다. */
	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !FlippingBalisongItem.isHeld(player)) {
			return false;
		}
		float now = ClientCube.now();
		if (ClientBalisong.of(player).storming() || busy(now, nextSlash)) {
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.BALISONG);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastSlash > BalisongConfig.COMBO_RESET_TICKS || now < lastSlash) {
			combo = 0;
		}
		ClientPlayNetworking.send(ModPackets.SLASH, PacketByteBufs.empty());
		begin(player, combo);
		player.playSound(ModSounds.BALISONG_FLIP, 0.7f, BalisongCombatHandler.flipPitch(combo));
		nextSlash = now + (ClientMomentum.twin() ? PenConfig.hasten(BalisongConfig.INTERVAL[combo]) : BalisongConfig.INTERVAL[combo]);
		lastSlash = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.BALISONG, combo);
		return true;
	}

	/** 누르고 있으면 바닐라가 4틱마다 다시 부른다. */
	private static void guarded() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		float now = ClientCube.now();
		if (player == null || ClientBalisong.of(player).storming() || busy(now, nextGuard) || busy(now, nextSlash - 3f)) {
			return;
		}
		begin(player, BalisongCombatHandler.GUARD);
		player.playSound(ModSounds.BALISONG_FLIP, 0.7f, 1.24f);
		nextGuard = now + BalisongConfig.PARRY_COOLDOWN;
		nextSlash = now + 4;
		ClientMomentum.attacked(Weapon.BALISONG, combo);
	}

	private static void whipped() {
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		float now = ClientCube.now();
		if (player == null || ClientBalisong.of(player).storming() || busy(now, nextWhip) || busy(now, nextSlash - 3f)) {
			return;
		}
		begin(player, BalisongCombatHandler.WHIP);
		player.playSound(ModSounds.BALISONG_FLIP, 0.7f, 0.96f);
		nextWhip = now + BalisongConfig.WHIP_COOLDOWN;
		nextSlash = now + BalisongConfig.WHIP_FIRE + 3;
		ClientMomentum.attacked(Weapon.BALISONG, combo);
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientBalisong.prune(client);
		boolean tune = MagDriveTwistClient.pressed(client, MagDriveTwistClient.tuneKey()), ultimate = MagDriveTwistClient.pressed(client, MagDriveTwistClient.ultimateKey());
		if (client.currentScreen == null && FlippingBalisongItem.isHeld(player) && !player.isSpectator() && !ClientBalisong.of(player).storming()) {
			float now = ClientCube.now();
			if (tune && !tuneHeld && !busy(now, nextSwap) && !busy(now, nextSlash)) {
				ClientPlayNetworking.send(ModPackets.FINISH, PacketByteBufs.empty());
				begin(player, BalisongCombatHandler.SWAP);
				nextSwap = now + BalisongConfig.SWAP_TICKS;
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

	private static void reset() {
		ClientBalisong.clear();
		combo = 0;
		nextSlash = nextGuard = nextWhip = nextSwap = 0;
		lastSlash = -1000f;
	}
}
