package com.trick_casino.client.render;

import com.magdrive_twist.client.render.Mesh;
import com.magdrive_twist.client.render.Painter;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 카지노 모델을 빚는 도구. 단위는 블록, y 가 위, z- 가 앞이다. 뼈 하나 = Sculpt 하나이고, 겉면 재질마다 비치는 정도가 다르다.
 * 무늬는 128 픽셀 칸 8x8 로 나뉜 casino.png 한 장에서 가져온다.
 */
public final class Sculpt {
	/** 재질 칸 번호 (줄 × 8 + 칸). */
	public static final int PATENT = 0, VEST = 1, CLOTH = 2, SHIRT = 3, GLOVE = 4, GOLD = 5, STEEL = 6, VELVET = 7, FELT = 8, WOOD = 9, PORCELAIN = 10, HAIR = 11, VISOR = 12, EYE = 13, IVORY = 14, LEATHER = 15;
	/** 장갑 가죽 넷 (등급 순), 주사위 눈 여섯. */
	public static final int DICE = 18, GEAR = 26;
	/** 건축과 가구 재질 (그림판 아래쪽 절반). */
	public static final int BRASS = 64, DARK = 65, MARBLE = 66, TUFT = 67, BULB = 68, GREEN = 69, AMBER = 70, CLEAR = 71, LEAF = 72, OPAL = 73, NEON_RED = 74, NEON_BLUE = 75, PAYTABLE = 76, SCALE = 77, CHROME = 78, DAMASK = 79, LACQUER = 80, KEYS = 81, CLAY = 82, STONE = 83, FAN = 84, SOIL = 85, NEON_GOLD = 86, SPOT = 87, REEL = 88, LAMPS = 200, TOPPER = 96, STAINED = 100;
	/** 그림판의 줄 수. 가로는 8칸이다. */
	public static final float ROWS = 16f;
	private static final int NONE = 0, SATIN = 1, SHINE = 2, GILT = 3;

	public final Mesh base = new Mesh(), glow = new Mesh(), satin = new Mesh(), shine = new Mesh(), gilt = new Mesh();
	private final Matrix4f at;
	private float shade = 1f;
	/** 빚을 때마다 함께 만드는 가벼운 모양들과, 그것이 본래 모양에서 벗어나도 되는 크기 (블록). */
	private static final float[] ERRORS = {0.0015f, 0.004f, 0.012f, 0.03f};
	private Sculpt[] light;
	private final float error;
	/** 청크에 굽는 모양은 면을 아낀다: 상자는 모서리만 깎고, 판은 점을 솎는다. */
	private boolean lean;

	public Sculpt() {
		at = new Matrix4f();
		error = 0;
		light = new Sculpt[ERRORS.length];
		for (int i = 0; i < light.length; i++) {
			light[i] = new Sculpt(at, ERRORS[i]);
		}
	}

	private Sculpt(Matrix4f at, float error) {
		this.at = at;
		this.error = error;
		this.light = new Sculpt[0];
	}

	/** 청크에 굽는 모양. 매 프레임 고를 수 없으므로 처음부터 적당히 가볍게 빚는다. */
	public Sculpt lean() {
		Sculpt out = new Sculpt(new Matrix4f(), 0.006f);
		out.lean = true;
		return out;
	}

	private Sculpt all(java.util.function.Consumer<Sculpt> make) {
		make.accept(this);
		for (Sculpt s : light) {
			s.shade = shade;
			make.accept(s);
		}
		return this;
	}

	private float stretch() {
		return (float) Math.sqrt(Math.max(at.m00() * at.m00() + at.m01() * at.m01() + at.m02() * at.m02(), Math.max(at.m10() * at.m10() + at.m11() * at.m11() + at.m12() * at.m12(), at.m20() * at.m20() + at.m21() * at.m21() + at.m22() * at.m22())));
	}

	/** 반지름 r 인 둥근 면을 오차 안에서 두를 때 필요한 변의 수. */
	private int around(int sides, float r, float turn, int step) {
		if (error == 0 || sides <= step) {
			return sides;
		}
		float k = error / Math.max(1e-5f, r * stretch());
		int need = k >= 0.6f ? 3 : (int) Math.ceil(turn / 360f * Math.PI / Math.acos(1 - k));
		need = Math.max(turn < 360 ? 2 : 3, need);
		return Math.min(sides, (need + step - 1) / step * step);
	}

	/** 빼도 티가 안 나는 단면을 뺀다. */
	private float[][] thin(float[][] rings) {
		if (error == 0 || rings.length < 3) {
			return rings;
		}
		boolean[] keep = new boolean[rings.length];
		keep[0] = keep[rings.length - 1] = true;
		thin(rings, 0, rings.length - 1, error / stretch(), keep);
		int n = 0;
		for (boolean k : keep) {
			n += k ? 1 : 0;
		}
		float[][] out = new float[n][];
		for (int i = 0, j = 0; i < rings.length; i++) {
			if (keep[i]) {
				out[j++] = rings[i];
			}
		}
		return out;
	}

	private static float value(float[] p, int k) {
		return k < p.length ? p[k] : 0;
	}

