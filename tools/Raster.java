import com.magdrive_twist.client.render.Mesh;
import com.magdrive_twist.client.render.Painter;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** 게임 밖 미리보기용 소프트웨어 렌더러. 마인크래프트 엔티티 조명 식을 흉내 낸다. */
public class Raster implements Painter {
	static final int SS = 2;
	final int w, h;
	final float[] depth;
	final float[] color;
	final Matrix4f projection;
	BufferedImage cube, gloss, skin, cardFace, cardBack, chip, holo, yoyo, bali, pen, casino, metal;
	Vector3f light0 = new Vector3f(0.2f, 1f, -0.7f).normalize(), light1 = new Vector3f(-0.2f, 1f, 0.7f).normalize();
	float ambient = 0.4f;

	Raster(int width, int height, Matrix4f projection, int bg) throws Exception {
		w = width * SS;
		h = height * SS;
		depth = new float[w * h];
		color = new float[w * h * 3];
		this.projection = projection;
		for (int i = 0; i < w * h; i++) {
			depth[i] = Float.MAX_VALUE;
			float k = 1f - 0.45f * (i / w) / h;
			color[i * 3] = (bg >> 16 & 255) / 255f * k;
			color[i * 3 + 1] = (bg >> 8 & 255) / 255f * k;
			color[i * 3 + 2] = (bg & 255) / 255f * k;
		}
		String root = "src/main/resources/assets/magdrive_twist/textures/entity/";
		cube = ImageIO.read(new File(root + "cube.png"));
		gloss = ImageIO.read(new File(root + "gloss.png"));
		skin = ImageIO.read(new File("tools/preview_skin.png"));
		root = "src/main/resources/assets/cardistry_deck/textures/entity/";
		cardFace = ImageIO.read(new File(root + "cards_face.png"));
		cardBack = ImageIO.read(new File(root + "cards_back.png"));
		root = "src/main/resources/assets/trick_chip/textures/entity/";
		chip = ImageIO.read(new File(root + "chips.png"));
		holo = ImageIO.read(new File(root + "holo.png"));
		yoyo = ImageIO.read(new File("src/main/resources/assets/trick_yoyo/textures/entity/yoyo.png"));
		bali = ImageIO.read(new File("src/main/resources/assets/flipping_balisong/textures/entity/balisong.png"));
		pen = ImageIO.read(new File("src/main/resources/assets/trick_pen/textures/entity/pen.png"));
		casino = ImageIO.read(new File("src/main/resources/assets/trick_casino/textures/entity/casino.png"));
		metal = ImageIO.read(new File("src/main/resources/assets/trick_casino/textures/entity/metal.png"));
	}

	static String FINISH = System.getenv("FINISH");
	static int gear = System.getenv("GEAR") == null ? -1 : Integer.parseInt(System.getenv("GEAR"));

	/** 게임과 같은 기준으로 가벼운 모양을 고른다. LOD=0 이면 늘 본래 모양. */
	static final boolean LOD = !"0".equals(System.getenv("LOD"));

	@Override
	public float slack(Mesh mesh, Matrix4f m) {
		float s = Mesh.scale(m);
		return !LOD ? 0 : s < 1e-6f ? 1 : Math.max(1.6f / (Math.abs(projection.m11()) * 1080) * mesh.distance(m, s), .0008f * mesh.radius);
	}

