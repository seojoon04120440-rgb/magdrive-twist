package com.cardistry_deck.client.render;

import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** DeckRig 를 카드 메시로 바꿔 그린다. */
public final class DeckDrawer {
	private static final CardMesh MESH = new CardMesh();
	/** 덱마다 광택의 색과 세기: 코팅지, 코팅지, 무광 흑박, 금박, 금세공, 홀로그램. */
	private static final int[] SHEEN = {0xFFF4E4, 0xE8F1FF, 0xC8D4F0, 0xFFD27A, 0xFFCF70, 0xF2F6FF};
	private static final float[] SHEEN_POWER = {0.16f, 0.16f, 0.26f, 0.62f, 0.50f, 0.30f};
	private static final int GILDED = 4, HOLO = 5;
	private static final int STREAM = 26, RIBBON = 46;

	private DeckDrawer() {
	}

	public static void draw(Painter painter, Matrix4f base, DeckRig r) {
		MESH.reset();
		build(r);
		flush(painter, base, MESH, r.skin, r.far, r.glow);
	}

	/** 메시에 담긴 카드들을 광택까지 그린다. 월드 효과와 투사체도 이것을 쓴다. */
	public static void flush(Painter painter, Matrix4f base, CardMesh mesh, int skin, boolean far, float glow) {
		if (skin == GILDED) {
			glow = Math.max(glow, 0.35f); // 금세공 옆면은 어두운 곳에서도 은은하게 빛난다
		}
		painter.draw(mesh.faces, base, far ? Painter.Texture.CARD_FACE_FAR : Painter.Texture.CARD_FACE, 0xFFFFFF, glow);
		painter.draw(mesh.backs, base, far ? Painter.Texture.CARD_BACK_FAR : Painter.Texture.CARD_BACK, 0xFFFFFF, glow);
		painter.draw(mesh.backs, base, Painter.Texture.GLOSS, SHEEN[skin], SHEEN_POWER[skin] * (skin == GILDED ? 1f + glow : 1f));
		if (skin == HOLO) {
			painter.draw(mesh.backs, base, Painter.Texture.HOLO, 0xFFFFFF, 0.42f + 0.35f * glow);
			painter.draw(mesh.faces, base, Painter.Texture.HOLO, 0xFFFFFF, 0.10f + 0.20f * glow);
		}
		if (!far) {
			painter.draw(mesh.faces, base, Painter.Texture.GLOSS, 0xFFF6EA, 0.10f);
		}
	}

	private static void build(DeckRig r) {
		int moving = r.spring > 0.01f ? STREAM : 0;
		int ribbon = r.ribbon > 0.01f ? RIBBON : 0;
		int stock = Math.max(0, 52 - moving - ribbon);
		if (r.sybil > 0.01f) {
			sybil(r);
			return;
		}
		int right = Math.round(stock * Math.max(0f, Math.min(1f, r.split))), left = stock - right;
		hold(r, r.left, left, r.fanLeft, r.bendLeft, r.bottom, 1f);
		hold(r, r.right, right, r.fanRight, r.bendRight, r.bottom + 17, -1f);
		if (moving > 0) {
			stream(r, moving);
		}
		if (ribbon > 0) {
			ribbon(r, ribbon);
		}
	}

	/** 한 손에 든 묶음: 덩어리이거나 부채. */
	private static void hold(DeckRig r, Matrix4f at, int count, float fan, float bend, int bottom, float side) {
		if (count <= 0) {
			return;
		}
		if (count <= 3) {
			for (int i = 0; i < count; i++) {
				MESH.card(new Matrix4f(at).translate(0.05f * i, 0.04f * i, i * CardMesh.THICK * 2), bottom + i, r.skin, bend, r.fine, 1f);
			}
			return;
		}
		if (Math.abs(fan) < 1.5f) {
			MESH.packet(at, count, bottom, r.skin, bend, 0.10f * side, r.fine);
			return;
		}
		int cards = Math.min(count, r.fanCards);
		float lift = count * CardMesh.THICK / cards;
		for (int i = 0; i < cards; i++) {
			float t = i / (float) (cards - 1) - 0.5f;
			// 손으로 친 부채는 완전히 고르지 않다
			float jitter = ((i * 37 + 11) % 17 - 8) * 0.0016f;
			Matrix4f m = new Matrix4f(at).translate(0, -1.42f, 0).rotateZ((float) Math.toRadians(-fan * (t + jitter))).translate(0, 1.42f, t * cards * lift).rotateY((float) Math.toRadians(1.6f));
			// 뒤에 깔린 카드일수록 살짝 어둡게 해서 겹이 읽힌다
			MESH.card(m, bottom + i * 7, r.skin, bend * 0.5f, r.fine && cards < 45, i % 2 == 0 ? 1f : 0.93f);
		}
	}

