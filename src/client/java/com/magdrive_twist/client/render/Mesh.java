package com.magdrive_twist.client.render;

import java.util.Arrays;

/** 사각형 메시. 정점 하나 = x y z nx ny nz u v r g b (11개). */
public final class Mesh {
	public static final int STRIDE = 11;
	public float[] data = new float[STRIDE * 64];
	public int vertices;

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
		return this;
	}

	public boolean isEmpty() {
		return vertices == 0;
	}
}
