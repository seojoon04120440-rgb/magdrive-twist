package com.trick_yoyo.network;

import com.trick_yoyo.TrickYoyoMod;
import com.trick_yoyo.combat.YoyoCombat;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 루핑은 아이템 사용으로 처리되므로 패킷이 필요 없다. */
public final class ModPackets {
	// C2S
	public static final Identifier THROW = TrickYoyoMod.id("throw"), SLEEP = TrickYoyoMod.id("sleep"), STAR = TrickYoyoMod.id("star"), TUNE = TrickYoyoMod.id("tune");
	// S2C
	public static final Identifier FX = TrickYoyoMod.id("fx");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 동작 시작. a = 동작 번호(YoyoCombat 의 move), b = 빠르기(별일 때는 별의 방향), pos = 별의 중심 */
		START,
		/** 타격. pos = 요요, points = 맞은 자리, a = 동작 번호 */
		HIT,
		/** 브레이크어웨이가 땅을 찍음. a = 반경 */
		SLAM,
		/** 바닥 카드를 삼킴. points = 카드 자리 */
		ABSORB,
		/** 바인드. pos = 요요, a = 폭발 반경(0 이면 없음), b = 삼킨 카드 수 */
		BIND,
		/** 칩을 중계점으로 삼아 튄다. pos = 칩, points = 차례로 들를 자리 */
		RELAY,
		/** 회전 카드 커튼이 섰다. a = 지속 틱 */
		CURTAIN,
		/** 별의 한 변이 이어짐. a = 몇 번째 변, points = 맞은 자리 */
		STAR_LINE,
		/** 별이 조여 터짐. a = 반경 */
		STAR_BIND,
		/** 요요가 손으로 돌아왔다 */
		CATCH;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(THROW, (server, player, handler, buf, sender) -> server.execute(() -> YoyoCombat.attack(player)));
		ServerPlayNetworking.registerGlobalReceiver(SLEEP, (server, player, handler, buf, sender) -> {
			boolean hold = buf.readBoolean();
			server.execute(() -> YoyoCombat.sleep(player, hold));
		});
		ServerPlayNetworking.registerGlobalReceiver(STAR, (server, player, handler, buf, sender) -> server.execute(() -> YoyoCombat.star(player)));
		ServerPlayNetworking.registerGlobalReceiver(TUNE, (server, player, handler, buf, sender) -> {
			int bearing = buf.readByte(), finish = buf.readByte();
			server.execute(() -> YoyoCombat.tune(player, bearing, finish));
		});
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
