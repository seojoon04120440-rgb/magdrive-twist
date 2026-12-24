import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 더미, 조커 카드, 진열대. 인자 = dummy | joker | stand */
public class PreviewKit {
	public static void main(String[] a) throws Exception {
		int w = 420, h = 560, n = a[1].equals("stand") ? 12 : 5;
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * Math.min(6, n), h * ((n + 5) / 6), 1);
		for (int i = 0; i < n; i++) {
			Raster r = new Raster(w, h, new Matrix4f().perspective(.6f, w / (float) h, .1f, 100), 0x5A6070);
			switch (a[1]) {
				case "dummy" -> DummyDrawer.draw(r, new Matrix4f().translate(0, -1.05f, i == 4 ? -2.6f : -4.6f).rotateX(.12f).rotateY((float) Math.PI + new float[] {.35f, -.5f, .2f, 1.4f, .1f}[i]), i == 1 ? .4f : 0, i == 2 ? .3f : 0, i == 2 ? 1.2f : 0, i == 1 ? 1 : 0, new String[] {"128", "24", "8.5", "1370", "96"}[i], new int[] {12, 3, 1, 45, 7}[i], i == 3, true);
				case "joker" -> JokerDrawer.card(r, new Matrix4f().translate(0, 0, -3.6f).rotateY((float) Math.PI + new float[] {0, .5f, -.6f, 2.6f, 1.2f}[i]), 1, true);
				default -> {
					Matrix4f m = new Matrix4f().translate(0, -1.2f, -4.4f).rotateX(.18f).rotateY((float) Math.PI + .4f);
					Decor.build("display_stand").draw(r, m, true, 0xFFFFFF, 0xFFFFFF, 1);
					StandDrawer.draw(r, m, i % 6 + 1, i % 6 == 5 ? 1 : 2, i < 6 ? 70 : new float[] {248, 170, 40, 180, 125, 100}[i - 6], true);
				}
			}
			all.getGraphics().drawImage(r.image(), i % 6 * w, i / 6 * h, null);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
