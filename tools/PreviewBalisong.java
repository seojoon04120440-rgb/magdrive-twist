import com.flipping_balisong.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 발리송 모델 미리보기. */
public class PreviewBalisong {
	public static void main(String[] a) throws Exception {
		int w = 460, h = 420, cols = 4;
		BufferedImage sheet = new BufferedImage(cols * w, 3 * h, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 12; i++) {
			Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(30), w / (float) h, 0.02f, 80), i % 2 == 0 ? 0x7FA6C8 : 0x46505C);
			Matrix4f m = new Matrix4f();
			float s = 0, b = 0, glow = 0;
			if (i < 4) {
				m.translate(0.2f, 0.3f, -19f).rotateX(-0.25f).rotateY(0.35f).rotateZ(0.72f);
			} else if (i < 8) {
				m.translate(0, i < 6 ? -1.2f : 0.2f, i < 6 ? -8.5f : -5.5f).rotateX(-0.45f).rotateY(i % 2 == 0 ? 0.55f : -0.7f).rotateZ(i % 2 == 0 ? 0.6f : -0.5f);
				if (i >= 6) {
					m.translate(0, i == 6 ? -4.2f : 0.6f, 0);
				}
			} else {
				float[][] f = {{180, 180}, {0, 150}, {70, 180}, {0, 0}};
				s = f[i - 8][0];
				b = f[i - 8][1];
				glow = i == 11 ? 1 : 0;
				m.translate(0, i == 8 ? -1.6f : 0, i == 8 ? -12 : -18f).rotateX(-0.3f).rotateY(0.4f).rotateZ(0.6f);
			}
			BalisongDrawer.draw(r, m, i % 4, (float) Math.toRadians(s), (float) Math.toRadians(b), glow, true);
			((Graphics2D) sheet.getGraphics()).drawImage(r.image(), i % cols * w, i / cols * h, null);
		}
		System.out.println("quads " + (BalisongMesh.of(0, true).safe.quads() * 2 + BalisongMesh.of(0, true).blade.quads() + BalisongMesh.of(0, true).hardware.quads() * 2));
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
