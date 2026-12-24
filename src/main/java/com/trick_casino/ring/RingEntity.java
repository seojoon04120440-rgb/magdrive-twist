package com.trick_casino.ring;

import static com.trick_casino.ring.RingPlan.*;

import com.magdrive_twist.momentum.MomentumCore;
import com.magdrive_twist.momentum.Weapon;
import com.trick_casino.dungeon.Dungeons;
import com.trick_casino.entity.CardSoldierEntity;
import com.trick_casino.entity.CasinoMob;
import com.trick_casino.entity.ChipGolemEntity;
import com.trick_casino.entity.CubeletEntity;
import com.trick_casino.entity.DiceBombEntity;
import com.trick_casino.entity.PuppetEntity;
import com.trick_casino.gear.GearRarity;
import com.trick_casino.network.CasinoPackets;
import com.trick_casino.network.CasinoPackets.Fx;
import com.trick_casino.registry.CasinoBlocks;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoItems;
import com.trick_casino.registry.CasinoSounds;
import com.trick_casino.trick.Tricks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** 배틀 링의 진행. 점수는 콤보, 무기 바꾸기, 연계로 오른다. 피해량은 점수에 들어가지 않는다. */
public class RingEntity extends BlockEntity {
	public static final int IDLE = 0, COUNT = 1, ON = 2, OVER = 3;
	/** 링이 불러낸 몹의 표시. 아무것도 떨어뜨리지 않고, 링이 멈추면 사라진다. */
	public static final String TAG = "trick_ring";
	private static final int KEEP = 60, VARIETY = 160;
	private static final Map<UUID, RingEntity> PLAYING = new HashMap<>();

	/** 양쪽이 함께 보는 값. other = 상대의 점수 (둘일 때). */
	public int state, clock, stars, best, bestStars;
	public boolean duel;
	public final int[] score = new int[2], streak = new int[2];
	/** 화면용: 링이 솟은 정도 0~1. */
	public float open, lastOpen;
	public float[] posts;

	private final UUID[] who = new UUID[2];
	private final long[][] used = new long[2][Weapon.values().length];
	private final int[] quiet = new int[2], burst = new int[2], mask = new int[2];
	private final float[] health = new float[2];
	private final List<CasinoMob> foes = new ArrayList<>();
	private boolean paid, dirty;

