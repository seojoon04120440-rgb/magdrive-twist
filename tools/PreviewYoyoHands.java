import com.cardistry_deck.client.anim.*;
import com.trick_yoyo.client.anim.*;
import com.trick_yoyo.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 요요 1인칭 미리보기. */
public class PreviewYoyoHands {
	static BufferedImage sheet;
	static int n, cols = 5, w = 420, h = 236;

	static void shot(String label, CardPose pose, int finish, float flick, float angle, int lead) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		YoyoHands.Scene s = new YoyoHands.Scene();
		s.look.finish = finish;
		s.look.angle = angle;
		s.look.rpm = finish % 2 == 0 ? 0 : 0.3f;
		s.flick = flick;
		YoyoHands.draw(r, new Matrix4f(), pose, s, lead, false, true, -1);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int finish, float... at) throws Exception {
		for (float t : at) {
			shot(name + " " + t, m.hands(t / m.ticks), finish, 0, t, 0);
		}
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 9 * h, BufferedImage.TYPE_INT_RGB);
		for (int i = 0; i < 3; i++) {
			shot("idle flick " + i * 0.5f, YoyoPose.hands(), i, i * 0.5f, i, 0);
		}
		shot("left", YoyoPose.mirror(YoyoPose.hands()), 3, 0, 1, 1);
		CardPose hold = YoyoPose.hold(YoyoPose.hands());
		YoyoMotions.holding(hold, YoyoPose.body(), 0, 1, 0);
		shot("hold+prop", hold, 0, 0, 0, 0);
		for (float t : new float[] {0.12f, 0.3f, 0.42f, 0.55f, 0.8f}) {
			CardPose p = YoyoPose.hands();
			YoyoMotions.gravityPull(p, YoyoPose.body(), t);
			shot("gravity " + t, p, 2, 0, t * 20, 0);
		}
		motion("pass", YoyoMotions.PASS, 0, 1.5f, 2, 4.2f, 8, 11);
		motion("sweep", YoyoMotions.SWEEP, 1, 1.6f, 2.4f, 6.5f, 9.6f, 13);
		motion("break", YoyoMotions.BREAK, 2, 2.4f, 7.4f, 9.2f, 10.8f, 17);
		motion("throw", YoyoMotions.THROW, 3, 2.2f, 3f, 5f, 8f);
		motion("loop", YoyoMotions.LOOP, 0, 10);
		motion("bind", YoyoMotions.BIND, 1, 0, 1.4f, 3.2f, 6f, 7f);
		motion("star", YoyoMotions.STAR_BIND, 2, 3, 5, 9, 12, 16, 20, 23, 28, 31, 36);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
