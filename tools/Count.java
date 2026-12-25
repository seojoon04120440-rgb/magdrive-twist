import com.magdrive_twist.client.render.*;
import com.trick_casino.client.render.*;
import java.nio.file.*;
import java.util.*;
import org.joml.Matrix4f;

/** 모델마다 한 번 그릴 때 보내는 사각형 수를 세고, CPU 시간을 잰다. 인자로 건물 덤프(/tmp/x.txt)를 주면 가구 면 수도 센다. */
public class Count {
	static int body, gloss, calls;
	static float sink;
	static final float[] OUT = new float[1 << 22];
	static final Painter PAINTER = (mesh, m, texture, tint, power) -> {
		if (mesh.isEmpty()) return;
		calls++;
		if (texture == Painter.Texture.GLOSS || texture == Painter.Texture.METAL || texture == Painter.Texture.HOLO) gloss += mesh.quads(); else body += mesh.quads();
	};

	static void one(String name, java.util.function.BiConsumer<Painter, Boolean> run) {
		StringBuilder line = new StringBuilder(String.format("%-14s", name));
		for (boolean fine : new boolean[] {true, false}) {
			body = gloss = calls = 0;
			run.accept(PAINTER, fine);
			line.append(String.format("  %s body %6d gloss %6d calls %4d", fine ? "near" : "far ", body, gloss, calls));
		}
		System.out.println(line);
	}

	public static void main(String[] a) throws Exception {
		Matrix4f m = new Matrix4f();
		one("soldier", (p, f) -> SoldierDrawer.draw(p, m, SoldierDrawer.pose(1, 1, 0, 0, 0), 12, 1, 0, 0, 1, f, 0xFFFFFF));
		one("chip golem", (p, f) -> GolemDrawer.draw(p, m, GolemDrawer.pose(1, 0, 0, 0, 0), 1, 0, 0, 0, 0, 1, f));
		one("dice", (p, f) -> DiceDrawer.draw(p, new Matrix4f(), m, .5f, 0, f, 0xFFFFFF));
		one("mimic", (p, f) -> MimicDrawer.draw(p, new Matrix4f(), 0, 0, 1, 0, 0, new int[] {0, 5, 2}, 0, true, f));
		one("dealer", (p, f) -> DealerDrawer.draw(p, m, DealerDrawer.pose(1, 0, 0, 0, 0), 1, 0, 0, 0, 1, f, 0xFFFFFF));
		one("vault", (p, f) -> VaultDrawer.draw(p, m, VaultDrawer.pose(1, 0, 0, 0, 0), 0, 0, 0, 0, 0, 1, f));
		one("conductor", (p, f) -> ConductorDrawer.draw(p, m, ConductorDrawer.pose(1, 0, 0, 0, 0), 0, 0, 0, 1, f));
		one("cube golem", (p, f) -> CubeGolemDrawer.draw(p, m, CubeGolemDrawer.pose(1, 0, 0, 0, 0), 0, 0, 0, 0, 0, 1, 1, f));
		one("puppeteer", (p, f) -> PerformerDrawer.draw(p, m, 0, PerformerDrawer.pose(0, 1, 0, 0, 0, 0), 0, 0, 0, 0, 0, 0, 0, 1, f));
		one("joker", (p, f) -> PerformerDrawer.draw(p, m, 1, PerformerDrawer.pose(1, 1, 0, 0, 0, 0), 0, 0, 1, 0, 0, 0, 0, 1, f));
		one("joker ring", (p, f) -> PerformerDrawer.draw(p, m, 1, PerformerDrawer.pose(1, 1, 0, 0, 0, 0), 0, 0, 1, 1, 0, 0, 0, 1, f));
		one("cubelet", (p, f) -> CubeGolemDrawer.cubelet(p, new Matrix4f(), 7, 0, 0, 1, 0, 0, f));
		one("puppet", (p, f) -> PuppetDrawer.draw(p, m, PuppetDrawer.pose(1, 1, 0, 0, 0), 1, 0, 0, 0, 0, f));
		one("train", (p, f) -> TrainDrawer.draw(p, m, 0, 1, true, f));
		one("ring", (p, f) -> RingDrawer.draw(p, m, 2, 300, 1, false, new int[] {23456, 0}, new int[] {30, 0}, 3, 0, 0, new float[8], 0, f));
		one("table", (p, f) -> TableDrawer.draw(p, m, 0, 1, f, 0xFFFFFF));
		for (int k = 0; k < LandmarkDrawer.KINDS; k++) {
			int kind = k;
			one("landmark " + k, (p, f) -> LandmarkDrawer.draw(p, m, kind, 160, f));
		}
		CubeLook look = new CubeLook();
		one("cube", (p, f) -> { look.highDetail = f; CubeDrawer.draw(p, m, look); });
		Map<String, Integer> quads = new HashMap<>();
		for (int i = 0; i < a.length; i++) {
			Map<String, Integer> count = new HashMap<>();
			for (String line : Files.readAllLines(Path.of(a[i]))) count.merge(line.split(" ")[3].replace("trick_casino:", ""), 1, Integer::sum);
			long total = 0;
			List<String> rows = new ArrayList<>();
			for (String n : Decor.NAMES) if (count.containsKey(n)) {
				Sculpt s = Decor.build(n);
				int q = s.base.quads() + s.glow.quads(), all = q * count.get(n);
				total += all;
				rows.add(String.format("%9d  %s %d x %d", all, n, count.get(n), q));
			}
			rows.sort(Comparator.reverseOrder());
			System.out.println("== " + a[i] + " total " + total);
			rows.stream().limit(16).forEach(System.out::println);
		}
	}
}
