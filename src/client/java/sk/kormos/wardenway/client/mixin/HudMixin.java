package sk.kormos.wardenway.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Shifts ONLY the tool-mode action-bar toast (ToolModes.announceMode) one text line lower than
 * vanilla's default action-bar position - the user found the default spot (68px above the very
 * bottom of the screen, right above the hotbar) too high/cramped for how often this toast pops up.
 *
 * Deliberately conditional on the message being one of ours (translation key prefix
 * "wardenheart.tool_mode.") rather than moving the constant unconditionally: extractOverlayMessage
 * renders whatever Component the server last sent via sendOverlayMessage/ClientboundSetActionBarTextPacket
 * - vanilla itself reuses that same field for things like "Can't sleep now" or resource-pack action
 * bar messages, and other mods may send their own too. Shifting it unconditionally would move
 * every one of those down as well, not just the tool-mode toast.
 *
 * Verified against decompiled Hud.java (`gradlew genClientOnlySources`) - extractOverlayMessage has
 * exactly one literal int 68 (the two 255 literals are the alpha clamp, unrelated), so no ordinal
 * needed on the @Constant match.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	// One line of vanilla's default font (9px) - "one line lower" per the user's request.
	private static final int LINE_HEIGHT = 9;
	private static final String TOOL_MODE_KEY_PREFIX = "wardenheart.tool_mode.";

	@Shadow
	@Nullable
	private Component overlayMessageString;

	@ModifyConstant(method = "extractOverlayMessage", constant = @Constant(intValue = 68))
	private int wardenheart$lowerToolModeToast(int original) {
		if (this.overlayMessageString != null
				&& this.overlayMessageString.getContents() instanceof TranslatableContents translatable
				&& translatable.getKey().startsWith(TOOL_MODE_KEY_PREFIX)) {
			return original - LINE_HEIGHT;
		}

		return original;
	}
}
