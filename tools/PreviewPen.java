import com.trick_pen.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 펜 모델 미리보기. */
public class PreviewPen {
	public static void main(String[] a) throws Exception {
		int w = 560, h = 380, cols = 3;
		BufferedImage sheet = new BufferedImage(cols * w, 3 * h, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 9; i++) {
			Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(30), w / (float) h, 0.02f, 80), i % 2 == 0 ? 0x7FA6C8 : 0x46505C);
			Matrix4f m = new Matrix4f();
			if (i < 3) {
				m.translate(0, 0, -14f).rotateX(-0.2f).rotateZ(-1.15f).rotateY(0.5f);
			} else {
				m.translate(0, 0, -5.2f).rotateX(-0.25f).rotateZ(-0.95f).rotateY(0.6f).translate(0, i < 6 ? -2.6f : 2.9f, 0);
			}
			PenDrawer.draw(r, m, i % 3, i >= 6 ? 0.8f : 0f, true);
			((Graphics2D) sheet.getGraphics()).drawImage(r.image(), i % cols * w, i / cols * h, null);
		}
		PenMesh p = PenMesh.of(1, true);
		System.out.println("quads " + (p.body.quads() + p.rubber.quads() + p.metal.quads()));
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
