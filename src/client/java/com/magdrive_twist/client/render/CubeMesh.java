package com.magdrive_twist.client.render;

import com.magdrive_twist.cube.CubeState;
import java.util.ArrayList;
import java.util.List;

/**
 * 코드로 만든 스피드큐브 조각 모델. 단위 1 = 조각 한 칸, 원점 = 큐브 중심.
 * <p>
 * 조각마다 셋으로 나뉜다: shell(늘 보이는 색 판과 틈), inner(층이 돌거나 벌어졌을 때만 보이는 안쪽 면과 자석), glow(자석 빛).
 * 색 판은 모서리마다 둥근 정도가 다르다. 가운데 조각 쪽은 크게 깎이고 바깥쪽은 각이 살아 있다.
 */
public final class CubeMesh {
	/** 위 노랑, 아래 하양 (실제 CFOP 풀이 때의 방향). */
	private static final int YELLOW = 0xFFD414, WHITE = 0xF4F6F8, GREEN = 0x0FB455, BLUE = 0x1450D8, ORANGE = 0xFF6810, RED = 0xD3182B;
	private static final int BODY = 0x23262C, STEEL = 0xC9D0D8, TITAN = 0x5B626D;
	public static final int NORTH = 0xFF3D5A, SOUTH = 0x35C8FF;

	// 텍스처(256) 안의 구역: u0 v0 크기
	private static final float[] UV_STICKER = {0, 0, 0.5f}, UV_BODY = {0.5f, 0, 0.25f}, UV_STEEL = {0.75f, 0, 0.25f}, UV_CORE = {0, 0.5f, 0.5f}, UV_EMBLEM = {0.5f, 0.5f, 0.5f};

	public static final CubeMesh HIGH = new CubeMesh(5, 3, 16, 10), LOW = new CubeMesh(2, 1, 8, 6);
	/** 멀리 있는 큐브: 색 판마다 면 열둘, 더 멀면 둘. */
	private static final CubeMesh PLAIN = new CubeMesh(1, 0, 6, 4), TINY = new CubeMesh(0, 0, 4, 3);

	static {
		HIGH.lighter(LOW, 0.012f);
		LOW.lighter(PLAIN, 0.022f);
		LOW.lighter(TINY, 0.06f);
	}

	private void lighter(CubeMesh light, float error) {
		for (int i = 0; i < CubeState.PIECES; i++) {
			shell[i].lighter(light.shell[i], error);
			inner[i].lighter(light.inner[i], error);
			glow[i].lighter(light.glow[i], error);
		}
		core.lighter(light.core, error);
		coreGlow.lighter(light.coreGlow, error);
	}

	public final Mesh[] shell = new Mesh[CubeState.PIECES], inner = new Mesh[CubeState.PIECES], glow = new Mesh[CubeState.PIECES];
	public final Mesh core = new Mesh(), coreGlow = new Mesh();
	private final int arc, bevel, round;

	private CubeMesh(int arc, int bevel, int round, int rings) {
		this.arc = arc;
		this.bevel = bevel;
		this.round = round;
		for (int i = 0; i < CubeState.PIECES; i++) {
			shell[i] = new Mesh();
			inner[i] = new Mesh();
			glow[i] = new Mesh();
			piece(CubeState.HOME[i], shell[i], inner[i], glow[i]);
			shell[i].trim();
			inner[i].trim();
			glow[i].trim();
		}
		core(rings);
		core.trim();
		coreGlow.trim();
	}

	public static int faceColor(int axis, int sign) {
		return switch (axis) {
			case 0 -> sign > 0 ? ORANGE : RED;
			case 1 -> sign > 0 ? YELLOW : WHITE;
			default -> sign > 0 ? GREEN : BLUE;
		};
	}

	/** 면의 좌표계. n = 바깥, a × b = n. */
	private record Frame(float[] c, float[] a, float[] b, float[] n) {
		static Frame of(int[] home, int axis, int sign) {
			float[] n = unit(axis, sign), a = unit((axis + 1) % 3, 1), b = unit((axis + 2) % 3, sign);
			return new Frame(new float[] {home[0], home[1], home[2]}, a, b, n);
		}

