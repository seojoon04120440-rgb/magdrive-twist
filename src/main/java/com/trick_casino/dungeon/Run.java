package com.trick_casino.dungeon;

import com.trick_casino.CasinoMod;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoBoss;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.ConductorEntity;
import com.trick_casino.entity.CubeletEntity;
import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.entity.JackpotMimicEntity;
import com.trick_casino.entity.JokerEntity;
import com.trick_casino.entity.PuppetEntity;
import com.trick_casino.entity.VaultKeeperEntity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** 한 번의 탐험. 방이 z+ 쪽으로 하나씩 이어 붙고, 방을 비우면 다음 문이 열린다. */
public final class Run {
	/** 방의 폭과 높이, 문이 뚫린 x 자리들. 구조물 파일과 같은 숫자다 (tools/gen_dungeon_world.py). */
	public enum Kind {
		VIP(21, 11, new int[] {4, 14}, "vip_lobby", "vip_boss", 5), TRAIN(13, 9, new int[] {5}, "train_1", "train_5", 3),
		/** 조커의 천막: 대기실, 무대 뒤, 원형 무대. */
		JOKER(21, 11, new int[] {9}, "joker_1", "joker_boss", 1);

		final int width, height;
		final int[] doors;
		final String first, last;
		/** 처음과 보스 사이의 방 수. */
		final int middle;

		Kind(int width, int height, int[] doors, String first, String last, int middle) {
			this.width = width;
			this.height = height;
			this.doors = doors;
			this.first = first;
			this.last = last;
			this.middle = middle;
		}
	}

	private static final String[] VIP_ROOMS = {"vip_baccarat", "vip_aquarium", "vip_lounge", "vip_bullion", "vip_cards"};

	static final class Room {
		String template;
		int z, length;
		boolean risky, open;
	}

	public final Kind kind;
	public final ServerWorld world;
	public final BlockPos at;
	final int slot;
	private final Set<UUID> riders = new HashSet<>();
	private final List<Room> rooms = new ArrayList<>();
	private final List<LivingEntity> foes = new ArrayList<>();
	private final List<String> plan = new ArrayList<>();
	private final Random random = Random.create();
	/** 지금 있는 방, 남은 물결, 고른 위험한 문의 수. */
	private int current, waves, pause, risk, empty;
	private boolean done;
	/** 유령 열차가 떠나기까지. 음수면 시간 제한이 없다. */
	private int left = -1;

	Run(Kind kind, ServerWorld world, BlockPos at, int slot) {
		this.kind = kind;
		this.world = world;
		this.at = at;
		this.slot = slot;
		if (kind == Kind.VIP) {
			plan.addAll(List.of(VIP_ROOMS));
			Collections.shuffle(plan, new java.util.Random(random.nextLong()));
		} else if (kind == Kind.JOKER) {
			plan.add("joker_2");
		} else {
			plan.addAll(List.of("train_2", "train_3", "train_4"));
		}
		plan.add(0, kind.first);
		plan.add(kind.last);
		force(true);
		build();
		open(rooms.get(0));
	}

	private void force(boolean on) {
		for (int x = at.getX() >> 4; x <= at.getX() + kind.width >> 4; x++) {
			for (int z = at.getZ() >> 4; z <= at.getZ() + 190 >> 4; z++) {
				world.setChunkForced(x, z, on);
			}
		}
	}

	// ---- 밖에서 묻는 것 ------------------------------------------------------------

	public int stage() {
		return current;
	}

	public int stages() {
		return plan.size();
	}

	public boolean finished() {
		return done;
	}

	/** 지금 방의 문이 열려 있는가. */
	public boolean open() {
		return rooms.get(current).open;
	}

	public int risk() {
		return risk;
	}

	public boolean has(PlayerEntity player) {
		return riders.contains(player.getUuid());
	}

	public List<LivingEntity> foes() {
		return List.copyOf(foes);
	}

	/** 남은 물결까지 한꺼번에 치운다 (시험용). */
	public void rush() {
		waves = 0;
		foes.forEach(LivingEntity::kill);
	}

	void limit(int ticks) {
		left = ticks;
	}

	/** 들어오는 자리. */
	public Vec3d entrance() {
		return new Vec3d(at.getX() + kind.width / 2.0, at.getY() + 1, at.getZ() + 3.5);
	}

