package com.trick_casino.registry;

import com.trick_casino.CasinoMod;
import com.trick_casino.gear.GearItem;
import com.trick_casino.gear.GearScreenHandler;
import com.trick_casino.gear.Tarot;
import com.trick_casino.gear.TarotItem;
import com.trick_casino.item.BossCardItem;
import com.trick_casino.item.FlyerItem;
import com.trick_casino.item.Finish;
import com.trick_casino.item.InvitationItem;
import com.trick_casino.item.LacquerItem;
import com.trick_casino.item.NoteItem;
import com.trick_casino.item.TrainTicketItem;
import com.trick_casino.kit.Kit;
import com.trick_casino.kit.KitItem;
import com.trick_casino.item.JokerMaskItem;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Rarity;

public final class CasinoItems {
	/** 손과 손목. 등급과 옵션은 NBT 에 있다. */
	public static final GearItem GLOVES = item("gloves", new GearItem(0, new FabricItemSettings().maxCount(1).fireproof())), BAND = item("band", new GearItem(1, new FabricItemSettings().maxCount(1).fireproof()));
	/** 초대장 조각 넷 → 초대장. 황금 초대장은 딜러를 이기면 나온다. */
	public static final Item INVITATION_PIECE = item("invitation_piece", new NoteItem("invitation_piece", new FabricItemSettings())), INVITATION = item("invitation", new InvitationItem("invitation", new FabricItemSettings().maxCount(16).rarity(Rarity.RARE))), GOLDEN_INVITATION = item("golden_invitation", new InvitationItem("golden_invitation", new FabricItemSettings().maxCount(16).rarity(Rarity.EPIC)));
	/** 카지노를 찾아 주는 지도. */
	public static final Item FLYER = item("flyer", new FlyerItem(new FabricItemSettings().maxCount(16)));
	/** 무기에 입히는 도색. 만들 수 없고 떨어지기만 한다. */
	public static final Item ALL_IN_LACQUER = item("all_in_lacquer", new LacquerItem(Finish.ALL_IN, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))), ROULETTE_LACQUER = item("roulette_lacquer", new LacquerItem(Finish.ROULETTE, new FabricItemSettings().maxCount(1).rarity(Rarity.RARE))), HOUSE_LACQUER = item("house_lacquer", new LacquerItem(Finish.HOUSE, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))),
			BULLION_LACQUER = item("bullion_lacquer", new LacquerItem(Finish.BULLION, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))), GHOST_LACQUER = item("ghost_lacquer", new LacquerItem(Finish.GHOST, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))),
			STICKER_LACQUER = item("sticker_lacquer", new LacquerItem(Finish.STICKER, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))), CURTAIN_LACQUER = item("curtain_lacquer", new LacquerItem(Finish.CURTAIN, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC))), JOKER_LACQUER = item("joker_lacquer", new LacquerItem(Finish.JOKER, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC)));
	/** 업적과 배틀 링의 보상 도색 (Finish 순서). */
	public static final List<LacquerItem> TRICK_LACQUERS = Arrays.stream(Finish.values()).filter(f -> f.ordinal() >= Finish.CHAMPION.ordinal()).map(f -> item(f.name().toLowerCase(java.util.Locale.ROOT) + "_lacquer", new LacquerItem(f, new FabricItemSettings().maxCount(1).rarity(f == Finish.MASTER || f == Finish.CHAMPION ? Rarity.EPIC : Rarity.RARE)))).toList();
	/** 폐공장과 극장으로 가는 길: 지도, 부하가 떨어뜨리는 재료, 보스를 부르는 물건. */
	public static final Item BLUEPRINT = item("blueprint", new FlyerItem("blueprint", TagKey.of(RegistryKeys.STRUCTURE, CasinoMod.id("factories")), "factory_map", new FabricItemSettings().maxCount(16))), PLAYBILL = item("playbill", new FlyerItem("playbill", TagKey.of(RegistryKeys.STRUCTURE, CasinoMod.id("theatres")), "theatre_map", new FabricItemSettings().maxCount(16))),
			CUBE_PART = item("cube_part", new NoteItem("cube_part", new FabricItemSettings())), PUPPET_THREAD = item("puppet_thread", new NoteItem("puppet_thread", new FabricItemSettings())),
			UNSTABLE_CORE = item("unstable_core", new NoteItem("unstable_core", new FabricItemSettings().maxCount(16).rarity(Rarity.RARE))), STAGE_TICKET = item("stage_ticket", new NoteItem("stage_ticket", new FabricItemSettings().maxCount(16).rarity(Rarity.RARE)));
	/** 세 보스가 하나씩 지닌 조커 가면의 조각, 그리고 가면. */
	public static final Item DEALER_SHARD = item("dealer_shard", new NoteItem("dealer_shard", new FabricItemSettings().rarity(Rarity.RARE).fireproof())), CUBE_SHARD = item("cube_shard", new NoteItem("cube_shard", new FabricItemSettings().rarity(Rarity.RARE).fireproof())), PUPPET_SHARD = item("puppet_shard", new NoteItem("puppet_shard", new FabricItemSettings().rarity(Rarity.RARE).fireproof())), JOKER_MASK = item("joker_mask", new JokerMaskItem(new FabricItemSettings().maxCount(16).rarity(Rarity.EPIC).fireproof()));
	/** 지하 VIP층으로 가는 카드, 유령 열차를 부르는 표. */
	public static final Item VIP_CARD = item("vip_card", new NoteItem("vip_card", new FabricItemSettings().maxCount(16).rarity(Rarity.RARE))), TRAIN_TICKET = item("train_ticket", new TrainTicketItem(new FabricItemSettings().maxCount(16).rarity(Rarity.RARE)));
	/** 트릭 도구와 연습용 더미. */
	public static final Item MARK_CARD = item("mark_card", new KitItem("mark_card", Kit.Action.MARK, "key.trick_casino.mark", new FabricItemSettings().maxCount(1).rarity(Rarity.RARE))), SMOKE_BOMB = item("smoke_bomb", new KitItem("smoke_bomb", Kit.Action.SMOKE, "key.trick_casino.smoke", new FabricItemSettings().maxCount(16))), JOKER_CARD = item("joker_card", new KitItem("joker_card", null, null, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof())), STEP_CARD = item("step_card", new KitItem("step_card", null, null, new FabricItemSettings().maxCount(1).rarity(Rarity.RARE))), TRAINING_DUMMY = item("training_dummy", new KitItem.Dummy(new FabricItemSettings().maxCount(16)));
	/** 타로 카드 여덟 장 (Tarot 순서)과 보스 기술 카드 다섯 장 (Skill 순서). */
	public static final List<TarotItem> TAROTS = Arrays.stream(Tarot.values()).map(t -> item("tarot_" + t.key(), new TarotItem(t, new FabricItemSettings().maxCount(1).rarity(Rarity.RARE).fireproof()))).toList();
	public static final List<BossCardItem> BOSS_CARDS = Arrays.stream(BossCardItem.Skill.values()).map(s -> item("boss_card_" + s.key(), new BossCardItem(s, new FabricItemSettings().maxCount(1).rarity(Rarity.EPIC).fireproof()))).toList();
	public static final Item DEALER_TABLE = item("dealer_table", new BlockItem(CasinoBlocks.DEALER_TABLE, new FabricItemSettings()));
	public static final Item SOLDIER_EGG = item("card_soldier_spawn_egg", new SpawnEggItem(CasinoEntities.CARD_SOLDIER, 0xF4EFE2, 0xB01522, new FabricItemSettings())), GOLEM_EGG = item("chip_golem_spawn_egg", new SpawnEggItem(CasinoEntities.CHIP_GOLEM, 0x1B1C22, 0xE0A93A, new FabricItemSettings())), DICE_EGG = item("dice_bomb_spawn_egg", new SpawnEggItem(CasinoEntities.DICE_BOMB, 0xC81E2C, 0xFFF8EC, new FabricItemSettings())), KEEPER_EGG = item("vault_keeper_spawn_egg", new SpawnEggItem(CasinoEntities.VAULT_KEEPER, 0x5A6070, 0xE8BC58, new FabricItemSettings())), CONDUCTOR_EGG = item("conductor_spawn_egg", new SpawnEggItem(CasinoEntities.CONDUCTOR, 0x1C2A3A, 0x6FE8DC, new FabricItemSettings())), CUBELET_EGG = item("cubelet_spawn_egg", new SpawnEggItem(CasinoEntities.CUBELET, 0x17151B, 0xFF8A1E, new FabricItemSettings())), PUPPET_EGG = item("puppet_spawn_egg", new SpawnEggItem(CasinoEntities.PUPPET, 0x8A5A32, 0xB01A28, new FabricItemSettings())), CUBE_GOLEM_EGG = item("cube_golem_spawn_egg", new SpawnEggItem(CasinoEntities.CUBE_GOLEM, 0x17151B, 0x3FA8FF, new FabricItemSettings())), PUPPETEER_EGG = item("puppeteer_spawn_egg", new SpawnEggItem(CasinoEntities.PUPPETEER, 0x2A1E4A, 0xF2EEDC, new FabricItemSettings())), JOKER_EGG = item("joker_spawn_egg", new SpawnEggItem(CasinoEntities.JOKER, 0x35A060, 0xA040E0, new FabricItemSettings())), MIMIC_EGG = item("jackpot_mimic_spawn_egg", new SpawnEggItem(CasinoEntities.JACKPOT_MIMIC, 0x9C1626, 0xE8BC58, new FabricItemSettings()));
	public static final ScreenHandlerType<GearScreenHandler> GEAR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, CasinoMod.id("gear"), new ScreenHandlerType<>(GearScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

	private CasinoItems() {
	}

	private static <T extends Item> T item(String name, T item) {
		return Registry.register(Registries.ITEM, CasinoMod.id(name), item);
	}

	public static void register() {
		CasinoBlocks.registerItems();
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
