package sk.kormos.wardenway.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import sk.kormos.wardenway.entity.TuffMason;

/**
 * Mason's Plan: Shift + right-click a chest to remember it, right-click two blocks to mark the corners of a
 * box, then right-click a Tuff Mason to hand it over (TuffMason.takePlan). G switches what the box is for:
 * animals, trees, farm, build, mine - the Mason needs the matching tier.
 */
public class MasonPlanItem extends Item {
	public MasonPlanItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		ItemStack stack = context.getItemInHand();
		MasonPlan plan = stack.getOrDefault(ModDataComponents.MASON_PLAN, MasonPlan.EMPTY);
		BlockPos clicked = context.getClickedPos();
		if (HopperBlockEntity.getContainerAt(level, clicked) != null) {
			stack.set(ModDataComponents.MASON_PLAN, plan.withChest(clicked));
			player.sendOverlayMessage(Component.translatable("item.wardenheart.mason_plan.chest", clicked.toShortString()));
		} else {
			// Mining marks the clicked blocks themselves, every other mode the space on top of them.
			boolean mining = stack.getOrDefault(ModDataComponents.TOOL_MODE, 0) == TuffMason.PLAN_MINE;
			BlockPos corner = mining ? clicked : clicked.relative(context.getClickedFace());
			MasonPlan marked = plan.withCorner(corner);
			stack.set(ModDataComponents.MASON_PLAN, marked);
			String key = marked.cornerB().isPresent() ? "item.wardenheart.mason_plan.corner_b" : "item.wardenheart.mason_plan.corner_a";
			player.sendOverlayMessage(Component.translatable(key, corner.toShortString()));
		}
		return InteractionResult.SUCCESS;
	}
}
