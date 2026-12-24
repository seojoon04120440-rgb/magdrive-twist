import com.cardistry_deck.client.anim.*;
import com.magdrive_twist.client.render.Painter;
import com.flipping_balisong.client.anim.*;
import com.flipping_balisong.client.render.*;
import com.trick_chip.client.anim.ChipSolver;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 발리송 3인칭 미리보기. */
public class PreviewBalisongBody {
	static BufferedImage sheet;
	static int n, cols = 7, w = 260, h = 300;

	static void shot(String label, CardPose pose, float camYaw, float crouch, int skin, Flip.Knife knife) throws Exception {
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
		BalisongHands.blade(r, new Matrix4f(scene).mul(s.rightHand), knife, 1, skin, pose.get(CardPose.GLOW), true);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, Flip flip, int skin, float cam, float... at) throws Exception {
		Flip.Play play = flip.from(Flip.rest());
		for (float p : at) {
			shot(name + " " + p, m.body(p / m.ticks), cam, 0, skin, play.at(p));
		}
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 6 * h, BufferedImage.TYPE_INT_RGB);
		CardPose idle = BalisongMotions.body().set(CardPose.STANCE, 1);
		Flip.Play roll = Flips.ROLLOVER.from(Flip.rest());
		for (int i = 0; i < 4; i++) {
			shot("idle " + i, idle, -30 + i * 20, 0, i, roll.at(i * 9));
		}
		shot("back", idle, 205, 0, 0, roll.at(0));
		shot("crouch", idle, -40, 1, 1, roll.at(0));
		shot("side", idle, -80, 0, 2, roll.at(0));
		motion("y2k", BalisongMotions.Y2K, Flips.Y2K, 0, -25, 1.7f, 2.4f, 3, 4.2f, 7);
		motion("chaplin", BalisongMotions.CHAPLIN, Flips.CHAPLIN, 1, -25, 1.8f, 2.4f, 3, 4.4f, 7);
		motion("icepick", BalisongMotions.ICEPICK, Flips.ICEPICK, 2, -40, 1.6f, 3.4f, 4.2f, 5, 8, 11);
		motion("guard", BalisongMotions.GUARD, Flips.GUARD, 3, -25, 3, 5);
		motion("clash", BalisongMotions.CLASH, Flips.CLASH, 0, -25, 0.8f, 4.4f);
		motion("whip", BalisongMotions.WHIP, Flips.WHIP, 1, -40, 3.4f, 4.4f, 5);
		motion("storm", BalisongMotions.STORM, Flips.STORM, 3, -25, 4.5f, 7, 10, 13, 16, 26, 28);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