		float[] at(float x, float y, float h) {
			return new float[] {c[0] + a[0] * x + b[0] * y + n[0] * h, c[1] + a[1] * x + b[1] * y + n[1] * h, c[2] + a[2] * x + b[2] * y + n[2] * h};
		}

		float[] dir(float x, float y, float h) {
			float[] d = {a[0] * x + b[0] * y + n[0] * h, a[1] * x + b[1] * y + n[1] * h, a[2] * x + b[2] * y + n[2] * h};
			float l = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
			return new float[] {d[0] / l, d[1] / l, d[2] / l};
		}
	}

	private static float[] unit(int axis, float v) {
		float[] out = new float[3];
		out[axis] = v;
		return out;
	}

	private static int dot(int[] home, float[] v) {
		return Math.round(home[0] * v[0] + home[1] * v[1] + home[2] * v[2]);
	}

	private void piece(int[] home, Mesh shell, Mesh inner, Mesh glow) {
		for (int axis = 0; axis < 3; axis++) {
			for (int sign = -1; sign <= 1; sign += 2) {
				Frame f = Frame.of(home, axis, sign);
				boolean outside = home[axis] == sign;
				if (outside) {
					plate(home, f, faceColor(axis, sign), axis == 1 && sign < 0 && home[0] == 0 && home[2] == 0, shell);
				}
				// 몸통. 바깥 면은 색 판 아래로 내려가 있어 틈 사이로만 어둡게 보인다
				bodyFace(home, f, outside ? 0.39f : 0.484f, outside ? shell : inner);
				if (!outside && bevel > 0) {
					magnet(home, f, (home[0] + home[1] + home[2] + axis + (sign > 0 ? 1 : 0) & 1) == 0 ? NORTH : SOUTH, inner, glow);
				}
			}
		}
	}

