package com.trick_casino.registry;

import com.trick_casino.CasinoMod;
import com.trick_casino.block.AltarBlock;
import com.trick_casino.block.DealerTableBlock;
import com.trick_casino.block.DealerTableEntity;
import com.trick_casino.block.DecorBlock;
import com.trick_casino.block.LiftPanelBlock;
import com.trick_casino.block.LandmarkBlock;
import com.trick_casino.block.PatternBlock;
import com.trick_casino.block.SlotMachineBlock;
import com.trick_casino.block.SlotMachineEntity;
import com.trick_casino.kit.StandBlock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.MapColor;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;

public final class CasinoBlocks {
	public static final Block DEALER_TABLE = register("dealer_table", new DealerTableBlock(FabricBlockSettings.create().mapColor(MapColor.DARK_GREEN).strength(2.5f, 1200f).sounds(BlockSoundGroup.WOOD).nonOpaque().luminance(state -> 7)));
	/** 벽·바닥 블록과 가구. 이름 → 블록, 탭에 놓이는 순서. */
	public static final Map<String, Block> DECOR = new LinkedHashMap<>();
	public static final Map<String, Item> DECOR_ITEMS = new LinkedHashMap<>();

	static {
		cube("dark_marble", 0, BlockSoundGroup.DEEPSLATE_TILES);
		cube("light_marble", 0, BlockSoundGroup.DEEPSLATE_TILES);
		pattern("deco_floor", 2, BlockSoundGroup.DEEPSLATE_TILES);
		pattern("casino_carpet", 4, BlockSoundGroup.WOOL);
		cube("damask", 0, BlockSoundGroup.WOOL);
		cube("walnut", 0, BlockSoundGroup.WOOD);
		cube("walnut_panel", 0, BlockSoundGroup.WOOD);
		cube("gold_frieze", 0, BlockSoundGroup.COPPER);
		cube("coffer", 8, BlockSoundGroup.CALCITE);
		cube("facade_stone", 0, BlockSoundGroup.CALCITE);
		cube("facade_flute", 0, BlockSoundGroup.CALCITE);
		cube("copper_scale", 0, BlockSoundGroup.COPPER);
		cube("stained_window", 13, BlockSoundGroup.GLASS);
		add("marble_stairs", new StairsBlock(DECOR.get("dark_marble").getDefaultState(), stone(BlockSoundGroup.DEEPSLATE_TILES)) {
		});
		add("marble_slab", new SlabBlock(stone(BlockSoundGroup.DEEPSLATE_TILES)));
		BlockSoundGroup metal = BlockSoundGroup.COPPER, wood = BlockSoundGroup.WOOD, wool = BlockSoundGroup.WOOL, glass = BlockSoundGroup.GLASS;
		decor("column_base", 0, metal, new double[] {1.5, 0, 1.5, 14.5, 16, 14.5});
		decor("column", 0, BlockSoundGroup.CALCITE, new double[] {1.5, 0, 1.5, 14.5, 16, 14.5});
		decor("column_top", 0, metal, new double[] {1.5, 0, 1.5, 14.5, 6, 14.5}, new double[] {0, 6, 0, 16, 16, 16});
		decor("pilaster", 0, metal, new double[] {3, 0, 12, 13, 16, 16});
		decor("wainscot", 0, wood, new double[] {0, 0, 13.5, 16, 16, 16});
		decor("cornice", 0, metal, new double[] {0, 10, 10, 16, 16, 16});
		decor("railing", 0, metal, new double[] {0, 0, 13, 16, 17, 16});
		decor("sunburst", 6, metal);
		decor("grand_door", 0, wood, new double[] {14, 0, 0, 16, 16, 16});
		decor("curtain", 0, wool, new double[] {0, 0, 11, 16, 16, 16});
		decor("marquee", 14, metal, new double[] {0, 0, 9, 16, 16, 16});
		decor("sconce", 13, glass);
		decor("ceiling_lamp", 15, glass);
		decor("chandelier", 15, glass);
		DECOR.put("slot_machine", register("slot_machine", new SlotMachineBlock(settings(BlockSoundGroup.METAL, 9))));
		decor("poker_table", 0, wood, new double[] {-6, 10, 1, 22, 13.4, 15}, new double[] {-1, 0, 5, 17, 10, 11});
		decor("stool", 0, metal, new double[] {4, 0, 4, 12, 12, 12});
		decor("armchair", 0, wool, new double[] {1, 0, 2, 15, 7, 15}, new double[] {1, 7, 12, 15, 17, 15});
		decor("sofa", 0, wool, new double[] {-7.5, 0, 2, 23.5, 7, 15}, new double[] {-7.5, 7, 12, 23.5, 17, 15});
		decor("bar", 0, wood, new double[] {0, 0, 3, 16, 17, 16});
		decor("bottle_shelf", 7, glass, new double[] {0, 0, 9, 16, 32, 16});
		decor("cashier", 0, wood, new double[] {0, 0, 1, 16, 17, 16}, new double[] {0, 17, 7, 16, 32, 10});
		decor("piano", 0, wood, new double[] {-6, 0, -4, 22, 16, 24});
		decor("rope_post", 0, metal, new double[] {5, 0, 5, 11, 16, 11});
		decor("planter", 0, BlockSoundGroup.AZALEA_LEAVES, new double[] {2, 0, 2, 14, 10, 14});
		decor("spade_statue", 0, BlockSoundGroup.DEEPSLATE_TILES, new double[] {1, 0, 1, 15, 32, 15});
		decor("vault_door", 0, BlockSoundGroup.NETHERITE);
		decor("chip_pile", 0, metal, new double[] {2, 0, 2, 14, 5, 14});
		decor("gold_pile", 0, metal, new double[] {0, 0, 1, 16, 5, 15});
		decor("gears", 0, metal, new double[] {0, 0, 13, 16, 16, 16});
		decor("fallen_chandelier", 5, glass);
		decor("rubble", 0, BlockSoundGroup.CALCITE);
		// 지하 VIP층과 유령 열차
		cube("noir_damask", 0, wool);
		cube("malachite", 0, BlockSoundGroup.DEEPSLATE_TILES);
		cube("gold_tile", 0, metal);
		cube("train_lacquer", 0, wood);
		decor("lattice", 6, metal, new double[] {0, 0, 6, 16, 16, 10});
		decor("sign_safe", 13, glass);
		decor("sign_risk", 13, glass);
		decor("fish_tank", 11, glass, new double[] {0, 0, 2, 16, 32, 16});
		DECOR.put("lift_panel", register("lift_panel", new LiftPanelBlock(settings(metal, 9))));
		decor("train_seat", 0, wool, new double[] {0, 0, 2, 16, 8, 15}, new double[] {0, 8, 12, 16, 22, 15});
		decor("train_window", 0, wood, new double[] {0, 0, 13, 16, 16, 16});
		decor("luggage", 0, wood, new double[] {1, 0, 3, 15, 13, 13});
		decor("coal_pile", 0, BlockSoundGroup.TUFF, new double[] {0, 0, 0, 16, 9, 16});
		decor("ghost_lamp", 14, glass);
		// 폐공장
		BlockSoundGroup steel = BlockSoundGroup.NETHERITE;
		cube("factory_brick", 0, BlockSoundGroup.DEEPSLATE_BRICKS);
		cube("steel_plate", 0, steel);
		cube("hazard_plate", 0, steel);
		cube("factory_floor", 0, BlockSoundGroup.DEEPSLATE_TILES);
		cube("sheet_roof", 0, metal);
		cube("factory_glass", 10, glass);
		add("steel_stairs", new StairsBlock(DECOR.get("steel_plate").getDefaultState(), stone(steel)) {
		});
		decor("girder", 0, steel, new double[] {4, 0, 4, 12, 16, 12});
		decor("truss", 0, steel, new double[] {0, 0, 6, 16, 16, 10});
		decor("conveyor", 0, metal, new double[] {1, 0, 0, 15, 10, 16});
		decor("pipe", 0, metal, new double[] {4, 0, 4, 12, 16, 12});
		decor("robot_arm", 0, steel, new double[] {2, 0, 2, 14, 10, 14}, new double[] {5, 10, 4, 11, 30, 12});
		decor("hook", 0, BlockSoundGroup.CHAIN);
		decor("factory_lamp", 15, glass);
		decor("cube_crate", 0, wood, new double[] {0.5, 0, 0.5, 15.5, 14, 15.5});
		decor("control_desk", 9, metal, new double[] {0.5, 0, 0, 15.5, 14, 15});
		decor("press", 0, steel, new double[] {-6, 0, 1, 22, 9, 15}, new double[] {-6, 36, 1, 22, 48, 15});
		DECOR.put("assembler", register("assembler", new AltarBlock("assembler", settings(steel, 13), List.of(new double[] {0, 0, 0, 16, 4, 16}), "unstable_core", world -> new com.trick_casino.entity.CubeGolemEntity(CasinoEntities.CUBE_GOLEM, world))));
		// 버려진 극장
		cube("theatre_wall", 0, wool);
		cube("stage_planks", 0, wood);
		cube("night_canvas", 0, wool);
		cube("gilded_plaster", 0, BlockSoundGroup.CALCITE);
		decor("theatre_seat", 0, wool, new double[] {1.5, 0, 1, 14.5, 8, 14}, new double[] {1.5, 8, 11.5, 14.5, 20, 15});
		decor("footlight", 13, glass);
		decor("spotlight", 14, glass);
		decor("hanging_puppet", 0, wood);
		decor("prop_tree", 0, wood, new double[] {3, 0, 6, 13, 48, 12});
		decor("prop_cloud", 0, wood);
		decor("opera_box", 0, wood, new double[] {0, 0, 0, 16, 16, 6});
		DECOR.put("stage_box", register("stage_box", new AltarBlock("stage_box", settings(wood, 9), List.of(new double[] {0.5, 0, 1, 15.5, 27, 15}), "stage_ticket", world -> new com.trick_casino.entity.PuppeteerEntity(CasinoEntities.PUPPETEER, world))));
		// 조커의 천막
		cube("tent_stripe", 0, wool);
		cube("ring_sand", 0, BlockSoundGroup.SAND);
		decor("ring_curb", 0, wool, new double[] {0, 0, 3, 16, 7.5, 13});
		decor("bunting", 0, wool);
		decor("balloons", 0, wool);
		DECOR.put("battle_ring", register("battle_ring", new com.trick_casino.ring.BattleRingBlock(settings(metal, 12))));
		DECOR.put("display_stand", register("display_stand", new StandBlock(settings(metal, 8))));
	}

