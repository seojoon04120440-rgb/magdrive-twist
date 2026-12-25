package com.magdrive_twist.client.render;

import java.util.Arrays;
import org.joml.Matrix4f;

/** 사각형 메시. 정점 하나 = x y z nx ny nz u v r g b (11개). */
public final class Mesh {
	public static final int STRIDE = 11;
	public float[] data = new float[STRIDE * 64];
	public int vertices;
	/** 더 가벼운 모양. error = 본래 모양과 어긋나는 크기 (모델 단위). 화면에서 한 점이 안 되면 이것을 그린다. */
	public Mesh next;
	public float error;
	/** 감싸는 공. radius 가 음수면 아직 모른다. */
	public float cx, cy, cz, radius = -1;

	/** 이 모양에 가벼운 모양을 잇는다. 별로 가볍지 않으면 건너뛴다. */
	public Mesh lighter(Mesh light, float error) {
		Mesh last = this;
		while (last.next != null) {
			last = last.next;
		}
		if (light.vertices < last.vertices * 0.85f) {
			light.error = error;
			last.next = light;
		}
		return this;
	}

	/** 이만큼 어긋나도 되는 자리에서 그릴 모양. */
	public Mesh pick(float slack) {
		Mesh mesh = this;
		while (mesh.next != null && mesh.next.error <= slack) {
			mesh = mesh.next;
		}
		return mesh;
	}

	/** 행렬을 거친 뒤 감싸는 공까지의 거리 (모델 단위). */
	public float distance(Matrix4f m, float scale) {
		float x = m.m00() * cx + m.m10() * cy + m.m20() * cz + m.m30(), y = m.m01() * cx + m.m11() * cy + m.m21() * cz + m.m31(), z = m.m02() * cx + m.m12() * cy + m.m22() * cz + m.m32();
		return Math.max(0.05f, (float) Math.sqrt(x * x + y * y + z * z) - Math.max(0, radius) * scale) / scale;
	}

	public static float scale(Matrix4f m) {
		return (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02());
	}

	public int quads() {
		return vertices / 4;
	}

	public Mesh vertex(float x, float y, float z, float nx, float ny, float nz, float u, float v, float r, float g, float b) {
		int at = vertices * STRIDE;
		if (at + STRIDE > data.length) {
			data = Arrays.copyOf(data, data.length * 2);
		}
		data[at] = x;
		data[at + 1] = y;
		data[at + 2] = z;
		data[at + 3] = nx;
		data[at + 4] = ny;
		data[at + 5] = nz;
		data[at + 6] = u;
		data[at + 7] = v;
		data[at + 8] = r;
		data[at + 9] = g;
		data[at + 10] = b;
		vertices++;
		return this;
	}

	public Mesh trim() {
		data = Arrays.copyOf(data, vertices * STRIDE);
		if (vertices > 0) {
			float[] low = {data[0], data[1], data[2]}, high = low.clone();
			for (int i = 0; i < data.length; i += STRIDE) {
				for (int k = 0; k < 3; k++) {
					low[k] = Math.min(low[k], data[i + k]);
					high[k] = Math.max(high[k], data[i + k]);
				}
			}
			cx = (low[0] + high[0]) / 2;
			cy = (low[1] + high[1]) / 2;
			cz = (low[2] + high[2]) / 2;
			float far = 0;
			for (int i = 0; i < data.length; i += STRIDE) {
				float x = data[i] - cx, y = data[i + 1] - cy, z = data[i + 2] - cz;
				far = Math.max(far, x * x + y * y + z * z);
			}
			radius = (float) Math.sqrt(far);
		}
		return this;
	}

	public boolean isEmpty() {
		return vertices == 0;
	}
}
