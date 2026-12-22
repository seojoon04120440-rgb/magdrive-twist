import com.magdrive_twist.client.anim.*;
import com.magdrive_twist.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

public class PreviewHands {
	static BufferedImage sheet;
	static int n;

	static void shot(String label, HandPose pose, CubeLook look, Fingers f, boolean left) throws Exception {
		int w = 420, h = 236;
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		FirstPersonDrawer.draw(r, new Matrix4f(), pose, look, f, false, true, left, false);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % 4 * w, n / 4 * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % 4 * w + 6, n / 4 * h + 14);
		n++;
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(1680, 236 * 6, BufferedImage.TYPE_INT_RGB);
		Fingers f = new Fingers();
		HandPose home = HandPose.home();
		shot("home", home.copy(), new CubeLook().progress(20), f, true);
		float last = 20;
		for (float s : new float[] {20.3f, 20.6f, 20.9f, 21.3f, 21.7f, 22.4f, 22.9f}) {
			CubeLook look = new CubeLook();
			for (float k = last; k <= s + 1e-4; k += 0.02f) {
				look.progress(k).resolve();
				f.update(look, 0.03f);
			}
			last = s;
			shot("OLL " + s, home.copy(), new CubeLook().progress(s), f, true);
		}
		Motion[] motions = {Motions.R_CUT, Motions.U_FLICK, Motions.DOUBLE_FLICK};
		for (Motion m : motions) {
			for (float p : new float[] {0.18f, m.impact, 0.58f, 0.8f}) {
				HandPose q = HandPose.home();
				m.applyHands(q, p);
				CubeLook look = new CubeLook().progress(12);
				look.spinLayer = 1;
				look.spinDegrees = p > 0.2f && p < 0.6f ? -40 : 0;
				shot("hit p=" + p, q, look, new Fingers(), true);
			}
		}
		for (float t : new float[] {3, 16, 23.2f, 24.4f}) {
			HandPose q = HandPose.home();
			Motions.CFOP.applyHands(q, t / 33f);
			shot("cfop t=" + t, q, new CubeLook().progress(com.magdrive_twist.cube.CfopTimeline.solveProgress(t)), new Fingers(), true);
		}
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
