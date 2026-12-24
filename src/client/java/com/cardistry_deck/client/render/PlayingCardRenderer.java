package com.cardistry_deck.client.render;

import com.cardistry_deck.client.fx.CardFx;
import com.cardistry_deck.entity.PlayingCardEntity;
import com.magdrive_twist.client.fx.FxLayers;
import com.magdrive_twist.client.fx.Glow;
import com.magdrive_twist.client.render.GamePainter;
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

/** 회전하며 나는 카드. 앞면과 뒷면이 번갈아 보이고, 지나온 자리에 작아지는 잔상 두 장과 빛줄기가 남는다. */
public final class PlayingCardRenderer extends EntityRenderer<PlayingCardEntity> {
	private static final CardMesh MESH = new CardMesh();
	/** 카드 1인치 = 몇 블록. */
	private static final float INCH = 0.115f;

	public PlayingCardRenderer(EntityRendererFactory.Context context) {
		super(context);
		shadowRadius = 0f;
	}

	@Override
	public void render(PlayingCardEntity card, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		if (card.isInvisible() || card.age < 1 || card.squaredDistanceTo(dispatcher.camera.getPos()) < 2.4) {
			return;
		}
		float age = card.age + delta;
		Vec3d v = card.getVelocity();
		Vector3f back = new Vector3f((float) -v.x, (float) -v.y, (float) -v.z);
		float heading = (float) MathHelper.atan2(v.x, v.z), climb = (float) -MathHelper.atan2(v.y, v.horizontalLength()), tilt = (card.getId() * 53 % 100) / 100f * 2.4f - 1.2f;
		Matrix4f base = new Matrix4f(matrices.peek().getPositionMatrix());
		MESH.reset();
		for (int ghost = 0; ghost < 3; ghost++) {
			float late = ghost * 0.32f, size = INCH * (card.echo() ? 0.70f : 1f) * (1f - 0.24f * ghost);
			// 원반처럼 눕혀서 제자리 축으로 돌린다
			Matrix4f m = new Matrix4f().translate(back.x * late, back.y * late + 0.15f, back.z * late).rotateY(heading).rotateX(climb).rotateZ(tilt).rotateX((float) Math.PI / 2 - 0.25f).rotateZ((age - late) * 1.9f + card.getId()).scale(size);
			MESH.card(m, card.card() + ghost, card.skin(), 0.10f, false, 1f - 0.18f * ghost);
		}
		DeckDrawer.flush(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), base, MESH, card.skin(), true, 0.45f);
		Vector3f head = new Vector3f(0, 0.15f, 0), tail = new Vector3f(back).mul(card.echo() ? 2.8f : 1.5f).add(head);
		// 띠가 카메라를 보게 하려면 카메라 기준 좌표가 필요하다
		Vector3f eye = dispatcher.camera.getPos().toVector3f();
		Vec3d at = card.getLerpedPos(delta);
		Vector3f shift = new Vector3f((float) (at.x - eye.x), (float) (at.y - eye.y), (float) (at.z - eye.z));
		Matrix4f view = new Matrix4f(base).translate(-shift.x, -shift.y, -shift.z);
		for (boolean under : new boolean[] {true, false}) {
			new Glow(consumers.getBuffer(under ? FxLayers.COLOR : FxLayers.GLOW), view, under).ribbon(new Vector3f(head).add(shift), new Vector3f(tail).add(shift), card.echo() ? 0.15f : 0.10f, card.echo() ? 0x3FF0C6 : CardFx.color(card.skin()), card.echo() ? 0.85f : 0.55f, 0f);
		}
	}

	@Override
	public Identifier getTexture(PlayingCardEntity entity) {
		return GamePainter.CUBE;
	}
}
