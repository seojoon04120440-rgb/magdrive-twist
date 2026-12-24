package com.trick_casino.gear;

import java.util.Locale;
import net.minecraft.text.Text;

/** 타로 카드. 숫자가 아니라 싸우는 규칙을 바꾼다. 좋은 점과 나쁜 점이 하나씩 있다. */
public enum Tarot {
	/** 무기를 바꾼 뒤 첫 타 두 배, 같은 무기로 오래 치면 약해진다. */
	FOOL(0),
	/** 궁극기를 써도 모멘텀이 절반 남는다. 모멘텀이 낮으면 약하다. */
	MAGICIAN(1),
	/** 가만히 있으면 사라지고, 그 뒤 첫 타가 세 배. */
	HERMIT(9),
	/** 한 대마다 운에 맡긴다. */
	WHEEL(10),
	/** 공중에서 강하고 땅에서 약하다. */
	HANGED(12),
	/** 체력이 적을수록 강하고, 회복은 절반. */
	DEATH(13),
	/** 처치하면 터진다. 받는 피해가 조금 는다. */
	TOWER(16),
	/** 밝은 곳에서 강하고 어두운 곳에서 약하다. */
	SUN(19);

	/** 카드에 적힌 번호. */
	public final int number;

	Tarot(int number) {
		this.number = number;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Text line(boolean good) {
		return Text.translatable("tarot.trick_casino." + key() + (good ? ".good" : ".bad"));
	}
}
