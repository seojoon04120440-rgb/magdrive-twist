package com.trick_casino.kit;

import com.trick_casino.item.NoteItem;
import com.trick_casino.registry.CasinoEntities;
import com.trick_casino.registry.CasinoSounds;
import java.util.List;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** 트릭 도구. 표식 카드와 연막탄은 손에 들고 우클릭하거나, 가방에 둔 채 키로 쓴다. 조커와 발판은 지니고만 있으면 된다. */
public class KitItem extends NoteItem {
	/** 이 도구를 쓰는 키의 번역 이름. 없으면 null. */
	private final String key;
	private final Kit.Action action;

	public KitItem(String name, Kit.Action action, String key, Settings settings) {
		super(name, settings);
		this.action = action;
		this.key = key;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
		ItemStack stack = player.getStackInHand(hand);
		if (action == null) {
			return TypedActionResult.pass(stack);
		}
		if (player instanceof ServerPlayerEntity user) {
			Kit.act(user, action);
		}
		return TypedActionResult.success(stack, false);
	}

	@Override
	public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
		super.appendTooltip(stack, world, tooltip, context);
		tooltip.add((key == null ? Text.translatable("tooltip.trick_casino.carry") : Text.translatable("tooltip.trick_casino.kit_key", Text.keybind(key))).formatted(Formatting.DARK_GRAY));
	}

	/** 연습용 더미를 세우는 물건. */
	public static class Dummy extends NoteItem {
		public Dummy(Settings settings) {
			super("training_dummy", settings);
		}

		@Override
		public ActionResult useOnBlock(ItemUsageContext context) {
			World world = context.getWorld();
			Vec3d at = Vec3d.ofBottomCenter(context.getWorld().getBlockState(context.getBlockPos()).isReplaceable() ? context.getBlockPos() : context.getBlockPos().offset(context.getSide()));
			if (!world.isSpaceEmpty(CasinoEntities.TRAINING_DUMMY.createSimpleBoundingBox(at.x, at.y, at.z))) {
				return ActionResult.FAIL;
			}
			if (!world.isClient) {
				DummyEntity dummy = new DummyEntity(CasinoEntities.TRAINING_DUMMY, world);
				dummy.refreshPositionAndAngles(at.x, at.y, at.z, 0, 0);
				dummy.face(context.getPlayerYaw() + 180);
				world.spawnEntity(dummy);
				world.playSound(null, at.x, at.y, at.z, CasinoSounds.DUMMY_HIT, SoundCategory.BLOCKS, 0.8f, 0.7f);
				context.getStack().decrement(1);
			}
			return ActionResult.success(world.isClient);
		}
	}
}
