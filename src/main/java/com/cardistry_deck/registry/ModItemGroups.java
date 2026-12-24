package com.cardistry_deck.registry;

import com.cardistry_deck.CardistryDeckMod;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoItems;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

/** 여섯 무기와 카지노 물건이 함께 들어가는 단 하나의 크리에이티브 탭. 다른 탭에는 넣지 않는다. */
public final class ModItemGroups {
	public static final RegistryKey<ItemGroup> MAIN = RegistryKey.of(RegistryKeys.ITEM_GROUP, CardistryDeckMod.id("main"));

	private ModItemGroups() {
	}

	/** 탭에 놓이는 순서. 무기 여섯이 먼저다. */
	public static List<Item> order() {
		return List.of(com.magdrive_twist.registry.ModItems.MAGDRIVE_CUBE, ModItems.CARDISTRY_DECK, com.trick_chip.registry.ModItems.TRICK_CHIP, com.trick_yoyo.registry.ModItems.TRICK_YOYO,
				com.flipping_balisong.registry.ModItems.FLIPPING_BALISONG, com.trick_pen.registry.ModItems.TRICK_PEN,
				CasinoItems.MARK_CARD, CasinoItems.SMOKE_BOMB, CasinoItems.JOKER_CARD, CasinoItems.STEP_CARD, CasinoItems.TRAINING_DUMMY, CasinoBlocks.DECOR_ITEMS.get("display_stand"), CasinoBlocks.DECOR_ITEMS.get("battle_ring"),
				CasinoItems.INVITATION_PIECE, CasinoItems.INVITATION, CasinoItems.GOLDEN_INVITATION, CasinoItems.FLYER, CasinoItems.DEALER_TABLE, CasinoItems.ALL_IN_LACQUER, CasinoItems.ROULETTE_LACQUER, CasinoItems.HOUSE_LACQUER, CasinoItems.BULLION_LACQUER, CasinoItems.GHOST_LACQUER, CasinoItems.VIP_CARD, CasinoItems.TRAIN_TICKET, CasinoItems.STICKER_LACQUER, CasinoItems.CURTAIN_LACQUER, CasinoItems.JOKER_LACQUER, CasinoItems.BLUEPRINT, CasinoItems.PLAYBILL, CasinoItems.CUBE_PART, CasinoItems.PUPPET_THREAD, CasinoItems.UNSTABLE_CORE, CasinoItems.STAGE_TICKET, CasinoItems.DEALER_SHARD, CasinoItems.CUBE_SHARD, CasinoItems.PUPPET_SHARD, CasinoItems.JOKER_MASK,
				CasinoItems.SOLDIER_EGG, CasinoItems.GOLEM_EGG, CasinoItems.DICE_EGG, CasinoItems.MIMIC_EGG, CasinoItems.KEEPER_EGG, CasinoItems.CONDUCTOR_EGG, CasinoItems.CUBELET_EGG, CasinoItems.PUPPET_EGG, CasinoItems.CUBE_GOLEM_EGG, CasinoItems.PUPPETEER_EGG, CasinoItems.JOKER_EGG);
	}

	public static void register() {
		Registry.register(Registries.ITEM_GROUP, MAIN, FabricItemGroup.builder().icon(() -> new ItemStack(ModItems.CARDISTRY_DECK)).displayName(Text.translatable("itemGroup.cardistry_deck.main"))
				.entries((context, entries) -> {
					order().forEach(entries::add);
					// 등급마다 옵션을 새로 굴린 장비
					for (GearRarity rarity : GearRarity.values()) {
						entries.add(CasinoItems.GLOVES.sample(rarity));
						entries.add(CasinoItems.BAND.sample(rarity));
					}
					entries.add(CasinoItems.GLOVES.cursedSample());
					entries.add(CasinoItems.BAND.cursedSample());
					CasinoItems.TAROTS.forEach(entries::add);
					CasinoItems.TRICK_LACQUERS.forEach(entries::add);
					CasinoItems.BOSS_CARDS.forEach(entries::add);
					CasinoBlocks.DECOR_ITEMS.forEach((name, item) -> {
						if (!name.equals("display_stand") && !name.equals("battle_ring")) {
							entries.add(item);
						}
					});
				}).build());
	}
}
