package sk.kormos.wardenway.item;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

import sk.kormos.wardenway.entity.MasonChestLabel;
import sk.kormos.wardenway.entity.SculkWisp;
import sk.kormos.wardenway.entity.TuffMason;

/** Places a Tuff Mason / Sculk Wisp on the clicked block, owned by the player. A Wisp bucket leaves an empty bucket. */
public class CompanionItem extends Item {
	private final Supplier<EntityType<? extends Mob>> type;

	public CompanionItem(final Supplier<EntityType<? extends Mob>> type, final Item.Properties properties) {
		super(properties);
		this.type = type;
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null) {
			return InteractionResult.SUCCESS;
		}

		Player player = context.getPlayer();
		ItemStack stack = context.getItemInHand();
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Mob mob = this.type.get().create(level, null, pos, EntitySpawnReason.SPAWN_ITEM_USE, false, false);
		if (mob == null) {
			return InteractionResult.FAIL;
		}

		if (mob instanceof TuffMason mason) {
			mason.setOwner(player.getUUID());
			mason.setTier(stack.getOrDefault(ModDataComponents.MASON_TIER, TuffMason.TIER_NONE));
			mason.setBelt(stack.getOrDefault(ModDataComponents.MASON_BELT, MasonChestLabel.NO_BELT));
			mason.expedition().setExplorer(stack.getOrDefault(ModDataComponents.MASON_EXPLORER, false));
		} else if (mob instanceof SculkWisp wisp) {
			wisp.setOwner(player.getUUID());
			wisp.setPingsOff(stack.getOrDefault(ModDataComponents.WISP_PINGS_OFF, false));
		}
		level.addFreshEntity(mob);
		if (stack.is(ModItems.SCULK_WISP_BUCKET)) {
			player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
		} else if (!player.hasInfiniteMaterials()) {
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}
}
