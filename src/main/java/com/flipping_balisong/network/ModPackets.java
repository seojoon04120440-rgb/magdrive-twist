package com.flipping_balisong.network;

import com.flipping_balisong.BalisongMod;
import com.flipping_balisong.combat.BalisongCombatHandler;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 패링과 스냅 윕은 아이템 사용으로 처리되므로 패킷이 필요 없다. */
public final class ModPackets {
	// C2S
	public static final Identifier SLASH = BalisongMod.id("slash"), STORM = BalisongMod.id("storm"), FINISH = BalisongMod.id("finish");
	// S2C
	public static final Identifier FX = BalisongMod.id("fx");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 동작 시작. a = 동작 번호(BalisongCombatHandler 의 move) */
		START,
		/** 벤 순간의 궤적. a = 콤보 단계, b = 늘어난 사거리 */
		ARC,
		/** 맞음. points = 맞은 자리, a = 콤보 단계 */
		HIT,
		/** 패링 성공. pos = 부딪힌 자리 */
		CLASH,
		/** 참격 파동 발사. points[0] = 끝나는 자리, a = 가는 틱 */
		WAVE,
		/** 바닥 카드가 칼날에 감김. points = 카드 자리, a = 지속 틱 */
		WRAP,
		/** 끌려온 적에게 꽂은 추가 타격. pos = 맞은 자리 */
		SNAP,
		/** 블레이드 스톰의 마지막 꽂기. a = 반경 */
		STORM_END;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(SLASH, (server, player, handler, buf, sender) -> server.execute(() -> BalisongCombatHandler.slash(player)));
		ServerPlayNetworking.registerGlobalReceiver(STORM, (server, player, handler, buf, sender) -> server.execute(() -> BalisongCombatHandler.storm(player)));
		ServerPlayNetworking.registerGlobalReceiver(FINISH, (server, player, handler, buf, sender) -> server.execute(() -> BalisongCombatHandler.nextFinish(player)));
	}

	public static void sendFx(ServerPlayerEntity owner, Fx fx, int finish, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeVarInt(owner.getId());
		buf.writeByte(finish);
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
