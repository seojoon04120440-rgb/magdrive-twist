import com.cardistry_deck.client.anim.*;
import com.magdrive_twist.client.render.Painter;
import com.trick_chip.client.anim.*;
import com.trick_chip.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 칩 3인칭 미리보기. */
public class PreviewChipBody {
	static BufferedImage sheet;
	static int n, cols = 7, w = 260, h = 300;

	static void shot(String label, CardPose pose, float camYaw, float crouch, int skin, float beat) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(38), w / (float) h, 0.1f, 50), 0x8FB0A0);
		ChipSolver s = new ChipSolver().solve(pose, crouch, 0f);
		Matrix4f view = new Matrix4f().translate(0, -0.95f, -4.3f).rotateX((float) Math.toRadians(12)).rotateY((float) Math.toRadians(camYaw));
		view.rotateY((float) Math.PI).translate(s.body[0], s.body[1] + 0.7f, s.body[2]).rotateZ(s.body[5]).rotateY(s.body[4]).rotateX(s.body[3]).translate(0, -0.7f, 0);
		view.scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0).scale(1f / 16f);
		Painter.Texture tex = Painter.Texture.SKIN;
		float leftWeight = 1 - pose.get(CardPose.LEFT_OUT);
		float[] left = {5, 2 + 3.2f * crouch, 0, 0, 0, 0};
		for (int i = 0; i < 6; i++) {
			left[i] += (s.left[i] - left[i]) * leftWeight;
		}
		r.draw(PreviewBody.box(-4, -8, -4, 8, 8, 8, 0, 0), new Matrix4f(view).translate(0, 4.2f * crouch, 0).rotateX(pose.get(CardPose.HEAD_PITCH)), tex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-4, 0, -2, 8, 12, 4, 16, 16), new Matrix4f(view).translate(0, 3.2f * crouch, 0).rotateZ(s.torso[2]).rotateY(s.torso[1]).rotateX(s.torso[0]), tex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-3, -2, -2, 4, 12, 4, 40, 16), PreviewBody.part(view, s.right), tex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-1, -2, -2, 4, 12, 4, 32, 48), PreviewBody.part(view, left), tex, 0xFFFFFF, 0);
		float ly = 12 + 0.2f * crouch, lz = 0.1f + 3.9f * crouch;
		r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 0, 16), new Matrix4f(view).translate(-1.9f, ly, lz).rotateZ(s.rightLeg[2]).rotateY(s.rightLeg[1]).rotateX(s.rightLeg[0]), tex, 0xFFFFFF, 0);
		r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 16, 48), new Matrix4f(view).translate(1.9f, ly, lz).rotateZ(s.leftLeg[2]).rotateY(s.leftLeg[1]).rotateX(s.leftLeg[0]), tex, 0xFFFFFF, 0);
		Matrix4f scene = new Matrix4f(view).mul(s.scene);
		ChipHands.chips(r, new Matrix4f(scene).mul(s.rightHand), pose, 0, skin, beat, 0, true);
		if (leftWeight > 0.05f) {
			ChipHands.chips(r, new Matrix4f(scene).mul(s.leftHand), pose, 1, skin, beat, 0, true);
		}
		ChipHands.cascade(r, scene, s.leftHand, s.rightHand, pose, skin, beat, 0, true);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int skin, float cam, float... at) throws Exception {
		for (float p : at) {
			shot(name + " " + p, m.body(p), cam, 0, skin, 0.8f);
		}
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 6 * h, BufferedImage.TYPE_INT_RGB);
		CardPose idle = ChipPose.body().set(CardPose.STANCE, 1);
		for (int i = 0; i < 4; i++) {
			shot("idle " + i, idle, -30 + i * 20, 0, i, 0.3f + i * 0.9f);
		}
		shot("back", idle, 205, 0, 4, 0.4f);
		shot("crouch", idle, -40, 1, 5, 0.4f);
		shot("side", idle, -80, 0, 0, 0.4f);
		motion("flick", ChipMotions.FLICK, 0, -25, 0.1f, 0.16f, 0.26f, 0.34f, 0.44f, 0.56f, 0.8f);
		motion("back", ChipMotions.BACKHAND, 1, -25, 0.1f, 0.16f, 0.26f, 0.36f, 0.46f, 0.58f, 0.82f);
		motion("spread", ChipMotions.SPREAD, 3, -25, 0.14f, 0.24f, 0.30f, 0.4f, 0.5f, 0.6f, 0.8f);
		motion("toss", ChipMotions.TOSS, 0, -25, 0.14f, 0.26f, 0.34f, 0.46f, 0.76f);
		motion("recall", ChipMotions.RECALL, 2, -25, 0.24f, 0.64f);
		motion("allin", ChipMotions.ALL_IN, 4, -25, 0.08f, 0.15f, 0.2f, 0.4f, 0.48f, 0.54f, 0.9f);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
