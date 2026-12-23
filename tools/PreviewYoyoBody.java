import com.cardistry_deck.client.anim.*;
import com.magdrive_twist.client.render.Painter;
import com.trick_yoyo.client.anim.*;
import com.trick_yoyo.client.render.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 요요 3인칭 미리보기. */
public class PreviewYoyoBody {
	static BufferedImage sheet;
	static int n, cols = 7, w = 260, h = 300;

	static void shot(String label, CardPose pose, float camYaw, float crouch, int skin, float beat) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(38), w / (float) h, 0.1f, 50), 0x8FB0A0);
		YoyoSolver s = new YoyoSolver().solve(pose, 0, crouch, 0f);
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
		YoyoHands.Scene state = new YoyoHands.Scene();
		state.look.finish = skin;
		state.look.angle = beat;
		YoyoHands.yoyo(r, scene, pose, state, 0, s.unit, true);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static void motion(String name, CardMotion m, int skin, float cam, float... at) throws Exception {
		for (float p : at) {
			shot(name + " " + p, m.body(p / m.ticks), cam, 0, skin, 0.8f);
		}
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 6 * h, BufferedImage.TYPE_INT_RGB);
		CardPose idle = YoyoPose.body().set(CardPose.STANCE, 1);
		for (int i = 0; i < 4; i++) {
			shot("idle " + i, idle, -30 + i * 20, 0, i, 0.3f + i * 0.9f);
		}
		shot("back", idle, 205, 0, 4, 0.4f);
		shot("crouch", idle, -40, 1, 5, 0.4f);
		shot("side", idle, -80, 0, 0, 0.4f);
		motion("pass", YoyoMotions.PASS, 0, -25, 1.5f, 2.4f, 4.2f, 6.4f, 8, 11, 12.4f);
		motion("sweep", YoyoMotions.SWEEP, 1, -25, 1.6f, 2.4f, 4.5f, 6.5f, 9.6f, 11.6f, 13);
		motion("break", YoyoMotions.BREAK, 2, -45, 2.4f, 5f, 7.4f, 9.2f, 10.8f, 12.6f, 17);
		motion("throw", YoyoMotions.THROW, 3, -25, 2.2f, 3.5f, 8f);
		motion("bind", YoyoMotions.BIND, 1, -25, 1.4f, 3.2f, 7f);
		motion("loop", YoyoMotions.LOOP, 0, -25, 10);
		motion("star", YoyoMotions.STAR_BIND, 2, -20, 3, 5, 12, 20, 29, 31, 37);
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
