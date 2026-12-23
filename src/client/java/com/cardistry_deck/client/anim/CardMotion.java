package com.cardistry_deck.client.anim;

import com.magdrive_twist.client.anim.Curve;
import java.util.ArrayList;
import java.util.List;

/** 동작 하나. 핵심 자세(키) 여러 장을 시간순으로 놓으면, 바뀌는 채널만 부드러운 곡선으로 잇는다. */
public final class CardMotion {
	/** 기준 길이(틱)와 타격이 일어나는 진행도. */
	public final float ticks, impact;
	private final List<Key> hands = new ArrayList<>(), body = new ArrayList<>();
	private Curve[] handCurves, bodyCurves;

	private record Key(float at, CardPose pose) {
	}

	/** 앞 키를 이어받아 고칠 곳만 적는다. */
	public interface Edit {
		void apply(CardPose pose);
	}

	private final CardPose restHands, restBody;

	CardMotion(float ticks, float impact) {
		this(ticks, impact, CardPose.hands(), CardPose.body());
	}

	/** 다른 무기(트릭 칩)는 제 기본 자세에서 시작하고 끝난다. */
	public CardMotion(float ticks, float impact, CardPose restHands, CardPose restBody) {
		this.ticks = ticks;
		this.impact = impact;
		this.restHands = restHands;
		this.restBody = restBody.set(CardPose.STANCE, 1);
		hands.add(new Key(0, restHands));
		body.add(new Key(0, restBody));
	}

	public CardMotion hand(float at, Edit edit) {
		return add(hands, at, edit);
	}

	public CardMotion body(float at, Edit edit) {
		return add(body, at, edit);
	}

	private CardMotion add(List<Key> keys, float at, Edit edit) {
		CardPose pose = keys.get(keys.size() - 1).pose.copy();
		edit.apply(pose);
		keys.add(new Key(at, pose));
		return this;
	}

	/** 기본 자세로 돌아오며 끝난다. */
	public CardMotion done() {
		hands.add(new Key(1, restHands));
		CardPose end = restBody.copy();
		// 한 바퀴 돈 몸은 되감지 않고 그 자리에서 끝난다
		end.set(CardPose.SPIN, Math.round(body.get(body.size() - 1).pose.get(CardPose.SPIN) / 360f) * 360f);
		body.add(new Key(1, end));
		return build();
	}

	/** 마지막 키에서 멈춘 채 끝난다 (이어지는 동작용). */
	public CardMotion build() {
		handCurves = curves(hands);
		bodyCurves = curves(body);
		return this;
	}

	private static Curve[] curves(List<Key> keys) {
		Curve[] out = new Curve[CardPose.COUNT];
		for (int c = 0; c < CardPose.COUNT; c++) {
			float[] flat = new float[keys.size() * 2];
			for (int i = 0; i < keys.size(); i++) {
				flat[i * 2] = keys.get(i).at;
				flat[i * 2 + 1] = keys.get(i).pose.v[c];
			}
			out[c] = Curve.of(flat);
		}
		return out;
	}

	public CardPose hands(float p) {
		return sample(handCurves, p);
	}

	public CardPose body(float p) {
		return sample(bodyCurves, p);
	}

	private static CardPose sample(Curve[] curves, float p) {
		CardPose pose = new CardPose();
		for (int c = 0; c < CardPose.COUNT; c++) {
			pose.v[c] = curves[c].at(p);
		}
		return pose;
	}
}
