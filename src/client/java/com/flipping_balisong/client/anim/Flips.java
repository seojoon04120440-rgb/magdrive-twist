package com.flipping_balisong.client.anim;

import static com.flipping_balisong.client.anim.Flip.*;

/** 칼이 손가락 사이에서 도는 대본 모음. 팔의 움직임은 BalisongMotions 에 있고 두 표의 시간이 맞물린다. */
public final class Flips {
	/** 대기 1: 바이트 핸들을 넘기고 → 칼날까지 접었다가 → 다시 펼치고 → 엄지 위로 한 바퀴 굴려 받는다. */
	public static final Flip ROLLOVER = new Flip().pinch(6, SAFE, 1.0f, 2, 0, 0, 180, SNAP).pinch(6, SAFE, 1.0f, 60, 0, 180, 180, SNAP).pinch(3, SAFE, 1.0f, 38, 0, 180, 180, SMOOTH)
			.pinch(6, SAFE, 1.0f, -4, 0, 0, 180, SNAP).pinch(6, SAFE, 1.0f, 34, 0, 0, 0, SNAP)
			.step(4.5f, TANG, 0.25f, -1.45f, 0.62f, PINCH_H, 214, 1, 34, 20, ROLL, SPIN).step(4.5f, TANG, 0.25f, -1.45f, 0.50f, PINCH_H, 30, 1, 6, 4, ROLL, SPIN)
			.fist(3.5f, REST_ANGLE, 0, SNAP).fist(16, REST_ANGLE, 0, SMOOTH);
	/** 대기 2: 검지에 걸어 두 바퀴 돌리고(채플린), 양쪽 핸들을 엇갈려 부채처럼 펼쳤다 모은다. */
	public static final Flip FANNING = new Flip().step(4, TANG, 0f, -1.55f, 0.50f, PINCH_H, 60, 0, 10, 10, INDEX, SMOOTH).step(5, TANG, 0f, -1.55f, 0.50f, PINCH_H, 60, 1, 26, 18, INDEX, SPIN).step(5, TANG, 0f, -1.55f, 0.50f, PINCH_H, 40, 1, 8, 8, INDEX, SPIN)
			.pinch(5, SAFE, 1.1f, 18, 0, 0, 150, SNAP).pinch(5, SAFE, 1.1f, 50, 0, 120, 30, SNAP).pinch(5, SAFE, 1.1f, 6, 0, 10, 165, SNAP).pinch(5, SAFE, 1.1f, 30, 0, 0, 0, SNAP)
			.fist(3.5f, REST_ANGLE, 0, SNAP).fist(16, REST_ANGLE, 0, SMOOTH);
	/** 1타 Y2K 롤오버: 엄지 위로 한 바퀴 넘겨 받으며 벤다. */
	public static final Flip Y2K = new Flip().step(1.2f, TANG, 0.3f, -1.40f, 0.55f, PINCH_H, 205, 1, 26, 12, ROLL, SPIN).step(1.0f, SAFE, 1.5f, -0.9f, 0.2f, -0.7f, 40, 1, 0, 0, PINCH, SPIN).fist(3.2f, 58, 0, SMOOTH)
			.pinch(2.2f, SAFE, 1.2f, 20, 0, 0, 130, SNAP).fist(2.4f, REST_ANGLE, 0, SNAP);
	/** 2타 채플린: 검지에 걸어 두 바퀴 감고 반대로 벤다. */
	public static final Flip CHAPLIN = new Flip().step(1.2f, TANG, 0f, -1.50f, 0.45f, PINCH_H, 200, 1, 16, 16, INDEX, SPIN).step(1.1f, TANG, 0f, -1.40f, 0.40f, PINCH_H, 40, 1, 6, 6, INDEX, SPIN).fist(3.1f, 52, 0, SMOOTH)
			.step(2.4f, TANG, 0.2f, -1.40f, 0.50f, PINCH_H, 30, 1, 12, 12, ROLL, SPIN).fist(2.4f, REST_ANGLE, 0, SNAP);
	/** 3타 아이스픽: 손안에서 뒤집어 칼끝을 새끼손가락 쪽으로 빼고 내리꽂는다. 되돌릴 때 한 바퀴 더. */
	public static final Flip ICEPICK = new Flip().step(1.6f, TANG, 0.2f, -1.45f, 0.45f, PINCH_H, 120, 1, 20, 8, INDEX, SPIN).step(1.4f, SAFE, 2.0f, REST_X, REST_Y, REST_H, 196, 0, 0, 0, FIST, SNAP).fist(5.4f, 196, 0, SMOOTH)
			.step(2.2f, TANG, 0.2f, -1.45f, 0.45f, PINCH_H, 330, 0, 14, 14, ROLL, SPIN).step(2.0f, TANG, 0.2f, -1.45f, 0.45f, PINCH_H, 30, 0, 4, 4, ROLL, SPIN).fist(2.4f, REST_ANGLE, 0, SNAP);
	/** 패링: 얼굴 앞에서 칼을 바퀴처럼 돌려 방패를 만든다. */
	public static final Flip GUARD = new Flip().step(1.4f, TANG, 0f, -1.55f, 0.45f, PINCH_H, 120, 0, 24, 24, INDEX, SPIN).step(8f, TANG, 0f, -1.55f, 0.45f, PINCH_H, 40, 3, 24, 24, INDEX, SPIN).fist(2.6f, REST_ANGLE, 0, SNAP);
	/** 받아 냈다: 칼날을 세워 막고 버틴 뒤 한 바퀴 돌려 턴다. */
	public static final Flip CLASH = new Flip().fist(0.8f, 72, 0, SNAP).fist(4.2f, 66, 0, SMOOTH).step(3.2f, TANG, 0.2f, -1.45f, 0.50f, PINCH_H, 40, 1, 14, 10, ROLL, SPIN).fist(2.6f, REST_ANGLE, 0, SNAP);
	/** 스냅 윕: 완전히 접었다가 채찍처럼 한 번에 편다. */
	public static final Flip WHIP = new Flip().pinch(3.4f, SAFE, 1.3f, 70, 0, 180, 180, SNAP).pinch(1.6f, SAFE, 1.6f, 62, 0, 0, 0, SNAP).fist(3.4f, 74, 0, SMOOTH).pinch(3.0f, SAFE, 1.2f, 20, 0, 0, 140, SNAP).fist(2.6f, REST_ANGLE, 0, SNAP);
	/** 마감 바꾸기: 접어서 갈고 펼친다. 접힌 사이(6~8틱)에 색이 바뀐다. */
	public static final Flip SWAP = new Flip().pinch(3f, SAFE, 1.2f, 10, 0, 0, 180, SNAP).pinch(3f, SAFE, 1.2f, 60, 0, 180, 180, SNAP).pinch(2.5f, SAFE, 1.2f, 50, 1, 180, 180, SPIN).pinch(3f, SAFE, 1.2f, 0, 0, 0, 180, SNAP).pinch(3f, SAFE, 1.2f, 30, 0, 0, 0, SNAP).fist(3f, REST_ANGLE, 0, SNAP);
	/** 블레이드 스톰: 여섯 번 베는 내내 돌고, 마지막에 뒤집어 꽂는다. */
	public static final Flip STORM = new Flip().step(5f, TANG, 0f, -1.55f, 0.45f, PINCH_H, 60, 3, 16, 16, INDEX, SPIN).fist(2f, 55, 0, SNAP).fist(1f, 58, 0, SMOOTH).fist(3f, 50, 1, SPIN).fist(3f, 58, 1, SPIN).fist(3f, 50, 1, SPIN).fist(3f, 58, 1, SPIN).fist(3f, 50, 0, SMOOTH)
			.step(2.5f, SAFE, 2.0f, REST_X, REST_Y, REST_H, 196, 1, 0, 0, FIST, SNAP).fist(6.5f, 196, 0, SMOOTH).step(4f, TANG, 0.2f, -1.45f, 0.45f, PINCH_H, 30, 1, 10, 10, ROLL, SPIN).fist(3f, REST_ANGLE, 0, SNAP);

	private Flips() {
	}
}
