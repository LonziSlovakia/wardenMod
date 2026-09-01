package sk.kormos.wardenway.client.screen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import sk.kormos.wardenway.block.SiphoningTableMenu;

/**
 * Third pass on this screen. Layout is a scrollable text list (closer to vanilla's enchanting
 * table + a "which one" list, per the user's own reference screenshots) with a decorative sponge
 * icon standing in for the enchanting table's floating book.
 *
 * Still no custom background texture (no real art asset exists for this block yet) - but instead
 * of one flat fill, the panel and every slot are drawn with the same light-raised/dark-inset bevel
 * trick vanilla's own GUI textures use, just done with a handful of graphics.fill() rectangles
 * instead of painted pixels. Convincing enough up close not to read as "placeholder gray box"
 * anymore, without needing an actual texture file.
 */
public class SiphoningTableScreen extends AbstractContainerScreen<SiphoningTableMenu> {
	// Widened so the longest enchantment names (e.g. "Bane of Arthropods V") fit a full-size row
	// without truncating or wrapping, instead of shrinking the font to make them fit.
	private static final int IMAGE_WIDTH = 240;
	// Trimmed to end right at the hotbar's bottom edge (+ a small margin) instead of leaving an
	// empty bar of panel below the inventory.
	private static final int IMAGE_HEIGHT = 204;

	// Vanilla's own sponge BLOCK texture, blitted flat and scaled way up - not graphics.item()
	// (which would render sponge as a little isometric block icon, indistinguishable at a glance
	// from an actual sponge someone dropped in a slot). A flat, oversized single face reads
	// unambiguously as decoration, the same way the enchanting table's giant floating book does.
	private static final Identifier SPONGE_TEXTURE = Identifier.withDefaultNamespace("textures/block/sponge.png");
	// Horizontally centered between the input column (item/book/sponge, box spans x=17..35) and
	// the result slot (box spans x=45..63) - midpoint of centers 26 and 54 is 40, minus half the
	// icon size to get its left edge.
	private static final int ICON_X = 28;
	// Below the title text, not overlapping it - and shrunk a bit further so it still clears the
	// item slot (y=45) underneath.
	private static final int ICON_Y = 19;
	private static final int ICON_SIZE = 24;

	// How long the "just extracted" flash stays on the item slot after a completed take, in
	// ticks - tied to the server's completion timestamp (SiphoningTableMenu.lastCompletedGameTime),
	// not to whether a preview currently exists (that made the border sit there continuously
	// the whole time book+sponge+selection were valid, not just at the actual moment of taking).
	private static final int FLASH_DURATION_TICKS = 40;

	private static final int LIST_X = 70;
	// More breathing room below the title text - it was reading as glued directly onto the list.
	private static final int LIST_Y = 24;
	// Wide enough for the longest realistic enchant name ("Bane of Arthropods V") at full font
	// size, not scaled down.
	private static final int LIST_WIDTH = 150;
	// A couple pixels taller than the text itself needs, so the bottom divider line doesn't sit
	// right on top of the text's own descenders.
	private static final int ROW_HEIGHT = 16;
	private static final int VISIBLE_ROWS = 5;
	private static final int SCROLLBAR_WIDTH = 6;
	private static final int LIST_HEIGHT = ROW_HEIGHT * VISIBLE_ROWS;

	// Neutral stone-ish grays instead of blue/pink, closer to the villager trade list's own muted
	// palette - selected is darker (a pressed/chosen look), not a different hue.
	private static final int ROW_COLOR = 0xFF707070;
	private static final int ROW_HOVER_COLOR = 0xFF7E7E7E;
	private static final int ROW_SELECTED_COLOR = 0xFF484848;
	private static final int ENCHANT_NAME_COLOR = 0xFFFFFFFF;
	private static final int PREVIEW_BORDER_COLOR = 0xFFFFD700;

	// Hand-drawn "Minecraft style" bevel instead of a custom background texture: a raised panel
	// (light fill, white top/left edge, dark bottom/right edge, black outer border) and inset
	// slots (the reverse - dark top/left, light bottom/right), same relief trick the real GUI
	// textures use, just done with flat fills instead of painted art.
	private static final int PANEL_FILL = 0xFFC6C6C6;
	private static final int PANEL_BORDER = 0xFF4A4A4A;
	private static final int PANEL_HIGHLIGHT = 0xFFFFFFFF;
	private static final int PANEL_SHADOW = 0xFF555555;
	private static final int SLOT_FILL = 0xFF8B8B8B;
	private static final int SLOT_SHADOW = 0xFF373737;
	private static final int SLOT_HIGHLIGHT = 0xFFFFFFFF;
	// Diagonal 45-degree corner cut size, in pixels - matches the enchanting table's own chamfered
	// corners (see drawChamferedRect's comment for how a diagonal is faked with plain fill() rows).
	private static final int PANEL_CORNER = 8;

