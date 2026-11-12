package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.accessory.RingCharm;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.block.PearlClamBlock;
import sk.kormos.wardenway.item.ModItems;

/**
 * v1.5 hints (Lonzi: "if it's too much, I'll say remove it"):
 *   - item tooltips for the Tide Ring (what it does, its charm), Pearl, Pearl Clam, Frozen Cache, Deep Ice,
 *   - a line under the crosshair while you look at a Pearl Clam with a Pearl ("Right Click - take the Pearl", the key as bound)
 *     or at a Frozen Cache, like the prompts for horses and boats.
 */
public final class WardenHints {
	private static final int HINT_COLOR = 0xFFE0E0E0;

	private WardenHints() {
	}

	public static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> tooltip(stack, lines));
		HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, WardenHeart.id("look_hint"), (graphics, delta) -> lookHint(graphics));
	}

	private static void tooltip(final ItemStack stack, final java.util.List<Component> lines) {
		if (stack.is(ModItems.TIDE_RING)) {
			lines.add(grey("tooltip.wardenheart.tide_ring"));
			RingCharm charm = RingCharm.of(stack);
			lines.add(charm == null ? grey("tooltip.wardenheart.tide_ring.no_charm")
					: Component.translatable("tooltip.wardenheart.tide_ring.charm", Component.translatable("charm.wardenheart." + charm.id)).withStyle(ChatFormatting.AQUA));
		} else if (stack.is(ModItems.PEARL)) {
			lines.add(grey("tooltip.wardenheart.pearl"));
		} else if (stack.is(ModItems.PEARL_CLAM)) {
			lines.add(grey("tooltip.wardenheart.pearl_clam"));
		} else if (stack.is(ModItems.DEEP_ICE)) {
			lines.add(grey("tooltip.wardenheart.deep_ice"));
		} else if (stack.is(ModItems.FROZEN_CACHE)) {
			lines.add(grey("tooltip.wardenheart.frozen_cache"));
			ItemStack inside = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
			if (!inside.isEmpty()) {
				lines.add(Component.translatable("tooltip.wardenheart.frozen_cache.inside", inside.getHoverName()).withStyle(ChatFormatting.AQUA));
			}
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
		} else if (state.is(ModBlocks.FROZEN_CACHE)) {
			hint = Component.translatable("hint.wardenheart.frozen_cache");
		}
		if (hint != null) {
			int width = minecraft.font.width(hint);
			graphics.text(minecraft.font, hint, (graphics.guiWidth() - width) / 2, graphics.guiHeight() / 2 + 12, HINT_COLOR);
		}
	}
}
