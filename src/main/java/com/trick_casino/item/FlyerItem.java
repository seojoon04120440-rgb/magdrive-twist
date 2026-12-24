package com.trick_casino.item;

import com.trick_casino.CasinoMod;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.map.MapIcon;
import net.minecraft.item.map.MapState;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

/** 카지노 전단지. 쓰면 가장 가까운 버려진 카지노가 표시된 지도가 된다. */
public class FlyerItem extends NoteItem {
	public static final TagKey<Structure> CASINOS = TagKey.of(RegistryKeys.STRUCTURE, CasinoMod.id("casinos"));

	private final TagKey<Structure> place;
	private final String map;

	public FlyerItem(Settings settings) {
		this("flyer", CASINOS, "casino_map", settings);
	}

	/** @param place 찾아갈 건물, map = 지도 이름 */
	public FlyerItem(String name, TagKey<Structure> place, String map, Settings settings) {
		super(name, settings);
		this.place = place;
		this.map = map;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (!(world instanceof ServerWorld server)) {
			return TypedActionResult.success(stack);
		}
		BlockPos found = server.locateStructure(place, player.getBlockPos(), 80, false);
		if (found == null) {
			player.sendMessage(Text.translatable(place == CASINOS ? "message.trick_casino.no_casino" : "message.trick_casino.no_place"), true);
			return TypedActionResult.fail(stack);
		}
		ItemStack map = FilledMapItem.createMap(server, found.getX(), found.getZ(), (byte) 2, true, true);
		FilledMapItem.fillExplorationMap(server, map);
		MapState.addDecorationsNbt(map, found, "+", MapIcon.Type.RED_X);
		map.setCustomName(Text.translatable("item.trick_casino." + map));
		world.playSound(null, player.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.PLAYERS, 1f, 1f);
		if (!player.getAbilities().creativeMode) {
			stack.decrement(1);
		}
		if (stack.isEmpty()) {
			return TypedActionResult.success(map);
		}
		if (!player.getInventory().insertStack(map)) {
			player.dropItem(map, false);
		}
		return TypedActionResult.success(stack);
	}
}
