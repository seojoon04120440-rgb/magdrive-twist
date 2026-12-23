import com.cardistry_deck.client.anim.*;
import com.trick_chip.client.anim.*;
import com.trick_chip.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 칩 1인칭 미리보기. PreviewChips out.png idle|attack */
public class PreviewChips {
	static BufferedImage sheet;
	static int n, cols = 4, w = 460, h = 259;

	static void shot(String label, CardPose pose, int skin, float beat, float time) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		ChipHands.draw(r, new Matrix4f(), pose, skin, beat, time, pose.get(CardPose.GLOW), false, true, -1);
		put(r, label);
	}

	static void put(Raster r, String label) {
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int skin, float... at) throws Exception {
		for (float p : at) {
			shot(name + " " + p, m.hands(p), skin, 0.8f, p * m.ticks);
		}
	}

	public static void main(String[] a) throws Exception {
		String set = a.length > 1 ? a[1] : "idle";
		sheet = new BufferedImage(cols * w, 6 * h, BufferedImage.TYPE_INT_RGB);
		if (set.equals("idle")) {
			for (int i = 0; i < 12; i++) {
				shot("roll " + i * 0.42f, ChipPose.hands(), i % 6, i * 0.42f, 0);
			}
			for (int i = 0; i < 6; i++) {
				Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(40), w / (float) h, 0.02f, 50), 0x304038);
				for (int k = 0; k < 2; k++) {
					ChipDrawer.draw(r, new Matrix4f().translate(k * 2.1f - 1f, 0, -3.6f).rotateY(k == 0 ? -0.35f : 1.05f).rotateX(k == 0 ? 0.3f : 0.4f).rotateZ(0.2f), i, true, 0);
				}
				put(r, "model " + i);
			}
		} else {
			motion("flick", ChipMotions.FLICK, 0, 0.16f, 0.3f, 0.34f, 0.5f);
			motion("back", ChipMotions.BACKHAND, 1, 0.16f, 0.3f, 0.36f, 0.55f);
			motion("spread", ChipMotions.SPREAD, 3, 0.14f, 0.3f, 0.4f, 0.5f);
			motion("toss", ChipMotions.TOSS, 0, 0.14f, 0.26f, 0.34f, 0.46f);
			motion("recall", ChipMotions.RECALL, 4, 0.24f, 0.56f, 0.64f, 0.8f);
			motion("allin", ChipMotions.ALL_IN, 5, 0.08f, 0.20f, 0.40f, 0.54f);
		}
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
