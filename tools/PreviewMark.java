import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 큰 상징물 하나씩. 인자 = 번호들 */
public class PreviewMark {
	public static void main(String[] a) throws Exception {
		int n = a.length - 1, w = 480, h = 420;
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * n, h, 1);
		for (int i = 0; i < n; i++) {
			int kind = Integer.parseInt(a[1 + i]);
			Raster r = new Raster(w, h, new Matrix4f().perspective(.9f, w / (float) h, .1f, 100), 0x3A4050);
			Matrix4f m = new Matrix4f().translate(0, kind == 10 ? 1.5f : kind == 14 ? -1 : kind == 15 ? -5 : -3f, kind == 14 ? -2 : -11f).rotateX(kind == 14 ? -.7f : .05f).rotateY((float) Math.PI + .2f);
			LandmarkDrawer.draw(r, m, kind, 160, true);
			all.getGraphics().drawImage(r.image(), i * w, 0, null);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
