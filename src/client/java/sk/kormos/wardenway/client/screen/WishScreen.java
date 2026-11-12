package sk.kormos.wardenway.client.screen;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.wish.WishMenu;
import sk.kormos.wardenway.wish.WishPool;
import sk.kormos.wardenway.wish.WishTextPayload;

/**
 * The Wishing Witch's window (background: tools/texgen/gen_v12_art.py, wish_gui). Top: what she asks for.
 * Middle: a text field for the wish; name suggestions appear beside the window while typing (Tab takes
 * the first one). Bottom: payment slot, arrow, the wished item.
 */
public class WishScreen extends AbstractContainerScreen<WishMenu> {
	private static final Identifier BACKGROUND = WardenHeart.id("textures/gui/container/wish.png");
	private static final Component WANTS = Component.translatable("container.wardenheart.wish.wants");
	private static final Component HINT = Component.translatable("container.wardenheart.wish.hint");
	private static final Component USED = Component.translatable("container.wardenheart.wish.used");
	private static final int LABEL_COLOR = 0xFF404040;
	private static final int USED_COLOR = 0xFF0B6E7A;
	private static final int SUGGESTION_COLOR = 0xFFE0E0E0;
	private static final int FIRST_SUGGESTION_COLOR = 0xFFFFE680;
	private static final int SUGGESTION_BACKGROUND = 0xE0101018;
	private static final int FIELD_X = 12;
	private static final int FIELD_Y = 41;
	private static final int FIELD_WIDTH = 152;
	private static final int MAX_SUGGESTIONS = 4;
	private static final int ICON_SIZE = 16;
	private static final int ROW_HEIGHT = 18;
	private static final int SUGGESTION_TOP = FIELD_Y - 4;
	private static final int HOVER_BACKGROUND = 0x40FFFFFF;
	// Rim of the asked-for item (blue in the texture): green = the right payment is in, red = a wrong item.
	private static final int RIGHT_DARK = 0xFF1E8C3C;
	private static final int RIGHT_LIGHT = 0xFF6EDC78;
	private static final int WRONG_DARK = 0xFFA01E1E;
	private static final int WRONG_LIGHT = 0xFFEB6464;

	private EditBox wish;
	private List<Item> suggestions = List.of();

