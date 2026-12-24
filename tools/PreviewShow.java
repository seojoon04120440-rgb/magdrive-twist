import com.magdrive_twist.client.render.Painter;
import com.trick_casino.client.anim.Moves;
import com.trick_casino.client.render.ShowDrawer;
import com.trick_casino.kit.ShowPlan;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 자랑 모션: 몸과 무기를 함께. 인자 = 무기 번호(0~5)와 시각들. */
public class PreviewShow {
	public static void main(String[] a) throws Exception {
		ShowPlan plan = ShowPlan.values()[Integer.parseInt(a[1])];
		int n = a.length - 2, cols = 6, w = 320, h = 400;
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * Math.min(cols, n), h * ((n + cols - 1) / cols), 1);
		for (int i = 0; i < n; i++) {
			float t = Float.parseFloat(a[2 + i]);
			Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(46), w / (float) h, .1f, 100), 0x5A6070);
			Matrix4f m = new Matrix4f().rotateX(.10f).translate(0, -1.5f, -4.4f).rotateY(-.45f);
			float[] now = Moves.show(plan, t);
			float k = (float) Math.PI / 180;
			Matrix4f body = new Matrix4f(m).mul(Moves.body(now));
			Painter.Texture skin = Painter.Texture.SKIN;
			r.draw(PreviewBody.box(-4, -8, -4, 8, 8, 8, 0, 0), new Matrix4f(body).rotateX(now[Moves.HEAD] * k), skin, 0xFFFFFF, 0);
			r.draw(PreviewBody.box(-4, 0, -2, 8, 12, 4, 16, 16), new Matrix4f(body).rotateY(now[Moves.TWIST] * k).rotateX(now[Moves.BOW] * k), skin, 0xFFFFFF, 0);
			r.draw(PreviewBody.box(-3, -2, -2, 4, 12, 4, 40, 16), new Matrix4f(m).mul(Moves.arm(now, false)), skin, 0xFFFFFF, 0);
			r.draw(PreviewBody.box(-1, -2, -2, 4, 12, 4, 32, 48), new Matrix4f(m).mul(Moves.arm(now, true)), skin, 0xFFFFFF, 0);
			r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 0, 16), new Matrix4f(body).translate(-1.9f, 12, .1f).rotateX(now[Moves.RL] * k), skin, 0xFFFFFF, 0);
			r.draw(PreviewBody.box(-2, 0, -2, 4, 12, 4, 16, 48), new Matrix4f(body).translate(1.9f, 12, .1f).rotateX(now[Moves.LL] * k), skin, 0xFFFFFF, 0);
			ShowDrawer.draw(r, m, plan, t, plan == ShowPlan.PEN ? 1 : 2, true);
			var g = all.getGraphics();
			g.drawImage(r.image(), i % cols * w, i / cols * h, null);
			g.drawString("" + t, i % cols * w + 6, i / cols * h + 14);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
