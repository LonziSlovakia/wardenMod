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
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import sk.kormos.wardenway.block.SiphoningTableMenu;

/**
 * Fourth pass: standard vanilla 176x166 container (width = the inventory, like every vanilla
 * workstation), user's own sketch for the layout. The whole background - frame, inventory grid,
 * slot frames, list and scrollbar track - is one texture generated from vanilla's stonecutter
 * texture by tools/texgen/gen_siphoning_gui.py, so it matches vanilla pixel for pixel instead of
 * being approximated with fill() bevels. Coordinates below must match that script and
 * SiphoningTableMenu's slot positions.
 *
 * Enchant rows reuse the enchanting table's colors (tan row, pink highlight, its text colors).
 * Names wider than a row scroll back and forth inside it (same easing as vanilla's own scrolling
 * button labels), so the list could shrink to fit the 176px width.
 */
public class SiphoningTableScreen extends AbstractContainerScreen<SiphoningTableMenu> {
	private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath("wardenheart", "textures/gui/container/siphoning_table.png");
	private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/stonecutter/scroller");
	private static final Identifier SCROLLER_DISABLED = Identifier.withDefaultNamespace("container/stonecutter/scroller_disabled");
	private static final int IMAGE_WIDTH = 176;
	private static final int IMAGE_HEIGHT = 166;

	// Decorative sponge block above the result slot, between the 1st and 2nd ingredient rows.
	private static final ItemStack SPONGE_ICON = new ItemStack(Items.SPONGE);
	private static final float ICON_SCALE = 1.5F;
	private static final int ICON_X = 32;
	private static final int ICON_Y = 22;

	// How long the "just extracted" flash stays on the item slot after a completed take, in
	// ticks - tied to the server's completion timestamp (SiphoningTableMenu.lastCompletedGameTime).
	private static final int FLASH_DURATION_TICKS = 40;
	private static final int ITEM_SLOT_X = 8;
	private static final int ITEM_SLOT_Y = 17;

	// Rows sit inside the list box painted into the background (box 57,15 96x56 incl. bevel).
	private static final int LIST_X = 58;
	private static final int LIST_Y = 17;
	private static final int ROW_WIDTH = 94;
	private static final int ROW_HEIGHT = 13;
	private static final int VISIBLE_ROWS = 4;
	private static final int LIST_HEIGHT = ROW_HEIGHT * VISIBLE_ROWS;
	private static final int TEXT_PADDING = 3;

	// Scrollbar track inside the background (box 154,15 14x56): 12px wide scroller sprite, 15 tall.
	private static final int SCROLLER_X = 155;
	private static final int SCROLLER_Y = 16;
	private static final int SCROLLER_WIDTH = 12;
	private static final int SCROLLER_HEIGHT = 15;
	private static final int SCROLLER_TRACK = 54;

	// Enchanting table palette (sampled from its enchantment_slot sprites and EnchantmentScreen).
	private static final int ROW_FILL = 0xFFA09172;
	private static final int ROW_LIGHT = 0xFFE0CA9F;
	private static final int ROW_DARK = 0xFF544C3B;
	private static final int ROW_SELECTED_FILL = 0xFFB688AE;
	private static final int ROW_SELECTED_LIGHT = 0xFFFAB9EF;
	private static final int ROW_SELECTED_DARK = 0xFF654C61;
	private static final int TEXT_COLOR = 0xFF685E4A;
	private static final int TEXT_HOVER_COLOR = 0xFFFFFF80;
	private static final int PREVIEW_BORDER_COLOR = 0xFFFFD700;

	private float scrollOffs;
	private int startIndex;
	private boolean scrolling;

	public SiphoningTableScreen(final SiphoningTableMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, IMAGE_WIDTH, IMAGE_HEIGHT);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		// Dims the world behind the screen, like every vanilla container screen.
		super.extractBackground(graphics, mouseX, mouseY, a);

		this.startIndex = Math.min(this.startIndex, this.maxStartIndex());

		int x = this.leftPos;
		int y = this.topPos;
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

		graphics.pose().pushMatrix();
		graphics.pose().translate(x + ICON_X, y + ICON_Y);
		graphics.pose().scale(ICON_SCALE, ICON_SCALE);
		graphics.item(SPONGE_ICON, 0, 0);
		graphics.pose().popMatrix();

		int elapsed = (int) this.minecraft.level.getGameTime() - this.menu.getLastCompletedGameTime();
		if (elapsed >= 0 && elapsed < FLASH_DURATION_TICKS) {
			drawBorder(graphics, x + ITEM_SLOT_X - 1, y + ITEM_SLOT_Y - 1, 18, 18, PREVIEW_BORDER_COLOR);
		}

