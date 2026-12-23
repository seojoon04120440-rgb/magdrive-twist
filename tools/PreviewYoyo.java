import com.trick_yoyo.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;
import org.joml.*;

/** 요요 모델 미리보기. */
public class PreviewYoyo {
	public static void main(String[] a) throws Exception {
		int w = 460, h = 380, cols = 4;
		BufferedImage sheet = new BufferedImage(cols * w, 3 * h, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 12; i++) {
			Raster r = new Raster(w, h, new Matrix4f().perspective((float) java.lang.Math.toRadians(34), w / (float) h, 0.02f, 50), i < 4 ? 0x46505C : i < 8 ? 0x7FA6C8 : 0x2E343C);
			YoyoDrawer.Look look = new YoyoDrawer.Look();
			look.finish = i % 4;
			look.bearing = i % 2;
			Matrix4f m = new Matrix4f().translate(0, 0, i < 8 ? -4.4f : -7f);
			if (i < 4) {
				m.rotateX(0.35f).rotateY(-0.65f);
			} else if (i < 8) {
				look.rpm = i % 2 == 0 ? 0.3f : 0.8f;
				look.glow = 0.4f;
				m.rotateX(0.25f).rotateY(i < 6 ? 0.9f : 1.45f);
			} else {
				look.explode = 0.35f + 0.3f * (i - 8);
				m.rotateX(0.3f).rotateY(0.85f);
			}
			YoyoDrawer.draw(r, m, look);
			if (i >= 4 && i < 8) {
				List<Vector3f> line = new ArrayList<>();
				for (int k = 0; k <= 14; k++) {
					line.add(new Vector3f(0.10f * (float) java.lang.Math.sin(k * 0.4f), 0.14f + k * 0.12f, 0));
				}
				YoyoDrawer.string(r, m, line, 0.028f, look.finish, true, 0);
			}
			Graphics2D g = (Graphics2D) sheet.getGraphics();
			g.drawImage(r.image(), i % cols * w, i / cols * h, null);
		}
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
