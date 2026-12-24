package com.trick_casino.registry;

import com.trick_casino.CasinoMod;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.CubeGolemEntity;
import com.trick_casino.entity.CubeletEntity;
import com.trick_casino.entity.JokerEntity;
import com.trick_casino.entity.PuppetEntity;
import com.trick_casino.entity.PuppeteerEntity;
import com.trick_casino.entity.VaultKeeperEntity;
import com.trick_casino.entity.ConductorEntity;
import com.trick_casino.entity.GhostTrainEntity;
import com.trick_casino.entity.CasinoShot;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.DealerEntity;
import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.kit.DecoyEntity;
import com.trick_casino.kit.DummyEntity;
import com.trick_casino.kit.MarkCardEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.dimension.DimensionOptions;

public final class CasinoEntities {
	public static final EntityType<CardSoldierEntity> CARD_SOLDIER = register("card_soldier", FabricEntityTypeBuilder.<CardSoldierEntity>create(SpawnGroup.MONSTER, CardSoldierEntity::new).dimensions(EntityDimensions.fixed(0.7f, 1.95f)).trackRangeChunks(8).build());
	public static final EntityType<ChipGolemEntity> CHIP_GOLEM = register("chip_golem", FabricEntityTypeBuilder.<ChipGolemEntity>create(SpawnGroup.MONSTER, ChipGolemEntity::new).dimensions(EntityDimensions.fixed(1.35f, 2.3f)).trackRangeChunks(8).build());
	public static final EntityType<DiceBombEntity> DICE_BOMB = register("dice_bomb", FabricEntityTypeBuilder.<DiceBombEntity>create(SpawnGroup.MONSTER, DiceBombEntity::new).dimensions(EntityDimensions.fixed(0.8f, 0.85f)).trackRangeChunks(8).build());
	public static final EntityType<DealerEntity> DEALER = register("dealer", FabricEntityTypeBuilder.<DealerEntity>create(SpawnGroup.MONSTER, DealerEntity::new).dimensions(EntityDimensions.fixed(0.8f, 2.6f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<JackpotMimicEntity> JACKPOT_MIMIC = register("jackpot_mimic", FabricEntityTypeBuilder.<JackpotMimicEntity>create(SpawnGroup.MONSTER, JackpotMimicEntity::new).dimensions(EntityDimensions.fixed(1.0f, 2.1f)).trackRangeChunks(8).fireImmune().build());
	public static final EntityType<VaultKeeperEntity> VAULT_KEEPER = register("vault_keeper", FabricEntityTypeBuilder.<VaultKeeperEntity>create(SpawnGroup.MONSTER, VaultKeeperEntity::new).dimensions(EntityDimensions.fixed(1.9f, 3.3f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<ConductorEntity> CONDUCTOR = register("conductor", FabricEntityTypeBuilder.<ConductorEntity>create(SpawnGroup.MONSTER, ConductorEntity::new).dimensions(EntityDimensions.fixed(0.8f, 2.7f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<GhostTrainEntity> GHOST_TRAIN = register("ghost_train", FabricEntityTypeBuilder.<GhostTrainEntity>create(SpawnGroup.MISC, GhostTrainEntity::new).dimensions(EntityDimensions.fixed(3.6f, 3.6f)).trackRangeChunks(14).trackedUpdateRate(20).fireImmune().build());
	public static final EntityType<CasinoShot> SHOT = register("shot", FabricEntityTypeBuilder.<CasinoShot>create(SpawnGroup.MISC, CasinoShot::new).dimensions(EntityDimensions.fixed(0.4f, 0.4f)).trackRangeChunks(6).trackedUpdateRate(10).disableSaving().disableSummon().fireImmune().build());

	public static final EntityType<MarkCardEntity> MARK_CARD = register("mark_card", FabricEntityTypeBuilder.<MarkCardEntity>create(SpawnGroup.MISC, MarkCardEntity::new).dimensions(EntityDimensions.fixed(0.3f, 0.3f)).trackRangeChunks(8).trackedUpdateRate(2).forceTrackedVelocityUpdates(true).disableSaving().disableSummon().fireImmune().build());
	public static final EntityType<DecoyEntity> DECOY = register("decoy", FabricEntityTypeBuilder.<DecoyEntity>create(SpawnGroup.MISC, DecoyEntity::new).dimensions(EntityDimensions.fixed(0.6f, 1.8f)).trackRangeChunks(8).disableSaving().disableSummon().build());
	public static final EntityType<DummyEntity> TRAINING_DUMMY = register("training_dummy", FabricEntityTypeBuilder.<DummyEntity>create(SpawnGroup.MISC, DummyEntity::new).dimensions(EntityDimensions.fixed(0.8f, 2.05f)).trackRangeChunks(8).fireImmune().build());

	public static final EntityType<CubeGolemEntity> CUBE_GOLEM = register("cube_golem", FabricEntityTypeBuilder.<CubeGolemEntity>create(SpawnGroup.MONSTER, CubeGolemEntity::new).dimensions(EntityDimensions.fixed(1.9f, 3.5f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<PuppeteerEntity> PUPPETEER = register("puppeteer", FabricEntityTypeBuilder.<PuppeteerEntity>create(SpawnGroup.MONSTER, PuppeteerEntity::new).dimensions(EntityDimensions.fixed(0.8f, 2.8f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<JokerEntity> JOKER = register("joker", FabricEntityTypeBuilder.<JokerEntity>create(SpawnGroup.MONSTER, JokerEntity::new).dimensions(EntityDimensions.fixed(0.8f, 2.8f)).trackRangeChunks(10).fireImmune().build());
	public static final EntityType<CubeletEntity> CUBELET = register("cubelet", FabricEntityTypeBuilder.<CubeletEntity>create(SpawnGroup.MONSTER, CubeletEntity::new).dimensions(EntityDimensions.fixed(0.65f, 0.65f)).trackRangeChunks(8).build());
	public static final EntityType<PuppetEntity> PUPPET = register("puppet", FabricEntityTypeBuilder.<PuppetEntity>create(SpawnGroup.MONSTER, PuppetEntity::new).dimensions(EntityDimensions.fixed(0.6f, 1.75f)).trackRangeChunks(8).build());

	private CasinoEntities() {
	}

	private static <T extends net.minecraft.entity.Entity> EntityType<T> register(String name, EntityType<T> type) {
		return Registry.register(Registries.ENTITY_TYPE, CasinoMod.id(name), type);
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(DECOY, DecoyEntity.attributes());
		FabricDefaultAttributeRegistry.register(TRAINING_DUMMY, DummyEntity.attributes());
		FabricDefaultAttributeRegistry.register(CARD_SOLDIER, CardSoldierEntity.attributes());
		FabricDefaultAttributeRegistry.register(CHIP_GOLEM, ChipGolemEntity.attributes());
		FabricDefaultAttributeRegistry.register(DICE_BOMB, DiceBombEntity.attributes());
		FabricDefaultAttributeRegistry.register(DEALER, DealerEntity.attributes());
		FabricDefaultAttributeRegistry.register(VAULT_KEEPER, CasinoBoss.stats(VaultKeeperEntity.HEALTH, 0.24));
		FabricDefaultAttributeRegistry.register(CONDUCTOR, CasinoBoss.stats(ConductorEntity.HEALTH, 0.27));
		FabricDefaultAttributeRegistry.register(JACKPOT_MIMIC, JackpotMimicEntity.attributes());
		FabricDefaultAttributeRegistry.register(CUBE_GOLEM, CasinoBoss.stats(CubeGolemEntity.HEALTH, 0.24));
		FabricDefaultAttributeRegistry.register(PUPPETEER, CasinoBoss.stats(PuppeteerEntity.HEALTH, 0.28));
		FabricDefaultAttributeRegistry.register(JOKER, CasinoBoss.stats(JokerEntity.HEALTH, 0.30));
		FabricDefaultAttributeRegistry.register(CUBELET, CubeletEntity.attributes());
		FabricDefaultAttributeRegistry.register(PUPPET, PuppetEntity.attributes());
		SpawnRestriction.register(CUBELET, SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CasinoMob::canAppear);
		SpawnRestriction.register(PUPPET, SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CasinoMob::canAppear);
		SpawnRestriction.register(CARD_SOLDIER, SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CasinoMob::canAppear);
		SpawnRestriction.register(CHIP_GOLEM, SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CasinoMob::canAppear);
		SpawnRestriction.register(DICE_BOMB, SpawnRestriction.Location.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CasinoMob::canAppear);
		// 밤의 오버월드에도 드물게 섞여 나온다. 카지노 안에서는 구조물 쪽 표를 쓴다
		BiomeModifications.addSpawn(CasinoEntities::night, SpawnGroup.MONSTER, CARD_SOLDIER, 16, 1, 3);
		BiomeModifications.addSpawn(CasinoEntities::night, SpawnGroup.MONSTER, DICE_BOMB, 8, 1, 2);
		BiomeModifications.addSpawn(CasinoEntities::night, SpawnGroup.MONSTER, CHIP_GOLEM, 5, 1, 1);
	}

	private static boolean night(BiomeSelectionContext biome) {
		return biome.canGenerateIn(DimensionOptions.OVERWORLD) && !biome.getBiomeKey().equals(BiomeKeys.MUSHROOM_FIELDS) && !biome.getBiomeKey().equals(BiomeKeys.DEEP_DARK) && !biome.getBiome().getSpawnSettings().getSpawnEntries(SpawnGroup.MONSTER).isEmpty();
	}
}