	/** 스프링: 오른손에서 튕겨 나온 카드가 부풀어 오른 활 모양으로 왼손에 쌓인다. */
	private static void stream(DeckRig r, int count) {
		Vector3f a = r.right.transformPosition(new Vector3f(0, 0, -0.2f)), d = r.left.transformPosition(new Vector3f(0, 0, 0.25f));
		float gap = a.distance(d);
		Vector3f out = new Vector3f(r.bulge).normalize();
		Vector3f away = r.right.transformDirection(new Vector3f(0, 0, -1)).normalize(), land = r.left.transformDirection(new Vector3f(0, 0, 1)).normalize();
		Vector3f b = new Vector3f(a).fma(gap * 0.50f, away).fma(gap * 0.30f, out), c = new Vector3f(d).fma(gap * 0.42f, land).fma(gap * 0.22f, out);
		Quaternionf qa = r.right.getUnnormalizedRotation(new Quaternionf()), qd = r.left.getUnnormalizedRotation(new Quaternionf());
		float phase = r.flow - (float) Math.floor(r.flow);
		int first = (int) Math.floor(r.flow);
		for (int i = 0; i < count; i++) {
			float t = (i + phase) / count;
			float s = 1 - t;
			Vector3f p = new Vector3f().fma(s * s * s, a).fma(3 * s * s * t, b).fma(3 * s * t * t, c).fma(t * t * t, d);
			int id = Math.floorMod(first - i, 52);
			// 카드마다 다른 작은 흔들림
			float w1 = ((id * 29) % 13 - 6) / 6f, w2 = ((id * 17) % 11 - 5) / 5f, air = (float) Math.sin(Math.PI * t);
			float turn = t * t * (3 - 2 * t);
			Matrix4f m = new Matrix4f().translate(p).rotate(new Quaternionf(qa).slerp(qd, turn)).rotateX(0.10f * w1 * air).rotateZ(0.12f * w2 * air).translate(0.10f * w2 * air, 0.08f * w1 * air, 0);
			float bend = r.bendRight * (1 - t) * (1 - t) - 0.16f * air;
			MESH.card(m, id, r.skin, bend, r.fine, 1f);
		}
	}

	/** 두 손 사이를 뱀처럼 잇는 카드 띠. */
	private static void ribbon(DeckRig r, int count) {
		Vector3f a = r.left.transformPosition(new Vector3f(0.3f, 0.6f, 0)), d = r.right.transformPosition(new Vector3f(-0.3f, 0.6f, 0));
		Vector3f line = new Vector3f(d).sub(a), out = new Vector3f(r.bulge).normalize();
		float gap = line.length();
		Vector3f prev = null;
		for (int i = 0; i <= count; i++) {
			float t = i / (float) count;
			Vector3f p = snake(a, line, out, gap, t, r.ribbon, r.flow);
			if (prev != null) {
				Vector3f x = new Vector3f(p).sub(prev).normalize(), up = new Vector3f(0, 1, 0.15f);
				Vector3f z = new Vector3f(x).cross(up).normalize();
				Vector3f y = new Vector3f(z).cross(x);
				Matrix4f m = new Matrix4f().set(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, p.x, p.y, p.z, 1).rotateY(-0.50f);
				MESH.card(m, i * 5 + (int) r.flow, r.skin, 0f, r.fine, 1f);
			}
			prev = p;
		}
	}

	private static Vector3f snake(Vector3f a, Vector3f line, Vector3f out, float gap, float t, float open, float flow) {
		float arch = (float) Math.sin(Math.PI * t), wave = (float) Math.sin(t * Math.PI * 3 + flow * 0.25f) * arch;
		return new Vector3f(a).fma(t, line).fma(gap * 0.30f * arch * open, out).add(0, wave * gap * 0.16f * open, 0);
	}

	/** 시빌 컷: 두 손 사이에서 다섯 묶음이 바람개비처럼 벌어져 돈다. */
	private static void sybil(DeckRig r) {
		float o = r.sybil;
		Vector3f a = r.left.transformPosition(new Vector3f()), b = r.right.transformPosition(new Vector3f()), middle = new Vector3f(a).lerp(b, 0.5f);
		Quaternionf q = r.left.getUnnormalizedRotation(new Quaternionf()).slerp(r.right.getUnnormalizedRotation(new Quaternionf()), 0.5f);
		for (int k = 0; k < 5; k++) {
			float side = k - 2;
			Matrix4f to = new Matrix4f().translate(middle).rotate(q).rotateZ((float) Math.toRadians((-side * 72f - r.flow * 9f) * o)).translate(0, 2.25f * o, side * 0.16f * (1 - o)).rotateX(-0.30f * o).rotateY(0.35f * o);
			MESH.packet(to, 10, r.bottom + k * 11, r.skin, 0f, 0.05f * side, r.fine);
		}
	}
}