	public static final Block SLOT_MACHINE = DECOR.get("slot_machine");
	/** 크게 그리는 상징물. 아이템은 없다. */
	public static final Block LANDMARK = register("landmark", new LandmarkBlock(FabricBlockSettings.create().strength(2f, 1200f).noCollision().nonOpaque().dropsNothing().luminance(state -> switch (state.get(LandmarkBlock.KIND)) {
		case 0, 1, 6, 12, 13, 14, 15 -> 15;
		default -> 0;
	})));
	public static final BlockEntityType<DealerTableEntity> TABLE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("dealer_table"), FabricBlockEntityTypeBuilder.create(DealerTableEntity::new, DEALER_TABLE).build());
	public static final BlockEntityType<SlotMachineEntity> SLOT_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("slot_machine"), FabricBlockEntityTypeBuilder.create(SlotMachineEntity::new, SLOT_MACHINE).build());
	public static final BlockEntityType<LandmarkBlock.Landmark> LANDMARK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("landmark"), FabricBlockEntityTypeBuilder.create(LandmarkBlock.Landmark::new, LANDMARK).build());

	public static final BlockEntityType<StandBlock.Stand> STAND_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("display_stand"), FabricBlockEntityTypeBuilder.create(StandBlock.Stand::new, DECOR.get("display_stand")).build());

	public static final BlockEntityType<com.trick_casino.ring.RingEntity> RING_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, CasinoMod.id("battle_ring"), FabricBlockEntityTypeBuilder.create(com.trick_casino.ring.RingEntity::new, DECOR.get("battle_ring")).build());

	private CasinoBlocks() {
	}

	private static Block register(String name, Block block) {
		return Registry.register(Registries.BLOCK, CasinoMod.id(name), block);
	}

	private static void add(String name, Block block) {
		DECOR.put(name, register(name, block));
	}

	private static FabricBlockSettings stone(BlockSoundGroup sound) {
		return FabricBlockSettings.create().strength(1.5f, 1200f).sounds(sound);
	}

	private static FabricBlockSettings settings(BlockSoundGroup sound, int light) {
		FabricBlockSettings settings = FabricBlockSettings.create().strength(1.2f, 1200f).sounds(sound).nonOpaque().luminance(state -> light);
		// 등은 스스로 환하게 보인다
		return light >= 13 ? settings.emissiveLighting((state, world, pos) -> true) : settings;
	}

	private static void cube(String name, int light, BlockSoundGroup sound) {
		add(name, new Block(stone(sound).luminance(state -> light)));
	}

	private static void pattern(String name, int size, BlockSoundGroup sound) {
		add(name, PatternBlock.of(stone(sound), size));
	}

	private static void decor(String name, int light, BlockSoundGroup sound, double[]... boxes) {
		add(name, new DecorBlock(name, boxes.length == 0 ? settings(sound, light).noCollision() : settings(sound, light), List.of(boxes), boxes.length > 0));
	}

	/** 블록을 놓는 아이템. */
	static void registerItems() {
		DECOR.forEach((name, block) -> DECOR_ITEMS.put(name, Registry.register(Registries.ITEM, CasinoMod.id(name), new BlockItem(block, new FabricItemSettings()))));
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 모두 등록된다
	}
}
