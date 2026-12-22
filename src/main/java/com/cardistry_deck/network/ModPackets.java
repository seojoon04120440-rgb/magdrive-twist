package com.cardistry_deck.network;

import com.cardistry_deck.CardistryDeckMod;
import com.cardistry_deck.combat.FlourishHandler;
import com.cardistry_deck.item.DeckData;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** 패킷 이름과 서버 쪽 송수신. 클라이언트 수신은 CardistryDeckClient 가 맡는다. */
public final class ModPackets {
	// C2S
	public static final Identifier FLOURISH = CardistryDeckMod.id("flourish");
	public static final Identifier SPRING = CardistryDeckMod.id("spring");
	public static final Identifier SYBIL = CardistryDeckMod.id("sybil");
	public static final Identifier SETTINGS = CardistryDeckMod.id("settings");
	// S2C
	public static final Identifier SYNC = CardistryDeckMod.id("sync");
	public static final Identifier FX = CardistryDeckMod.id("fx");

	private ModPackets() {
	}

	/** fx 의 종류. 순서가 곧 번호라서 중간에 끼워 넣지 않는다. */
	public enum Fx {
		/** 콤보 시작. a = 단계, b = 간격 틱 */
		SWING,
		/** 타격. a = 단계, b = 크로스의 몇 번째 타격인가. points = 맞은 자리 */
		HIT,
		/** 블루 백의 흡인. points = 끌려오는 대상 */
		PULL,
		/** 레드 백의 치명타 불꽃. points = 맞은 자리 */
		CRIT,
		/** 컷 캔슬 장막. a = 쏟은 양 0~1 */
		CUT,
		/** 아나콘다. points[0] = 끝나는 자리, a = 쏟은 양, b = 걸리는 틱 */
		SNAKE,
		/** 아나콘다 폭발. a = 반경 */
		SNAKE_BURST,
		/** 시빌 컷 시작. pos = 고리의 중심, a = 반경 */
		SYBIL_START,
		/** 시빌 폭발. a = 몇 번째 묶음 0~4. points = 맞은 자리 */
		SYBIL_BURST,
		SYBIL_CANCEL, READY;

		private static final Fx[] VALUES = values();

		public static Fx byId(int id) {
			return VALUES[Math.floorMod(id, VALUES.length)];
		}
	}

	public static void registerServer() {
		ServerPlayNetworking.registerGlobalReceiver(FLOURISH, (server, player, handler, buf, sender) -> server.execute(() -> FlourishHandler.attack(player)));
		ServerPlayNetworking.registerGlobalReceiver(SPRING, (server, player, handler, buf, sender) -> {
			boolean hold = buf.readBoolean();
			server.execute(() -> FlourishHandler.spring(player, hold));
		});
		ServerPlayNetworking.registerGlobalReceiver(SYBIL, (server, player, handler, buf, sender) -> server.execute(() -> FlourishHandler.startSybil(player)));
		ServerPlayNetworking.registerGlobalReceiver(SETTINGS, (server, player, handler, buf, sender) -> {
			DeckData wanted = new DeckData().readSettings(buf);
			server.execute(() -> FlourishHandler.customize(player, wanted));
		});
	}

	/** onlyTo 가 null 이면 본인과 주변 모두에게. */
	public static void sendSync(ServerPlayerEntity owner, ServerPlayerEntity onlyTo, DeckData data) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeVarInt(owner.getId());
		data.writeAll(buf);
		if (onlyTo != null) {
			ServerPlayNetworking.send(onlyTo, SYNC, buf);
		} else {
			broadcast(owner, SYNC, buf, true);
		}
	}

	public static void sendFx(ServerPlayerEntity owner, Fx fx, Vec3d pos, float a, float b, List<Vec3d> points, boolean toSelf) {
		PacketByteBuf buf = PacketByteBufs.create();
		buf.writeByte(fx.ordinal());
		buf.writeVarInt(owner.getId());
		buf.writeDouble(pos.x);
		buf.writeDouble(pos.y);
		buf.writeDouble(pos.z);
		buf.writeFloat(owner.getYaw());
		buf.writeFloat(owner.getPitch());
		buf.writeFloat(a);
		buf.writeFloat(b);
		int count = Math.min(points.size(), 32);
		buf.writeByte(count);
		for (int i = 0; i < count; i++) {
			Vec3d p = points.get(i).subtract(pos);
			buf.writeFloat((float) p.x);
			buf.writeFloat((float) p.y);
			buf.writeFloat((float) p.z);
		}
		broadcast(owner, FX, buf, toSelf);
	}

	private static void broadcast(ServerPlayerEntity owner, Identifier id, PacketByteBuf buf, boolean toSelf) {
		for (ServerPlayerEntity other : PlayerLookup.tracking(owner)) {
			if (other != owner) {
				ServerPlayNetworking.send(other, id, PacketByteBufs.copy(buf));
			}
		}
		if (toSelf && owner.networkHandler != null) {
			ServerPlayNetworking.send(owner, id, buf);
		}
	}
}
