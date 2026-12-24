import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 1.12.0 의 보스와 부하: golem | puppeteer | joker | minions  뒤에 동작:시각:돌린각도 들 */
public class PreviewBoss {
	public static void main(String[] a) throws Exception {
		int n = a.length - 2, w = 400, h = 480, cols = 6;
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * Math.min(cols, n), h * ((n + cols - 1) / cols), 1);
		for (int i = 0; i < n; i++) {
			String[] s = a[2 + i].split(":");
			int move = Integer.parseInt(s[0]);
			float t = Float.parseFloat(s[1]), yaw = Float.parseFloat(s[2]), age = 20 + t;
			boolean golem = a[1].equals("golem");
			Raster r = new Raster(w, h, new Matrix4f().perspective(.7f, w / (float) h, .1f, 100), 0x5A6070);
			Matrix4f m = new Matrix4f().rotateX(.12f).translate(0, golem ? -2.2f : -1.75f, golem ? -7.4f : a[1].equals("minions") ? -4f : -5.4f).rotateY((float) Math.toRadians(180 + yaw));
			switch (a[1]) {
				case "golem" -> CubeGolemDrawer.draw(r, m, CubeGolemDrawer.pose(1, 0, move, t, age), move, t, 0, 0, age, i % 2 == 0 ? 1 : .4f, 1, true);
				case "puppeteer" -> PerformerDrawer.draw(r, m, 0, PerformerDrawer.pose(0, 1, 0, move, t, age), move, t, 0, 0, 0, 0, age, 1, true);
				case "joker" -> PerformerDrawer.draw(r, m, 1, PerformerDrawer.pose(1, 1, 0, move, t, age), move, t, move > 5 && move < 12 ? move - 5 : 0, move == 14 || move == 0 && i > 1 ? 1 : 0, 0, 0, age, 1, true);
				default -> {
					if (move == 9) {
						CubeGolemDrawer.cubelet(r, m, i * 31, 0, 0, i % 2 == 0 ? 1 : .7f, 0, age, true);
					} else if (move == 8) {
						PerformerDrawer.surprise(r, m, t, age, true);
					} else {
						PuppetDrawer.draw(r, m, PuppetDrawer.pose(1, move == 0 ? 1 : 0, move, t, age), i, 0, 0, age, 0, true);
					}
				}
			}
			all.getGraphics().drawImage(r.image(), i % cols * w, i / cols * h, null);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
