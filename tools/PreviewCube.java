import com.magdrive_twist.client.render.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

public class PreviewCube {
	public static void main(String[] args) throws Exception {
		CubeLook[] looks = {new CubeLook().progress(35), new CubeLook().progress(0), new CubeLook().progress(21.45f), new CubeLook().progress(27.4f), new CubeLook().progress(35), new CubeLook().progress(12)};
		looks[4].explode = 0.42f;
		looks[4].glow = 1f;
		looks[5].highDetail = false;
		BufferedImage sheet = new BufferedImage(1260, 840, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 6; i++) {
			Raster r = new Raster(420, 420, new Matrix4f().perspective((float) Math.toRadians(32), 1, 0.1f, 100), 0x4A5568);
			Matrix4f m = new Matrix4f().translate(0, 0, i == 4 ? -12.5f : -8.6f).rotateX((float) Math.toRadians(i == 1 ? -28 : 30)).rotateY((float) Math.toRadians(-36));
			CubeDrawer.draw(r, m, looks[i]);
			sheet.getGraphics().drawImage(r.image(), i % 3 * 420, i / 3 * 420, null);
		}
		ImageIO.write(sheet, "png", new File(args[0]));
		int q = 0, ql = 0;
		for (int i = 0; i < 26; i++) {
			q += CubeMesh.HIGH.shell[i].quads();
			ql += CubeMesh.LOW.shell[i].quads();
		}
		System.out.println("shell quads high=" + q + " low=" + ql + " inner=" + CubeMesh.HIGH.inner[0].quads() + " core=" + CubeMesh.HIGH.core.quads());
	}
}
