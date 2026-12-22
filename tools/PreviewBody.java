import com.magdrive_twist.client.anim.*;
import com.magdrive_twist.client.render.*;
import com.magdrive_twist.cube.CfopTimeline;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import org.joml.Matrix4f;

/** 플레이어 모델에 자세를 입혀 3인칭으로 그린다. 부위 회전 순서는 게임의 ModelPart 와 같다 (Z → Y → X). */
public class PreviewBody {
	static BufferedImage sheet;
	static int n, cols = 7, w = 240, h = 300;

	static Mesh box(float x, float y, float z, float dx, float dy, float dz, int u, int v) {
		Mesh m = new Mesh();
		float X = x + dx, Y = y + dy, Z = z + dz;
		face(m, x, Y, z, x, y, z, x, y, Z, x, Y, Z, -1, 0, 0, u, v + dz, u + dz, v + dz + dy);
		face(m, X, Y, Z, X, y, Z, X, y, z, X, Y, z, 1, 0, 0, u + dz + dx, v + dz, u + 2 * dz + dx, v + dz + dy);
		face(m, X, Y, z, X, y, z, x, y, z, x, Y, z, 0, 0, -1, u + dz, v + dz, u + dz + dx, v + dz + dy);
		face(m, x, Y, Z, x, y, Z, X, y, Z, X, Y, Z, 0, 0, 1, u + 2 * dz + dx, v + dz, u + 2 * dz + 2 * dx, v + dz + dy);
		face(m, x, y, Z, x, y, z, X, y, z, X, y, Z, 0, -1, 0, u + dz, v, u + dz + dx, v + dz);
		face(m, x, Y, z, x, Y, Z, X, Y, Z, X, Y, z, 0, 1, 0, u + dz + dx, v, u + dz + 2 * dx, v + dz);
		return m;
	}

	static void face(Mesh m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float nx, float ny, float nz, float u0, float v0, float u1, float v1) {
		m.vertex(ax, ay, az, nx, ny, nz, u0 / 64, v1 / 64, 1, 1, 1);
		m.vertex(bx, by, bz, nx, ny, nz, u0 / 64, v0 / 64, 1, 1, 1);
		m.vertex(cx, cy, cz, nx, ny, nz, u1 / 64, v0 / 64, 1, 1, 1);
		m.vertex(dx, dy, dz, nx, ny, nz, u1 / 64, v1 / 64, 1, 1, 1);
	}