	@Override
	public void draw(Mesh mesh, Matrix4f m, Texture texture, int tint, float power) {
		mesh = mesh.pick(slack(mesh, m));
		if (mesh.isEmpty()) {
			return;
		}
		if (texture == Texture.GLOVE || texture == Texture.BAND) {
			if (gear < 0) {
				return;
			}
			Mesh copy = new Mesh();
			for (int i = 0; i < mesh.vertices; i++) {
				int k = i * Mesh.STRIDE;
				float[] d = mesh.data;
				copy.vertex(d[k], d[k + 1], d[k + 2], d[k + 3], d[k + 4], d[k + 5], ((26 + gear) % 8 + d[k + 6]) / 8f, ((26 + gear) / 8 + d[k + 7]) / 16f, 1, 1, 1);
			}
			draw(copy, m, Texture.CASINO_FAR, tint, power);
			return;
		}
		if (FINISH != null && texture != Texture.SKIN && texture != Texture.METAL) {
			// 도색 미리보기: FINISH=무늬색,반사색,광택배율,금속
			String[] f = FINISH.split(",");
			if (texture == Texture.GLOSS) {
				tint = Integer.parseInt(f[1], 16);
				power = Math.min(1.1f, power * Float.parseFloat(f[2]) + .05f);
			} else if (texture != Texture.HOLO) {
				int b = Integer.parseInt(f[0], 16);
				tint = (tint >> 16 & 255) * (b >> 16 & 255) / 255 << 16 | (tint >> 8 & 255) * (b >> 8 & 255) / 255 << 8 | (tint & 255) * (b & 255) / 255;
				String keep = FINISH;
				FINISH = null;
				draw(mesh, m, texture, tint, power);
				draw(mesh, m, Texture.METAL, Integer.parseInt(f[1], 16), Float.parseFloat(f[3]));
				FINISH = keep;
				return;
			}
		}
		Matrix3f n = new Matrix3f(m).invert().transpose();
		float tr = (tint >> 16 & 255) / 255f, tg = (tint >> 8 & 255) / 255f, tb = (tint & 255) / 255f;
		boolean face = texture == Texture.CARD_FACE || texture == Texture.CARD_FACE_FAR, back = texture == Texture.CARD_BACK || texture == Texture.CARD_BACK_FAR;
		boolean yoyoTex = texture == Texture.YOYO || texture == Texture.YOYO_FAR, baliTex = texture == Texture.BALISONG || texture == Texture.BALISONG_FAR, casinoTex = texture == Texture.CASINO || texture == Texture.CASINO_FAR, penTex = texture == Texture.PEN || texture == Texture.PEN_FAR, chipTex = texture == Texture.CHIP || texture == Texture.CHIP_FAR;
		BufferedImage tex = texture == Texture.SKIN ? skin : texture == Texture.GLOSS ? gloss : texture == Texture.METAL ? metal : face ? cardFace : back ? cardBack : chipTex ? chip : yoyoTex ? yoyo : baliTex ? bali : penTex ? pen : casinoTex ? casino : texture == Texture.HOLO ? holo : cube;
		boolean add = texture == Texture.GLOSS || texture == Texture.METAL || texture == Texture.HOLO;
		boolean cull = add || face || back || chipTex || yoyoTex || baliTex || penTex || texture == Texture.CASINO;
		float[][] v = new float[4][];
		for (int q = 0; q < mesh.quads(); q++) {
			boolean clip = false;
			for (int k = 0; k < 4; k++) {
				int at = (q * 4 + k) * Mesh.STRIDE;
				float[] d = mesh.data;
				Vector4f p = new Vector4f(d[at], d[at + 1], d[at + 2], 1).mul(m);
				Vector3f nn = new Vector3f(d[at + 3], d[at + 4], d[at + 5]).mul(n).normalize();
				Vector4f c = new Vector4f(p).mul(projection);
				if (c.w <= 0.02f) {
					clip = true;
				}
				float light = Math.min(1f, (Math.max(0, light0.dot(nn)) + Math.max(0, light1.dot(nn))) * 0.6f + ambient);
				if (texture != Texture.SKIN && !add && power > 0) {
					light = light * (1 - power) + power;
				}
				float u = d[at + 6], vv = d[at + 7];
				if (texture == Texture.GLOSS || texture == Texture.METAL) {
					u = 0.5f + 0.49f * nn.x;
					vv = 0.5f - 0.49f * nn.y;
					light = 1;
				}
				if (texture == Texture.HOLO) {
					u = 1.7f * nn.x + 3.1f * u;
					vv = 1.3f * nn.y + 0.6f * vv;
					light = 1;
				}
				v[k] = new float[] {(c.x / c.w * 0.5f + 0.5f) * w, (0.5f - c.y / c.w * 0.5f) * h, c.z / c.w, 1 / c.w, u / c.w, vv / c.w,
						add ? power * tr : d[at + 8] * tr * light, add ? power * tg : d[at + 9] * tg * light, add ? power * tb : d[at + 10] * tb * light};
			}
			if (!clip) {
				tri(v[0], v[1], v[2], tex, add, cull);
				tri(v[0], v[2], v[3], tex, add, cull);
			}
		}
	}

