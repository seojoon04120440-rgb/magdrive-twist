import com.magdrive_twist.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 모드 아이콘: 자석이 보이게 살짝 벌어진 채 한 층이 도는 큐브. */
public class PreviewIcon {
	public static void main(String[] a) throws Exception {
		Raster r = new Raster(256, 256, new Matrix4f().perspective((float) Math.toRadians(30), 1, 0.1f, 100), 0x232A36);
		CubeLook look = new CubeLook().progress(27.42f);
		look.explode = 0.09f;
		look.glow = 1;
		CubeDrawer.draw(r, new Matrix4f().translate(0, -0.05f, -10.2f).rotateX((float) Math.toRadians(30)).rotateY((float) Math.toRadians(-38)), look);
		BufferedImage out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setPaint(new TexturePaint(r.image(), new Rectangle(0, 0, 256, 256)));
		g.fillRoundRect(0, 0, 256, 256, 56, 56);
		ImageIO.write(out, "png", new File(a[0]));
	}
}
