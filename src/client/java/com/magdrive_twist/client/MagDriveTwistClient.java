package com.magdrive_twist.client;

import com.magdrive_twist.client.mixin.ImmediateAccessor;
import com.magdrive_twist.client.render.GamePainter;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import com.magdrive_twist.MagDriveTwistMod;
import com.magdrive_twist.TwistConfig;
import com.magdrive_twist.client.anim.CuberAnimation;
import com.magdrive_twist.client.fx.ScreenShake;
import com.magdrive_twist.client.fx.TwistFx;
import com.magdrive_twist.client.gui.TensionDialScreen;
import com.magdrive_twist.client.render.CubeFeature;
import com.magdrive_twist.client.render.CubeItemRenderer;
import com.magdrive_twist.combat.TwistCombat;
import com.magdrive_twist.item.CubeData;
import com.magdrive_twist.item.MagDriveCubeItem;
import com.magdrive_twist.item.TuningStats;
import com.magdrive_twist.momentum.Weapon;
import com.magdrive_twist.network.ModPackets;
import com.magdrive_twist.network.ModPackets.Fx;
import com.magdrive_twist.registry.ModItems;
import com.magdrive_twist.registry.ModSounds;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class MagDriveTwistClient implements ClientModInitializer {
	private static KeyBinding tuneKey, cfopKey;
	private static boolean tuneHeld, cfopHeld;
	private static float nextTwist, lastTwist = -1000f;
	private static int combo;

	@Override
	public void onInitializeClient() {
		tuneKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magdrive_twist.tune", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, "category.magdrive_twist"));
		cfopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.magdrive_twist.cfop", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R, "category.magdrive_twist"));

		BuiltinItemRendererRegistry.INSTANCE.register(ModItems.MAGDRIVE_CUBE, GamePainter.finished(new CubeItemRenderer()));
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new CubeFeature(player));
			}
		});
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(MagDriveTwistMod.id("cuber"), 1200, CuberAnimation::new);
		WorldRenderEvents.START.register(context -> ClientCube.beginFrame(context.tickDelta()));
		WorldRenderEvents.AFTER_ENTITIES.register(TwistFx::render);
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
			try {
				GamePainter.batch(((ImmediateAccessor) client.getBufferBuilders().getEntityVertexConsumers()).getLayerBuffers());
			} catch (RuntimeException e) {
				MagDriveTwistMod.LOGGER.warn("다른 렌더링 모드가 버퍼를 직접 관리합니다. 묶어 그리기를 건너뜁니다", e);
			}
		});

		MagDriveCubeItem.openTuning = () -> openTuning(MinecraftClient.getInstance());
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> onAttack(player));
		ClientTickEvents.END_CLIENT_TICK.register(MagDriveTwistClient::tick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(MagDriveTwistClient::reset));
		registerPackets();
		registerLock();
	}

	private static void registerPackets() {
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.SYNC, (client, handler, buf, sender) -> {
			int id = buf.readVarInt();
			CubeData data = CubeData.readAll(buf);
			client.execute(() -> {
				ClientCube.byId(id).data = data;
				if (client.player != null && client.player.getId() == id && client.currentScreen instanceof TensionDialScreen screen) {
					screen.synced(data);
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			int owner = buf.readVarInt();
			Vec3d pos = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float yaw = buf.readFloat(), pitch = buf.readFloat(), a = buf.readFloat(), b = buf.readFloat();
			List<Vec3d> points = readPoints(buf, pos);
			client.execute(() -> TwistFx.play(fx, owner, pos, yaw, pitch, a, b, points));
		});
	}

	private static void registerLock() {
		ClientPlayNetworking.registerGlobalReceiver(ModPackets.LOCK, (client, handler, buf, sender) -> {
			int ticks = buf.readVarInt(), count = buf.readVarInt();
			int[] ids = new int[Math.min(count, 256)];
			for (int i = 0; i < ids.length; i++) {
				ids[i] = buf.readVarInt();
			}
			client.execute(() -> TwistFx.locked(ids, ticks));
		});
	}

	private static List<Vec3d> readPoints(PacketByteBuf buf, Vec3d origin) {
		int count = buf.readByte();
		List<Vec3d> points = new ArrayList<>(Math.max(0, count));
		for (int i = 0; i < count; i++) {
			points.add(origin.add(buf.readFloat(), buf.readFloat(), buf.readFloat()));
		}
		return points;
	}

	// ---- 입력 --------------------------------------------------------------

	/** 좌클릭. true 를 돌려주면 바닐라 공격과 블록 캐기가 취소된다. 누르고 있으면 콤보가 이어진다. */
	private static boolean onAttack(ClientPlayerEntity player) {
		if (player.isSpectator() || !MagDriveCubeItem.isHeld(player)) {
			return false;
		}
		ClientCube cube = ClientCube.of(player);
		float now = ClientCube.now();
		if (cube.solvingNow() || now < nextTwist && nextTwist - now < 40f) {
			return true;
		}
		int carried = ClientMomentum.carriedStep(Weapon.CUBE);
		if (carried >= 0) {
			combo = carried;
		} else if (now - lastTwist > TwistConfig.COMBO_RESET_TICKS || now < lastTwist) {
			combo = 0;
		}
		CubeData d = CubeData.read(player.getMainHandStack());
		int ticks = TuningStats.of(d).ticks(combo);
		ClientPlayNetworking.send(ModPackets.TWIST, PacketByteBufs.empty());
		TwistFx.play(Fx.SWING, player.getId(), player.getPos(), player.getYaw(), player.getPitch(), combo, ticks, List.of());
		SoundEvent swing = combo == 2 ? ModSounds.TWIST_FINISH : d.tensionGear > 6 ? ModSounds.TWIST_HEAVY : ModSounds.TWIST_LIGHT;
		player.playSound(swing, 0.9f, TwistCombat.swingPitch(d, combo));
		nextTwist = now + ticks;
		lastTwist = now;
		combo = (combo + 1) % 3;
		ClientMomentum.attacked(Weapon.CUBE, combo);
		return true;
	}

	private static void tick(MinecraftClient client) {
		if (client.world == null || client.player == null || client.isPaused()) {
			return;
		}
		ClientPlayerEntity player = client.player;
		ClientCube.tickAll(client);
		ScreenShake.tick();
		TwistFx.tick(client.world);

		boolean tune = pressed(client, tuneKey), cfop = pressed(client, cfopKey);
		// 화면이 열려 있을 때도 키가 눌린 상태는 기억해야, V 로 닫는 순간 다시 열리지 않는다
		if (client.currentScreen == null && MagDriveCubeItem.isHeld(player) && !player.isSpectator()) {
			if (tune && !tuneHeld) {
				openTuning(client);
			}
			if (cfop && !cfopHeld && !ClientCube.of(player).solvingNow()) {
				if (CubeData.read(player.getMainHandStack()).cfopCharge >= 100) {
					ClientPlayNetworking.send(ModPackets.CFOP, PacketByteBufs.empty());
					combo = 0;
				} else {
					WeaponSense.denied(player);
				}
			}
		}
		tuneHeld = tune;
		cfopHeld = cfop;
	}

	/**
	 * 마인크래프트는 키 하나에 기능 하나만 연결하므로, 다른 모드가 같은 키를 쓰면 wasPressed 가 불리지 않는다.
	 * 그래서 설정된 키가 실제로 눌렸는지를 직접 본다. 큐브를 들었을 때만 쓰인다.
	 */
	public static boolean pressed(MinecraftClient client, KeyBinding binding) {
		// 무릎 꿇은 보스 앞에서는 같은 키가 피니시가 된다
		return rawPressed(client, binding) && !(binding == cfopKey && com.trick_casino.client.fx.FinisherFx.claims());
	}

	public static boolean rawPressed(MinecraftClient client, KeyBinding binding) {
		InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(binding);
		if (key.getCategory() == InputUtil.Type.KEYSYM && key.getCode() != InputUtil.UNKNOWN_KEY.getCode()) {
			return InputUtil.isKeyPressed(client.getWindow().getHandle(), key.getCode());
		}
		return binding.isPressed();
	}

	/** 카드 덱도 같은 두 키를 쓴다. 키 설정에 같은 키가 두 번 나와 충돌로 보이지 않게 하려는 것이다. */
	public static KeyBinding tuneKey() {
		return tuneKey;
	}

	public static KeyBinding ultimateKey() {
		return cfopKey;
	}

	public static boolean isTuneKey(int key, int scan) {
		return tuneKey.matchesKey(key, scan);
	}

	private static void openTuning(MinecraftClient client) {
		if (client.player != null && client.currentScreen == null && MagDriveCubeItem.isHeld(client.player) && !ClientCube.of(client.player).solvingNow()) {
			client.setScreen(new TensionDialScreen(CubeData.read(client.player.getMainHandStack())));
		}
	}

	public static boolean isTuning(Entity player) {
		MinecraftClient client = MinecraftClient.getInstance();
		return player == client.player && client.currentScreen instanceof TensionDialScreen;
	}

	public static void sendTuning(CubeData data) {
		PacketByteBuf buf = PacketByteBufs.create();
		data.writeTuning(buf);
		ClientPlayNetworking.send(ModPackets.TUNE, buf);
	}

	private static void reset() {
		ClientCube.clear();
		TwistFx.clear();
		combo = 0;
		nextTwist = 0;
		lastTwist = -1000f;
	}
}