	private static void thin(float[][] p, int from, int to, float limit, boolean[] keep) {
		float worst = limit;
		int at = -1;
		for (int i = from + 1; i < to; i++) {
			// 두 끝을 잇는 선에서 가장 먼 점
			int n = Math.max(p[i].length, Math.max(p[from].length, p[to].length));
			float len = 0, dot = 0, far = 0;
			for (int k = 0; k < n; k++) {
				float line = value(p[to], k) - value(p[from], k);
				len += line * line;
				dot += line * (value(p[i], k) - value(p[from], k));
			}
			float t = len < 1e-12f ? 0 : Math.max(0, Math.min(1, dot / len));
			for (int k = 0; k < n; k++) {
				float d = value(p[i], k) - value(p[from], k) - t * (value(p[to], k) - value(p[from], k));
				far += d * d;
			}
			far = (float) Math.sqrt(far);
			if (far > worst) {
				worst = far;
				at = i;
			}
		}
		if (at >= 0) {
			keep[at] = true;
			thin(p, from, at, limit, keep);
			thin(p, at, to, limit, keep);
		}
	}

	public Sculpt reset() {
		at.identity();
		shade = 1f;
		return this;
	}

	public Sculpt move(float x, float y, float z) {
		at.translate(x, y, z);
		return this;
	}

	public Sculpt turn(float x, float y, float z) {
		at.rotateY((float) Math.toRadians(y)).rotateX((float) Math.toRadians(x)).rotateZ((float) Math.toRadians(z));
		return this;
	}

	public Sculpt size(float s) {
		at.scale(s);
		return this;
	}

	public Sculpt dark(float shade) {
		this.shade = shade;
		return this;
	}

	public Sculpt done() {
		for (Mesh mesh : new Mesh[] {base, glow, satin, shine, gilt}) {
			mesh.trim();
		}
		for (Sculpt s : light) {
			s.done();
			base.lighter(s.base, s.error);
			glow.lighter(s.glow, s.error);
			satin.lighter(s.satin, s.error);
			shine.lighter(s.shine, s.error);
			gilt.lighter(s.gilt, s.error);
		}
		light = new Sculpt[0];
		return this;
	}

	private static int finish(int cell) {
		return switch (cell) {
			case GOLD, BRASS, FAN -> GILT;
			case PATENT, STEEL, PORCELAIN, VISOR, DARK, MARBLE, GREEN, AMBER, CLEAR, CHROME, LACQUER, KEYS -> SHINE;
			case VEST, GLOVE, WOOD, HAIR, IVORY, LEATHER, VELVET, TUFT, LEAF, SCALE, STONE, PAYTABLE -> SATIN;
			default -> cell >= DICE && cell < DICE + 6 ? SHINE : cell >= GEAR && cell < GEAR + 4 ? SATIN : NONE;
		};
	}

	// ---- 그리기 ----------------------------------------------------------------

	/** @param power 빛나는 부분의 세기 0~1, tint = 전체 색 */
	public void draw(Painter painter, Matrix4f m, boolean fine, int tint, int eyes, float power) {
		Painter.Texture texture = fine ? Painter.Texture.CASINO : Painter.Texture.CASINO_FAR;
		painter.draw(base, m, texture, tint, 0f);
		painter.draw(glow, m, texture, eyes, power);
		// 은은한 광택은 가까이에서만, 금속의 반짝임은 조금 더 멀리까지 보인다
		float slack = painter.slack(base, m);
		if (slack < 0.010f) {
			painter.draw(satin, m, Painter.Texture.GLOSS, 0xE4E8F0, 0.13f);
		}
		if (slack > 0.035f) {
			return;
		}
		painter.draw(shine, m, Painter.Texture.GLOSS, 0xF4F8FF, 0.42f);
		painter.draw(gilt, m, Painter.Texture.GLOSS, 0xFFD88A, 0.66f);
		if (power > 0.3f) {
			painter.draw(glow, m, Painter.Texture.GLOSS, eyes, 0.9f * power);
		}
	}

	// ---- 빚기 -----------------------------------------------------------------

	/** 점 격자 하나를 매끈한 면으로 잇는다. dv × du 가 바깥이다. wrap = 첫 줄과 끝 줄이 같은 자리 */
	private void surface(Vector3f[][] p, int cell, float us, float vs, boolean wrap, boolean lit) {
		int n = p.length - 1, m = p[0].length - 1, finish = lit ? NONE : finish(cell);
		Vector3f[][] normal = new Vector3f[n + 1][m + 1];
		for (int i = 0; i <= n; i++) {
			for (int j = 0; j <= m; j++) {
				Vector3f du = new Vector3f(p[i < n ? i + 1 : wrap ? 1 : n][j]).sub(p[i > 0 ? i - 1 : wrap ? n - 1 : 0][j]), dv = new Vector3f(p[i][Math.min(m, j + 1)]).sub(p[i][Math.max(0, j - 1)]);
				if (du.lengthSquared() < 1e-10f) {
					// 한 점으로 모인 끝: 옆 줄에서 방향을 빌린다
					int k = j == 0 ? 1 : j - 1;
					du = new Vector3f(p[i < n ? i + 1 : wrap ? 1 : n][k]).sub(p[i > 0 ? i - 1 : wrap ? n - 1 : 0][k]);
				}
				Vector3f out = dv.cross(du);
				normal[i][j] = out.lengthSquared() < 1e-14f ? new Vector3f(0, 1, 0) : out.normalize();
			}
		}
		for (int i = 0; i < n; i++) {
			for (int j = 0; j < m; j++) {
				int[][] order = {{i + 1, j}, {i, j}, {i, j + 1}, {i + 1, j + 1}};
				for (int[] o : order) {
					put(p[o[0]][o[1]], normal[o[0]][o[1]], cell, us * o[0] / n, vs * o[1] / m, finish, lit);
				}
			}
		}
	}