		this.extractEnchantList(graphics, x, y, mouseX, mouseY);
	}

	private void extractEnchantList(final GuiGraphicsExtractor graphics, final int x, final int y, final int mouseX, final int mouseY) {
		List<Holder<Enchantment>> options = this.menu.getAvailableEnchants();
		int selected = this.menu.getSelectedEnchantIndex();
		int endIndex = Math.min(options.size(), this.startIndex + VISIBLE_ROWS);
		int rowX = x + LIST_X;
		ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(this.menu.getItemInSlot());

		for (int index = this.startIndex; index < endIndex; index++) {
			int rowY = y + LIST_Y + (index - this.startIndex) * ROW_HEIGHT;
			boolean isSelected = index == selected;
			boolean isHovered = mouseX >= rowX && mouseX < rowX + ROW_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
			drawRow(graphics, rowX, rowY, isSelected);

			Holder<Enchantment> enchant = options.get(index);
			Component name = Enchantment.getFullname(enchant, enchantments.getLevel(enchant));
			int color = isHovered || isSelected ? TEXT_HOVER_COLOR : TEXT_COLOR;
			this.drawScrollingName(graphics, name, enchant.is(EnchantmentTags.CURSE), rowX, rowY, color);
		}

		boolean scrollable = this.isScrollable();
		int thumbY = y + SCROLLER_Y + (int) ((SCROLLER_TRACK - SCROLLER_HEIGHT) * this.scrollOffs);
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, scrollable ? SCROLLER : SCROLLER_DISABLED,
				x + SCROLLER_X, scrollable ? thumbY : y + SCROLLER_Y, SCROLLER_WIDTH, SCROLLER_HEIGHT);
	}

	// One enchanting-table style row: fill + light top/left + dark bottom/right edge, 1px gap below.
	private static void drawRow(final GuiGraphicsExtractor graphics, final int x, final int y, final boolean selected) {
		int fill = selected ? ROW_SELECTED_FILL : ROW_FILL;
		int light = selected ? ROW_SELECTED_LIGHT : ROW_LIGHT;
		int dark = selected ? ROW_SELECTED_DARK : ROW_DARK;
		int h = ROW_HEIGHT - 1;
		graphics.fill(x, y, x + ROW_WIDTH, y + h, fill);
		graphics.fill(x, y, x + ROW_WIDTH - 1, y + 1, light);
		graphics.fill(x, y, x + 1, y + h - 1, light);
		graphics.fill(x + 1, y + h - 1, x + ROW_WIDTH, y + h, dark);
		graphics.fill(x + ROW_WIDTH - 1, y + 1, x + ROW_WIDTH, y + h, dark);
	}

	// Draws the name clipped to the row; if it doesn't fit, it glides left and right like an old
	// scrolling display (same sine easing and speed as vanilla's AbstractWidget scrolling labels).
	private void drawScrollingName(final GuiGraphicsExtractor graphics, final Component name, final boolean curse, final int rowX, final int rowY, final int color) {
		int left = rowX + TEXT_PADDING;
		int right = rowX + ROW_WIDTH - TEXT_PADDING;
		int overflow = this.font.width(name) - (right - left);
		int textY = rowY + (ROW_HEIGHT - 1 - this.font.lineHeight) / 2 + 1;
		int offset = overflow > 0 ? scrollOffset(overflow) : 0;

		graphics.enableScissor(left, rowY, right, rowY + ROW_HEIGHT);
		if (curse) {
			// Curses keep their own baked-in red style.
			graphics.text(this.font, name, left - offset, textY, color, false);
		} else {
			// Plain string, so getFullname()'s baked gray style doesn't override our color.
			graphics.text(this.font, name.getString(), left - offset, textY, color, false);
		}
		graphics.disableScissor();
	}

	// Ping-pong offset 0..overflow over time, pausing briefly at both ends.
	private static int scrollOffset(final int overflow) {
		double seconds = Util.getMillis() / 1000.0;
		double period = Math.max(overflow * 0.5, 3.0);
		double phase = Math.sin(Math.PI / 2 * Math.cos(Math.PI * 2 * seconds / period)) / 2.0 + 0.5;
		return (int) Math.round(Mth.lerp(phase, overflow, 0.0));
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
			int top = this.topPos + SCROLLER_Y;
			this.scrollOffs = Mth.clamp(((float) event.y() - top - SCROLLER_HEIGHT / 2.0F) / (SCROLLER_TRACK - SCROLLER_HEIGHT), 0.0F, 1.0F);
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
		int barX = this.leftPos + SCROLLER_X;
		int barY = this.topPos + SCROLLER_Y;
		return mouseX >= barX && mouseX < barX + SCROLLER_WIDTH && mouseY >= barY && mouseY < barY + SCROLLER_TRACK;
	}

	private int hoveredRowIndex(final double mouseX, final double mouseY) {
		List<Holder<Enchantment>> options = this.menu.getAvailableEnchants();
		int endIndex = Math.min(options.size(), this.startIndex + VISIBLE_ROWS);
		int rowX = this.leftPos + LIST_X;
		for (int index = this.startIndex; index < endIndex; index++) {
			int rowY = this.topPos + LIST_Y + (index - this.startIndex) * ROW_HEIGHT;
			if (mouseX >= rowX && mouseX < rowX + ROW_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT - 1) {
				return index;
			}
		}

		return -1;
	}
}
