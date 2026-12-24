import com.trick_casino.boss.DealerMove;
import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

public class PreviewCasino {
	public static void main(String[] a) throws Exception {
		String what = a.length > 1 ? a[1] : "soldier";
		int cols = 4, w = 1600, h = 1000;
		Matrix4f proj = new Matrix4f().perspective((float) Math.toRadians(28), w / (float) h, 0.1f, 100);
		Raster r = new Raster(w, h, proj, 0x5A6070);
		float[] yaw = what.equals("true") ? new float[] {180, 200, 150, 215} : new float[] {180, 215, 120, 0};
		if (what.equals("train")) {
			TrainDrawer.draw(r, new Matrix4f().translate(0, -1.5f, -46f).rotateX(.16f).rotateY(1.05f), 0, 1, true, true);
			TrainDrawer.draw(r, new Matrix4f().translate(-3f, 4.2f, -34f).rotateX(.1f).rotateY(2.6f), 0, 1, false, true);
		} else if (what.equals("table") || what.equals("gear")) {
			r = new Raster(w, h, proj, 0x5A6070);
			if (what.equals("table")) {
				TableDrawer.draw(r, new Matrix4f().translate(-1.3f, -.55f, -5f).rotateX(.5f).rotateY(2.8f), 0.7f, 1f, true, 0xFFFFFF);
				TableDrawer.draw(r, new Matrix4f().translate(1.3f, -.55f, -5f).rotateX(1.2f).rotateY(3.1f), 0.2f, 0f, true, 0xFFFFFF);
			} else {
				for (int i = 0; i < 4; i++) {
					GearDrawer.gloves(r, new Matrix4f().translate(-1.5f + i, .38f, -4.2f).rotateX(.25f).rotateY(i % 2 == 0 ? .5f : 2.6f).scale(.9f), i, 1f, true);
					GearDrawer.band(r, new Matrix4f().translate(-1.5f + i, -.55f, -4.2f).rotateX(.6f).rotateY(.4f).scale(.9f), i, 1f, true);
				}
			}
		} else {
			boolean dealer = what.startsWith("dealer") || what.equals("true") || what.equals("vault") || what.equals("conductor");
			float dist = dealer ? 7.6f : what.equals("golem") ? 7.4f : 5.6f;
			for (int i = 0; i < cols; i++) {
				Matrix4f m = new Matrix4f().translate((-1.5f + i) * dist * .19f, -dist * .17f, -dist).rotateX(.12f).rotateY((float) Math.toRadians(yaw[i]));
				switch (what) {
					case "soldier" -> SoldierDrawer.draw(r, m, SoldierDrawer.pose(1f, i == 2 ? 1 : 0, i == 1 ? 1 : 0, 15, 0), i == 3 ? 24 : i == 2 ? 11 : i == 0 ? 0 : 37 + 12, 1, 0, 0, 1, true, 0xFFFFFF);
					case "soldier2" -> SoldierDrawer.draw(r, m, SoldierDrawer.pose(i, i == 3 ? 1 : 0, i < 3 ? 1 + i % 2 : 0, new float[] {11, 11, 15, 0}[i], 0), i % 2 == 0 ? 12 : 25 + i, 3, 0, 0, 1, true, 0xFFFFFF);
					case "golem" -> GolemDrawer.draw(r, m, GolemDrawer.pose(1f, i == 2 ? 1 : 0, i == 1 ? 1 : i == 3 ? 2 : 0, i == 1 ? 18 : 20, 0), i, 0, 0, 0, i * .3f, 1, true);
					case "dice" -> DiceDrawer.draw(r, m.translate(0, .9f, 0).rotateX(i * .4f).rotateZ(i * .3f), m, .5f, i == 3 ? 1 : 0, true, 0xFFFFFF);
					case "mimic" -> MimicDrawer.draw(r, m, new int[] {0, 7, 9, 3}[i], new int[] {0, 16, 20, 20}[i], 1, 0, 0, new int[] {0, 5, 2}, 0, true, true);
					case "dealer" -> DealerDrawer.draw(r, m, DealerDrawer.pose(1f, i == 3 ? 1 : 0, 0, 0, 0), i, 0, 0, 0, 1, true, 0xFFFFFF);
					case "vault" -> VaultDrawer.draw(r, m.scale(.62f), VaultDrawer.pose(1f, 0, new int[] {0, 6, 9, 3}[i], new float[] {0, 17, 40, 30}[i], 0), new int[] {0, 6, 9, 3}[i], new float[] {0, 17, 40, 30}[i], 0, 0, 0, 1, true);
					case "conductor" -> ConductorDrawer.draw(r, m.scale(.84f), ConductorDrawer.pose(1f, 0, new int[] {0, 6, 8, 3}[i], new float[] {0, 14, 28, 30}[i], i * 9), 0, 0, i * 9, 1, true);
					case "true" -> DealerDrawer.draw(r, m.scale(.86f), DealerDrawer.pose(1f, 0, i == 3 ? DealerMove.HANDS.ordinal() : i == 2 ? DealerMove.UNMASK.ordinal() : 0, i == 2 ? 50 : 22, 0), DealerDrawer.EMPTY, 0, 0, 10 + i * 20, 1, true, 0xFFFFFF, i == 1 ? 1 : 2);
					default -> {
						int act = Integer.parseInt(a[2]);
						DealerDrawer.draw(r, m, DealerDrawer.pose(0, 0, act, Float.parseFloat(a[3 + i]), 0), DealerDrawer.held(act), 0, 0, Float.parseFloat(a[3 + i]), 1, true, 0xFFFFFF);
					}
				}
			}
		}
		ImageIO.write(r.image(), "png", new File(a[0]));
	}
}
