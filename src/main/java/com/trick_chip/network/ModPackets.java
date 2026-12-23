package com.trick_chip.network;

import com.trick_chip.TrickChipMod;
import com.trick_chip.combat.ChipCombat;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 토스와 회수는 아이템 사용으로 처리되므로 패킷이 필요 없다. */
public final class ModPackets {
	// C2S
	public static final Identifier SNAP = TrickChipMod.id("snap"), ALL_IN = TrickChipMod.id("all_in");
	// S2C
	public static final Identifier FX = TrickChipMod.id("fx");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 콤보 시작. a = 단계, b = 간격 틱 */
		SNAP,
		/** 스냅 타격. pos = 손, points = 맞은 자리. a = 단계 */
		HIT,
		/** 토스 동작 (둘레 사람에게) */
		TOSS,
		/** 회수 동작 (둘레 사람에게) */
		RECALL,
		/** 칩을 맞혔다. pos = 칩, a = 갈래 수, b = 스윗스팟 1 */
		STRIKE,
		/** 도탄 한 번. pos → points[0], a = 걸리는 틱, b = 갈래 수 */
		HOP,
		/** 도탄이 적에게 맞았다. a = 갈래 수, points = 맞은 자리 */
		HOP_HIT,
		/** 벽 튕김 충격파. a = 반경 */
		SHOCK,
		/** 함정 도미노 폭발. a = 반경 */
		DOMINO,
		/** 돌아온 칩을 받았다 */
		CATCH,
		/** 올인 시작 */
		ALL_IN;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(SNAP, (server, player, handler, buf, sender) -> server.execute(() -> ChipCombat.snap(player)));
		ServerPlayNetworking.registerGlobalReceiver(ALL_IN, (server, player, handler, buf, sender) -> server.execute(() -> ChipCombat.allIn(player)));
	}

	/** @param skin 효과의 색. 칩 스킨 번호 */
	public static void sendFx(ServerPlayerEntity owner, Fx fx, int skin, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeVarInt(owner.getId());
		buf.writeByte(skin);
		buf.writeDouble(pos.x);
		buf.writeDouble(pos.y);
		buf.writeDouble(pos.z);
		buf.writeFloat(a);
		buf.writeFloat(b);
		int count = Math.min(points.size(), 24);
		buf.writeByte(count);
		for (int i = 0; i < count; i++) {
			Vec3d p = points.get(i).subtract(pos);
			buf.writeFloat((float) p.x);
			buf.writeFloat((float) p.y);
			buf.writeFloat((float) p.z);
		}
		for (ServerPlayerEntity other : PlayerLookup.tracking(owner)) {
			if (other != owner) {
				ServerPlayNetworking.send(other, FX, PacketByteBufs.copy(buf));
			}
		}
		if (toSelf && owner.networkHandler != null) {
			ServerPlayNetworking.send(owner, FX, buf);
		}
	}
}
