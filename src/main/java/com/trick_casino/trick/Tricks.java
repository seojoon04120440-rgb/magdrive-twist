package com.trick_casino.trick;

import com.google.gson.JsonObject;
import com.trick_casino.CasinoMod;
import net.minecraft.advancement.criterion.AbstractCriterion;
import net.minecraft.advancement.criterion.AbstractCriterionConditions;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.predicate.entity.AdvancementEntityPredicateDeserializer;
import net.minecraft.predicate.entity.AdvancementEntityPredicateSerializer;
import net.minecraft.predicate.entity.LootContextPredicate;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;

/** 업적의 조건: 연계, 피니시, 숙련도, 배틀 링. 업적 파일에서는 {"trigger": "trick_casino:trick", "conditions": {"trick": "이름"}} */
public final class Tricks extends AbstractCriterion<Tricks.Conditions> {
	private static final Identifier ID = CasinoMod.id("trick");
	private static final Tricks CRITERION = Criteria.register(new Tricks());

	private Tricks() {
	}

	public static void register() {
		// 클래스가 읽히는 순간 위의 필드가 등록된다
	}

	/** 묘기 하나를 해냈다. */
	public static void done(ServerPlayerEntity player, String trick) {
		if (player.networkHandler != null) {
			CRITERION.trigger(player, conditions -> conditions.trick.equals(trick));
		}
	}

	@Override
	public Identifier getId() {
		return ID;
	}

	@Override
	protected Conditions conditionsFromJson(JsonObject json, LootContextPredicate player, AdvancementEntityPredicateDeserializer deserializer) {
		return new Conditions(player, JsonHelper.getString(json, "trick"));
	}

	public static final class Conditions extends AbstractCriterionConditions {
		private final String trick;

		Conditions(LootContextPredicate player, String trick) {
			super(ID, player);
			this.trick = trick;
		}

		@Override
		public JsonObject toJson(AdvancementEntityPredicateSerializer serializer) {
			JsonObject json = super.toJson(serializer);
			json.addProperty("trick", trick);
			return json;
		}
	}
}
