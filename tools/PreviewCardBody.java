import com.cardistry_deck.client.anim.*;
import com.cardistry_deck.client.render.*;
import com.magdrive_twist.client.render.Painter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 카드 3인칭 미리보기. */
public class PreviewCardBody {
	static BufferedImage sheet;
	static int n, cols = 7, w = 260, h = 300;

	static void shot(String label, CardPose pose, float camYaw, float crouch, int skin, float flow) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(38), w / (float) h, 0.1f, 50), 0x8FB0A0);
		CardSolver s = new CardSolver();
		s.rig.skin = skin;
		s.rig.flow = flow;
		s.rig.bottom = 12;
		s.rig.fine = false;
		s.rig.fanCards = 22;
		s.solve(pose, crouch, 0f);
		Matrix4f view = new Matrix4f().translate(0, -0.95f, -4.3f).rotateX((float) Math.toRadians(12)).rotateY((float) Math.toRadians(camYaw));
		view.rotateY((float) Math.PI).translate(s.body[0], s.body[1] + 0.7f, s.body[2]).rotateZ(s.body[5]).rotateY(s.body[4]).rotateX(s.body[3]).translate(0, -0.7f, 0);
		view.scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0).scale(1f / 16f);
		Painter.Texture skinTex = Painter.Texture.SKIN;
		r.draw(PreviewBody.box(-4, -8, -4, 8, 8, 8, 0, 0), new Matrix4f(view).translate(0, 4.2f * crouch, 0).rotateX(pose.get(CardPose.HEAD_PITCH)), skinTex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-4, 0, -2, 8, 12, 4, 16, 16), new Matrix4f(view).translate(0, 3.2f * crouch, 0).rotateZ(s.torso[2]).rotateY(s.torso[1]).rotateX(s.torso[0]), skinTex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-3, -2, -2, 4, 12, 4, 40, 16), PreviewBody.part(view, s.right), skinTex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-1, -2, -2, 4, 12, 4, 32, 48), PreviewBody.part(view, s.left), skinTex, 0xFFFFFF, 0);
		float ly = 12 + 0.2f * crouch, lz = 0.1f + 3.9f * crouch;
		r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 0, 16), new Matrix4f(view).translate(-1.9f, ly, lz).rotateZ(s.rightLeg[2]).rotateY(s.rightLeg[1]).rotateX(s.rightLeg[0]), skinTex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 16, 48), new Matrix4f(view).translate(1.9f, ly, lz).rotateZ(s.leftLeg[2]).rotateY(s.leftLeg[1]).rotateX(s.leftLeg[0]), skinTex, 0xFFFFFF, 0);
		DeckDrawer.draw(r, new Matrix4f(view).mul(s.scene), s.rig);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int skin, float cam, float... at) throws Exception {
		for (float p : at) {
			shot(name + " " + p, m.body(p), cam, 0, skin, p * m.ticks);
		}
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 7 * h, BufferedImage.TYPE_INT_RGB);
		CardPose idle = CardPose.body().set(CardPose.STANCE, 1);
		shot("idle", idle, 25, 0, 3, 0);
		shot("idle side", idle, 80, 0, 0, 0);
		shot("idle back", idle, 205, 0, 1, 0);
		shot("crouch", idle, 60, 1, 2, 0);
		CardPose s = CardPose.body().set(CardPose.STANCE, 1);
		CardMotions.springBody(s, 1, 0.2f, 1);
		shot("spring", s, 25, 0, 3, 20.4f);
		s = CardPose.body().set(CardPose.STANCE, 1);
		CardMotions.springBody(s, 2, 1f, 1);
		shot("spring full", s, 25, 0, 0, 20.4f);
		shot("spring side", s, 75, 0, 0, 20.4f);
		motion("fan", CardMotions.OVERHAND_FAN, 3, 30, 0.12f, 0.2f, 0.3f, 0.4f, 0.56f, 0.7f, 0.85f);
		motion("cross", CardMotions.PACKET_CROSS, 1, 30, 0.12f, 0.2f, 0.32f, 0.44f, 0.54f, 0.7f, 0.85f);
		motion("snap", CardMotions.DOUBLE_SNAP, 2, 35, 0.12f, 0.24f, 0.36f, 0.42f, 0.46f, 0.6f, 0.8f);
		motion("cut", CardMotions.CUT_CANCEL, 0, 30, 0.16f, 0.36f, 0.6f);
		motion("anac", CardMotions.ANACONDA, 3, 30, 0.12f, 0.36f, 0.54f, 0.8f);
		motion("sybil", CardMotions.SYBIL_CUT, 3, 30, 0.05f, 0.1f, 0.2f, 0.5f, 0.54f, 0.8f, 0.92f);
		motion("fidget", CardMotions.SWING_CUT, 0, 30, 0.3f, 0.5f);
		motion("riffle", CardMotions.RIFFLE, 1, 30, 0.42f, 0.68f);
		motion("thumb", CardMotions.THUMB_FAN, 2, 30, 0.2f, 0.5f, 0.8f);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
