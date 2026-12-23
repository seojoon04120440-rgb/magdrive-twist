package com.trick_chip.client;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.ClientMomentum;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.hud.MomentumHud;
import com.magdrive_twist.momentum.Crossover;
import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_chip.ChipConfig;
import com.trick_chip.TrickChipMod;
import com.trick_chip.client.anim.ChipAnimation;
import com.trick_chip.client.fx.ChipFx;
import com.trick_chip.client.hud.ChipHud;
import com.trick_chip.client.render.ChipFeature;
import com.trick_chip.client.render.ChipItemRenderer;
import com.trick_chip.client.render.TrickChipRenderer;
import com.trick_chip.combat.ChipCombat;
import com.trick_chip.entity.TrickChipEntity;
import com.trick_chip.item.ChipData;
import com.trick_chip.item.TrickChipItem;
import com.trick_chip.network.ModPackets;
import com.trick_chip.network.ModPackets.Fx;
import com.trick_chip.registry.ModEntities;
import com.trick_chip.registry.ModItems;
import com.trick_chip.registry.ModSounds;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class TrickChipClient implements ClientModInitializer {
	/** 연계 고리의 색: 큐브, 카드, 칩, 요요. */
	private static final int[] CROSS = {0xFFFFFF, 0x35C8FF, 0xFF5A48, ChipFx.GOLD, 0x7CF5D0};
	private static boolean ultimateHeld;
	private static float nextSnap, lastSnap = -1000f, nextToss;
	private static int combo;

	@Override
	public void onInitializeClient() {
		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.TRICK_CHIP, new ChipItemRenderer());
		EntityRendererRegistry.register(ModEntities.TRICK_CHIP, TrickChipRenderer::new);
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new ChipFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(TrickChipMod.id("chipper"), 1202, ChipAnimation::new);
		HudRenderCallback.EVENT.register(ChipHud::render);
		HudRenderCallback.EVENT.register(MomentumHud::render);
		WorldRenderEvents.AFTER_ENTITIES.register(ChipFx::render);

		TrickChipItem.tossed = TrickChipClient::tossed;
		TrickChipItem.recalled = TrickChipClient::recalled;
		TrickChipEntity.apex = TrickChipClient::apex;
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(TrickChipClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(TrickChipClient::reset));
		registerPackets();
	}

	private static void registerPackets() {
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			int owner = buf.readVarInt(), skin = buf.readByte();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float a = buf.readFloat(), b = buf.readFloat();
			int count = buf.readByte();
			List<Vec3d> points = new ArrayList<>(Math.max(0, count));
			for (int i = 0; i < count; i++) {
				points.add(pos.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
			}
			client.execute(() -> ChipFx.play(fx, owner, skin, pos, a, b, points));
		});
		ClientPlayNetworking.registerGlobalReceiver(MomentumCore.SYNC, (client, handler, buf, sender) -> {
			int value = buf.readByte();
			buf.readByte();
			buf.readByte();
			buf.readByte();
			int pulse = buf.readByte();
			client.execute(() -> ClientMomentum.sync(value, pulse));
		});
		ClientPlayNetworking.registerGlobalReceiver(MomentumCore.CROSS, (client, handler, buf, sender) -> {
			Crossover kind = Crossover.values()[Math.floorMod(buf.readByte(), Crossover.values().length)];
			int owner = buf.readVarInt();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			client.execute(() -> {
				ChipFx.crossover(pos, CROSS[kind.from.ordinal()], CROSS[kind.to.ordinal()]);
				if (client.player != null && client.player.getId() == owner) {
					ClientMomentum.crossed(kind);
				}
			});
		});
	}

	// ---- 입력 ---------------------------------------------------------------

	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !TrickChipItem.isHeld(player)) {
			return false;
		}
		float now = ClientCube.now();
		ClientChip chip = ClientChip.of(player);
		if (chip.goingAllIn() || now < nextSnap && nextSnap - now < 40f) {
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.CHIP);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastSnap > ChipConfig.COMBO_RESET_TICKS || now < lastSnap) {
			combo = 0;
		}
		int skin = ChipData.skin(player.getMainHandStack()), ticks = ChipCombat.ticks(combo, skin);
		ClientPlayNetworking.send(ModPackets.SNAP, PacketByteBufs.empty());
		ChipFx.play(Fx.SNAP, player.getId(), skin, player.getPos(), combo, ticks, List.of());
		player.playSound(ChipCombat.snapSound(combo), 0.8f, ChipCombat.snapPitch(combo));
		nextSnap = now + ticks;
		lastSnap = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.CHIP, combo);
		return true;
	}

	/** 던지는 동작. 던질 칩이 없으면 표시만 붉게 깜박인다. 누르고 있으면 바닐라가 4틱마다 다시 부른다. */
	private static void tossed(Hand hand) {
		MinecraftClient client = MinecraftClient.getInstance();
		ClientPlayerEntity player = client.player;
		float now = ClientCube.now();
		if (player == null || now < nextToss && nextToss - now < 40f) {
			return;
		}
		int out = client.world.getEntitiesByClass(TrickChipEntity.class, player.getBoundingBox().expand(48), e -> e.ownerId() == player.getId()).size();
		if (out >= ChipConfig.MAX_CHIPS) {
			ChipHud.denied();
			return;
		}
		nextToss = now + ChipConfig.TOSS_COOLDOWN - 0.5f;
		if (hand == Hand.MAIN_HAND) {
			ClientChip.of(player).toss(player);
		}
	}

	private static void recalled() {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player != null && !client.world.getEntitiesByClass(TrickChipEntity.class, client.player.getBoundingBox().expand(48), e -> e.ownerId() == client.player.getId() && e.state() != TrickChipEntity.RETURNING).isEmpty()) {
			ClientChip.of(client.player).recall(client.player);
		}
	}

	private static void apex(TrickChipEntity chip) {
		ChipFx.apex(chip.getPos());
		chip.getWorld().playSound(chip.getX(), chip.getY(), chip.getZ(), ModSounds.CHIP_PING, SoundCategory.PLAYERS, 0.55f, 1f, false);
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientMomentum.tick(player);
		ClientChip.prune(client);
		ChipFx.tick();
		ChipHud.tick();
		boolean ultimate = MagDriveTwistClient.pressed(client, MagDriveTwistClient.ultimateKey());
		if (client.currentScreen == null && ultimate && !ultimateHeld && TrickChipItem.isHeld(player) && !player.isSpectator() && !ClientChip.of(player).goingAllIn()) {
			if (ClientMomentum.momentum >= 100) {
				ClientPlayNetworking.send(ModPackets.ALL_IN, PacketByteBufs.empty());
				combo = 0;
			} else {
				ChipHud.denied();
			}
		}
		ultimateHeld = ultimate;
	}

	private static void reset() {
		ClientChip.clear();
		ClientMomentum.clear();
		ChipFx.clear();
		combo = 0;
		nextSnap = nextToss = 0;
		lastSnap = -1000f;
	}
}
