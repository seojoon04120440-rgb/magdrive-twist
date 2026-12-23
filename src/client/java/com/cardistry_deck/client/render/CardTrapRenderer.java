package com.cardistry_deck.client.render;

import com.cardistry_deck.DeckConfig;
import com.cardistry_deck.entity.CardTrapEntity;
import com.magdrive_twist.client.render.GamePainter;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;

/** 바닥에 비스듬히 꽂힌 카드 일곱 장. */
public final class CardTrapRenderer extends EntityRenderer<CardTrapEntity> {
	private static final CardMesh MESH = new CardMesh();

	public CardTrapRenderer(EntityRendererFactory.Context context) {
		super(context);
		shadowRadius = 0f;
	}

	@Override
	public void render(CardTrapEntity trap, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light) {
		float age = trap.age + delta, rise = MathHelper.clamp(age / 1.6f, 0f, 1f);
		// 베는 시간이 끝나면 하나씩 쓰러져 바닥에 눕고, 치워지기 직전에 작아진다
		float size = 0.115f * MathHelper.clamp((DeckConfig.TRAP_LINGER - age) / 8f, 0f, 1f);
		if (rise <= 0f || size <= 0.001f) {
			return;
		}
		MESH.reset();
		for (int i = 0; i < 7; i++) {
			float turn = (float) Math.toRadians(trap.getYaw()) + i * 0.8976f, out = 0.30f + 0.26f * (i * 5 % 7) / 7f, fall = MathHelper.clamp((age - DeckConfig.TRAP_TICKS - i * 0.7f) / 4f, 0f, 1f), lean = MathHelper.lerp(fall * fall, 0.45f + 0.10f * (i % 3), 1.555f);
			Matrix4f m = new Matrix4f().rotateY(turn).translate(0, 0, out).translate(0, fall * (0.012f + 0.004f * i), 0).rotateX(lean).translate(0, (rise - 0.55f) * 0.34f * (1f - fall), 0).rotateZ((i % 3 - 1) * 0.35f).rotateY(i % 2 == 0 ? 0 : (float) Math.PI).scale(size);
			MESH.card(m, i * 11 + trap.getId(), trap.skin(), 0.06f, false, 1f);
		}
		DeckDrawer.flush(new GamePainter(consumers, light, OverlayTexture.DEFAULT_UV, null), new Matrix4f(matrices.peek().getPositionMatrix()), MESH, trap.skin(), true, age < DeckConfig.TRAP_TICKS ? 0.3f : 0.1f);
	}

	@Override
	public Identifier getTexture(CardTrapEntity entity) {
		return GamePainter.CUBE;
	}
}