	public WishScreen(final WishMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, 176, WishMenu.INVENTORY_Y + 82);
		this.inventoryLabelY = WishMenu.INVENTORY_Y - 11;
	}

	@Override
	protected void init() {
		super.init();
		this.wish = new EditBox(this.font, this.leftPos + FIELD_X, this.topPos + FIELD_Y, FIELD_WIDTH, 12, HINT);
		this.wish.setCanLoseFocus(false);
		this.wish.setTextColor(-1);
		this.wish.setBordered(false);
		this.wish.setMaxLength(WishTextPayload.MAX_LENGTH);
		this.wish.setHint(HINT);
		this.wish.setResponder(this::onTyped);
		this.addRenderableWidget(this.wish);
		this.setInitialFocus(this.wish);
	}

	private void onTyped(final String text) {
		this.suggestions = WishPool.suggest(text, this.minecraft.level.enabledFeatures(), MAX_SUGGESTIONS);
		if (this.suggestions.size() == 1 && WishPool.displayName(this.suggestions.getFirst()).equalsIgnoreCase(text)) {
			this.suggestions = List.of(); // already typed out in full
		}
		ClientPlayNetworking.send(new WishTextPayload(text));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		boolean used = this.menu.isWishUsed();
		this.wish.setEditable(!used);
		if (used && this.wish.isFocused()) {
			// The wish is granted: no more blinking cursor in the text field.
			this.wish.setCanLoseFocus(true);
			this.wish.setFocused(false);
			this.setFocused(null);
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (event.isEscape()) {
			this.minecraft.player.closeContainer();
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_TAB && !this.suggestions.isEmpty()) {
			this.wish.setValue(WishPool.displayName(this.suggestions.getFirst()));
			return true;
		}
		// While the field has the focus, letters must not act as shortcuts (E would close the window).
		return this.wish.keyPressed(event) || this.wish.canConsumeInput() || super.keyPressed(event);
	}

	// Click on a suggestion = it is typed in for you.
	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		for (int i = 0; i < this.suggestions.size(); i++) {
			int top = this.topPos + SUGGESTION_TOP + 2 + i * ROW_HEIGHT;
			boolean inside = event.x() >= this.leftPos + this.imageWidth + 3 && event.x() <= this.leftPos + this.imageWidth + 3 + this.suggestionWidth()
					&& event.y() >= top && event.y() < top + ROW_HEIGHT;
			if (inside) {
				this.wish.setValue(WishPool.displayName(this.suggestions.get(i)));
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	private int suggestionWidth() {
		return this.suggestions.stream().mapToInt(item -> this.font.width(WishPool.displayName(item))).max().orElse(0) + ICON_SIZE + 12;
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a) {
		super.extractBackground(graphics, mouseX, mouseY, a);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
		ItemStack offered = this.menu.getSlot(WishMenu.OFFER_SLOT).getItem();
		ItemStack asked = this.menu.getSlot(WishMenu.REQUEST_SLOT).getItem();
		if (!offered.isEmpty() && !asked.isEmpty() && !this.menu.isWishUsed()) {
			boolean right = offered.is(asked.getItem());
			drawRequestRim(graphics, right ? RIGHT_DARK : WRONG_DARK, right ? RIGHT_LIGHT : WRONG_LIGHT);
		}
	}

	// Same shape as the blue rim in the texture: dark top/left, light bottom/right.
	private void drawRequestRim(final GuiGraphicsExtractor graphics, final int dark, final int light) {
		int x = this.leftPos + WishMenu.REQUEST_X - 1;
		int y = this.topPos + WishMenu.REQUEST_Y - 1;
		graphics.fill(x, y, x + 18, y + 1, dark);
		graphics.fill(x, y, x + 1, y + 18, dark);
		graphics.fill(x, y + 17, x + 18, y + 18, light);
		graphics.fill(x + 17, y, x + 18, y + 18, light);
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		super.extractLabels(graphics, mouseX, mouseY);
		if (this.menu.isWishUsed()) {
			graphics.text(this.font, USED, (this.imageWidth - this.font.width(USED)) / 2, WishMenu.TRADE_Y + 19, USED_COLOR, false);
			return;
		}

		graphics.text(this.font, WANTS, WishMenu.REQUEST_X - 6 - this.font.width(WANTS), WishMenu.REQUEST_Y + 5, LABEL_COLOR, false);
		if (!this.suggestions.isEmpty()) {
			// A small panel right of the window, level with the text field, so it never covers a slot.
			int left = this.imageWidth + 3;
			graphics.fill(left, SUGGESTION_TOP, left + suggestionWidth(), SUGGESTION_TOP + this.suggestions.size() * ROW_HEIGHT + 4, SUGGESTION_BACKGROUND);
			for (int i = 0; i < this.suggestions.size(); i++) {
				Item item = this.suggestions.get(i);
				int rowTop = SUGGESTION_TOP + 2 + i * ROW_HEIGHT;
				boolean hovered = mouseX - this.leftPos >= left && mouseX - this.leftPos <= left + suggestionWidth() && mouseY - this.topPos >= rowTop && mouseY - this.topPos < rowTop + ROW_HEIGHT;
				if (hovered) {
					graphics.fill(left + 1, rowTop, left + suggestionWidth() - 1, rowTop + ROW_HEIGHT, HOVER_BACKGROUND);
				}
				graphics.item(new ItemStack(item), left + 3, rowTop);
				graphics.text(this.font, WishPool.displayName(item), left + 3 + ICON_SIZE + 3, rowTop + 5, i == 0 ? FIRST_SUGGESTION_COLOR : SUGGESTION_COLOR, false);
			}
		}
	}
}
