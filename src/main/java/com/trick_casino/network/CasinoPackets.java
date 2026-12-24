package com.trick_casino.network;

import com.trick_casino.CasinoMod;
import com.trick_casino.boss.Mark;
import com.trick_casino.gear.GearInventory;
import com.trick_casino.gear.GearScreenHandler;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class CasinoPackets {
	/** C2S 장비 화면 열기. */
	public static final Identifier OPEN_GEAR = CasinoMod.id("open_gear");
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
		DASH;

		private static final Fx[] ALL = values();

		public static Fx byId(int id) {
			return ALL[Math.floorMod(id, ALL.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(OPEN_GEAR, (server, player, handler, buf, sender) -> server.execute(() -> openGear(player)));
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
