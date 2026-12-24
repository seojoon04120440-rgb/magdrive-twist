package com.trick_pen.network;

import com.trick_pen.TrickPenMod;
import com.trick_pen.combat.PenSpinCombatHandler;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 캐치 & 윕과 블링크 스핀은 아이템 사용으로 처리되므로 패킷이 필요 없다. */
public final class ModPackets {
	// C2S
	public static final Identifier FLURRY = TrickPenMod.id("flurry"), STORM = TrickPenMod.id("storm"), MOD = TrickPenMod.id("mod");
	// S2C
	public static final Identifier FX = TrickPenMod.id("fx");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 동작 시작. a = 동작 번호(PenSpinCombatHandler 의 move) */
		START,
		/** 그은 순간의 궤적. a = 콤보 단계, b = 회전수 비율 */
		ARC,
		/** 맞음. points = 맞은 자리, a = 콤보 단계, b = 회전수 비율 */
		HIT,
		/** 띄운 펜을 낚아챔. a = 회전수 비율 */
		CATCH,
		/** 잉크 웨이브 발사. points[0] = 끝나는 자리, a = 가는 틱, b = 회전수 비율 */
		WAVE,
		/** 블링크 스핀. points = 지나온 자리, a = 보는 방향(도) */
		DASH,
		/** 칩이 펜에 닿아 빨라짐. pos = 칩 자리 */
		CHIP,
		/** 트윈 스핀 시작. a = 이어지는 틱 */
		TWIN,
		/** 잉크 스톰의 마지막 긋기. a = 반경 */
		STORM_END;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(FLURRY, (server, player, handler, buf, sender) -> server.execute(() -> PenSpinCombatHandler.flurry(player)));
		ServerPlayNetworking.registerGlobalReceiver(STORM, (server, player, handler, buf, sender) -> server.execute(() -> PenSpinCombatHandler.storm(player)));
		ServerPlayNetworking.registerGlobalReceiver(MOD, (server, player, handler, buf, sender) -> server.execute(() -> PenSpinCombatHandler.nextMod(player)));
	}

	public static void sendFx(ServerPlayerEntity owner, Fx fx, int mod, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeVarInt(owner.getId());
		buf.writeByte(mod);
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
