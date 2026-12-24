import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

public class PreviewDecor {
	public static void main(String[] a) throws Exception {
		int cols = 8, rows = (Decor.NAMES.length + 7) / 8, w = 300, h = 300;
		java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(cols * w, rows * h, 1);
		int total = 0;
		for (int i = 0; i < Decor.NAMES.length; i++) {
			String n = Decor.NAMES[i];
			Raster r = new Raster(w, h, new Matrix4f().perspective(.55f, 1, .1f, 100), 0x6A7488);
			Sculpt s = Decor.build(n);
			total += s.base.quads();
			float[] lo = {9, 9, 9}, hi = {-9, -9, -9};
			for (int v = 0; v < s.base.vertices; v++) {
				for (int k = 0; k < 3; k++) {
					float x = s.base.data[v * com.magdrive_twist.client.render.Mesh.STRIDE + k];
					lo[k] = Math.min(lo[k], x);
					hi[k] = Math.max(hi[k], x);
				}
			}
			float size = Math.max(hi[1] - lo[1], Math.max(hi[0] - lo[0], hi[2] - lo[2]));
			Matrix4f m = new Matrix4f().translate(0, 0, -size * 2.35f).rotateX(.28f).rotateY((float) Math.PI + .5f).translate(-(lo[0] + hi[0]) / 2, -(lo[1] + hi[1]) / 2, -(lo[2] + hi[2]) / 2);
			s.draw(r, m, true, 0xFFFFFF, 0xFFFFFF, 1);
			java.awt.Graphics2D g = out.createGraphics();
			g.drawImage(r.image(), i % cols * w, i / cols * h, null);
			g.drawString(n + " " + s.base.quads(), i % cols * w + 6, i / cols * h + 14);
		}
		ImageIO.write(out, "png", new File(a[0]));
		System.err.println("quads " + total);
	}
}