	/** 색 판. 윤곽선을 따라 둥근 모서리를 깎아 내려간다. */
	private void plate(int[] home, Frame f, int color, boolean emblem, Mesh out) {
		int sideA = dot(home, f.a), sideB = dot(home, f.b);
		List<float[]> outline = new ArrayList<>();
		float[][] corners = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
		for (int k = 0; k < 4; k++) {
			float sa = corners[k][0], sb = corners[k][1];
			boolean outA = sideA == sa, outB = sideB == sb;
			float r;
			if (sideA == 0 && sideB == 0) {
				r = 0.37f;
			} else if (sideA != 0 && sideB != 0) {
				r = outA && outB ? 0.10f : !outA && !outB ? 0.17f : 0.085f;
			} else {
				r = outA || outB ? 0.085f : 0.37f;
			}
			float ex = outA ? 0.5f : 0.483f, ey = outB ? 0.5f : 0.483f;
			for (int i = 0; i <= arc; i++) {
				double t = Math.PI / 2 * (k + (arc == 0 ? 0.5 : i / (double) arc));
				float dx = (float) Math.cos(t), dy = (float) Math.sin(t);
				float wall = Math.max(outA ? Math.abs(dx) : 0f, outB ? Math.abs(dy) : 0f);
				// 옆면에도 색 판이 있는 쪽은 45도에서 만나고, 틈이 있는 쪽은 아래로 떨어진다
				float end = 90f - 45f * smooth((wall - 0.6f) / 0.4f);
				outline.add(new float[] {sa * (ex - r) + dx * r, sb * (ey - r) + dy * r, dx, dy, end});
			}
		}
		float[] rgb = rgb(color), uv = emblem ? UV_EMBLEM : UV_STICKER;
		float depth = 0.062f;
		int n = outline.size();
		if (bevel == 0) {
			// 윗면 하나와, 조금 가까우면 비스듬한 옆면 한 줄
			float[][] top = new float[n][], low = new float[n][];
			for (int i = 0; i < n; i++) {
				float[] o = outline.get(i);
				float x = o[0] - o[2] * depth * 0.55f, y = o[1] - o[3] * depth * 0.55f;
				top[i] = join(f.at(x, y, 0.5f), f.n, x, y);
				low[i] = join(f.at(o[0], o[1], o[4] > 60 ? 0.40f : 0.5f - depth * 0.45f), f.dir(o[2], o[3], 0.35f), o[0], o[1]);
			}
			for (int i = 1; i + 2 < n; i += 2) {
				put(out, top[0], uv, rgb, 1f);
				put(out, top[i], uv, rgb, 1f);
				put(out, top[i + 1], uv, rgb, 1f);
				put(out, top[i + 2], uv, rgb, 1f);
			}
			for (int i = 0; arc > 0 && i < n; i++) {
				int j = (i + 1) % n;
				put(out, top[i], uv, rgb, 1f);
				put(out, low[i], uv, rgb, 0.7f);
				put(out, low[j], uv, rgb, 0.7f);
				put(out, top[j], uv, rgb, 1f);
			}
			return;
		}
		float[][][] ring = new float[bevel + 2][n][];
		for (int level = 0; level <= bevel; level++) {
			for (int i = 0; i < n; i++) {
				float[] o = outline.get(i);
				double angle = Math.toRadians(o[4] * level / bevel);
				float s = (float) Math.sin(angle), c = (float) Math.cos(angle);
				float x = o[0] - o[2] * depth * (1 - s), y = o[1] - o[3] * depth * (1 - s);
				float tilt = level == 0 ? 0.07f : s;
				ring[level][i] = join(f.at(x, y, 0.5f - depth * (1 - c)), f.dir(o[2] * tilt, o[3] * tilt, level == 0 ? 1f : Math.max(0.0001f, c)), x, y);
			}
		}
		for (int i = 0; i < n; i++) {
			float[] o = outline.get(i);
			ring[bevel + 1][i] = join(f.at(o[0], o[1], o[4] > 60 ? 0.37f : 0.5f - depth * 0.2929f), f.dir(o[2], o[3], 0.05f), o[0], o[1]);
		}
		// 윗면: 가운데는 완전히 평평하고 가장자리로 갈수록 아주 살짝 볼록하다
		float[][] flat = new float[n][];
		for (int i = 0; i < n; i++) {
			float[] o = outline.get(i);
			float x = (o[0] - o[2] * depth) * 0.8f, y = (o[1] - o[3] * depth) * 0.8f;
			flat[i] = join(f.at(x, y, 0.5f), f.n, x, y);
		}
		float[] mid = join(f.at(0, 0, 0.5f), f.n, 0, 0);
		for (int i = 0; i < n; i += 2) {
			put(out, mid, uv, rgb, 1f);
			put(out, flat[i], uv, rgb, 1f);
			put(out, flat[(i + 1) % n], uv, rgb, 1f);
			put(out, flat[(i + 2) % n], uv, rgb, 1f);
		}
		for (int i = 0; i < n; i++) {
			int j = (i + 1) % n;
			put(out, flat[i], uv, rgb, 1f);
			put(out, ring[0][i], uv, rgb, 1f);
			put(out, ring[0][j], uv, rgb, 1f);
			put(out, flat[j], uv, rgb, 1f);
		}
		for (int level = 0; level <= bevel; level++) {
			// 틈 안쪽 벽은 어둡게 가라앉힌다
			float upper = level == bevel ? 0.72f : 1f, lower = level == bevel ? 0.32f : level == bevel - 1 ? 0.86f : 1f;
			for (int i = 0; i < n; i++) {
				int j = (i + 1) % n;
				put(out, ring[level][i], uv, rgb, upper);
				put(out, ring[level + 1][i], uv, rgb, lower);
				put(out, ring[level + 1][j], uv, rgb, lower);
				put(out, ring[level][j], uv, rgb, upper);
			}
		}
	}