	public RingEntity(BlockPos pos, BlockState state) {
		super(CasinoBlocks.RING_ENTITY, pos, state);
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> PLAYING.clear());
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
			RingEntity ring = entity instanceof ServerPlayerEntity ? PLAYING.get(entity.getUuid()) : null;
			if (ring == null) {
				return true;
			}
			ring.fallen((ServerPlayerEntity) entity);
			return false;
		});
	}

	// ---- 밖에서 묻는 것 ------------------------------------------------------------

	public int length() {
		return duel ? DUEL_TICKS : SOLO_TICKS;
	}

	/** 지금 링에서 겨루는 두 사람인가. */
	public static boolean rivals(PlayerEntity a, LivingEntity b) {
		RingEntity ring = b instanceof PlayerEntity ? PLAYING.get(a.getUuid()) : null;
		return ring != null && ring.state == ON && ring == PLAYING.get(b.getUuid());
	}

	public static RingEntity of(PlayerEntity player) {
		return PLAYING.get(player.getUuid());
	}

	/** 링의 몹인데 링이 없으면 사라져야 한다. */
	public static boolean orphan(CasinoMob mob) {
		return PLAYING.values().stream().noneMatch(ring -> ring.state == ON && ring.foes.contains(mob));
	}

	public List<CasinoMob> foes() {
		return List.copyOf(foes);
	}

	private int side(PlayerEntity player) {
		return player.getUuid().equals(who[1]) ? 1 : 0;
	}

	// ---- 점수 ------------------------------------------------------------------

	private float variety(int side) {
		long now = world.getTime();
		int n = 0;
		for (long last : used[side]) {
			n += last > 0 && now - last < VARIETY ? 1 : 0;
		}
		return 1f + 0.25f * Math.max(0, n - 1);
	}

	private void add(int side, float points) {
		score[side] += Math.round(points * (1 + Math.min(4f, streak[side] / 8f)) * variety(side));
		dirty = true;
	}

	/** 한 대 맞혔다. 한 틱에 세 대까지만 센다. */
	public static void hit(ServerPlayerEntity player, LivingEntity target) {
		RingEntity ring = PLAYING.get(player.getUuid());
		if (ring == null || ring.state != ON || !(target instanceof PlayerEntity) && !ring.foes.contains(target)) {
			return;
		}
		int side = ring.side(player);
		Weapon weapon = Weapon.of(player.getMainHandStack());
		weapon = weapon == Weapon.NONE ? MomentumCore.lastWeapon(player) : weapon;
		ring.used[side][weapon.ordinal()] = ring.world.getTime();
		if (weapon != Weapon.NONE) {
			ring.mask[side] |= 1 << weapon.ordinal();
			if (ring.mask[side] == 0b1111110) {
				Tricks.done(player, "one_man_show");
			}
		}
		ring.quiet[side] = 0;
		if (ring.burst[side]++ < 3) {
			ring.add(side, 10);
			ring.streak[side]++;
		}
		if (!target.isAlive()) {
			ring.add(side, 80);
		}
	}

	public static void crossed(ServerPlayerEntity player) {
		RingEntity ring = PLAYING.get(player.getUuid());
		if (ring != null && ring.state == ON) {
			ring.add(ring.side(player), 250);
		}
	}

	// ---- 시작과 끝 ----------------------------------------------------------------

	void use(ServerPlayerEntity player) {
		if (state != IDLE) {
			if (PLAYING.get(player.getUuid()) == this && player.isSneaking() && state != OVER) {
				call(false);
			} else {
				player.sendMessage(Text.translatable("message.trick_casino.ring_busy"), true);
			}
			return;
		}
		if (PLAYING.containsKey(player.getUuid())) {
			return;
		}
		ServerPlayerEntity rival = null;
		for (ServerPlayerEntity near : ((ServerWorld) world).getPlayers(p -> p != player && p.isAlive() && !p.isSpectator() && !p.isCreative() && !PLAYING.containsKey(p.getUuid()) && p.squaredDistanceTo(Vec3d.ofCenter(pos)) < RADIUS * RADIUS)) {
			rival = near;
		}
		start(player, rival);
	}

	/** @param rival 상대. 없으면 혼자 하는 콤보 점수 */
	public boolean start(ServerPlayerEntity player, ServerPlayerEntity rival) {
		duel = rival != null;
		if (world.getDifficulty() == Difficulty.PEACEFUL && !duel || Dungeons.inside(world)) {
			player.sendMessage(Text.translatable("message.trick_casino.peaceful"), true);
			return false;
		}
		if (duel && !player.shouldDamagePlayer(rival)) {
			player.sendMessage(Text.translatable("message.trick_casino.ring_pvp"), true);
			return false;
		}
		paid = false;
		ItemStack stake = player.getMainHandStack();
		if (!duel && stake.isOf(CasinoItems.INVITATION_PIECE) && stake.getCount() >= COST) {
			paid = true;
			if (!player.getAbilities().creativeMode) {
				stake.decrement(COST);
			}
		}
		ServerPlayerEntity[] both = {player, rival};
		for (int i = 0; i < 2; i++) {
			who[i] = both[i] == null ? null : both[i].getUuid();
			score[i] = streak[i] = quiet[i] = mask[i] = 0;
			java.util.Arrays.fill(used[i], 0);
			if (both[i] != null) {
				PLAYING.put(who[i], this);
				both[i].setHealth(both[i].getMaxHealth());
				health[i] = both[i].getHealth();
				both[i].sendMessage(Text.translatable(duel ? "message.trick_casino.ring_duel" : paid ? "message.trick_casino.ring_paid" : "message.trick_casino.ring_free"), true);
			}
		}
		stars = 0;
		set(COUNT);
		sound(CasinoSounds.RING_RISE, 1.2f, 1f);
		return true;
	}

	private void set(int next) {
		state = next;
		clock = 0;
		send();
	}

	private ServerPlayerEntity player(int side) {
		return who[side] == null || !(world.getPlayerByUuid(who[side]) instanceof ServerPlayerEntity found) ? null : found;
	}

	private void sound(SoundEvent sound, float volume, float pitch) {
		world.playSound(null, pos, sound, SoundCategory.BLOCKS, volume, pitch);
	}

	/** 도중에 쓰러졌다. 물건은 잃지 않고, 둘이면 상대가 이긴다. */
	private void fallen(ServerPlayerEntity player) {
		player.setHealth(player.getMaxHealth() / 2);
		player.extinguish();
		player.fallDistance = 0;
		if (state == ON) {
			finish(duel ? 1 - side(player) : -1);
		} else {
			call(false);
		}
	}

	/** 겨루기를 끝낸다. finished 가 거짓이면 그만둔 것이라 점수를 남기지 않는다. */
	void call(boolean finished) {
		if (finished) {
			finish(duel ? score[0] == score[1] ? -1 : score[0] > score[1] ? 0 : 1 : 0);
			return;
		}
		boolean was = state == COUNT || state == ON;
		clear();
		if (was) {
			sound(CasinoSounds.RING_BELL, 1f, 0.8f);
			set(IDLE);
		}
	}

	private void clear() {
		for (CasinoMob foe : foes) {
			if (foe.isAlive()) {
				CasinoPackets.fx((ServerWorld) world, Fx.CARDS, foe.getPos().add(0, 0.8, 0), 10, 4);
			}
			foe.discard();
		}
		foes.clear();
		for (UUID id : who) {
			if (id != null) {
				PLAYING.remove(id, this);
			}
		}
	}

	/** @param winner 이긴 쪽. 둘일 때 -1 은 비김, 혼자일 때 -1 은 쓰러짐 */
	private void finish(int winner) {
		ServerPlayerEntity[] both = {player(0), player(1)};
		clear();
		sound(CasinoSounds.RING_BELL, 1.4f, 1f);
		stars = duel ? 0 : RingPlan.stars(score[0]);
		if (duel) {
			for (int i = 0; i < 2; i++) {
				if (both[i] != null) {
					both[i].setHealth(both[i].getMaxHealth());
					both[i].sendMessage(Text.translatable(winner < 0 ? "message.trick_casino.ring_draw" : winner == i ? "message.trick_casino.ring_win" : "message.trick_casino.ring_lose", score[i], score[1 - i]), true);
				}
			}
			if (winner >= 0 && both[winner] != null) {
				Tricks.done(both[winner], "duel");
				CasinoPackets.fx((ServerWorld) world, Fx.SHOWTIME, both[winner].getPos(), 0, 0);
			}
		} else if (both[0] != null) {
			boolean record = score[0] > best;
			if (record) {
				best = score[0];
				bestStars = stars;
				markDirty();
			}
			both[0].sendMessage(Text.translatable(record ? "message.trick_casino.ring_record" : "message.trick_casino.ring_score", score[0], best), true);
			if (stars >= 1) {
				Tricks.done(both[0], "ring");
			}
			if (stars >= 3) {
				Tricks.done(both[0], "ring_3");
			}
			if (stars >= 5) {
				Tricks.done(both[0], "ring_5");
			}
			if (paid) {
				reward(both[0]);
			}
		}
		set(OVER);
	}

	private void reward(ServerPlayerEntity player) {
		var random = world.random;
		List<ItemStack> prize = new ArrayList<>();
		if (stars >= 1) {
			prize.add(new ItemStack(CasinoItems.INVITATION_PIECE, stars >= 2 ? 2 : 1));
		}
		if (stars >= 2) {
			prize.add(new ItemStack(Items.EMERALD, 1 + stars));
		}
		if (stars >= 3) {
			GearRarity rarity = stars == 3 ? GearRarity.RARE : stars == 5 && random.nextInt(100) < 15 ? GearRarity.LEGENDARY : stars == 5 || random.nextInt(100) < 35 ? GearRarity.EPIC : GearRarity.RARE;
			prize.add((random.nextBoolean() ? CasinoItems.GLOVES : CasinoItems.BAND).rolled(rarity, random));
		}
		if (stars >= 4 && random.nextInt(100) < (stars == 5 ? 40 : 20)) {
			prize.add(new ItemStack(CasinoItems.TAROTS.get(random.nextInt(CasinoItems.TAROTS.size()))));
		}
		prize.forEach(player.getInventory()::offerOrDrop);
	}

	// ---- 진행 ------------------------------------------------------------------

	public static void serverTick(World world, BlockPos pos, BlockState state, RingEntity ring) {
		ring.tick((ServerWorld) world);
	}

	private void tick(ServerWorld world) {
		if (state == IDLE) {
			return;
		}
		clock++;
		if (state == OVER) {
			if (clock >= OVER_TICKS) {
				set(IDLE);
			}
			return;
		}
		for (int i = 0; i < (duel ? 2 : 1); i++) {
			ServerPlayerEntity player = player(i);
			if (player == null || !player.isAlive() || player.squaredDistanceTo(Vec3d.ofCenter(pos)) > 17 * 17) {
				// 링을 떠나면 그만둔 것으로 본다
				if (player != null) {
					player.sendMessage(Text.translatable("message.trick_casino.ring_left"), true);
				}
				if (duel && state == ON) {
					finish(1 - i);
				} else {
					call(false);
				}
				return;
			}
			burst[i] = 0;
			if (++quiet[i] > KEEP && streak[i] > 0) {
				streak[i] = 0;
				dirty = true;
			}
			if (player.getHealth() < health[i] - 0.5f && streak[i] > 0) {
				streak[i] /= 2; // 맞으면 콤보가 반으로 준다
				dirty = true;
			}
			health[i] = player.getHealth();
		}
		if (state == COUNT) {
			if (clock % 20 == 1 && clock < 60) {
				sound(CasinoSounds.RING_COUNT, 1.2f, 1f);
			}
			if (clock >= COUNT_TICKS) {
				set(ON);
				sound(CasinoSounds.RING_BELL, 1.5f, 1f);
			}
			return;
		}
		if (!duel) {
			crowd(world);
		}
		int left = length() - clock;
		if (left <= 60 && left > 0 && left % 20 == 0) {
			sound(CasinoSounds.RING_COUNT, 1.2f, 1f);
		}
		if (left <= 0) {
			call(true);
			return;
		}
		if (dirty && clock % 2 == 0 || clock % 40 == 0) {
			send();
		}
	}

	/** 시간이 갈수록 많이, 다른 종류로. */
	private void crowd(ServerWorld world) {
		foes.removeIf(foe -> !foe.isAlive() || foe.isRemoved());
		ServerPlayerEntity player = player(0);
		for (CasinoMob foe : foes) {
			if (foe.squaredDistanceTo(Vec3d.ofCenter(pos)) > 15 * 15) {
				Vec3d spot = spot(world, foe);
				foe.requestTeleport(spot.x, spot.y, spot.z);
			}
			if (foe.getTarget() == null) {
				foe.setTarget(player);
			}
		}
		if (clock % 8 != 0 || foes.size() >= Math.min(9, 4 + clock / 360)) {
			return;
		}
		int roll = world.random.nextInt(100), late = clock * 100 / SOLO_TICKS;
		CasinoMob foe = roll < 6 && late > 45 && foes.stream().noneMatch(f -> f instanceof ChipGolemEntity) ? new ChipGolemEntity(CasinoEntities.CHIP_GOLEM, world) : roll < 16 && late > 25 ? new DiceBombEntity(CasinoEntities.DICE_BOMB, world) : roll < 45 ? new CubeletEntity(CasinoEntities.CUBELET, world) : roll < 72 ? new PuppetEntity(CasinoEntities.PUPPET, world) : new CardSoldierEntity(CasinoEntities.CARD_SOLDIER, world);
		Vec3d spot = spot(world, foe);
		foe.refreshPositionAndAngles(spot.x, spot.y, spot.z, world.random.nextFloat() * 360, 0);
		foe.addCommandTag(TAG);
		foe.initialize(world, world.getLocalDifficulty(foe.getBlockPos()), SpawnReason.EVENT, null, null);
		foe.setPersistent();
		foe.setTarget(player);
		foes.add(foe);
		world.spawnEntity(foe);
		CasinoPackets.fx(world, Fx.CARDS, spot.add(0, 0.8, 0), 8, 4);
	}

	/** 링 안의 설 수 있는 자리. */
	private Vec3d spot(ServerWorld world, Entity foe) {
		Vec3d mid = Vec3d.ofBottomCenter(pos);
		for (int i = 0; i < 30; i++) {
			double a = world.random.nextDouble() * Math.PI * 2, r = 3.5 + world.random.nextDouble() * (RADIUS - 4.5);
			double y = ground(world, mid.x + Math.cos(a) * r, mid.z + Math.sin(a) * r, pos.getY());
			Vec3d at = new Vec3d(mid.x + Math.cos(a) * r, y, mid.z + Math.sin(a) * r);
			if (!Double.isNaN(y) && world.isSpaceEmpty(foe, foe.getDimensions(foe.getPose()).getBoxAt(at).contract(0.02))) {
				return at;
			}
		}
		return mid.add(1.5, 0, 0);
	}

	/** 위아래 네 칸 안의 바닥 높이. 없으면 NaN. */
	public static double ground(World world, double x, double z, int near) {
		for (int y = near + 3; y >= near - 4; y--) {
			BlockPos under = BlockPos.ofFloored(x, y - 1, z);
			var shape = world.getBlockState(under).getCollisionShape(world, under);
			if (!shape.isEmpty() && world.getBlockState(under.up()).getCollisionShape(world, under.up()).isEmpty()) {
				return y - 1 + shape.getMax(net.minecraft.util.math.Direction.Axis.Y);
			}
		}
		return Double.NaN;
	}

	// ---- 화면 ------------------------------------------------------------------

	private void send() {
		dirty = false;
		CasinoPackets.ring(this);
	}

	/** 화면용: 마지막으로 겨루던 링과 그때. */
	private static BlockPos loud;
	private static long loudAt;

	public static boolean loud(PlayerEntity player) {
		return loud != null && Math.abs(player.getWorld().getTime() - loudAt) < 6 && player.squaredDistanceTo(Vec3d.ofCenter(loud)) < 26 * 26;
	}

	public static void clientTick(World world, BlockPos pos, BlockState state, RingEntity ring) {
		if (ring.state == ON) {
			loud = pos;
			loudAt = world.getTime();
		}
		ring.clock++;
		ring.lastOpen = ring.open;
		boolean up = ring.state == COUNT || ring.state == ON || ring.state == OVER && ring.clock < OVER_TICKS - 30;
		ring.open = Math.max(0f, Math.min(1f, ring.open + (up ? 1 / 28f : -1 / 24f)));
		if (ring.open <= 0) {
			ring.posts = null;
		} else if (ring.posts == null) {
			ring.posts = new float[8];
			for (int i = 0; i < 8; i++) {
				double a = Math.PI / 4 * i + Math.PI / 8, y = ground(world, pos.getX() + 0.5 + Math.cos(a) * RADIUS, pos.getZ() + 0.5 + Math.sin(a) * RADIUS, pos.getY());
				ring.posts[i] = Double.isNaN(y) ? 0 : (float) (y - pos.getY());
			}
		}
	}

	@Override
	protected void writeNbt(NbtCompound nbt) {
		super.writeNbt(nbt);
		nbt.putInt("Best", best);
		nbt.putInt("BestStars", bestStars);
	}

	@Override
	public void readNbt(NbtCompound nbt) {
		super.readNbt(nbt);
		best = nbt.getInt("Best");
		bestStars = nbt.getInt("BestStars");
	}

	@Override
	public Packet<ClientPlayPacketListener> toUpdatePacket() {
		return BlockEntityUpdateS2CPacket.create(this);
	}

	@Override
	public NbtCompound toInitialChunkDataNbt() {
		return createNbt();
	}
}
