package com.trick_casino.client;

import com.trick_casino.CasinoMod;
import com.trick_casino.block.DecorBlock;
import com.trick_casino.boss.Mark;
import com.trick_casino.client.anim.FinisherAnimation;
import com.trick_casino.client.fx.CasinoFx;
import com.trick_casino.client.fx.FinisherFx;
import com.trick_casino.client.gui.GearScreen;
import com.trick_casino.client.gui.StakeScreen;
import com.trick_casino.client.render.CasinoRenderers;
import com.trick_casino.client.render.DecorModel;
import com.trick_casino.client.render.TroupeRenderers;
import com.trick_casino.client.sound.BossMusic;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.item.InvitationItem;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class CasinoClient implements ClientModInitializer {
	/** 아직 나타나지 않은 플레이어의 장비. 엔티티보다 패킷이 먼저 올 수 있다. */
	private static final Map<Integer, ItemStack[]> WAITING = new HashMap<>();

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(CasinoEntities.CARD_SOLDIER, CasinoRenderers.Soldier::new);
		EntityRendererRegistry.register(CasinoEntities.CHIP_GOLEM, CasinoRenderers.Golem::new);
		EntityRendererRegistry.register(CasinoEntities.DICE_BOMB, CasinoRenderers.Dice::new);
		EntityRendererRegistry.register(CasinoEntities.DEALER, CasinoRenderers.Dealer::new);
		EntityRendererRegistry.register(CasinoEntities.SHOT, CasinoRenderers.Shot::new);
		EntityRendererRegistry.register(CasinoEntities.VAULT_KEEPER, CasinoRenderers.Keeper::new);
		EntityRendererRegistry.register(CasinoEntities.CONDUCTOR, CasinoRenderers.Conductor::new);
		EntityRendererRegistry.register(CasinoEntities.CUBE_GOLEM, TroupeRenderers.Golem::new);
		EntityRendererRegistry.register(CasinoEntities.PUPPETEER, TroupeRenderers.Puppeteer::new);
		EntityRendererRegistry.register(CasinoEntities.JOKER, TroupeRenderers.Joker::new);
		EntityRendererRegistry.register(CasinoEntities.CUBELET, TroupeRenderers.Cubelet::new);
		EntityRendererRegistry.register(CasinoEntities.PUPPET, TroupeRenderers.Puppet::new);
		EntityRendererRegistry.register(CasinoEntities.GHOST_TRAIN, CasinoRenderers.Train::new);
		EntityRendererRegistry.register(CasinoEntities.JACKPOT_MIMIC, CasinoRenderers.Mimic::new);
		BlockEntityRendererFactories.register(CasinoBlocks.TABLE_ENTITY, context -> new CasinoRenderers.Table());
		BlockEntityRendererFactories.register(CasinoBlocks.SLOT_ENTITY, context -> new CasinoRenderers.Slot());
		BlockEntityRendererFactories.register(CasinoBlocks.LANDMARK_ENTITY, context -> new CasinoRenderers.Landmarks());
		DecorModel.register();
		CasinoBlocks.DECOR.forEach((name, block) -> {
			if (block instanceof DecorBlock) {
				BuiltinItemRendererRegistry.INSTANCE.register(CasinoBlocks.DECOR_ITEMS.get(name), CasinoRenderers.item());
			}
		});
		BuiltinItemRendererRegistry.INSTANCE.register(CasinoItems.GLOVES, CasinoRenderers.item());
		BuiltinItemRendererRegistry.INSTANCE.register(CasinoItems.BAND, CasinoRenderers.item());
		BuiltinItemRendererRegistry.INSTANCE.register(CasinoItems.DEALER_TABLE, CasinoRenderers.item());
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof PlayerEntityRenderer player) {
				helper.register(new CasinoRenderers.GearFeature(player));
			}
		});
		KitClient.register();
		HandledScreens.register(CasinoItems.GEAR_SCREEN, GearScreen::new);
		KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.trick_casino.gear", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "category.magdrive_twist"));

		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.GEAR, (client, handler, buf, sender) -> {
			int id = buf.readVarInt();
			ItemStack[] stacks = {buf.readItemStack(), buf.readItemStack(), buf.readItemStack()};
			client.execute(() -> {
				if (client.world != null && client.world.getEntityById(id) instanceof PlayerEntity player) {
					wear(player, stacks);
				} else {
					WAITING.put(id, stacks);
				}
			});
		});
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.FINISHING, (client, handler, buf, sender) -> {
			int player = buf.readVarInt(), target = buf.readVarInt(), plan = buf.readByte();
			client.execute(() -> FinisherFx.start(player, target, plan));
		});
		InvitationItem.openStakes = mask -> MinecraftClient.getInstance().setScreen(new StakeScreen(mask));
		PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(CasinoMod.id("finisher"), 1500, FinisherAnimation::new);
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.MARK, (client, handler, buf, sender) -> {
			int id = buf.readVarInt();
			Mark mark = Mark.read(buf);
			client.execute(() -> CasinoFx.mark(id, mark));
		});
		ClientPlayNetworking.registerGlobalReceiver(CasinoPackets.FX, (client, handler, buf, sender) -> {
			Fx fx = Fx.byId(buf.readByte());
			Vec3d at = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
			float a = buf.readFloat(), b = buf.readFloat();
			client.execute(() -> CasinoFx.play(fx, at, a, b));
		});
		ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (entity instanceof PlayerEntity player && WAITING.containsKey(entity.getId())) {
				wear(player, WAITING.remove(entity.getId()));
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (key.wasPressed()) {
				if (client.player != null && ClientPlayNetworking.canSend(CasinoPackets.OPEN_GEAR)) {
					ClientPlayNetworking.send(CasinoPackets.OPEN_GEAR, PacketByteBufs.empty());
				}
			}
			if (client.world != null && !client.isPaused()) {
				CasinoFx.tick(client.world);
				FinisherFx.tick(client);
			}
			BossMusic.update(client);
		});
		WorldRenderEvents.AFTER_ENTITIES.register(CasinoFx::render);
		WorldRenderEvents.AFTER_ENTITIES.register(FinisherFx::render);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			CasinoFx.clear();
			FinisherFx.clear();
			WAITING.clear();
			BossMusic.clear();
		}));
	}

	private static void wear(PlayerEntity player, ItemStack[] stacks) {
		GearInventory gear = GearInventory.of(player);
		gear.setStack(0, stacks[0]);
		gear.setStack(1, stacks[1]);
		gear.setStack(2, stacks[2]);
	}
}
