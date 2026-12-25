import com.trick_casino.client.render.*;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 거리마다 게임에서 보이는 그대로 (1080p, 시야 70도) 잘라 낸다. LOD=0 과 나란히 놓고 견준다. */
public class PreviewLod {
	public static void main(String[] a) throws Exception {
		float[] far = {2.5f, 5, 10, 20};
		int w = 420, h = 420;
		String[] names = {"soldier", "golem", "cubegolem", "joker", "cubelet", "puppet", "dealer", "mimic"};
		java.awt.image.BufferedImage all = new java.awt.image.BufferedImage(w * far.length, h * 4, 1);
		int from = Integer.parseInt(a[1]);
		for (int n = 0; n < 4; n++) {
			for (int i = 0; i < far.length; i++) {
				// 1080 줄 가운데 h 줄만 보는 창
				Matrix4f proj = new Matrix4f().scale(1080f / w, 1080f / h, 1).mul(new Matrix4f().perspective((float) Math.toRadians(70), 1, .05f, 200));
				Raster r = new Raster(w, h, proj, 0x5A6478) {
					@Override
					public float slack(com.magdrive_twist.client.render.Mesh mesh, Matrix4f m) {
						float s = com.magdrive_twist.client.render.Mesh.scale(m);
						return !LOD ? 0 : Math.max(1.6f / (1.428f * 1080) * mesh.distance(m, s), .0008f * mesh.radius);
					}
				};
				Matrix4f m = new Matrix4f().translate(0, n + from == 4 ? -.4f : -1.3f, -far[i]).rotateX(.1f).rotateY((float) Math.PI + .5f);
				boolean f = far[i] < 10;
				switch (names[n + from]) {
					case "soldier" -> SoldierDrawer.draw(r, m, SoldierDrawer.pose(1, 0, 0, 0, 0), 12, 1, 0, 0, 1, f, 0xFFFFFF);
					case "golem" -> GolemDrawer.draw(r, m, GolemDrawer.pose(1, 0, 0, 0, 0), 1, 0, 0, 0, 0, 1, f);
					case "cubegolem" -> CubeGolemDrawer.draw(r, m, CubeGolemDrawer.pose(1, 0, 0, 0, 0), 0, 0, 0, 0, 0, 1, 1, f);
					case "joker" -> PerformerDrawer.draw(r, m, 1, PerformerDrawer.pose(1, 1, 0, 0, 0, 0), 0, 0, 1, 0, 0, 0, 0, 1, f);
					case "cubelet" -> CubeGolemDrawer.cubelet(r, m, 7, 0, 0, 1, 0, 0, f);
					case "puppet" -> PuppetDrawer.draw(r, m, PuppetDrawer.pose(1, 0, 0, 0, 0), 1, 0, 0, 0, 0, f);
					case "dealer" -> DealerDrawer.draw(r, m, DealerDrawer.pose(1, 0, 0, 0, 0), 1, 0, 0, 0, 1, f, 0xFFFFFF);
					default -> MimicDrawer.draw(r, m, 0, 0, 1, 0, 0, new int[] {0, 5, 2}, 0, true, f);
				}
				all.getGraphics().drawImage(r.image(), i * w, n * h, null);
			}
		}
		ImageIO.write(all, "png", new File(a[0]));
	}
}
