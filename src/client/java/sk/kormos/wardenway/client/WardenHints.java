package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.accessory.RingCharm;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.block.PearlClamBlock;
import sk.kormos.wardenway.item.ModItems;

/**
 * v1.5 hints, trimmed in v1.5.1 (Lonzi):
 *   - in the tooltip only the bracelet's charm,
 *   - while you look at a Pearl Clam with a Pearl: "Right Click - take the Pearl" (the key as bound) where vanilla shows the mount
 *     prompt over the hotbar. Nothing for the Frozen Cache - the player should work it out.
 */
public final class WardenHints {
	private static final int HINT_COLOR = 0xFFE0E0E0;
	private static final int MOUNT_PROMPT_Y = 68; // where vanilla shows "Press Shift to dismount" over the hotbar

	private WardenHints() {
	}

	public static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> tooltip(stack, lines));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, WardenHeart.id("look_hint"), (graphics, delta) -> lookHint(graphics));
	}

	// Lonzi: no descriptions (vanilla items have none either) - only the bracelet's charm, the way vanilla lists an armor trim.
	private static void tooltip(final ItemStack stack, final java.util.List<Component> lines) {
		RingCharm charm = stack.is(ModItems.TIDE_RING) ? RingCharm.of(stack) : null;
		if (charm != null) {
			lines.add(Component.translatable("tooltip.wardenheart.tide_ring.charm", Component.translatable("charm.wardenheart." + charm.id)).withStyle(ChatFormatting.AQUA));
		}
	}

	private static Component grey(final String key) {
		return Component.translatable(key).withStyle(ChatFormatting.GRAY);
	}

	private static void lookHint(final GuiGraphicsExtractor graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.level == null || minecraft.player == null || minecraft.gui.screen() != null
				|| !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
		Component hint = null;
		if (state.is(ModBlocks.PEARL_CLAM) && state.getValue(PearlClamBlock.HAS_PEARL)) {
			hint = Component.translatable("hint.wardenheart.pearl_clam", minecraft.options.keyUse.getTranslatedKeyMessage());
		}
		if (hint != null) {
			int width = minecraft.font.width(hint);
			graphics.text(minecraft.font, hint, (graphics.guiWidth() - width) / 2, graphics.guiHeight() - MOUNT_PROMPT_Y, HINT_COLOR);
		}
	}
}
