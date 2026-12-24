import com.trick_casino.client.render.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 조커 카드와 더미의 아이콘(128px). 두 가지 배경으로 그려 투명도를 뽑는다. */
public class PreviewKitIcon {
	public static void main(String[] a) throws Exception {
		int n = 512;
		BufferedImage[] shot = new BufferedImage[2];
		for (int i = 0; i < 2; i++) {
			Raster r = new Raster(n, n, new Matrix4f().perspective(.45f, 1, .1f, 100), i == 0 ? 0x101010 : 0xF0F0F0);
			if (a[1].equals("joker")) {
				JokerDrawer.card(r, new Matrix4f().translate(0, 0, -4.05f).rotateZ(.14f).rotateY((float) Math.PI + .28f), 1, true);
			} else {
				DummyDrawer.draw(r, new Matrix4f().translate(0, -1.12f, -5.4f).rotateX(.12f).rotateY((float) Math.PI + .35f), -.10f, 0, 0, 0, "777", 0, true, true);
			}
			shot[i] = r.image();
		}
		BufferedImage out = new BufferedImage(n, n, 2);
		int[] back0 = new int[n], back1 = new int[n];
		for (int y = 0; y < n; y++) {
			back0[y] = shot[0].getRGB(0, y) & 255;
			back1[y] = shot[1].getRGB(0, y) & 255;
			for (int x = 0; x < n; x++) {
				int p = shot[0].getRGB(x, y), q = shot[1].getRGB(x, y);
				float alpha = 1 - Math.max(0, Math.min(1, ((q >> 8 & 255) - (p >> 8 & 255)) / (float) Math.max(1, back1[y] - back0[y])));
				if (alpha > .02f) {
					int c = Math.round(alpha * 255) << 24;
					for (int s = 16; s >= 0; s -= 8) {
						c |= Math.max(0, Math.min(255, Math.round(((p >> s & 255) - back0[y] * (1 - alpha)) / alpha))) << s;
					}
					out.setRGB(x, y, c);
				}
			}
		}
		ImageIO.write(out, "png", new File(a[0]));
	}
}
