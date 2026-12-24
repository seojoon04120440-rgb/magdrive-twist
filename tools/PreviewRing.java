import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 배틀 링 미리보기: 쉼, 셈, 진행, 결과, 1:1 */
public class PreviewRing {
	public static void main(String[] a) throws Exception {
		int w = 640, h = 420;
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * 3, h * 2, 1);
		Sculpt stand = Decor.build("battle_ring").done();
		float[] posts = {0, 0, 0, .5f, 0, 0, -.5f, 0};
		for (int i = 0; i < 6; i++) {
			Raster r = new Raster(w, h, new Matrix4f().perspective(1.0f, w / (float) h, .1f, 100), 0x3A4050);
			boolean far = i == 5, idle = i == 0;
			Matrix4f m = new Matrix4f().translate(0, idle ? -1.5f : far ? -2.5f : -5.6f, idle ? -4 : far ? -17 : -5.2f).rotateX(far ? .25f : idle ? .1f : -.12f).rotateY((float) Math.PI + .25f);
			stand.draw(r, m, true, 0xFFFFFF, 0, 0);
			int state = i == 0 ? 0 : i == 1 ? 1 : i == 3 ? 3 : 2;
			RingDrawer.draw(r, m, state, i == 1 ? 24 : i == 3 ? 60 : 700, idle ? 0 : i == 1 ? .8f : 1, i == 4, new int[] {i == 4 ? 4820 : 23750, 3960}, new int[] {47, 3}, 4, 31240, 3, posts, 20, true);
			all.getGraphics().drawImage(r.image(), i % 3 * w, i / 3 * h, null);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
