package sk.kormos.wardenway.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import sk.kormos.wardenway.block.DecraftingTableMenu;

/**
 * 12-21 Lonzi: the Decrafting Table's screen. The background (tools/texgen/gen_decrafting.py) is vanilla's crafting table
 * turned around: the big slot on the left takes the item, the arrow points to the 3x3 grid. While the grid is only a
 * preview, it is drawn faded; when the input has too few for one recipe, a line says how many it takes.
 */
public class DecraftingTableScreen extends AbstractContainerScreen<DecraftingTableMenu> {
	private static final Identifier BACKGROUND = Identifier.fromNamespaceAndPath("wardenheart", "textures/gui/container/decrafting_table.png");
	private static final int FADE = 0x90C6C6C6;   // the panel's grey over the preview items

	public DecraftingTableScreen(final DecraftingTableMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, 176, 166);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, BACKGROUND, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);
	}

	@Override
	public void extractContents(final GuiGraphicsExtractor graphics) {
		super.extractContents(graphics);
		if (this.menu.isPreview()) {
			graphics.nextStratum();
			int x = this.leftPos + DecraftingTableMenu.GRID_X;
			int y = this.topPos + DecraftingTableMenu.GRID_Y;
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 3; col++) {
					graphics.fill(x + col * 18, y + row * 18, x + col * 18 + 16, y + row * 18 + 16, FADE);
				}
			}
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		if (this.menu.getNeeded() > 0) {
			Component text = Component.translatable("container.wardenheart.decrafting_table.needs", this.menu.getNeeded());
			graphics.text(this.font, text, DecraftingTableMenu.INPUT_X + 8 - this.font.width(text) / 2, DecraftingTableMenu.INPUT_Y + 24, 0xFF8B2B2B, false);
		}
	}
}