	private void bodyFace(int[] home, Frame f, float height, Mesh out) {
		float ax = dot(home, f.a), by = dot(home, f.b);
		float x0 = ax < 0 ? -0.40f : -0.47f, x1 = ax > 0 ? 0.40f : 0.47f, y0 = by < 0 ? -0.40f : -0.47f, y1 = by > 0 ? 0.40f : 0.47f;
		float[] rgb = rgb(BODY);
		float cut = bevel == 0 ? 0f : 0.055f;
		float[][] in = {{x0 + cut, y0 + cut}, {x1 - cut, y0 + cut}, {x1 - cut, y1 - cut}, {x0 + cut, y1 - cut}};
		float[][] edge = {{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}};
		for (float[] p : in) {
			put(out, join(f.at(p[0], p[1], height), f.n, p[0], p[1]), UV_BODY, rgb, 1f);
		}
		for (int i = 0; bevel > 0 && i < 4; i++) {
			int j = (i + 1) % 4;
			float mx = edge[i][0] + edge[j][0] - x0 - x1, my = edge[i][1] + edge[j][1] - y0 - y1;
			float[] n = f.dir(Math.signum(Math.round(mx * 10)), Math.signum(Math.round(my * 10)), 1f);
			put(out, join(f.at(in[i][0], in[i][1], height), n, in[i][0], in[i][1]), UV_BODY, rgb, 1.25f);
			put(out, join(f.at(edge[i][0], edge[i][1], height - cut), n, edge[i][0], edge[i][1]), UV_BODY, rgb, 1.25f);
			put(out, join(f.at(edge[j][0], edge[j][1], height - cut), n, edge[j][0], edge[j][1]), UV_BODY, rgb, 1.25f);
			put(out, join(f.at(in[j][0], in[j][1], height), n, in[j][0], in[j][1]), UV_BODY, rgb, 1.25f);
		}
	}

	/** 안쪽 면에 박힌 원통 자석과 극성을 나타내는 빛 고리. */
	private void magnet(int[] home, Frame f, int polarity, Mesh out, Mesh glow) {
		float cx = 0.16f * dot(home, f.a), cy = 0.16f * dot(home, f.b), r = 0.15f, h = 0.498f;
		float[] rgb = rgb(STEEL), light = rgb(polarity);
		for (int i = 0; i < round; i += 2) {
			float[][] p = new float[3][];
			for (int k = 0; k < 3; k++) {
				double t = Math.PI * 2 * (i + k) / round;
				p[k] = new float[] {(float) Math.cos(t), (float) Math.sin(t)};
			}
			put(out, join(f.at(cx, cy, h), f.n, 0, 0), UV_STEEL, rgb, 1f);
			for (float[] q : p) {
				put(out, join(f.at(cx + q[0] * r, cy + q[1] * r, h), f.n, q[0] * 0.45f, q[1] * 0.45f), UV_STEEL, rgb, 1f);
			}
		}
		for (int i = 0; i < round; i++) {
			double t0 = Math.PI * 2 * i / round, t1 = Math.PI * 2 * (i + 1) / round;
			float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
			float r0 = r + 0.012f, r1 = r + 0.055f;
			put(glow, join(f.at(cx + c0 * r0, cy + s0 * r0, 0.493f), f.n, 0, 0), UV_STICKER, light, 1f);
			put(glow, join(f.at(cx + c0 * r1, cy + s0 * r1, 0.493f), f.n, 0, 0), UV_STICKER, light, 1f);
			put(glow, join(f.at(cx + c1 * r1, cy + s1 * r1, 0.493f), f.n, 0, 0), UV_STICKER, light, 1f);
			put(glow, join(f.at(cx + c1 * r0, cy + s1 * r0, 0.493f), f.n, 0, 0), UV_STICKER, light, 1f);
		}
	}

