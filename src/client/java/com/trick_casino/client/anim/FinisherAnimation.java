package com.trick_casino.client.anim;

import static com.trick_casino.client.anim.Moves.*;

import com.trick_casino.client.fx.FinisherFx;
import net.minecraft.client.network.AbstractClientPlayerEntity;

/** 피니시 동안의 몸동작. 무기마다 키프레임 표 하나이고, 다른 무기 동작 위에 덮인다. */
public final class FinisherAnimation extends ChoreoAnimation {
	private static final float[][][] TABLES = {
			// 큐브: 두 손으로 조각을 불러 모으고 → 쥐어짜듯 비틀고 → 손뼉으로 터뜨린다
			{key(0), key(7, LEAN, -8, RP, -150, RY, -30, LP, -150, LY, 30, LIFT, .10f, HEAD, -14), key(11, LEAN, 6, RP, -88, RY, -34, LP, -88, LY, 34, RL, -16, LL, 18), key(14, TWIST, 24, RP, -92, RY, -14, RR, 40, LP, -80, LY, 40, LR, 30, RL, -18, LL, 18), key(20, TWIST, -24, RP, -80, RY, -40, RR, -30, LP, -92, LY, 14, LR, -40, RL, -18, LL, 18), key(26, TWIST, 26, RP, -96, RY, -10, RR, 46, LP, -78, LY, 42, LR, 34, RL, -18, LL, 18), key(32, TWIST, -26, RP, -78, RY, -42, RR, -34, LP, -96, LY, 10, LR, -46, RL, -18, LL, 18), key(38, RP, -90, RY, -30, LP, -90, LY, 30, RL, -14, LL, 14),
					key(45, LEAN, -10, RP, -84, RY, 60, LP, -84, LY, -60, HEAD, -8, LIFT, .08f), key(48, LEAN, 12, RP, -90, RY, -44, LP, -90, LY, 44, RL, -26, LL, 24, LIFT, -.08f), key(54, LEAN, 9, RP, -86, RY, -40, LP, -86, LY, 40, RL, -24, LL, 22), key(60)},
			// 카드: 왼손의 덱에서 뿌리고 → 지휘하듯 젓다가 → 하늘에서 움켜쥐어 끌어내린다
			{key(0), key(4, TWIST, -30, RP, -60, RY, -50, LP, -70, LY, 30), key(9, TWIST, 34, RP, -96, RY, 50, LP, -40, RL, -14, LL, 16), key(14, TWIST, -20, RP, -110, RY, -40, LP, -100, LY, 20), key(21, TWIST, 22, RP, -90, RY, 40, LP, -120, LY, 40), key(28, TWIST, -20, RP, -120, RY, -30, LP, -86, LY, -20), key(35, TWIST, 16, RP, -96, RY, 30, LP, -110, LY, 30), key(43, LEAN, -10, RP, -172, RY, -10, LP, -172, LY, 10, HEAD, -24, LIFT, .10f), key(47, LEAN, 16, RP, -58, RY, -24, LP, -58, LY, 24, RL, -30, LL, 26, LIFT, -.12f, HEAD, 6), key(54, LEAN, 13, RP, -54, RY, -20, LP, -54, LY, 20, RL, -28, LL, 24, LIFT, -.10f), key(60)},
			// 칩: 엄지로 튕겨 올리고 → 층마다 손바닥으로 밀고 → 하늘을 가리켰다가 내리찍는다
			{key(0), key(4, RP, -70, RY, -20, LEAN, 4), key(8, RP, -140, RY, -10, HEAD, -12), key(10, RP, -84, LP, -84, RY, -20, LY, 20, LEAN, 8, RL, -16, LL, 16), key(14, RP, -100, LP, -100, RY, 20, LY, -20), key(16, RP, -88, LP, -88, RY, -22, LY, 22, LEAN, 9, RL, -18, LL, 18), key(20, RP, -106, LP, -106, RY, 20, LY, -20), key(22, RP, -96, LP, -96, RY, -22, LY, 22, LEAN, 9, RL, -18, LL, 18), key(26, RP, -114, LP, -114, RY, 20, LY, -20), key(28, RP, -104, LP, -104, RY, -22, LY, 22, LEAN, 9, RL, -18, LL, 18), key(36, RP, -178, LEAN, -10, HEAD, -30, LP, 10, LY, -20, LIFT, .06f), key(41, RP, -186, LEAN, -14, HEAD, -34, LP, 14, LY, -24, LIFT, .10f),
					key(44, RP, -40, LEAN, 22, BOW, 14, HEAD, 6, LP, 30, LY, -30, RL, -40, LL, 30, LIFT, -.22f), key(51, RP, -36, LEAN, 20, BOW, 12, LP, 28, LY, -28, RL, -38, LL, 28, LIFT, -.20f), key(58)},
			// 요요: 던지고 → 손목으로 크게 돌려 감고 → 어깨에 걸어 등지고 당긴다
			{key(0), key(3, TWIST, -30, RP, -30, RY, -40), key(6, TWIST, 24, RP, -96, RY, 10, RL, -14, LL, 16), key(11, RP, -120, RY, -36, TWIST, -10), key(16, RP, -80, RY, 30, TWIST, 12), key(21, RP, -130, RY, -36, TWIST, -10), key(26, RP, -84, RY, 32, TWIST, 12), key(31, RP, -140, RY, -30, TWIST, -10), key(36, RP, -150, RY, 20, LEAN, -6, LP, -110, LY, 20), key(42, RP, -100, RY, -10, LP, -96, LY, 14, LEAN, 10, RL, -20, LL, 20), key(45, SPIN, 150, RP, -150, RY, 30, LP, -130, LY, -10, LEAN, 20, BOW, 16, RL, -34, LL, 26, LIFT, -.10f), key(50, SPIN, 160, RP, -140, RY, 30, LP, -120, LY, -10, LEAN, 16, BOW, 12, RL, -30, LL, 24, LIFT, -.08f), key(56, SPIN, 360)},
			// 발리송: 번개처럼 휘두르고 → 돌아서서 천천히 칼을 접는다
			{key(0), key(4, LEAN, 20, RP, -30, RY, -60, TWIST, -40, RL, -36, LL, 34, LIFT, -.10f), key(6, TWIST, 44, RP, -96, RY, 60, LEAN, 14, RL, -26, LL, 24), key(9, TWIST, -44, RP, -120, RY, -60, LEAN, 10), key(12, TWIST, 44, RP, -70, RY, 60, LEAN, 14), key(15, TWIST, -44, RP, -90, RY, -66, SPIN, 60), key(18, TWIST, 30, RP, -110, RY, 50, SPIN, 180), key(21, TWIST, -44, RP, -80, RY, -60, SPIN, 300), key(24, TWIST, 44, RP, -130, RY, 50, SPIN, 360), key(27, TWIST, -30, RP, -96, RY, -40, SPIN, 360, LEAN, 16, RL, -30, LL, 28), key(33, SPIN, 540, RP, -40, RY, 20, HEAD, 10), key(41, SPIN, 540, RP, -58, RY, 26, HEAD, 16, LP, 6), key(44, SPIN, 540, RP, -44, RY, 22, HEAD, 20, BOW, 4), key(51, SPIN, 540, RP, -36, RY, 16, HEAD, 14), key(56, SPIN, 720)},
			// 펜: 온몸으로 휘갈겨 쓰고 → 밑줄 → 마침표를 찌른다
			{key(0), key(5, TWIST, -30, RP, -150, RY, -30, HEAD, -8), key(11, TWIST, -14, RP, -90, RY, -10), key(16, TWIST, -4, RP, -140, RY, -4), key(22, TWIST, 8, RP, -88, RY, 10), key(28, TWIST, 18, RP, -134, RY, 20), key(32, TWIST, 24, RP, -70, RY, 34, LEAN, 6), key(38, TWIST, -38, RP, -62, RY, -50, LEAN, 8, RL, -14, LL, 16), key(45, TWIST, -52, RP, -84, RY, -66, LEAN, -6, LP, -80, LY, 10, RL, 16, LL, -14), key(48, TWIST, 30, RP, -92, RY, 6, LEAN, 18, LP, 30, RL, -40, LL, 32, FWD, .30f, LIFT, -.10f), key(55, TWIST, 26, RP, -90, RY, 4, LEAN, 16, LP, 26, RL, -38, LL, 30, FWD, .28f, LIFT, -.09f), key(60)},
	};
	private final AbstractClientPlayerEntity player;

	public FinisherAnimation(AbstractClientPlayerEntity player) {
		this.player = player;
	}

	@Override
	public boolean isActive() {
		FinisherFx.Run run = FinisherFx.of(player);
		if (run == null) {
			weight = 0;
			return false;
		}
		float t = run.time();
		weight = Math.min(1, Math.min(t / 3f, (run.plan.total - t) / 5f));
		now = Moves.sample(TABLES[run.plan.ordinal()], t);
		return weight > 0.001f;
	}
}