	static void shot(String label, Pose pose, CubeLook look, float camYaw, float crouch) throws Exception {
		Raster r = new Raster(w, h, new Matrix4f().perspective((float) Math.toRadians(38), w / (float) h, 0.1f, 50), 0x8FB0A0);
		PoseSolver s = new PoseSolver().solve(pose, crouch, 0f);
		Matrix4f view = new Matrix4f().translate(0, -0.95f, -4.3f).rotateX((float) Math.toRadians(12)).rotateY((float) Math.toRadians(camYaw));
		Matrix4f ground = new Matrix4f(view).scale(1f / 16f);
		Mesh floor = new Mesh();
		face(floor, -20, 0, 20, -20, 0, -20, 20, 0, -20, 20, 0, 20, 0, 1, 0, 17, 21, 18, 22);
		r.draw(floor, ground, Painter.Texture.SKIN, 0x8A9A8A, 0);
		// setupTransforms: 몸 전체 → 모델 좌표
		view.rotateY((float) Math.PI).translate(s.body[0], s.body[1] + 0.7f, s.body[2]).rotateZ(s.body[5]).rotateY(s.body[4]).rotateX(s.body[3]).translate(0, -0.7f, 0);
		view.scale(-0.9375f, -0.9375f, 0.9375f).translate(0, -1.501f, 0).scale(1f / 16f);
		r.draw(box(-4, -8, -4, 8, 8, 8, 0, 0), new Matrix4f(view).translate(0, 4.2f * crouch, 0).rotateX(pose.get(Pose.HEAD_PITCH)), Painter.Texture.SKIN, 0xFFFFFF, 0);
		r.draw(box(-4, 0, -2, 8, 12, 4, 16, 16), new Matrix4f(view).translate(0, 3.2f * crouch, 0).rotateZ(s.torso[2]).rotateY(s.torso[1]).rotateX(s.torso[0]), Painter.Texture.SKIN, 0xFFFFFF, 0);
		r.draw(box(-3, -2, -2, 4, 12, 4, 40, 16), part(view, s.right), Painter.Texture.SKIN, 0xFFFFFF, 0);
		r.draw(box(-1, -2, -2, 4, 12, 4, 32, 48), part(view, s.left), Painter.Texture.SKIN, 0xFFFFFF, 0);
		float ly = 12 + 0.2f * crouch, lz = 0.1f + 3.9f * crouch;
		r.draw(box(-2, 0, -2, 4, 12, 4, 0, 16), new Matrix4f(view).translate(-1.9f, ly, lz).rotateZ(s.rightLeg[2]).rotateY(s.rightLeg[1]).rotateX(s.rightLeg[0]), Painter.Texture.SKIN, 0xFFFFFF, 0);
		r.draw(box(-2, 0, -2, 4, 12, 4, 16, 48), new Matrix4f(view).translate(1.9f, ly, lz).rotateZ(s.leftLeg[2]).rotateY(s.leftLeg[1]).rotateX(s.leftLeg[0]), Painter.Texture.SKIN, 0xFFFFFF, 0);
		look.explode = pose.get(Pose.EXPLODE);
		look.glow = pose.get(Pose.GLOW);
		look.highDetail = false;
		CubeDrawer.draw(r, new Matrix4f(view).mul(s.cube), look);
		Graphics2D g = (Graphics2D) sheet.getGraphics();
		g.drawImage(r.image(), n % cols * w, n / cols * h, null);
		g.setColor(Color.WHITE);
		g.drawString(label, n % cols * w + 6, n / cols * h + 14);
		n++;
	}

	static Matrix4f part(Matrix4f view, float[] p) {
		return new Matrix4f(view).translate(p[0], p[1], p[2]).rotateZ(p[5]).rotateY(p[4]).rotateX(p[3]);
	}

	static Pose idle(float moving) {
		Pose p = Pose.home();
		Motions.idle(p, 20, moving);
		return p;
	}

	public static void main(String[] a) throws Exception {
		sheet = new BufferedImage(cols * w, 5 * h, BufferedImage.TYPE_INT_RGB);
		shot("idle front", idle(0), new CubeLook().progress(20), 25, 0);
		shot("idle side", idle(0), new CubeLook().progress(20), 80, 0);
		shot("idle back", idle(0), new CubeLook().progress(20), 205, 0);
		shot("crouch", idle(0), new CubeLook().progress(20), 60, 1);
		Pose ins = idle(0);
		Motions.inspect(ins, 12, 1);
		shot("inspect", ins, new CubeLook().progress(3), 40, 0);
		n = 7;
		for (Motion m : new Motion[] {Motions.R_CUT, Motions.U_FLICK, Motions.DOUBLE_FLICK}) {
			for (float p : new float[] {0.12f, 0.22f, 0.34f, m.impact, 0.57f, 0.72f, 0.88f}) {
				Pose q = idle(0);
				m.applyBody(q, p);
				CubeLook look = new CubeLook().progress(12);
				look.spinLayer = 1;
				look.spinDegrees = p > 0.2f && p < 0.6f ? -40 : 0;
				shot("p=" + p, q, look, 35, 0);
			}
		}
		for (float t : new float[] {2, 6, 8, 16, 20, 23.2f, 24.6f}) {
			Pose q = idle(0);
			Motions.CFOP.applyBody(q, t / Motions.CFOP.ticks);
			shot("cfop t=" + t, q, new CubeLook().progress(CfopTimeline.solveProgress(t)), 35, 0);
		}
		ImageIO.write(sheet, "png", new File(a[0]));
	}
}
