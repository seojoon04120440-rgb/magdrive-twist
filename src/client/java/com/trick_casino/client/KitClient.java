package com.trick_casino.client;

import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.MagDriveTwistClient;
import com.magdrive_twist.client.WeaponSense;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.CasinoMod;
import com.trick_casino.client.anim.ShowAnimation;
import com.trick_casino.client.fx.FinisherFx;
import com.trick_casino.client.fx.KitFx;
import com.trick_casino.client.fx.ShowFx;
import com.trick_casino.client.render.KitRenderers;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.kit.Kit;
import com.trick_casino.kit.Mastery;
import com.trick_casino.kit.MasterySkill;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ElytraItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** 트릭 도구의 화면 쪽: 키, 발판 뛰기, 숙련도 설명, 렌더러 등록. */
public final class KitClient {
	private static KeyBinding mark, smoke, show, skill;
	private static final boolean[] HELD = new boolean[4];
	private static boolean jumped;
	private static int steps, air;
	private static float skillReady;

	private KitClient() {
	}

	private static KeyBinding key(String name, int code) {
		return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.trick_casino." + name, InputUtil.Type.KEYSYM, code, "category.magdrive_twist"));
	}

	static void register() {
		mark = key("mark", GLFW.GLFW_KEY_G);
		smoke = key("smoke", GLFW.GLFW_KEY_B);
		skill = key("skill", GLFW.GLFW_KEY_X);
		show = key("show", GLFW.GLFW_KEY_N);
		EntityRendererRegistry.register(CasinoEntities.MARK_CARD, KitRenderers.Marked::new);
		EntityRendererRegistry.register(CasinoEntities.DECOY, KitRenderers.Decoy::new);
		EntityRendererRegistry.register(CasinoEntities.TRAINING_DUMMY, KitRenderers.Dummy::new);
		BlockEntityRendererFactories.register(CasinoBlocks.STAND_ENTITY, context -> new KitRenderers.Stand());
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(CasinoMod.id("show"), 1450, ShowAnimation::new);
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.SHOWING, (client, handler, buf, sender) -> {
			int id = buf.readVarInt(), plan = buf.readByte();
			client.execute(() -> ShowFx.start(id, plan));
		});
		BlockEntityRendererFactories.register(CasinoBlocks.RING_ENTITY, context -> new KitRenderers.Ring());
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.RING, (client, handler, buf, sender) -> {
			net.minecraft.util.math.BlockPos pos = buf.readBlockPos();
			int state = buf.readByte();
			boolean duel = buf.readBoolean();
			int clock = buf.readVarInt(), stars = buf.readByte(), best = buf.readVarInt(), bestStars = buf.readByte();
			int[] numbers = {buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()};
			client.execute(() -> {
				if (client.world != null && client.world.getBlockEntity(pos) instanceof com.trick_casino.ring.RingEntity ring) {
					ring.state = state;
					ring.duel = duel;
					ring.clock = clock;
					ring.stars = stars;
					ring.best = best;
					ring.bestStars = bestStars;
					for (int i = 0; i < 2; i++) {
						ring.score[i] = numbers[i * 2];
						ring.streak[i] = numbers[i * 2 + 1];
					}
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.MASTERY, (client, handler, buf, sender) -> {
			int[] points = new int[6];
			for (int i = 0; i < 6; i++) {
				points[i] = buf.readVarInt();
			}
			client.execute(() -> {
				if (client.player != null) {
					System.arraycopy(points, 0, GearInventory.of(client.player).mastery, 0, 6);
				}
			});
		});
		ClientTickEvents.END_CLIENT_TICK.register(KitClient::tick);
		WorldRenderEvents.AFTER_ENTITIES.register(KitFx::render);
		WorldRenderEvents.AFTER_ENTITIES.register(ShowFx::render);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			ShowFx.clear();
			KitFx.clear();
			skillReady = 0;
		}));
		ItemTooltipCallback.EVENT.register((stack, context, lines) -> tooltip(stack, lines));
	}

	private static void send(Kit.Action action) {
		if (ClientPlayNetworking.canSend(CasinoPackets.KIT)) {
			PacketByteBuf buf = PacketByteBufs.create();
			buf.writeByte(action.ordinal());
			ClientPlayNetworking.send(CasinoPackets.KIT, buf);
		}
	}

	private static boolean pressed(MinecraftClient client, KeyBinding key, int i) {
		boolean down = MagDriveTwistClient.rawPressed(client, key), fresh = down && !HELD[i] && client.currentScreen == null;
		HELD[i] = down;
		return fresh;
	}

	private static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (player == null || client.world == null || client.isPaused()) {
			return;
		}
		KitFx.tick(client.world);
		ShowFx.tick(client);
		boolean marking = pressed(client, mark, 0), smoking = pressed(client, smoke, 1), using = pressed(client, skill, 2), showing = pressed(client, show, 3);
		if (player.isSpectator() || !player.isAlive()) {
			return;
		}
		if (ShowFx.of(player) != null) {
			if (showing || ShowFx.restless(player)) {
				send(Kit.Action.STOP);
			}
			return;
		}
		if (marking) {
			tool(player, CasinoItems.MARK_CARD, Kit.Action.MARK);
		}
		if (smoking) {
			tool(player, CasinoItems.SMOKE_BOMB, Kit.Action.SMOKE);
		}
		Weapon weapon = Weapon.of(player.getMainHandStack());
		if (using && weapon != Weapon.NONE && FinisherFx.of(player) == null) {
			int level = Mastery.level(player, weapon);
			float now = ClientCube.now();
			if (level < Mastery.OPEN) {
				player.sendMessage(Text.translatable("message.trick_casino.skill_locked", Mastery.OPEN), true);
				WeaponSense.denied(player);
			} else if (now < skillReady && skillReady - now < 400) {
				WeaponSense.denied(player);
			} else {
				send(Kit.Action.SKILL);
				skillReady = now + MasterySkill.rest(level);
				player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
			}
		}
		if (showing && weapon != Weapon.NONE && player.isOnGround()) {
			send(Kit.Action.SHOW);
		}
		step(player);
	}

	private static void tool(ClientPlayerEntity player, net.minecraft.item.Item item, Kit.Action action) {
		if (Kit.has(player, item) && !player.getItemCooldownManager().isCoolingDown(item)) {
			send(action);
		} else {
			WeaponSense.denied(player);
		}
	}

	/** 공중에서 점프를 새로 누르면 발밑의 카드를 밟고 다시 뛴다. */
	private static void step(ClientPlayerEntity player) {
		boolean jump = player.input.jumping, fresh = jump && !jumped;
		jumped = jump;
		if (player.isOnGround() || player.isTouchingWater() || player.isInLava() || player.isClimbing() || player.hasVehicle()) {
			steps = air = 0;
			return;
		}
		air++;
		if (!fresh || air < 3 || steps >= Kit.STEPS || player.getAbilities().flying || player.isFallFlying() || player.hasStatusEffect(StatusEffects.LEVITATION) || !Kit.has(player, CasinoItems.STEP_CARD)) {
			return;
		}
		ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
		if (player.getAbilities().allowFlying || chest.getItem() instanceof ElytraItem && ElytraItem.isUsable(chest)) {
			return; // 크리에이티브의 두 번 뛰어 날기, 겉날개와 겹치지 않게
		}
		steps++;
		Vec3d v = player.getVelocity(), way = new Vec3d(player.input.movementSideways, 0, player.input.movementForward);
		if (way.lengthSquared() > 0.01) {
			way = way.normalize().rotateY((float) Math.toRadians(-player.getYaw())).multiply(player.isSprinting() ? 0.20 : 0.12);
		}
		player.setVelocity(v.x + way.x, 0.56, v.z + way.z);
		player.fallDistance = 0;
		send(Kit.Action.STEP);
	}

	/** 무기 설명에 숙련도와 숙련 기술을 덧붙인다. */
	private static void tooltip(ItemStack stack, List<Text> lines) {
		Weapon weapon = Weapon.of(stack);
		ClientPlayerEntity player = MinecraftClient.getInstance().player;
		if (weapon == Weapon.NONE || player == null) {
			return;
		}
		int points = GearInventory.of(player).mastery[weapon.ordinal() - 1], level = Mastery.level(points);
		String stars = "★".repeat(level) + "☆".repeat(Mastery.MASTER - level), name = "mastery.trick_casino." + weapon.name().toLowerCase(Locale.ROOT);
		lines.add(Text.translatable("tooltip.trick_casino.mastery", stars).formatted(Formatting.GOLD));
		lines.add((level < Mastery.MASTER ? Text.translatable("tooltip.trick_casino.mastery_next", points, Mastery.NEED[level]) : Text.translatable("tooltip.trick_casino.mastery_max")).formatted(Formatting.DARK_GRAY));
		if (level >= Mastery.OPEN) {
			lines.add(Text.translatable(name).append(" · ").append(Text.keybind("key.trick_casino.skill")).formatted(Formatting.AQUA));
			lines.add(Text.translatable(name + (level >= Mastery.GROWN ? ".grown" : ".desc")).formatted(Formatting.GRAY));
		} else {
			lines.add(Text.translatable("tooltip.trick_casino.mastery_locked", Mastery.OPEN, Text.translatable(name)).formatted(Formatting.DARK_GRAY));
		}
	}
}
