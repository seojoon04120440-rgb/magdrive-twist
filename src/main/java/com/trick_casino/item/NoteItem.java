package com.trick_casino.item;

import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/** 설명 한 줄이 붙은 물건. */
public class NoteItem extends Item {
	private final String name;

	public NoteItem(String name, Settings settings) {
		super(settings);
		this.name = name;
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		tooltip.add(Text.translatable("tooltip.trick_casino." + name).formatted(Formatting.GRAY));
	}
}
