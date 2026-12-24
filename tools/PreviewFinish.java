import com.trick_casino.boss.DealerMove;
import com.trick_casino.client.render.*;
import com.trick_casino.finish.FinishPlan;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 피니시 여섯 가지를 게임 밖에서: 줄마다 무기 하나, 칸마다 시각 하나. */
public class PreviewFinish {
	public static void main(String[] a) throws Exception {
		FinishPlan plan = FinishPlan.values()[Integer.parseInt(a[1])];
		int n = a.length - 2, w = 480 * Math.min(4, n), h = 400 * ((n + 3) / 4);
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w, h, 1);
		for (int i = 0; i < n; i++) {
			float t = Float.parseFloat(a[2 + i]);
			Raster r = new Raster(480, 400, new Matrix4f().perspective((float) Math.toRadians(50), 1.2f, .1f, 100), 0x5A6070);
			Matrix4f m = new Matrix4f().rotateX(.18f).translate(0, -2.2f, -6.4f).rotateY((float) Math.PI + .35f);
			DealerDrawer.draw(r, new Matrix4f(m), DealerDrawer.pose(0, 0, DealerMove.CAUGHT.ordinal(), t, 0), DealerDrawer.EMPTY, 0, 0, t, .2f, true, 0xFFFFFF);
			FinishDrawer.draw(r, m, plan, t, 2.6f, plan == FinishPlan.PEN ? 1 : 2, true);
			all.getGraphics().drawImage(r.image(), i % 4 * 480, i / 4 * 400, null);
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