	/** 방 i 의 다음 방으로 넘어간 자리. side 0 = 왼쪽(안전), 1 = 오른쪽(위험). */
	public Vec3d threshold(int room, int side) {
		Room next = rooms.get(room + 1);
		return new Vec3d(at.getX() + kind.doors[Math.min(side, kind.doors.length - 1)] + 1.5, at.getY() + 1, next.z + 5.2);
	}

	// ---- 짓기 ------------------------------------------------------------------

	private void build() {
		Room room = new Room();
		room.template = plan.get(rooms.size());
		room.z = rooms.isEmpty() ? at.getZ() : rooms.get(rooms.size() - 1).z + rooms.get(rooms.size() - 1).length;
		var template = world.getStructureTemplateManager().getTemplateOrBlank(CasinoMod.id(room.template));
		room.length = template.getSize().getZ();
		BlockPos corner = new BlockPos(at.getX() + (kind.width - template.getSize().getX()) / 2, at.getY(), room.z);
		// 지난번 탐험이 남긴 것을 치운다
		world.getEntitiesByClass(Entity.class, new Box(corner, corner.add(template.getSize())).expand(1), e -> !(e instanceof PlayerEntity)).forEach(Entity::discard);
		template.place(world, corner, corner, new StructurePlacementData().setIgnoreEntities(true), random, Block.NOTIFY_LISTENERS);
		rooms.add(room);
	}

	private void gate(Room room, boolean open) {
		BlockState lattice = CasinoBlocks.DECOR.get("lattice").getDefaultState();
		for (int door : kind.doors) {
			for (int x = 0; x < 3; x++) {
				for (int y = 1; y <= 3; y++) {
					world.setBlockState(new BlockPos(at.getX() + door + x, at.getY() + y, room.z + room.length - 1), open ? Blocks.AIR.getDefaultState() : lattice, Block.NOTIFY_ALL);
				}
			}
			Vec3d mid = new Vec3d(at.getX() + door + 1.5, at.getY() + 2, room.z + room.length - 0.5);
			world.playSound(null, mid.x, mid.y, mid.z, CasinoSounds.GATE, SoundCategory.BLOCKS, 1.3f, open ? 1f : 0.8f);
			CasinoPackets.fx(world, Fx.CRIT, mid, 0, 0);
		}
		room.open = open;
	}

	/** 방을 비웠다: 다음 방을 짓고 문을 연다. */
	private void open(Room room) {
		if (rooms.size() < plan.size()) {
			build();
			gate(room, true);
		}
	}

	// ---- 사람 ------------------------------------------------------------------

	void join(ServerPlayerEntity player) {
		riders.add(player.getUuid());
	}

	void drop(UUID player) {
		riders.remove(player);
	}

	private List<ServerPlayerEntity> here() {
		List<ServerPlayerEntity> out = new ArrayList<>();
		for (UUID id : riders) {
			if (world.getPlayerByUuid(id) instanceof ServerPlayerEntity player && player.isAlive()) {
				out.add(player);
			}
		}
		return out;
	}

	private void tell(String key, Object... args) {
		here().forEach(p -> p.sendMessage(Text.translatable("message.trick_casino." + key, args), true));
	}

	private void sound(SoundEvent sound, float volume, float pitch) {
		here().forEach(p -> world.playSound(null, p.getBlockPos(), sound, SoundCategory.AMBIENT, volume, pitch));
	}

	// ---- 진행 ------------------------------------------------------------------

	/** @return 끝나서 지워도 되면 false */
	boolean tick() {
		List<ServerPlayerEntity> here = here();
		empty = here.isEmpty() ? empty + 1 : 0;
		if (empty > 200) {
			return false;
		}
		if (left > 0) {
			left--;
			if (left == 1200 || left == 600 || left == 200) {
				tell("train_time", left / 20);
				sound(CasinoSounds.TRAIN_WHISTLE, 0.9f, 0.9f);
			}
			if (left == 0) {
				tell("train_gone");
				here.forEach(p -> Dungeons.leave(p));
				return false;
			}
		}
		Room room = rooms.get(current);
		if (room.open && rooms.size() > current + 1) {
			Room next = rooms.get(current + 1);
			for (ServerPlayerEntity player : here) {
				if (player.getZ() >= next.z + 4.8) {
					enter(player, next, player.getX() > at.getX() + kind.width / 2.0);
					break;
				}
			}
			return true;
		}
		if (current == 0 || done) {
			return true;
		}
		foes.removeIf(foe -> !foe.isAlive() || foe.isRemoved());
		if (foes.isEmpty() && --pause <= 0) {
			if (waves > 0) {
				waves--;
				wave(here);
				pause = 24;
			} else {
				clear(room, here);
			}
		} else if (foes.isEmpty()) {
			return true;
		} else {
			// 방 밖으로 빠진 몹은 다시 데려온다
			for (LivingEntity foe : foes) {
				if (foe.getY() < at.getY() - 3 || foe.getZ() < room.z - 1 || foe.getZ() > room.z + room.length + 1) {
					Vec3d spot = spot(foe, here);
					foe.requestTeleport(spot.x, spot.y, spot.z);
				}
			}
		}
		return true;
	}