	// Must match SiphoningTableMenu's addStandardInventorySlots(inventory, 39, 120) call - the menu
	// owns the real slot positions, this is only for drawing insets under them. 39 = (IMAGE_WIDTH
	// - 9*18) / 2, i.e. the 9-wide grid centered in the (now wider) panel. 120 - with only 5 rows
	// now, the item/book/sponge column (ends y=107) is the taller element, not the list anymore.
	private static final int INV_LEFT = 39;
	private static final int INV_TOP = 120;

	private float scrollOffs;
	private int startIndex;
	private boolean scrolling;

	public SiphoningTableScreen(final SiphoningTableMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, IMAGE_WIDTH, IMAGE_HEIGHT);
		// The base class computes this as imageHeight - 94, which assumes the standard
		// "94px reserved at the bottom" vanilla layout - not true here since INV_TOP is custom, so
		// the auto value would float in the wrong spot relative to the actual grid.
		this.inventoryLabelY = INV_TOP - 12;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		// The dark dim-the-world-behind-you overlay every vanilla container screen has (enchanting
		// table included) - Screen#extractBackground draws it by default, but overriding this
		// method without calling super first skips it entirely, which is what was missing.
		super.extractBackground(graphics, mouseX, mouseY, a);

		this.startIndex = Math.min(this.startIndex, this.maxStartIndex());

		int x = this.leftPos;
		int y = this.topPos;
		drawPanel(graphics, x, y, this.imageWidth, this.imageHeight);

		graphics.blit(RenderPipelines.GUI_TEXTURED, SPONGE_TEXTURE, x + ICON_X, y + ICON_Y, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, 16, 16);

		drawSlotInset(graphics, x + 18, y + 46);
		drawSlotInset(graphics, x + 18, y + 68);
		drawSlotInset(graphics, x + 18, y + 90);
		drawSlotInset(graphics, x + 46, y + 68);
		// Book -> result: the 3 ingredient slots all feed into the one result slot, same idea as
		// the anvil's input -> output arrow.
		drawArrow(graphics, x + 37, y + 73);

		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				drawSlotInset(graphics, x + INV_LEFT + col * 18, y + INV_TOP + row * 18);
			}
		}

		for (int col = 0; col < 9; col++) {
			drawSlotInset(graphics, x + INV_LEFT + col * 18, y + INV_TOP + 58);
		}

		int elapsed = (int) this.minecraft.level.getGameTime() - this.menu.getLastCompletedGameTime();
		if (elapsed >= 0 && elapsed < FLASH_DURATION_TICKS) {
			drawBorder(graphics, x + 17, y + 45, 18, 18, PREVIEW_BORDER_COLOR);
		}

		this.extractEnchantList(graphics, x, y, mouseX, mouseY);
	}

	private static void drawPanel(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h) {
		// Corners are left unpainted by drawChamferedRect (see its own comment) - that lets the dim
		// overlay super.extractBackground() already drew show through there, reading as a cut
		// corner without needing a texture or real circle math.
		drawChamferedRect(graphics, x, y, w, h, PANEL_BORDER, PANEL_CORNER);
		drawChamferedRect(graphics, x + 1, y + 1, w - 2, h - 2, PANEL_FILL, PANEL_CORNER - 1);
		graphics.fill(x + 1, y + 1, x + w - 1, y + 2, PANEL_HIGHLIGHT);
		graphics.fill(x + 1, y + 1, x + 2, y + h - 1, PANEL_HIGHLIGHT);
		graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, PANEL_SHADOW);
		graphics.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, PANEL_SHADOW);
	}

	// A true 45-degree diagonal cut, not just a small square notch: the body is filled full-width
	// except for a `chamfer`-tall band at the top and bottom, and within those bands each row is
	// inset one pixel more than the row before/after it - a manual staircase approximating the
	// diagonal, the same shape the enchanting table's own corners have. The four corner triangles
	// this leaves unpainted show whatever super.extractBackground() already drew (the dim overlay),
	// which is what makes it read as a cut corner instead of a solid rectangle.
	private static void drawChamferedRect(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h, final int color, final int chamfer) {
		if (chamfer <= 0) {
			graphics.fill(x, y, x + w, y + h, color);
			return;
		}

		graphics.fill(x, y + chamfer, x + w, y + h - chamfer, color);
		for (int i = 0; i < chamfer; i++) {
			int inset = chamfer - i;
			graphics.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
			int rowY = y + h - 1 - i;
			graphics.fill(x + inset, rowY, x + w - inset, rowY + 1, color);
		}
	}

