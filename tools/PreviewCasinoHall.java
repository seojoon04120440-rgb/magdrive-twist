import com.magdrive_twist.client.render.Mesh;
import com.magdrive_twist.client.render.Painter;
import com.trick_casino.client.render.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 건물 전체를 게임 밖에서 그린다: 출력 블록목록 눈xyz 방향 기울기 [천장높이] */
public class PreviewCasinoHall {
	record B(int x, int y, int z, String name, Map<String, String> p) {
	}

	public static void main(String[] a) throws Exception {
		float ex = Float.parseFloat(a[2]), ey = Float.parseFloat(a[3]), ez = Float.parseFloat(a[4]), yaw = Float.parseFloat(a[5]), pitch = Float.parseFloat(a[6]);
		int cut = a.length > 7 ? Integer.parseInt(a[7]) : 99;
		Raster r = new Raster(960, 560, new Matrix4f().perspective((float) Math.toRadians(68), 960f / 560, .1f, 300), 0x9CC0F0);
		r.ambient = .55f;
		Matrix4f view = new Matrix4f().rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(yaw + 180)).translate(-ex, -ey, -ez);
		Map<Long, B> all = new HashMap<>();
		for (String line : Files.readAllLines(Path.of(a[1]))) {
			String[] s = line.split(" ");
			Map<String, String> p = new HashMap<>();
			if (!s[4].equals("-")) {
				for (String kv : s[4].split(",")) {
					p.put(kv.split("=")[0], kv.split("=")[1]);
				}
			}
			B b = new B(Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2]), s[3], p);
			if (b.y < cut) {
				all.put(key(b.x, b.y, b.z), b);
			}
		}
		Set<String> decor = new HashSet<>(Arrays.asList(Decor.NAMES));
		Map<String, Mesh> cubes = new HashMap<>();
		Map<String, Sculpt> built = new HashMap<>();
		int[][] dirs = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
		for (B b : all.values()) {
			String id = b.name.substring(b.name.indexOf(':') + 1);
			if (b.name.startsWith("trick_casino") && (decor.contains(id) || id.equals("landmark") || id.equals("dealer_table"))) {
				String f = b.p.getOrDefault("facing", "north");
				float turn = f.equals("north") ? 0 : f.equals("east") ? -90 : f.equals("south") ? 180 : 90;
				Matrix4f m = new Matrix4f(view).translate(b.x + .5f, b.y, b.z + .5f).rotateY((float) Math.toRadians(turn));
				if (id.equals("landmark")) {
					LandmarkDrawer.draw(r, m, Integer.parseInt(b.p.get("kind")), 60, true);
				} else if (id.equals("dealer_table")) {
					TableDrawer.draw(r, m, 0, 0, true, 0xFFFFFF);
				} else {
					built.computeIfAbsent(id, Decor::build).draw(r, m, true, 0xFFFFFF, 0xFFFFFF, 1);
				}
				continue;
			}
			String tex = id + (b.p.containsKey("part") ? "_" + b.p.get("part") : "");
			File file = new File("src/main/resources/assets/trick_casino/textures/block/" + tex.replace("marble_stairs", "dark_marble") + ".png");
			int color = id.contains("glass") ? id.startsWith("red") ? 0xC03028 : 0xF09030 : id.contains("chest") ? 0x9A6A28 : id.contains("cogwheel") ? 0xA08050 : id.contains("cobweb") ? 0xE0E0E0 : 0x8A6A4A;
			if (id.equals("cobweb")) {
				continue;
			}
			Mesh mesh = cubes.computeIfAbsent(file.exists() ? file.getPath() : "#" + color, k -> new Mesh());
			float h = id.contains("stairs") ? .75f : id.contains("seat") ? .5f : 1f;
			for (int[] d : dirs) {
				B n = all.get(key(b.x + d[0], b.y + d[1], b.z + d[2]));
				if (n != null && h == 1f && !decor.contains(n.name.substring(n.name.indexOf(':') + 1)) && !n.name.contains("landmark") && !n.name.contains("table") && !n.name.contains("stairs") && !n.name.contains("seat") && !n.name.contains("cobweb")) {
					continue;
				}
				face(mesh, b.x, b.y, b.z, d, h, file.exists() ? 0xFFFFFF : color);
			}
		}
		for (var e : cubes.entrySet()) {
			BufferedImage flat = new BufferedImage(1, 1, 2);
			flat.setRGB(0, 0, 0xFFFFFFFF);
			r.cube = e.getKey().startsWith("#") ? flat : ImageIO.read(new File(e.getKey()));
			r.draw(e.getValue(), view, Painter.Texture.CUBE, 0xFFFFFF, 0f);
		}
		ImageIO.write(r.image(), "png", new File(a[0]));
	}

	static long key(int x, int y, int z) {
		return x * 1000000L + y * 1000L + z;
	}

	static void face(Mesh m, int x, int y, int z, int[] d, float h, int c) {
		float[][] v;
		if (d[1] != 0) {
			float Y = d[1] > 0 ? y + h : y;
			v = new float[][] {{x, Y, z, 0, 0}, {x, Y, z + 1, 0, 1}, {x + 1, Y, z + 1, 1, 1}, {x + 1, Y, z, 1, 0}};
		} else if (d[0] != 0) {
			float X = d[0] > 0 ? x + 1 : x;
			v = new float[][] {{X, y, z, 0, 1}, {X, y + h, z, 0, 0}, {X, y + h, z + 1, 1, 0}, {X, y, z + 1, 1, 1}};
		} else {
			float Z = d[2] > 0 ? z + 1 : z;
			v = new float[][] {{x, y, Z, 0, 1}, {x, y + h, Z, 0, 0}, {x + 1, y + h, Z, 1, 0}, {x + 1, y, Z, 1, 1}};
		}
		for (float[] p : v) {
			m.vertex(p[0], p[1], p[2], d[0], d[1], d[2], p[3] * .999f, p[4] * .999f, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
		}
	}
}