	private void enter(ServerPlayerEntity first, Room room, boolean right) {
		gate(rooms.get(current), false);
		current++;
		boolean boss = current == plan.size() - 1;
		room.risky = kind == Kind.VIP && right;
		risk += room.risky ? 1 : 0;
		for (ServerPlayerEntity player : here()) {
			if (player != first && player.getZ() < room.z + 1) {
				player.teleport(world, first.getX(), first.getY(), first.getZ(), player.getYaw(), player.getPitch());
			}
		}
		waves = boss ? 1 : kind == Kind.JOKER ? 3 : kind == Kind.TRAIN ? 2 : room.risky ? 2 : 1;
		pause = boss ? 30 : 12;
		if (kind == Kind.VIP) {
			tell(boss ? "vip_boss" : room.risky ? "vip_risky" : "vip_safe", current, plan.size() - 1);
		} else if (kind == Kind.JOKER) {
			tell(boss ? "joker_boss" : "joker_back");
		}
	}

	private void wave(List<ServerPlayerEntity> here) {
		Room room = rooms.get(current);
		int crowd = Math.min(2, Math.max(0, here.size() - 1)), depth = current;
		if (current == plan.size() - 1) {
			Vec3d center = new Vec3d(at.getX() + kind.width / 2.0, at.getY() + 1, room.z + room.length * 0.62);
			CasinoBoss boss = CasinoBoss.summon(switch (kind) {
				case VIP -> new VaultKeeperEntity(CasinoEntities.VAULT_KEEPER, world);
				case TRAIN -> new ConductorEntity(CasinoEntities.CONDUCTOR, world);
				case JOKER -> new JokerEntity(CasinoEntities.JOKER, world);
			}, center, 180, risk + crowd);
			foes.add(boss);
			return;
		}
		if (kind == Kind.JOKER) {
			// 카지노, 공장, 극장의 부하가 차례로 나온다
			for (int i = 0; i < 4 + crowd; i++) {
				spawn(switch (waves) {
					case 2 -> i == 0 ? new ChipGolemEntity(CasinoEntities.CHIP_GOLEM, world) : new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world);
					case 1 -> i == 0 ? new DiceBombEntity(CasinoEntities.DICE_BOMB, world) : new CubeletEntity(CasinoEntities.CUBELET, world);
					default -> new PuppetEntity(CasinoEntities.PUPPET, world);
				}, here);
			}
			sound(CasinoSounds.JOKER_LAUGH, 0.8f, 1.1f + 0.1f * waves);
			return;
		}
		int soldiers, dice, golems = 0, mimics = 0;
		if (kind == Kind.TRAIN) {
			boolean second = waves == 0;
			soldiers = 3 + depth + crowd - (second ? 1 : 0);
			dice = second ? 0 : 1 + depth / 2;
			golems = second && depth >= 2 ? 1 + depth / 3 : 0;
			mimics = second && depth == 2 ? 1 : 0;
		} else if (!room.risky) {
			soldiers = 3 + depth / 2 + crowd;
			dice = depth >= 3 ? 1 : 0;
		} else if (waves > 0) {
			soldiers = 4 + depth / 2 + crowd;
			dice = 1 + depth / 2;
		} else {
			mimics = depth >= 2 && random.nextInt(100) < 45 ? 1 : 0;
			golems = mimics > 0 ? 0 : 1 + depth / 3;
			soldiers = 2 + crowd;
			dice = 0;
		}
		for (int i = 0; i < soldiers; i++) {
			spawn(new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world), here);
		}
		for (int i = 0; i < dice; i++) {
			spawn(new DiceBombEntity(CasinoEntities.DICE_BOMB, world), here);
		}
		for (int i = 0; i < golems; i++) {
			spawn(new ChipGolemEntity(CasinoEntities.CHIP_GOLEM, world), here);
		}
		for (int i = 0; i < mimics; i++) {
			spawn(new JackpotMimicEntity(CasinoEntities.JACKPOT_MIMIC, world), here);
		}
		sound(CasinoSounds.FINGER_SNAP, 1f, 0.9f);
	}

	private void spawn(CasinoMob mob, List<ServerPlayerEntity> here) {
		Vec3d spot = spot(mob, here);
		mob.refreshPositionAndAngles(spot.x, spot.y, spot.z, 180, 0);
		mob.initialize(world, world.getLocalDifficulty(mob.getBlockPos()), SpawnReason.STRUCTURE, null, null);
		mob.setPersistent();
		if (!here.isEmpty()) {
			mob.setTarget(here.get(random.nextInt(here.size())));
		}
		world.spawnEntity(mob);
		CasinoPackets.fx(world, kind == Kind.TRAIN ? Fx.GHOST : Fx.CARDS, spot.add(0, 1, 0), 10, 4);
		foes.add(mob);
	}

	/** 방 안의 빈 바닥. 사람과는 조금 떨어진 곳. */
	private Vec3d spot(LivingEntity mob, List<ServerPlayerEntity> here) {
		Room room = rooms.get(current);
		Vec3d best = new Vec3d(at.getX() + kind.width / 2.0, at.getY() + 1, room.z + room.length / 2.0);
		for (int i = 0; i < 60; i++) {
			Vec3d p = new Vec3d(at.getX() + 2 + random.nextInt(kind.width - 4) + 0.5, at.getY() + 1, room.z + 7 + random.nextInt(Math.max(1, room.length - 10)) + 0.5);
			if (world.isSpaceEmpty(mob, mob.getDimensions(mob.getPose()).getBoxAt(p).contract(0.02)) && !world.getBlockState(BlockPos.ofFloored(p).down()).isAir()) {
				double wanted = i < 40 ? 5 : 2;
				if (here.stream().allMatch(player -> player.getPos().squaredDistanceTo(p) > wanted * wanted)) {
					return p;
				}
				best = p;
			}
		}
		return best;
	}

	private void clear(Room room, List<ServerPlayerEntity> here) {
		boolean boss = current == plan.size() - 1;
		if (boss) {
			done = true;
			if (kind == Kind.TRAIN) {
				left = Math.max(left, 1300);
			}
		} else if (kind == Kind.VIP && !room.risky) {
			here.forEach(p -> p.heal(8));
		}
		chest(room, kind == Kind.JOKER ? boss ? "joker" : "vip_risk" : kind == Kind.TRAIN ? "train" : boss || room.risky ? "vip_risk" : "vip_safe", boss ? kind == Kind.JOKER ? 3 : 1 + (risk + 1) / 2 : 1);
		tell(boss ? kind == Kind.TRAIN ? "train_done" : kind == Kind.JOKER ? "joker_done" : "vip_done" : "room_clear");
		sound(CasinoSounds.SLOT_WIN, 0.8f, boss ? 0.9f : 1.2f);
		open(room);
	}

	private void chest(Room room, String table, int count) {
		for (int i = 0; i < count; i++) {
			for (int dz = 0; dz < 12; dz++) {
				BlockPos pos = new BlockPos(at.getX() + kind.width / 2 + (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * 2, at.getY() + 1, room.z + room.length / 2 + (dz % 2 == 0 ? dz / 2 : -dz / 2));
				if (world.getBlockState(pos).isAir() && !world.getBlockState(pos.down()).isAir()) {
					world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.NORTH));
					if (world.getBlockEntity(pos) instanceof LootableContainerBlockEntity box) {
						box.setLootTable(CasinoMod.id("chests/" + table), random.nextLong());
					}
					CasinoPackets.fx(world, Fx.CHIPS, Vec3d.ofCenter(pos), 10, 0);
					break;
				}
			}
		}
	}

	/** 치우고 자리를 비운다. */
	void close() {
		world.getEntitiesByClass(Entity.class, new Box(at, at.add(kind.width, 26, 190)).expand(12), e -> !(e instanceof PlayerEntity)).forEach(Entity::discard);
		force(false);
	}
}
