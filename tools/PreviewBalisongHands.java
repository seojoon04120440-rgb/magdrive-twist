import com.cardistry_deck.client.anim.*;
import com.flipping_balisong.client.anim.*;
import com.flipping_balisong.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 발리송 1인칭 미리보기: idle = 플립 대본, attack = 동작. */
public class PreviewBalisongHands {
	static BufferedImage sheet;
	static int n, cols = 6, w = 400, h = 225;

	static void shot(String label, CardPose pose, Flip.Knife k, int finish, float glow, int lead) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		BalisongHands.draw(r, new Matrix4f(), pose, k, lead, finish, glow, false, true);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void idle(String name, Flip flip, int finish, int count) throws Exception {
		Flip.Play play = flip.from(Flip.rest());
		for (int i = 0; i < count; i++) {
			float t = flip.ticks * (i + 0.5f) / count;
			shot(name + String.format(" %.1f", t), BalisongMotions.hands(), play.at(t), finish, 0, 0);
		}
	}

	static void motion(String name, CardMotion m, Flip flip, int finish, float... at) throws Exception {
		Flip.Play play = flip.from(Flip.rest());
		for (float t : at) {
			CardPose p = m.hands(t / m.ticks);
			shot(name + " " + t, p, play.at(t), finish, p.get(CardPose.GLOW), 0);
		}
	}

	static void attacks() throws Exception {
		motion("y2k", BalisongMotions.Y2K, Flips.Y2K, 0, 0.6f, 1.2f, 1.8f, 2.4f, 3f, 3.6f, 4.4f, 6f, 8f);
		motion("chaplin", BalisongMotions.CHAPLIN, Flips.CHAPLIN, 1, 0.6f, 1.2f, 1.8f, 2.4f, 3f, 3.8f, 5f, 6.5f, 8f);
		motion("icepick", BalisongMotions.ICEPICK, Flips.ICEPICK, 2, 0.8f, 1.6f, 2.4f, 3.2f, 4.2f, 5f, 6.5f, 8f, 9.5f, 11f, 13f);
		motion("guard", BalisongMotions.GUARD, Flips.GUARD, 3, 1, 3, 5, 7, 9);
		motion("clash", BalisongMotions.CLASH, Flips.CLASH, 0, 0.8f, 2, 4, 6);
		motion("whip", BalisongMotions.WHIP, Flips.WHIP, 1, 2, 3.4f, 4.4f, 5f, 7, 10);
		motion("storm", BalisongMotions.STORM, Flips.STORM, 3, 7, 10, 26, 28);
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 8 * h, BufferedImage.TYPE_INT_RGB);
		if (a.length > 1 && a[1].equals("attack")) {
			attacks();
			ImageIO.write(sheet, "png", new File(a[0]));
			return;
		}
		shot("rest", BalisongMotions.hands(), Flip.rest(), 0, 0, 0);
		idle("roll", Flips.ROLLOVER, 0, 23);
		idle("fan", Flips.FANNING, 1, 24);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
