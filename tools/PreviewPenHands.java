import com.cardistry_deck.client.anim.*;
import com.trick_pen.client.anim.*;
import com.trick_pen.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 펜 1인칭 미리보기: idle = 스핀 대본, attack = 동작. */
public class PreviewPenHands {
	static BufferedImage sheet;
	static int n, cols = 6, w = 400, h = 225;

	static void shot(String label, CardPose pose, Spin.Pen k, int finish, float glow, int lead) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		PenHands.draw(r, new Matrix4f(), pose, k, lead, finish, glow, false, true);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void idle(String name, Spin flip, int finish, int count) throws Exception {
		Spin.Play play = flip.from(Spin.rest());
		for (int i = 0; i < count; i++) {
			float t = flip.ticks * (i + 0.5f) / count;
			shot(name + String.format(" %.1f", t), PenMotions.hands(), play.at(t), finish, 0, 0);
		}
	}

	static void motion(String name, CardMotion m, Spin flip, int finish, float... at) throws Exception {
		Spin.Play play = flip.from(Spin.rest());
		for (float t : at) {
			CardPose p = m.hands(t / m.ticks);
			shot(name + " " + t, p, play.at(t), finish, p.get(CardPose.GLOW), 0);
		}
	}

	static void attacks() throws Exception {
		motion("thumb", PenMotions.PASS_THUMB, Spins.PASS_THUMB, 0, 0.5f, 1, 1.5f, 2, 3, 4.5f);
		motion("sonic", PenMotions.PASS_SONIC, Spins.PASS_SONIC, 1, 0.5f, 1, 1.5f, 2, 3, 4.5f);
		motion("charge", PenMotions.PASS_CHARGE, Spins.PASS_CHARGE, 2, 0.5f, 1, 1.5f, 2, 3, 4.5f);
		motion("whip", PenMotions.WHIP, Spins.WHIP, 1, 1, 2, 3, 4, 4.8f, 5.4f, 6, 7, 8, 10, 12, 14);
		motion("catch", PenMotions.CATCH, Spins.CATCH, 0, 1, 2, 3, 4, 6, 8);
		motion("dash", PenMotions.DASH, Spins.DASH, 2, 1, 3, 5);
		motion("swap", PenMotions.SWAP, Spins.SWAP, 1, 4, 8, 12);
		motion("storm", PenMotions.STORM, Spins.STORM, 2, 4, 12, 27, 29, 31, 35);
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 8 * h, BufferedImage.TYPE_INT_RGB);
		if (a.length > 1 && a[1].equals("attack")) {
			attacks();
			ImageIO.write(sheet, "png", new File(a[0]));
			return;
		}
		shot("rest", PenMotions.hands(), Spin.rest(), 0, 0, 0);
		idle("thumb", Spins.THUMB_AROUND, 0, 17);
		idle("sonic", Spins.SONIC, 1, 15);
		idle("charge", Spins.CHARGE, 2, 15);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
