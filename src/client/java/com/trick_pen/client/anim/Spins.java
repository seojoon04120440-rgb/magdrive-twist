package com.trick_pen.client.anim;

import static com.trick_pen.client.anim.Spin.*;

/** 펜 돌리기 대본 모음. 이름은 실제 기술에서 가져왔다. 대기 동작의 시간은 느린 회전 기준이고, 회전수가 오르면 그만큼 빨리 흐른다. */
public final class Spins {
	/** 썸 어라운드: 중지로 밀어 엄지를 한 바퀴 돌려 받는다. 두 번 잇는다. */
	public static final Spin THUMB_AROUND = new Spin().at(3f, HOLD, 0, -0.10f, 0, 62, 0, 6, 0.4f, SMOOTH).step(6.5f, THUMB, 250, 1, 4, 0.1f, EVEN).step(3.5f, HOLD, 40, 1, 6, 0.3f, EVEN)
			.step(6.5f, THUMB, 250, 1, 4, 0f, EVEN).step(3.5f, HOLD, 44, 1, 6, 0.3f, EVEN);
	/** 소닉: 중지와 약지 사이에서 검지와 중지 사이로, 한 바퀴 돌며 뛰어넘는다. */
	public static final Spin SONIC = new Spin().step(4f, SLOT23, 100, 0, 22, 0.2f, SMOOTH).step(5.5f, SLOT12, 100, 1, 20, 0.1f, EVEN).step(5f, SLOT23, 100, -1, 22, 0.1f, EVEN).step(5.5f, SLOT12, 100, 1, 20, 0.1f, EVEN).step(4.5f, HOLD, 48, 1, 6, 0.3f, EVEN);
	/** 차지: 두 손가락 사이에 비스듬히 끼운 채 원뿔을 그리며 이어 돈다. */
	public static final Spin CHARGE = new Spin().step(4f, SLOT23, 60, 0, 58, 0.3f, SMOOTH).step(6f, SLOT23, 60, 1, 58, 0.3f, EVEN).step(5.5f, SLOT23, 60, 1, 58, 0.3f, EVEN).step(5.5f, SLOT23, 60, 1, 56, 0.2f, EVEN).step(4.5f, SLOT12, 70, 1, 30, 0.1f, EVEN).step(4.5f, HOLD, 40, 1, 6, 0.3f, EVEN);

	/** 1타: 엄지를 돌아 나온 펜으로 왼쪽을 긋는다. */
	public static final Spin PASS_THUMB = new Spin().step(1.9f, THUMB, 70, 1, 2, -0.4f, EVEN).step(2.6f, THUMB, 100, 1, 2, -0.2f, EVEN).step(2.6f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 2타: 소닉으로 손가락을 건너뛰며 되돌려 긋는다. */
	public static final Spin PASS_SONIC = new Spin().step(1.9f, SLOT12, 60, -1, 12, -0.3f, EVEN).step(2.6f, SLOT23, 40, -1, 16, 0f, EVEN).step(2.6f, HOLD, 44, -1, 6, 0.3f, SMOOTH);
	/** 3타: 차지의 원뿔을 앞으로 내지른다. */
	public static final Spin PASS_CHARGE = new Spin().step(1.9f, SLOT23, 20, 1, 40, -0.6f, EVEN).step(2.6f, SLOT23, 60, 1, 46, -0.2f, EVEN).step(3.0f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 캐치 & 윕: 위로 튕겨 띄운 펜이 두 바퀴 돌고, 낚아채 채찍처럼 긋는다. 잡기 4, 발사 6. */
	public static final Spin WHIP = new Spin().at(1.8f, OPEN, 0, 0, 0, 60, 1, 0, 0, EVEN).at(1.6f, OPEN, 0.10f, 0.35f, 0, 90, 1, 0, 0, EVEN).step(0.6f, FIST, 64, 0, 0, -1.7f, SMOOTH).step(2.0f, FIST, 92, 0, 0, -1.9f, SNAP).step(3.4f, FIST, 78, 0, 0, -1.9f, SMOOTH)
			.step(3.0f, THUMB, 60, 1, 4, 0, EVEN).step(2.6f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 회전수가 모자랄 때의 캐치: 가볍게 띄웠다 받아 더 빨리 돌린다. */
	public static final Spin CATCH = new Spin().at(2.2f, OPEN, 0, -0.35f, 0, 80, 1, 0, 0, EVEN).step(1.8f, HOLD, 60, 1, 6, 0.3f, SNAP).step(3f, THUMB, 70, 1, 4, 0, EVEN).step(3f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 블링크 스핀: 앞으로 뻗은 손끝에서 바퀴처럼 돈다. */
	public static final Spin DASH = new Spin().step(1.2f, THUMB, 60, 0, 2, 0, SMOOTH).step(5.5f, THUMB, 80, 3, 2, 0, EVEN).step(3f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 무게 추 바꾸기: 펜을 세워 들고 갈아 끼운다. */
	public static final Spin SWAP = new Spin().step(4f, HOLD, 78, 0, 18, 1.4f, SMOOTH).step(6f, HOLD, 88, 0, 24, 1.6f, SMOOTH).step(4f, THUMB, 60, 1, 4, 0, EVEN).step(3f, HOLD, 40, 1, 6, 0.3f, SMOOTH);
	/** 인피니티: 내내 엄지 위에서 돌다가 마지막에 낚아챈다. */
	public static final Spin STORM = new Spin().step(4f, THUMB, 60, 2, 2, 0, EVEN).step(22f, THUMB, 60, 13, 2, 0, EVEN).at(3f, OPEN, 0, 0, 0, 80, 2, 0, 0, EVEN).step(1.4f, FIST, 70, 0, 0, -1.7f, SMOOTH).step(6.6f, FIST, 84, 0, 0, -1.9f, SMOOTH).step(4f, HOLD, 40, 1, 6, 0.3f, SMOOTH);

	private Spins() {
	}
}
