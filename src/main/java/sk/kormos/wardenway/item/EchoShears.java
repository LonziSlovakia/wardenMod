package sk.kormos.wardenway.item;

import java.util.List;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Echo shears behave exactly like normal shears (same ShearsItem behavior/tool component - wool,
 * vines, cobwebs, etc.), but additionally: breaking one leaf block also clears every leaf of the
 * same type connected to it (up to a limit), so the floating leaf clump left behind after tree
 * capitator strips a tree's logs can be cleared in one hit instead of one block at a time.
 *
 * Reuses ToolModes.connectedPositions - same "flood fill same Block type" logic as vein
 * mine/tree capitator, just triggered by holding echo shears + breaking leaves rather than by a
 * toggleable mode.
 */
public class EchoShears {
	private static final int LEAF_CLEAR_LIMIT = 128;
	private static boolean processing = false;

	public static void register() {
		PlayerBlockBreakEvents.AFTER.register(EchoShears::onBlockBroken);
	}

	private static void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
		if (processing || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		if (serverPlayer.getMainHandItem().getItem() != ModItems.ECHO_SHEARS || !state.is(BlockTags.LEAVES)) {
			return;
		}

		processing = true;
		try {
			List<BlockPos> extras = ToolModes.connectedPositions(level, pos, state, LEAF_CLEAR_LIMIT);
			for (BlockPos extra : extras) {
				if (!level.getBlockState(extra).isAir()) {
					serverPlayer.gameMode.destroyBlock(extra);
				}
			}
		} finally {
			processing = false;
		}
	}
}
