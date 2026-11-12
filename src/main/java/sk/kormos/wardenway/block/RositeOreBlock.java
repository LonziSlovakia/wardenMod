package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.item.ModItems;

/**
 * Rosite Ore: only a Netherite or Warden Pickaxe can mine it. Any weaker pickaxe makes the block take
 * "forever" (WRONG_TOOL_PROGRESS per tick = about four minutes) and the loot table drops nothing for it.
 * The client asks this same method, so the cracks on screen match what the server does.
 */
public class RositeOreBlock extends Block {
	private static final float WRONG_TOOL_PROGRESS = 0.0002F;

	public RositeOreBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	public static boolean canMine(final ItemStack tool) {
		return tool.is(Items.NETHERITE_PICKAXE) || tool.is(ModItems.WARDEN_PICKAXE);
	}

	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		return canMine(player.getMainHandItem()) ? super.getDestroyProgress(state, player, level, pos) : WRONG_TOOL_PROGRESS;
	}
}