	private static float fold(float t) {
		t = Math.abs(t) % 2f;
		return 0.04f + 0.92f * (t > 1f ? 2f - t : t);
	}

	private void put(Vector3f p, Vector3f n, int cell, float u, float v, int finish, boolean lit) {
		if (cell >= LAMPS) {
			// 번갈아 켜지는 전구: 구울 때 움직이는 그림으로 바꿀 수 있게 v 를 16 만큼 밀어 표시한다
			raw(p, n, (BULB % 8 + fold(u)) / 8f, (BULB / 8 + fold(v)) / ROWS + 16f * (1 + cell - LAMPS), finish, lit);
			return;
		}
		raw(p, n, (cell % 8 + fold(u)) / 8f, (cell / 8 + fold(v)) / ROWS, finish, lit);
	}

	private void raw(Vector3f p, Vector3f n, float u, float v, int finish, boolean lit) {
		Vector3f q = at.transformPosition(new Vector3f(p)), d = at.transformDirection(new Vector3f(n)).normalize();
		(lit ? glow : base).vertex(q.x, q.y, q.z, d.x, d.y, d.z, u, v, shade, shade, shade);
		Mesh over = finish == SATIN ? satin : finish == SHINE ? shine : finish == GILT ? gilt : null;
		if (over != null) {
			over.vertex(q.x, q.y, q.z, d.x, d.y, d.z, 0, 0, 1, 1, 1);
		}
	}

	/**
	 * 세로로 이은 단면들. rings = {y, x 반지름, z 반지름, 중심 z, 중심 x} (뒤의 둘은 생략 가능).
	 *
	 * @param square 2 = 타원, 클수록 네모에 가깝다
	 */
	public Sculpt loft(int cell, int sides, float square, float[]... rings) {
		return loft(cell, sides, square, 0f, 360f, false, rings);
	}

	/** 앞에서 재는 각도 from~to 만큼만 두른다. */
	public Sculpt loft(int cell, int sides, float square, float from, float to, boolean lit, float[]... rings) {
		return all(s -> s.loft0(cell, sides, square, from, to, lit, rings));
	}

	private Sculpt loft0(int cell, int most, float square, float from, float to, boolean lit, float[][] full) {
		float wide = 0;
		for (float[] r : full) {
			wide = Math.max(wide, Math.max(r[1], r[2]));
		}
		int sides = around(most, wide, to - from, square > 3f ? 8 : square > 2.01f ? 4 : 1);
		float[][] rings = thin(full);
		Vector3f[][] p = new Vector3f[sides + 1][rings.length];
		for (int i = 0; i <= sides; i++) {
			double a = Math.toRadians(from + (to - from) * i / sides - 90);
			float c = (float) Math.cos(a), s = (float) Math.sin(a), k = (float) Math.pow(Math.pow(Math.abs(c), square) + Math.pow(Math.abs(s), square), -1.0 / square);
			for (int j = 0; j < rings.length; j++) {
				float[] r = rings[j];
				p[i][j] = new Vector3f(c * k * r[1] + (r.length > 4 ? r[4] : 0f), r[0], s * k * r[2] + (r.length > 3 ? r[3] : 0f));
			}
		}
		float length = 0;
		for (int j = 1; j < rings.length; j++) {
			length += Math.abs(rings[j][0] - rings[j - 1][0]) + Math.abs(rings[j][1] - rings[j - 1][1]);
		}
		surface(p, cell, 2f * (to - from) / 360f, Math.min(1f, length * 1.6f), to - from >= 360f, lit);
		return this;
	}

	/** 앞이 벌어진 옷. rings 의 여섯째 값 = 앞에서 양쪽으로 열린 각도 */
	public Sculpt coat(int cell, int sides, float square, float[]... rings) {
		return all(s -> s.coat0(cell, sides, square, rings));
	}

	private Sculpt coat0(int cell, int most, float square, float[][] full) {
		float wide = 0;
		for (float[] r : full) {
			wide = Math.max(wide, Math.max(r[1], r[2]));
		}
		int sides = around(most, wide, 360, 4);
		float[][] rings = thin(full);
		Vector3f[][] p = new Vector3f[sides + 1][rings.length];
		for (int j = 0; j < rings.length; j++) {
			float[] r = rings[j];
			for (int i = 0; i <= sides; i++) {
				double a = Math.toRadians(r[5] + (360 - 2 * r[5]) * i / sides - 90);
				float c = (float) Math.cos(a), s = (float) Math.sin(a), k = (float) Math.pow(Math.pow(Math.abs(c), square) + Math.pow(Math.abs(s), square), -1.0 / square);
				p[i][j] = new Vector3f(c * k * r[1] + r[4], r[0], s * k * r[2] + r[3]);
			}
		}
		surface(p, cell, 2f, 1f, false, false);
		return this;
	}

