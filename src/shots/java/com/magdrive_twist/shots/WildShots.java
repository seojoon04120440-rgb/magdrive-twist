package com.magdrive_twist.shots;

import static com.magdrive_twist.shots.ShotRunner.command;
import static com.magdrive_twist.shots.ShotRunner.serverPlayer;
import static com.magdrive_twist.shots.ShotRunner.shot;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.chunk.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.gen.structure.Structure;

/** 보통 월드에서 우리 건물이 얼마나 자주 나오는지 세고, 멀리서 본 모습을 찍는다. */
final class WildShots {
	private static final int REACH = 7;
	private static BlockPos casino;

	private WildShots() {
	}

	private static void count(MinecraftClient c) {
		ServerWorld world = serverPlayer(c).getServerWorld();
		var structures = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
		var spread = (RandomSpreadStructurePlacement) world.getRegistryManager().get(RegistryKeys.STRUCTURE_SET).get(new Identifier("trick_casino", "buildings")).placement();
		List<BlockPos> found = new ArrayList<>();
		Map<String, Integer> kinds = new TreeMap<>();
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH; z++) {
				ChunkPos at = spread.getStartChunk(world.getSeed(), x * 72, z * 72);
				for (Map.Entry<Structure, StructureStart> start : world.getChunk(at.x, at.z, ChunkStatus.STRUCTURE_STARTS).getStructureStarts().entrySet()) {
					Identifier id = structures.getId(start.getKey());
					if (id.getNamespace().equals("trick_casino") && start.getValue().hasChildren()) {
						BlockPos middle = start.getValue().getBoundingBox().getCenter();
						found.add(middle);
						kinds.merge(id.getPath(), 1, Integer::sum);
						if (id.getPath().equals("casino") && (casino == null || middle.getSquaredDistance(0, middle.getY(), 0) < casino.getSquaredDistance(0, middle.getY(), 0))) {
							casino = middle;
						}
					}
				}
			}
		}
		double nearest = Double.MAX_VALUE, sum = 0;
		for (BlockPos a : found) {
			double best = Double.MAX_VALUE;
			for (BlockPos b : found) {
				if (a != b) {
					best = Math.min(best, Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()));
				}
			}
			nearest = Math.min(nearest, best);
			sum += best;
		}
		int side = (REACH * 2 + 1) * 72 * 16;
		System.out.printf("[wild] %d buildings %s in %d x %d blocks, closest pair %.0f, average neighbour %.0f%n", found.size(), kinds, side, side, nearest, sum / found.size());
		for (String tag : new String[] {"casinos", "factories", "theatres"}) {
			long before = System.nanoTime();
			BlockPos pos = world.locateStructure(TagKey.of(RegistryKeys.STRUCTURE, new Identifier("trick_casino", tag)), BlockPos.ORIGIN, 24, false);
			System.out.printf("[wild] nearest %s %s, %.0f blocks away, %d ms%n", tag, pos, pos == null ? -1 : Math.hypot(pos.getX(), pos.getZ()), (System.nanoTime() - before) / 1000000);
		}
	}

	static void write(ShotRunner r) {
		ShotRunner.wild = true;
		r.at(20, c -> {
			c.options.getViewDistance().setValue(16);
			for (String s : new String[] {"time set 5000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "weather clear", "gamemode spectator"}) {
				command(c, s);
			}
			c.getServer().execute(() -> count(c));
		});
		for (int i = 0; i < 4; i++) {
			int side = i;
			r.at(400 + i * 340, c -> {
				if (casino != null) {
					double a = Math.PI / 2 * side;
					command(c, "tp @s " + (casino.getX() + Math.sin(a) * 215) + " " + (casino.getY() + 45) + " " + (casino.getZ() - Math.cos(a) * 215) + " " + side * 90 + " 12");
				}
			});
			r.at(730 + i * 340, c -> shot(c, "0" + side + "_far"));
		}
		r.at(1770, MinecraftClient::scheduleStop);
	}
}
