import com.cardistry_deck.client.anim.*;
import com.cardistry_deck.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 카드 1인칭 미리보기. tools/preview.sh PreviewCards out.png [묶음] */
public class PreviewCards {
	static BufferedImage sheet;
	static int n, cols = 4, w = 460, h = 259;

	static void shot(String label, CardPose pose, int skin, float flow) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(70), w / (float) h, 0.02f, 50), 0x7FA6C8);
		DeckRig rig = new DeckRig();
		rig.skin = skin;
		rig.flow = flow;
		rig.bottom = 12;
		CardHands.draw(r, new Matrix4f(), pose, rig, false, true, -1);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int skin, float... at) throws Exception {
		for (float p : at) {
			shot(name + " " + p, m.hands(p), skin, p * m.ticks);
		}
	}

	public static void main(String[] a) throws Exception {
		String set = a.length > 1 ? a[1] : "attack";
		sheet = new BufferedImage(cols * w, 5 * h, BufferedImage.TYPE_INT_RGB);
		if (set.equals("attack")) {
			shot("home gold", CardPose.hands(), 3, 0);
			shot("home red", CardPose.hands(), 0, 0);
			CardPose s = CardPose.hands();
			CardMotions.springHands(s, 1, 0.3f, 1);
			shot("spring", s, 3, 20.4f);
			s = CardPose.hands();
			CardMotions.springHands(s, 2, 1f, 1);
			shot("spring full", s, 0, 20.4f);
			motion("fan", CardMotions.OVERHAND_FAN, 3, 0.2f, 0.4f, 0.56f, 0.8f);
			motion("cross", CardMotions.PACKET_CROSS, 1, 0.2f, 0.32f, 0.54f, 0.7f);
			motion("snap", CardMotions.DOUBLE_SNAP, 2, 0.24f, 0.36f, 0.46f, 0.6f);
			motion("cut", CardMotions.CUT_CANCEL, 3, 0.16f, 0.36f, 0.52f, 0.8f);
		} else {
			motion("anaconda", CardMotions.ANACONDA, 3, 0.12f, 0.36f, 0.54f, 0.8f);
			motion("sybil", CardMotions.SYBIL_CUT, 3, 0.05f, 0.10f, 0.2f, 0.5f);
			motion("swing", CardMotions.SWING_CUT, 0, 0.3f, 0.46f, 0.62f, 0.75f);
			motion("riffle", CardMotions.RIFFLE, 1, 0.26f, 0.42f, 0.55f, 0.68f);
			motion("thumb", CardMotions.THUMB_FAN, 2, 0.14f, 0.36f, 0.62f, 0.8f);
		}
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