	void tri(float[] a, float[] b, float[] c, BufferedImage tex, boolean add, boolean cull) {
		float area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
		if (Math.abs(area) < 1e-6f) {
			return;
		}
		if (cull && area > 0) {
			return; // 광택과 카드는 뒷면을 그리지 않는다 (게임의 층과 같다)
		}
		int x0 = Math.max(0, (int) Math.min(a[0], Math.min(b[0], c[0]))), x1 = Math.min(w - 1, (int) Math.max(a[0], Math.max(b[0], c[0])) + 1);
		int y0 = Math.max(0, (int) Math.min(a[1], Math.min(b[1], c[1]))), y1 = Math.min(h - 1, (int) Math.max(a[1], Math.max(b[1], c[1])) + 1);
		int tw = tex.getWidth(), th = tex.getHeight();
		for (int y = y0; y <= y1; y++) {
			for (int x = x0; x <= x1; x++) {
				float px = x + 0.5f, py = y + 0.5f;
				float wb = ((px - a[0]) * (c[1] - a[1]) - (py - a[1]) * (c[0] - a[0])) / area;
				float wc = ((b[0] - a[0]) * (py - a[1]) - (b[1] - a[1]) * (px - a[0])) / area;
				float wa = 1 - wb - wc;
				if (wa < -1e-5f || wb < -1e-5f || wc < -1e-5f) {
					continue;
				}
				float z = wa * a[2] + wb * b[2] + wc * c[2];
				int i = y * w + x;
				if (z < -1 || z > 1 || (add ? z > depth[i] + 1e-6f : z > depth[i])) {
					continue;
				}
				float iw = wa * a[3] + wb * b[3] + wc * c[3];
				float u = (wa * a[4] + wb * b[4] + wc * c[4]) / iw, v = (wa * a[5] + wb * b[5] + wc * c[5]) / iw;
				int argb = tex.getRGB(Math.floorMod((int) Math.floor(u * tw), tw), Math.floorMod((int) Math.floor(v * th), th));
				if ((argb >>> 24) < 26) {
					continue;
				}
				float r = (argb >> 16 & 255) / 255f * (wa * a[6] + wb * b[6] + wc * c[6]), g = (argb >> 8 & 255) / 255f * (wa * a[7] + wb * b[7] + wc * c[7]),
						bl = (argb & 255) / 255f * (wa * a[8] + wb * b[8] + wc * c[8]);
				if (add) {
					color[i * 3] += r;
					color[i * 3 + 1] += g;
					color[i * 3 + 2] += bl;
				} else {
					depth[i] = z;
					color[i * 3] = r;
					color[i * 3 + 1] = g;
					color[i * 3 + 2] = bl;
				}
			}
		}
	}

	BufferedImage image() {
		BufferedImage out = new BufferedImage(w / SS, h / SS, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < h / SS; y++) {
			for (int x = 0; x < w / SS; x++) {
				float r = 0, g = 0, b = 0;
				for (int k = 0; k < SS * SS; k++) {
					int i = ((y * SS + k / SS) * w + x * SS + k % SS) * 3;
					r += Math.min(1, color[i]);
					g += Math.min(1, color[i + 1]);
					b += Math.min(1, color[i + 2]);
				}
				float s = 255f / (SS * SS);
				out.setRGB(x, y, (int) (r * s) << 16 | (int) (g * s) << 8 | (int) (b * s));
			}
		}
		return out;
	}
}