	/** 굽은 관. 점들을 부드럽게 지나고 굵기는 r0 에서 r1 로 변한다. */
	public Sculpt tube(int cell, int sides, float r0, float r1, boolean lit, float[]... points) {
		return all(s -> s.tube0(cell, sides, r0, r1, lit, points));
	}

	private Sculpt tube0(int cell, int most, float r0, float r1, boolean lit, float[][] points) {
		int sides = around(most, Math.max(r0, r1), 360, 1);
		int steps = (points.length - 1) * (error == 0 ? 5 : points.length == 2 || error > 0.02f ? 1 : error > 0.003f ? 2 : 3);
		Vector3f[][] p = new Vector3f[sides + 1][steps + 1];
		Vector3f last = null;
		for (int j = 0; j <= steps; j++) {
			float t = j / (float) steps * (points.length - 1);
			Vector3f c = along(points, t), d = along(points, Math.min(points.length - 1, t + 0.05f)).sub(along(points, Math.max(0, t - 0.05f))).normalize();
			// 앞 단면의 방향을 이어받아 관이 꼬이지 않게 한다
			Vector3f u = last == null ? (Math.abs(d.y) > 0.9f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0)).cross(d) : new Vector3f(last).fma(-last.dot(d), d);
			last = u.normalize();
			Vector3f v = new Vector3f(d).cross(u);
			float r = r0 + (r1 - r0) * j / steps;
			for (int i = 0; i <= sides; i++) {
				double a = -Math.PI * 2 * i / sides;
				p[i][j] = new Vector3f(c).fma((float) Math.cos(a) * r, u).fma((float) Math.sin(a) * r, v);
			}
		}
		surface(p, cell, 1f, 2f, true, lit);
		return this;
	}

	private static Vector3f along(float[][] p, float t) {
		int i = Math.min(p.length - 2, (int) t);
		float f = t - i;
		Vector3f out = new Vector3f();
		for (int k = 0; k < 3; k++) {
			float a = p[Math.max(0, i - 1)][k], b = p[i][k], c = p[i + 1][k], d = p[Math.min(p.length - 1, i + 2)][k];
			out.setComponent(k, 0.5f * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f * f * f));
		}
		return out;
	}

	/** 여섯 눈이 새겨진, 모서리가 둥근 주사위. */
	public Sculpt die(float half, float round) {
		return all(s -> s.die0(half, round));
	}

	private Sculpt die0(float half, float round) {
		// 면마다: 바깥, 오른쪽, 위. 마주 보는 눈의 합은 7 이다
		int[][] sides = {{0, 1, 0, 1, 0, 0, 1}, {0, -1, 0, 1, 0, 0, 6}, {0, 0, -1, -1, 0, 0, 2}, {0, 0, 1, 1, 0, 0, 5}, {1, 0, 0, 0, 0, -1, 3}, {-1, 0, 0, 0, 0, 1, 4}};
		int edge = error == 0 ? 5 : error < 0.003f ? 4 : error < 0.01f ? 2 : 1, n = edge * 2 + (error < 0.003f ? 4 : 1);
		float in = half - round;
		for (int[] f : sides) {
			Vector3f o = new Vector3f(f[0], f[1], f[2]), r = new Vector3f(f[3], f[4], f[5]), u = new Vector3f(o).cross(r);
			int cell = DICE - 1 + f[6];
			Vector3f[][] p = new Vector3f[n + 1][n + 1], q = new Vector3f[n + 1][n + 1];
			for (int i = 0; i <= n; i++) {
				for (int j = 0; j <= n; j++) {
					float a = grid(i, n, edge, half, round), b = grid(j, n, edge, half, round);
					Vector3f flat = new Vector3f(o).mul(half).fma(a, r).fma(b, u), core = new Vector3f(Math.max(-in, Math.min(in, flat.x)), Math.max(-in, Math.min(in, flat.y)), Math.max(-in, Math.min(in, flat.z)));
					q[i][j] = new Vector3f(flat).sub(core).normalize();
					p[i][j] = core.fma(round, q[i][j]);
				}
			}
			for (int i = 0; i < n; i++) {
				for (int j = 0; j < n; j++) {
					for (int[] k : new int[][] {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}}) {
						float a = grid(k[0], n, edge, half, round) / half, b = grid(k[1], n, edge, half, round) / half;
						raw(p[k[0]][k[1]], q[k[0]][k[1]], (cell % 8 + 0.5f + 0.49f * a) / 8f, (cell / 8 + 0.5f - 0.49f * b) / ROWS, SHINE, false);
					}
				}
			}
		}
		return this;
	}

	/** 가장자리에 촘촘한 눈금. */
	private static float grid(int i, int n, int edge, float half, float round) {
		float in = half - round;
		if (i <= edge) {
			return -in - round * (float) Math.tan(Math.PI / 4 * (edge - i) / edge);
		}
		if (i >= n - edge) {
			return in + round * (float) Math.tan(Math.PI / 4 * (i - n + edge) / edge);
		}
		return -in + 2 * in * (i - edge) / (n - 2 * edge);
	}

	public Sculpt ball(int cell, float rx, float ry, float rz, int sides, boolean lit) {
		return all(s -> s.ball0(cell, rx, ry, rz, sides, lit));
	}

	private Sculpt ball0(int cell, float rx, float ry, float rz, int most, boolean lit) {
		int sides = around(most, Math.max(rx, Math.max(ry, rz)), 360, 1);
		if (error > 0) {
			sides = Math.max(4, sides);
		}
		int rows = error == 0 ? Math.max(4, sides / 2) : Math.max(2, (sides + 1) / 2);
		if (lean && Math.max(rx, Math.max(ry, rz)) * stretch() < 0.045f) {
			sides = 4; // 못대가리 같은 작은 것
			rows = 2;
		}
		float[][] rings = new float[rows + 1][];
		for (int j = 0; j <= rows; j++) {
			double a = -Math.PI / 2 + Math.PI * j / rows;
			float c = (float) Math.max(0, Math.cos(a));
			rings[j] = new float[] {ry * (float) Math.sin(a), rx * c, rz * c};
		}
		return loft0(cell, sides, 2f, 0, 360, lit, rings);
	}

	/** 모서리를 둥글린 상자. */
	public Sculpt box(int cell, float hx, float hy, float hz, float bevel) {
		return all(s -> s.box0(cell, hx, hy, hz, bevel));
	}

	private Sculpt box0(int cell, float hx, float hy, float hz, float bevel) {
		if (error > 0 && bevel * stretch() * 0.3f < error * (lean ? 0.5f : 1f)) {
			return plain(cell, new float[] {hx, hy, hz});
		}
		if (error > 0 && (cell != TUFT || error > 0.01f)) {
			return chamfer(cell, new float[] {hx, hy, hz}, Math.min(bevel, 0.6f * Math.min(hx, Math.min(hy, hz))));
		}
		int n = 4;
		float[][] rings = new float[n * 2 + 2][];
		rings[0] = new float[] {-hy, 0, 0};
		for (int j = 0; j < n; j++) {
			double a = Math.PI / 2 * j / (n - 1);
			float in = bevel * (1 - (float) Math.sin(a)), up = bevel * (1 - (float) Math.cos(a));
			rings[1 + j] = new float[] {-hy + up, hx - in, hz - in};
			rings[n * 2 - j] = new float[] {hy - up, hx - in, hz - in};
		}
		rings[n * 2 + 1] = new float[] {hy, 0, 0};
		return loft0(cell, lean ? 16 : 24, 9f, 0, 360, false, rings);
	}

	/** 달걀 모양 얼굴에 그림을 씌운다. w h = 반폭·반높이, rx rz = 얼굴 단면 반지름 */
	public Sculpt face(int cell, int span, float w, float h, float rx, float rz) {
		return all(s -> s.face0(cell, span, w, h, rx, rz));
	}

	private Sculpt face0(int cell, int span, float w, float h, float rx, float rz) {
		int n = error == 0 ? 16 : error < 0.003f ? 12 : error < 0.01f ? 8 : error < 0.02f ? 5 : 3;
		Vector3f[][] p = new Vector3f[n + 1][n + 1], q = new Vector3f[n + 1][n + 1];
		for (int i = 0; i <= n; i++) {
			for (int j = 0; j <= n; j++) {
				float a = (-1f + 2f * i / n), b = -1f + 2f * j / n, y = b * h;
				// 이마는 넓고 턱은 좁다
				float t = Math.max(0f, -b), narrow = 1f - 0.30f * t - 0.62f * t * t * t * t * t * t, x = a * w * 0.92f * narrow;
				float k = x / (rx * narrow + 0.004f), z = -(float) Math.sqrt(Math.max(0.02f, 1 - k * k)) * rz * (1f - 0.10f * t - 0.26f * t * t * t) + rz + 0.028f * Math.max(0, b) * 0.2f;
				p[i][j] = new Vector3f(x, y, z - 0.004f - 0.022f * t * t);
				q[i][j] = new Vector3f(k * 0.95f, 0.25f * b, -(float) Math.sqrt(Math.max(0.05f, 1 - k * k))).normalize();
			}
		}
		for (int i = 0; i < n; i++) {
			for (int j = 0; j < n; j++) {
				for (int[] k : new int[][] {{i + 1, j}, {i, j}, {i, j + 1}, {i + 1, j + 1}}) {
					raw(p[k[0]][k[1]], q[k[0]][k[1]], (cell % 8 + (0.5f - 0.496f * (-1f + 2f * k[0] / n)) * span) / 8f, (cell / 8 + (0.5f - 0.496f * (-1f + 2f * k[1] / n)) * span) / ROWS, SHINE, false);
				}
			}
		}
		return this;
	}

	/** 위를 보는 원판에 그림을 통째로 입힌다. */
	public Sculpt disc(int cell, int span, float y, float r, int sides) {
		return all(s -> s.disc0(cell, span, y, r, sides));
	}

	private Sculpt disc0(int cell, int span, float y, float r, int most) {
		int sides = error == 0 ? most : Math.max(4, (around(most * 2, r, 360, 2) + 1) / 2);
		Vector3f up = new Vector3f(0, 1, 0);
		for (int i = 0; i < sides; i++) {
			double a = Math.PI * 2 * i / sides, b = Math.PI * 2 * (i + 1) / sides, mid = (a + b) / 2;
			double[][] at = {{0, mid}, {1, b}, {1, mid}, {1, a}};
			for (double[] k : at) {
				float x = (float) (Math.sin(k[1]) * k[0]), z = (float) (-Math.cos(k[1]) * k[0]);
				raw(new Vector3f(x * r, y, z * r), up, (cell % 8 + (0.5f + 0.496f * x) * span) / 8f, (cell / 8 + (0.5f + 0.496f * z) * span) / ROWS, NONE, false);
			}
		}
		return this;
	}

	/** 깎지 않은 상자. 면 6장. */
	private Sculpt plain(int cell, float[] h) {
		int finish = finish(cell);
		for (int axis = 0; axis < 3; axis++) {
			int ua = (axis + 1) % 3, va = (axis + 2) % 3;
			for (int side = -1; side <= 1; side += 2) {
				Vector3f n = new Vector3f().setComponent(axis, side);
				float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
				for (int k = 0; k < 4; k++) {
					float[] c = corners[side > 0 ? k : 3 - k];
					Vector3f p = new Vector3f().setComponent(axis, side * h[axis]).setComponent(ua, c[0] * h[ua]).setComponent(va, c[1] * h[va]);
					float u = axis == 1 ? c[0] * h[ua] : ua == 1 ? c[1] * h[va] : c[0] * h[ua], v = axis == 1 ? c[1] * h[va] : ua == 1 ? c[0] * h[ua] : c[1] * h[va];
					put(p, n, cell, 0.5f + u, 0.5f + v, finish, false);
				}
			}
		}
		return this;
	}

	/** 모서리를 비스듬히 깎은 상자. 면 18장. */
	private Sculpt chamfer(int cell, float[] h, float bevel) {
		int finish = finish(cell);
		for (int axis = 0; axis < 3; axis++) {
			int ua = (axis + 1) % 3, va = (axis + 2) % 3;
			for (int side = -1; side <= 1; side += 2) {
				Vector3f n = new Vector3f().setComponent(axis, side);
				float[][] at = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
				for (int k = 0; k < 4; k++) {
					float[] c = at[side > 0 ? k : 3 - k];
					Vector3f p = new Vector3f().setComponent(axis, side * h[axis]).setComponent(ua, c[0] * (h[ua] - bevel)).setComponent(va, c[1] * (h[va] - bevel));
					// 나뭇결이 긴 쪽을 따라가게: 세로(y)가 무늬의 세로다
					float u = axis == 1 ? c[0] * h[ua] : ua == 1 ? c[1] * h[va] : c[0] * h[ua], v = axis == 1 ? c[1] * h[va] : ua == 1 ? c[0] * h[ua] : c[1] * h[va];
					put(p, n, cell, 0.5f + u, 0.5f + v, finish, false);
				}
				// 이 축과 다음 축 사이의 깎인 모서리
				for (int other = -1; other <= 1; other += 2) {
					Vector3f m = new Vector3f().setComponent(axis, side).setComponent(ua, other).normalize();
					boolean flip = side * other > 0;
					for (int k = 0; k < 4; k++) {
						int q = flip ? k : 3 - k;
						boolean first = q == 0 || q == 3;
						float w = q < 2 ? -1 : 1;
						Vector3f p = new Vector3f().setComponent(axis, side * (h[axis] - (first ? 0 : bevel))).setComponent(ua, other * (h[ua] - (first ? bevel : 0))).setComponent(va, w * (h[va] - bevel));
						put(p, m, cell, 0.5f + w * h[va], first ? 0.1f : 0.15f, finish, false);
					}
				}
			}
		}
		return this;
	}

	/** 납작한 판에 그림 칸 하나(또는 여러 칸)를 통째로 입힌다. 앞면이 z-. w h = 반폭, curve = 옆으로 감기는 정도 */
	public Sculpt decal(int cell, int span, float w, float h, float curve, boolean lit) {
		return all(s -> s.decal0(cell, span, w, h, curve, lit));
	}

	private Sculpt decal0(int cell, int span, float w, float h, float curve, boolean lit) {
		int n = Math.abs(curve) < 1e-3f ? 1 : error < 0.003f ? 10 : error < 0.02f ? 5 : 3;
		for (int i = 0; i < n; i++) {
			float a = -1f + 2f * i / n, b = -1f + 2f * (i + 1) / n;
			Vector3f[] p = {bent(b, -h, w, curve), bent(a, -h, w, curve), bent(a, h, w, curve), bent(b, h, w, curve)};
			Vector3f na = new Vector3f((float) Math.sin(a * curve), 0, -(float) Math.cos(a * curve)), nb = new Vector3f((float) Math.sin(b * curve), 0, -(float) Math.cos(b * curve));
			// 앞(z-)에서 보면 x+ 가 왼쪽이다
			float ua = 0.5f - a * 0.496f, ub = 0.5f - b * 0.496f;
			int finish = lit ? NONE : finish(cell);
			float cu = cell % 8, cv = cell / 8;
			raw(p[2], na, (cu + ua * span) / 8f, (cv + 0.004f * span) / ROWS, finish, lit);
			raw(p[3], nb, (cu + ub * span) / 8f, (cv + 0.004f * span) / ROWS, finish, lit);
			raw(p[0], nb, (cu + ub * span) / 8f, (cv + 0.996f * span) / ROWS, finish, lit);
			raw(p[1], na, (cu + ua * span) / 8f, (cv + 0.996f * span) / ROWS, finish, lit);
		}
		return this;
	}

	private static Vector3f bent(float t, float y, float w, float curve) {
		return Math.abs(curve) < 1e-3f ? new Vector3f(t * w, y, 0) : new Vector3f((float) Math.sin(t * curve) * w / curve, y, (1f - (float) Math.cos(t * curve)) * w / curve);
	}

	/** 카드 무늬 넷의 윤곽. 0 = 스페이드, 1 = 하트, 2 = 다이아, 3 = 클럽. 높이가 2 쯤 된다. */
	public static float[][] suit(int suit) {
		int n = 48;
		float[][] out = new float[n][];
		for (int i = 0; i < n; i++) {
			double t = Math.PI * 2 * i / n;
			double x, y;
			switch (suit) {
				case 1 -> {
					x = Math.pow(Math.sin(t), 3);
					y = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 15.5 + 0.12;
				}
				case 2 -> {
					double c = Math.cos(t), s = Math.sin(t), k = Math.pow(Math.pow(Math.abs(c), 1.15) + Math.pow(Math.abs(s), 1.15), -1 / 1.15);
					x = 0.78 * s * k;
					y = 1.06 * c * k;
				}
				case 3 -> {
					double r = 0.56 + 0.44 * Math.pow(Math.abs(Math.cos(1.5 * t)), 0.55);
					x = r * Math.sin(t);
					y = r * Math.cos(t);
				}
				default -> {
					x = Math.pow(Math.sin(t), 3);
					y = -((13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 15.5 + 0.12);
				}
			}
			out[i] = new float[] {(float) x, (float) y};
		}
		return out;
	}

	/** 색유리 돔. 안팎에서 다 보인다. 바닥 반지름 r, 높이 h */
	public Sculpt glassDome(float r, float h, int sides, int rows) {
		return all(s -> s.glassDome0(r, h, s.error > 0.01f ? Math.max(8, sides / 2 / 8 * 8) : sides, s.error > 0.01f ? Math.max(3, rows / 2) : rows));
	}

	private Sculpt glassDome0(float r, float h, int sides, int rows) {
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 0; i < sides; i++) {
				for (int j = 0; j < rows; j++) {
					int[][] at = side > 0 ? new int[][] {{i + 1, j}, {i, j}, {i, j + 1}, {i + 1, j + 1}} : new int[][] {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
					for (int[] k : at) {
						double a = Math.PI * 2 * k[0] / sides, b = Math.PI / 2 * k[1] / rows * 0.94;
						Vector3f p = new Vector3f((float) (Math.cos(a) * Math.cos(b)) * r, (float) Math.sin(b) * h, (float) (Math.sin(a) * Math.cos(b)) * r), n = new Vector3f(p.x / r, p.y / h, p.z / r).normalize().mul(side);
						float u = k[0] * 8f / sides % 1f;
						if (u == 0f && k[0] == i + 1) {
							u = 1f;
						}
						raw(p, n, (STAINED % 8 + (0.01f + 0.98f * u) * 4) / 8f, (STAINED / 8 + (0.99f - 0.98f * k[1] / rows) * 4) / ROWS, NONE, false);
					}
				}
			}
		}
		return this;
	}

	/** 빛나는 재질로 된 판 (등갓). */
	public Sculpt plateAs(int cell, float[][] outline, float scale, float half) {
		return plate(cell, outline, scale, half, false);
	}

	/** 가로로 긴 간판 그림. TOPPER 칸 가운데의 띠만 쓴다. */
	public Sculpt banner(float w, float h) {
		return all(s -> s.banner0(w, h));
	}

	private Sculpt banner0(float w, float h) {
		Vector3f n = new Vector3f(0, 0, -1);
		float cu = TOPPER % 8, cv = TOPPER / 8, half = 0.5f * h / w;
		for (int[] k : new int[][] {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}}) {
			raw(new Vector3f(k[0] * w, k[1] * h, 0), n, (cu + (0.5f - k[0] * 0.498f) * 4) / 8f, (cv + (0.5f - k[1] * half) * 4) / ROWS, NONE, false);
		}
		return this;
	}

	/** 세로로 조금 긴 그림 한 칸. 앞 = z- */
	public Sculpt decalTall(int cell, float w, float h) {
		return decal(cell, 1, w, h, 0, false);
	}

	/** 휘어 늘어진 야자 잎. z- 로 뻗는다. */
	public Sculpt plateLeaf(float length, float up) {
		return all(s -> s.plateLeaf0(length, up));
	}

	private Sculpt plateLeaf0(float length, float up) {
		int n = 7;
		Vector3f[][] p = new Vector3f[5][n + 1];
		for (int side = 0; side < 2; side++) {
			for (int j = 0; j <= n; j++) {
				float t = j / (float) n, w = 0.13f * (float) Math.sin(Math.PI * Math.min(1, 0.12f + t * 0.88f)) * (j % 2 == 0 ? 1f : 0.72f), y = up * (float) Math.sin(t * 2.4f) - 0.42f * t * t * length, z = -length * t * (1 - 0.18f * t);
				for (int i = 0; i <= 4; i++) {
					float x = (i / 2f - 1f) * (side == 0 ? -1 : 1);
					p[i][j] = new Vector3f(x * w, y - Math.abs(x) * w * 0.55f, z);
				}
			}
			surface(p, LEAF, 1f, 1f, false, false);
		}
		return this;
	}

	/** 윤곽을 두께만큼 밀어 낸 판. 가장자리가 볼록하게 부푼다. */
	public Sculpt plate(int cell, float[][] outline, float scale, float half) {
		return plate(cell, outline, scale, half, false);
	}

	/** 빛나는 판. */
	public Sculpt plateLit(float[][] outline, float scale, float half) {
		return plate(EYE, outline, scale, half, true);
	}

	private Sculpt plate(int cell, float[][] outline, float scale, float half, boolean lit) {
		return all(s -> s.plate0(cell, outline, scale, half, lit));
	}

	/** 닫힌 윤곽에서 티가 안 나는 점을 뺀다. 여섯 점 아래로는 줄이지 않는다. */
	private float[][] trace(float[][] outline, float scale) {
		int n = outline.length;
		if (error == 0 || n <= 6) {
			return outline;
		}
		boolean[] keep = new boolean[n + 1];
		float[][] ring = java.util.Arrays.copyOf(outline, n + 1);
		ring[n] = outline[0];
		int half = n / 2;
		keep[0] = keep[half] = keep[n] = true;
		for (float limit = error / (scale * stretch()); ; limit *= 0.5f) {
			thin(ring, 0, half, limit, keep);
			thin(ring, half, n, limit, keep);
			java.util.List<float[]> out = new java.util.ArrayList<>();
			for (int i = 0; i < n; i++) {
				if (keep[i]) {
					out.add(ring[i]);
				}
			}
			if (out.size() >= 6 || limit < 1e-5f) {
				return out.toArray(new float[0][]);
			}
		}
	}

	private Sculpt plate0(int cell, float[][] full, float scale, float half, boolean lit) {
		float[][] outline = trace(full, scale);
		boolean lean = error > 0.002f;
		int n = outline.length, rows = lean ? 4 : 7;
		float cx = 0, cy = 0, area = 0;
		for (int i = 0; i < n; i++) {
			cx += outline[i][0] / n;
			cy += outline[i][1] / n;
			area += outline[i][0] * outline[(i + 1) % n][1] - outline[(i + 1) % n][0] * outline[i][1];
		}
		float[][] profile = lean ? new float[][] {{0f, 1f}, {0.88f, 1f}, {1f, 0.35f}, {1f, -1f}, {0f, -1f}} : new float[][] {{0f, 1f}, {0.55f, 1f}, {0.86f, 0.86f}, {1f, 0.40f}, {1f, -0.40f}, {0.86f, -0.86f}, {0.55f, -1f}, {0f, -1f}};
		Vector3f[][] p = new Vector3f[n + 1][rows + 1];
		for (int i = 0; i <= n; i++) {
			float[] o = outline[area < 0 ? i % n : (n - i) % n];
			for (int j = 0; j <= rows; j++) {
				p[i][j] = new Vector3f((cx + (o[0] - cx) * profile[j][0]) * scale, (cy + (o[1] - cy) * profile[j][0]) * scale, -half * profile[j][1]);
			}
		}
		surface(p, cell, 4f, 1f, true, lit);
		return this;
	}

	// ---- 관절 -----------------------------------------------------------------

	/** 두 마디 팔다리. 각 행렬은 마디의 시작에서 y- 쪽으로 뻗는 좌표계다. front = 마디의 앞(z-)이 향할 쪽 */
	public static Matrix4f[] limb(Vector3f root, Vector3f target, Vector3f pole, float l1, float l2) {
		Vector3f line = new Vector3f(target).sub(root);
		float d = Math.max(0.05f, Math.min(line.length(), (l1 + l2) * 0.998f));
		line.normalize();
		float along = (l1 * l1 - l2 * l2 + d * d) / (2 * d), bend = (float) Math.sqrt(Math.max(0, l1 * l1 - along * along));
		Vector3f out = new Vector3f(pole).fma(-pole.dot(line), line);
		if (out.lengthSquared() < 1e-5f) {
			out.set(line.y, line.z, line.x);
		}
		out.normalize();
		Vector3f joint = new Vector3f(root).fma(along, line).fma(bend, out), end = new Vector3f(root).fma(d, line);
		return new Matrix4f[] {bone(root, joint, out), bone(joint, end, out), new Matrix4f().translate(end)};
	}

	private static Matrix4f bone(Vector3f a, Vector3f b, Vector3f front) {
		Vector3f y = new Vector3f(a).sub(b).normalize(), z = new Vector3f(front).fma(-front.dot(y), y).normalize().negate(), x = new Vector3f(y).cross(z);
		return new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, a.x, a.y, a.z, 1);
	}
}
