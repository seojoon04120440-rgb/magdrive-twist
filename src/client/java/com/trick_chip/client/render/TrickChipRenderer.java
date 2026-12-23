package com.trick_chip.client.render;

import com.cardistry_deck.client.fx.CardFx;
import com.magdrive_twist.client.ClientCube;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
import com.trick_chip.client.fx.ChipFx;
import com.trick_chip.entity.TrickChipEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 던진 칩. 동전처럼 뒤집히며 날고, 지나온 포물선이 금빛으로 남는다. 스윗스팟 동안에는 별 네 개가 달린 고리가 감싼다. */
public final class TrickChipRenderer extends EntityRenderer<TrickChipEntity> {
	/** 칩 반지름 (블록). */
	public static final float RADIUS = 0.27f;

	public TrickChipRenderer(EntityRendererFactory.Context context) {
		super(context);
		shadowRadius = 0.15f;
	}

	@Override
	public void render(TrickChipEntity chip, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (chip.age < 1) {
			return;
		}
		float age = chip.age + delta, now = ClientCube.now();
		boolean sweet = chip.sweet(), ground = chip.state() == TrickChipEntity.GROUND, back = chip.state() == TrickChipEntity.RETURNING;
		Matrix4f base = new Matrix4f(matrices.peek().getPositionMatrix());
		Matrix4f m = new Matrix4f(base).translate(0, ground ? 0.045f : 0.15f, 0).rotateY((float) Math.toRadians(-chip.getYaw()));
		if (ground) {
			m.rotateX((float) Math.PI / 2).rotateZ(chip.getId());
		} else {
			// 정점에서는 천천히 돌아 앞면이 보인다
			m.rotateX(back ? age * 1.7f : sweet ? age * 0.42f : age * 0.95f).rotateZ(age * 0.12f);
		}
		// 막 던진 칩이 눈앞을 가리지 않도록 손에서 멀어지며 제 크기가 된다
		boolean fine = chip.squaredDistanceTo(dispatcher.camera.getPos()) < 144;
		ChipDrawer.draw(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), m.scale(RADIUS * Math.min(1f, 0.30f + age * 0.14f)), chip.skin(), fine, sweet ? 0.7f : 0.25f);

		// 빛은 카메라 기준 좌표로 그린다
		Vec3d eye = dispatcher.camera.getPos(), at = chip.getLerpedPos(delta);
		Vector3f shift = at.subtract(eye).toVector3f(), center = new Vector3f(shift).add(0, ground ? 0.05f : 0.15f, 0);
		Matrix4f view = new Matrix4f(base).translate(-shift.x, -shift.y, -shift.z);
		int color = CardFx.color(chip.skin());
		for (boolean under : new boolean[] {true, false}) {
			Glow g = new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under);
			if (!ground) {
				Vector3f last = center;
				for (int i = 0; i < chip.trail.length && chip.trail[i] != null; i++) {
					// trail[0] 은 이번 틱의 끝 자리라 보간한 지금 자리보다 앞에 있다
					if (i == 0) {
						continue;
					}
					Vector3f p = chip.trail[i].subtract(eye).toVector3f().add(0, 0.15f, 0);
					float a = 1f - (i - 1f) / chip.trail.length, b = 1f - (float) i / chip.trail.length;
					g.ribbon(last, p, 0.13f * a, color, 0.60f * a * a, 0.60f * b * b);
					g.ribbon(last, p, 0.035f, ChipFx.GOLD, 0.95f * a, 0.95f * b);
					last = p;
				}
			}
			if (sweet) {
				float pulse = 0.5f + 0.5f * MathHelper.sin(now * 0.8f);
				ChipFx.star(g, center, RADIUS * (1.75f + 0.12f * pulse), now * 0.05f, 0.75f + 0.25f * pulse, chip.wide() ? 8 : 4);
			} else if (ground) {
				float wave = (age * 0.06f) % 1f;
				g.ring(center, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), RADIUS * (1f + wave), RADIUS * (1.12f + wave), color, 0f, 0.6f * (1 - wave), 24);
			}
		}
	}

	@Override
	public Identifier getTexture(TrickChipEntity entity) {
		return GamePainter.CHIP;
	}
}