// Small right-pointing arrowhead, ~4px wide/6px tall - "these ingredients become that result",
	// same idea as the anvil's own input -> output arrow, just hand-drawn instead of a sprite.
	private static void drawArrow(final GuiGraphicsExtractor graphics, final int x, final int y) {
		int[] widths = { 1, 2, 3, 3, 2, 1 };
		for (int row = 0; row < widths.length; row++) {
			graphics.fill(x, y + row, x + widths[row], y + row + 1, SLOT_SHADOW);
		}
	}

	private void extractEnchantList(final GuiGraphicsExtractor graphics, final int x, final int y, final int mouseX, final int mouseY) {
		// Frame first, rows painted on top of it after - an empty/short list still shows a proper
		// bordered container instead of just bare panel background.
		drawInsetBox(graphics, x + LIST_X - 1, y + LIST_Y - 1, LIST_WIDTH + 2, LIST_HEIGHT + 2);

		List<Holder<Enchantment>> options = this.menu.getAvailableEnchants();
		int selected = this.menu.getSelectedEnchantIndex();
		int endIndex = Math.min(options.size(), this.startIndex + VISIBLE_ROWS);
		int rowX = x + LIST_X;
		int rowWidth = LIST_WIDTH - SCROLLBAR_WIDTH - 2;
		ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(this.menu.getItemInSlot());

		for (int index = this.startIndex; index < endIndex; index++) {
			int rowY = y + LIST_Y + (index - this.startIndex) * ROW_HEIGHT;
			boolean isSelected = index == selected;
			boolean isHovered = !isSelected && mouseX >= rowX && mouseX < rowX + rowWidth && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 1;
			int bg = isSelected ? ROW_SELECTED_COLOR : isHovered ? ROW_HOVER_COLOR : ROW_COLOR;
			graphics.fill(rowX, rowY, rowX + rowWidth, rowY + ROW_HEIGHT - 1, bg);
			// A dark divider top and bottom of each row instead of one flat slab of color - a
			// bright highlight line here read as "glowing" between rows, so both lines are darkened
			// instead of the usual light-top/dark-bottom raised bevel.
			graphics.fill(rowX, rowY, rowX + rowWidth, rowY + 1, shade(bg, -40));
			graphics.fill(rowX, rowY + ROW_HEIGHT - 3, rowX + rowWidth, rowY + ROW_HEIGHT - 2, shade(bg, -40));

			Holder<Enchantment> enchant = options.get(index);
			Component name = Enchantment.getFullname(enchant, enchantments.getLevel(enchant));
			if (enchant.is(EnchantmentTags.CURSE)) {
				// Curses carry their own baked-in red style - keep it, rendering as a Component.
				graphics.text(this.font, name, rowX + 3, rowY + 3, ENCHANT_NAME_COLOR);
			} else {
				// getFullname() also bakes a style into normal enchantments (a dim gray, same as
				// any vanilla tooltip's enchant line) that overrides whatever color is passed to
				// the Component overload of text() - dropping to the plain string is what actually
				// lets ENCHANT_NAME_COLOR take effect, same brightness as a plain item name tooltip.
				graphics.text(this.font, name.getString(), rowX + 3, rowY + 3, ENCHANT_NAME_COLOR);
			}
		}

		int barX = rowX + rowWidth + 2;
		int barY = y + LIST_Y;
		// Track sunken (like a slot), thumb raised (like a button) - the same relief pair vanilla's
		// own scrollbars (villager trades, stonecutter) use instead of flat bars.
		drawInsetBox(graphics, barX, barY, SCROLLBAR_WIDTH, LIST_HEIGHT);
		if (this.isScrollable()) {
			int thumbHeight = Math.max(10, LIST_HEIGHT * VISIBLE_ROWS / options.size());
			int thumbY = barY + (int) ((LIST_HEIGHT - thumbHeight) * this.scrollOffs);
			drawRaisedBar(graphics, barX, thumbY, SCROLLBAR_WIDTH, thumbHeight);
		}
	}

	// Lightens (positive amount) or darkens (negative) an opaque 0xAARRGGBB color, clamped to
	// 0..255 per channel - used to derive each row's own bevel highlight/shadow from its base
	// color instead of hardcoding separate shades per row state.
	private static int shade(final int color, final int amount) {
		int r = Mth.clamp(((color >> 16) & 0xFF) + amount, 0, 255);
		int g = Mth.clamp(((color >> 8) & 0xFF) + amount, 0, 255);
		int b = Mth.clamp((color & 0xFF) + amount, 0, 255);
		return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	// x/y is the ITEM's draw position (matches Slot's own x/y in the menu), not the box corner -
	// the inset box is 1px larger on every side, framing the 16x16 item area like a real slot.
	private static void drawSlotInset(final GuiGraphicsExtractor graphics, final int itemX, final int itemY) {
		drawInsetBox(graphics, itemX - 1, itemY - 1, 18, 18);
	}

	// Same dark-inset bevel as a slot, just at an arbitrary size - used for the enchant list's own
	// frame so it reads as "a list container" (with its own Minecraft-style border) instead of
	// bare panel background, especially noticeable when the list has nothing in it yet.
	private static void drawInsetBox(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h) {
		graphics.fill(x, y, x + w, y + h, SLOT_FILL);
		graphics.fill(x, y, x + w, y + 1, SLOT_SHADOW);
		graphics.fill(x, y, x + 1, y + h, SLOT_SHADOW);
		graphics.fill(x, y + h - 1, x + w, y + h, SLOT_HIGHLIGHT);
		graphics.fill(x + w - 1, y, x + w, y + h, SLOT_HIGHLIGHT);
	}

	// Inverse of drawInsetBox - light top/left, dark bottom/right, reading as raised instead of
	// sunken. Used for the scrollbar thumb, same as vanilla's own scrollbar thumbs.
	private static void drawRaisedBar(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h) {
		graphics.fill(x, y, x + w, y + h, PANEL_FILL);
		graphics.fill(x, y, x + w, y + 1, PANEL_HIGHLIGHT);
		graphics.fill(x, y, x + 1, y + h, PANEL_HIGHLIGHT);
		graphics.fill(x, y + h - 1, x + w, y + h, PANEL_SHADOW);
		graphics.fill(x + w - 1, y, x + w, y + h, PANEL_SHADOW);
	}

	private static void drawBorder(final GuiGraphicsExtractor graphics, final int x, final int y, final int w, final int h, final int color) {
		graphics.fill(x, y, x + w, y + 1, color);
		graphics.fill(x, y + h - 1, x + w, y + h, color);
		graphics.fill(x, y, x + 1, y + h, color);
		graphics.fill(x + w - 1, y, x + w, y + h, color);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		int hovered = this.hoveredRowIndex(event.x(), event.y());
		if (hovered >= 0 && this.menu.clickMenuButton(this.minecraft.player, hovered)) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, hovered);
			return true;
		}

		if (this.isOverScrollbar(event.x(), event.y())) {
			this.scrolling = true;
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(final MouseButtonEvent event, final double dx, final double dy) {
		if (this.scrolling && this.isScrollable()) {
			int top = this.topPos + LIST_Y;
			this.scrollOffs = Mth.clamp(((float) event.y() - top) / LIST_HEIGHT, 0.0F, 1.0F);
			this.updateStartIndex();
			return true;
		}

		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(final MouseButtonEvent event) {
		this.scrolling = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		if (super.mouseScrolled(x, y, scrollX, scrollY)) {
			return true;
		}

		if (this.isScrollable()) {
			this.scrollOffs = Mth.clamp(this.scrollOffs - (float) scrollY / this.maxStartIndex(), 0.0F, 1.0F);
			this.updateStartIndex();
		}

		return true;
	}

	private void updateStartIndex() {
		this.startIndex = Math.round(this.scrollOffs * this.maxStartIndex());
	}

	private int maxStartIndex() {
		return Math.max(0, this.menu.getAvailableEnchants().size() - VISIBLE_ROWS);
	}

	private boolean isScrollable() {
		return this.menu.getAvailableEnchants().size() > VISIBLE_ROWS;
	}

	private boolean isOverScrollbar(final double mouseX, final double mouseY) {
		int barX = this.leftPos + LIST_X + LIST_WIDTH - SCROLLBAR_WIDTH;
		int barY = this.topPos + LIST_Y;
		return mouseX >= barX && mouseX < barX + SCROLLBAR_WIDTH && mouseY >= barY && mouseY < barY + LIST_HEIGHT;
	}

	private int hoveredRowIndex(final double mouseX, final double mouseY) {
		List<Holder<Enchantment>> options = this.menu.getAvailableEnchants();
		int endIndex = Math.min(options.size(), this.startIndex + VISIBLE_ROWS);
		int rowX = this.leftPos + LIST_X;
		int rowWidth = LIST_WIDTH - SCROLLBAR_WIDTH - 2;
		for (int index = this.startIndex; index < endIndex; index++) {
			int rowY = this.topPos + LIST_Y + (index - this.startIndex) * ROW_HEIGHT;
			if (mouseX >= rowX && mouseX < rowX + rowWidth && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 1) {
				return index;
			}
		}

		return -1;
	}
}