	/** 볼 코어: 구 + 여섯 축 + 텐션 다이얼 톱니. */
	private void core(int rings) {
		float[] titan = rgb(TITAN), steel = rgb(STEEL);
		float radius = 0.43f;
		int around = round * 2;
		for (int i = 0; i < rings; i++) {
			for (int j = 0; j < around; j++) {
				for (int k = 0; k < 4; k++) {
					int di = k == 1 || k == 2 ? 1 : 0, dj = k >= 2 ? 1 : 0;
					double lat = Math.PI * (i + di) / rings, lon = -Math.PI * 2 * (j + dj) / around;
					float y = (float) Math.cos(lat), s = (float) Math.sin(lat), x = s * (float) Math.cos(lon), z = s * (float) Math.sin(lon);
					core.vertex(x * radius, y * radius, z * radius, x, y, z, UV_CORE[0] + UV_CORE[2] * (j + dj) / around, UV_CORE[1] + UV_CORE[2] * (i + di) / rings,
							titan[0], titan[1], titan[2]);
				}
			}
		}
		for (int axis = 0; axis < 3; axis++) {
			for (int sign = -1; sign <= 1; sign += 2) {
				Frame f = Frame.of(new int[3], axis, sign);
				tube(f, 0.095f, 0.36f, 0.66f, false, steel, core);
				tube(f, 0.20f, 0.44f, 0.50f, true, steel, core);
				float[] light = rgb(sign > 0 ? NORTH : SOUTH);
				for (int i = 0; i < round; i++) {
					double t0 = Math.PI * 2 * i / round, t1 = Math.PI * 2 * (i + 1) / round;
					float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
					put(coreGlow, join(f.at(c0 * 0.115f, s0 * 0.115f, 0.505f), f.n, 0, 0), UV_STICKER, light, 1f);
					put(coreGlow, join(f.at(c0 * 0.155f, s0 * 0.155f, 0.505f), f.n, 0, 0), UV_STICKER, light, 1f);
					put(coreGlow, join(f.at(c1 * 0.155f, s1 * 0.155f, 0.505f), f.n, 0, 0), UV_STICKER, light, 1f);
					put(coreGlow, join(f.at(c1 * 0.115f, s1 * 0.115f, 0.505f), f.n, 0, 0), UV_STICKER, light, 1f);
				}
			}
		}
	}

	private void tube(Frame f, float r, float from, float to, boolean teeth, float[] rgb, Mesh out) {
		int n = teeth ? 24 : round;
		for (int i = 0; i < n; i++) {
			double t0 = Math.PI * 2 * i / n, t1 = Math.PI * 2 * (i + 1) / n;
			float ra = teeth && i % 2 == 0 ? r * 0.86f : r, rb = teeth && i % 2 != 0 ? r * 0.86f : r;
			float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
			put(out, join(f.at(c0 * ra, s0 * ra, to), f.dir(c0, s0, 0), 0.3f, 0.2f), UV_STEEL, rgb, 1f);
			put(out, join(f.at(c0 * ra, s0 * ra, from), f.dir(c0, s0, 0), 0.3f, -0.3f), UV_STEEL, rgb, 0.7f);
			put(out, join(f.at(c1 * rb, s1 * rb, from), f.dir(c1, s1, 0), 0.4f, -0.3f), UV_STEEL, rgb, 0.7f);
			put(out, join(f.at(c1 * rb, s1 * rb, to), f.dir(c1, s1, 0), 0.4f, 0.2f), UV_STEEL, rgb, 1f);
			put(out, join(f.at(0, 0, to), f.n, 0, 0), UV_STEEL, rgb, 1f);
			put(out, join(f.at(c0 * ra, s0 * ra, to), f.n, c0 * 0.4f, s0 * 0.4f), UV_STEEL, rgb, 1f);
			put(out, join(f.at(c1 * rb, s1 * rb, to), f.n, c1 * 0.4f, s1 * 0.4f), UV_STEEL, rgb, 1f);
			put(out, join(f.at(0, 0, to), f.n, 0, 0), UV_STEEL, rgb, 1f);
		}
	}

	/** p = 위치 3 + 법선 3 + 판 위 좌표 2. */
	private static float[] join(float[] pos, float[] normal, float x, float y) {
		return new float[] {pos[0], pos[1], pos[2], normal[0], normal[1], normal[2], x, y};
	}

	private static void put(Mesh out, float[] p, float[] uv, float[] rgb, float shade) {
		float u = uv[0] + uv[2] * (0.5f + p[6] * 0.94f), v = uv[1] + uv[2] * (0.5f - p[7] * 0.94f);
		out.vertex(p[0], p[1], p[2], p[3], p[4], p[5], u, v, Math.min(1f, rgb[0] * shade), Math.min(1f, rgb[1] * shade), Math.min(1f, rgb[2] * shade));
	}

	private static float[] rgb(int color) {
		return new float[] {(color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f};
	}

	private static float smooth(float t) {
		t = Math.max(0f, Math.min(1f, t));
		return t * t * (3 - 2 * t);
	}
}
