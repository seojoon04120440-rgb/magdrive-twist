package com.trick_casino.network;

import com.trick_casino.CasinoMod;
import com.trick_casino.boss.Mark;
import com.trick_casino.boss.Stake;
import com.trick_casino.finish.FinishPlan;
import com.trick_casino.finish.Finisher;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearScreenHandler;
import com.trick_casino.item.InvitationItem;
import com.trick_casino.kit.Kit;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class CasinoPackets {
	/** C2S 장비 화면 열기, 피니시, 초대장에 판돈 걸기. */
	public static final Identifier OPEN_GEAR = CasinoMod.id("open_gear"), FINISH = CasinoMod.id("finish"), STAKES = CasinoMod.id("stakes"), KIT = CasinoMod.id("kit");
	/** S2C 누가 누구에게 어떤 피니시를 시작했다. */
	public static final Identifier FINISHING = CasinoMod.id("finishing");
	/** S2C 누가 자랑을 시작하거나 멈췄다, 내 숙련 점수. */
	public static final Identifier SHOWING = CasinoMod.id("showing"), MASTERY = CasinoMod.id("mastery"), RING = CasinoMod.id("ring");
	/** S2C 누가 무엇을 꼈는지, 바닥 예고, 한 번짜리 효과. */
	public static final Identifier GEAR = CasinoMod.id("gear"), MARK = CasinoMod.id("mark"), FX = CasinoMod.id("fx");

	private CasinoPackets() {
	}

	/** 순서가 곧 번호. */
	public enum Fx {
		/** 치명타. */
		CRIT,
		/** 전설 장갑의 카드 부채. a = 방향 */
		FAN,
		/** 카드로 흩어짐. a = 장 수 */
		CARDS,
		/** 칩이 와르르. a = 개수 */
		CHIPS,
		/** 주사위 폭발. a = 눈 */
		DICE,
		/** 판이 바뀜. a = 단계 */
		PHASE,
		/** 자세가 무너짐. */
		BREAK,
		/** 테이블이 초대장을 받음. */
		INVITE,
		/** 옵션 다시 굴리기. a = 등급 */
		REROLL,
		/** 돌진이 지나간 길. a, b = 방향과 길이 */
		DASH,
		/** 타로가 세게 터졌다. a = 카드, b = 배율 */
		TAROT,
		/** 맨얼굴이 드러난다. a = 0 금이 감, 1 깨짐 */
		UNMASK,
		/** 유령이 나타나거나 사라짐. */
		GHOST,
		/** 연막이 터진다. */
		SMOKE,
		/** 표식으로 옮겨 간다. a = 0 떠남, 1 도착 */
		BLINK,
		/** 조커가 대신 죽는다. a = 플레이어 번호 */
		JOKER,
		/** 발밑에 카드가 깔린다. a = 방향, b = 몇 번째 */
		STEP,
		/** 카드 집, 세계 일주. a = 플레이어 번호, b = 시간 */
		HOUSE, WORLD,
		/** 그림자 베기. a = 순서, b = 1 이면 다시 벌어짐 */
		SLASH,
		/** 숙련도가 올랐다. a = 무기, b = 단계 */
		LEVEL,
		/** 쇼타임. a = 플레이어 번호, b = 시간 */
		SHOWTIME,
		/** 깜짝 상자. a = 방향, b = 열리기까지 */
		SURPRISE,
		/** 큐브 스티커가 흩어진다. a = 개수 */
		STICKERS;

		private static final Fx[] ALL = values();

		public static Fx byId(int id) {
			return ALL[Math.floorMod(id, ALL.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(OPEN_GEAR, (server, player, handler, buf, sender) -> server.execute(() -> openGear(player)));
		ServerPlayNetworking.registerGlobalReceiver(FINISH, (server, player, handler, buf, sender) -> server.execute(() -> Finisher.start(player)));
		ServerPlayNetworking.registerGlobalReceiver(KIT, (server, player, handler, buf, sender) -> {
			int action = buf.readByte();
			server.execute(() -> Kit.act(player, Kit.Action.values()[Math.floorMod(action, Kit.Action.values().length)]));
		});
		ServerPlayNetworking.registerGlobalReceiver(STAKES, (server, player, handler, buf, sender) -> {
			int mask = buf.readByte();
			server.execute(() -> {
				if (player.getMainHandStack().getItem() instanceof InvitationItem) {
					Stake.write(player.getMainHandStack(), mask);
				}
			});
		});
	}

	public static void openGear(ServerPlayerEntity player) {
		if (player.isAlive() && !player.isSpectator()) {
			player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, inventory, owner) -> new GearScreenHandler(syncId, inventory, GearInventory.of(owner)), Text.translatable("screen.trick_casino.gear")));
		}
	}

	private static PacketByteBuf gear(ServerPlayerEntity of) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(of.getId());
		GearInventory gear = GearInventory.of(of);
		buf.writeItemStack(gear.getStack(0));
		buf.writeItemStack(gear.getStack(1));
		buf.writeItemStack(gear.getStack(2));
		return buf;
	}

	public static void sendGear(ServerPlayerEntity of, ServerPlayerEntity to) {
		if (to.networkHandler != null) {
			ServerPlayNetworking.send(to, GEAR, gear(of));
		}
	}

	public static void syncGear(ServerPlayerEntity player) {
		if (player.networkHandler == null) {
			return;
		}
		sendGear(player, player);
		for (ServerPlayerEntity other : PlayerLookup.tracking(player)) {
			if (other != player) {
				sendGear(player, other);
			}
		}
	}

	public static void finish(ServerPlayerEntity player, LivingEntity target, FinishPlan plan) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(player.getId());
		buf.writeVarInt(target.getId());
		buf.writeByte(plan.ordinal());
		for (ServerPlayerEntity other : PlayerLookup.around(player.getServerWorld(), player.getPos(), 64)) {
			if (other.networkHandler != null) {
				ServerPlayNetworking.send(other, FINISHING, PacketByteBufs.copy(buf));
			}
		}
	}

	/** plan 이 음수면 도중에 그만둔 것이다. */
	public static void show(ServerPlayerEntity player, int plan) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(player.getId());
		buf.writeByte(plan);
		for (ServerPlayerEntity other : PlayerLookup.around(player.getServerWorld(), player.getPos(), 64)) {
			if (other.networkHandler != null) {
				ServerPlayNetworking.send(other, SHOWING, PacketByteBufs.copy(buf));
			}
		}
	}

	public static void mastery(ServerPlayerEntity player) {
		if (player.networkHandler != null) {
			PacketByteBuf buf = PacketByteBufs.create();
			for (int points : GearInventory.of(player).mastery) {
				buf.writeVarInt(points);
			}
			ServerPlayNetworking.send(player, MASTERY, buf);
		}
	}

	/** 배틀 링의 전광판. */
	public static void ring(com.trick_casino.ring.RingEntity ring) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeBlockPos(ring.getPos());
		buf.writeByte(ring.state);
		buf.writeBoolean(ring.duel);
		buf.writeVarInt(ring.clock);
		buf.writeByte(ring.stars);
		buf.writeVarInt(ring.best);
		buf.writeByte(ring.bestStars);
		for (int i = 0; i < 2; i++) {
			buf.writeVarInt(ring.score[i]);
			buf.writeVarInt(ring.streak[i]);
		}
		for (ServerPlayerEntity player : PlayerLookup.tracking(ring)) {
			if (player.networkHandler != null) {
				ServerPlayNetworking.send(player, RING, PacketByteBufs.copy(buf));
			}
		}
	}

	public static void mark(ServerWorld world, Mark mark, int id) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(id);
		mark.write(buf);
		for (ServerPlayerEntity player : PlayerLookup.around(world, mark.at(), 64)) {
			if (player.networkHandler != null) {
				ServerPlayNetworking.send(player, MARK, PacketByteBufs.copy(buf));
			}
		}
	}

	public static void fx(ServerWorld world, Fx fx, Vec3d at, float a, float b) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeDouble(at.x);
		buf.writeDouble(at.y);
		buf.writeDouble(at.z);
		buf.writeFloat(a);
		buf.writeFloat(b);
		for (ServerPlayerEntity player : PlayerLookup.around(world, at, 64)) {
			if (player.networkHandler != null) {
				ServerPlayNetworking.send(player, FX, PacketByteBufs.copy(buf));
			}
		}
	}
}
