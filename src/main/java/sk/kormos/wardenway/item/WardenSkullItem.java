package sk.kormos.wardenway.item;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/**
 * Warden Skull item: a BlockItem (placeable trophy) that also prints the warden helmet's effect lines,
 * since it's a full helmet equivalent (see ModItems.WARDEN_SKULL). Same tooltip logic as
 * WardenEffectItem, which can't be reused directly because it extends plain Item, not BlockItem.
 */
public class WardenSkullItem extends BlockItem {
	private final List<Component> effectLines;

	public WardenSkullItem(final Block block, final Item.Properties properties, final String... effectLineKeys) {
		super(block, properties);
		this.effectLines = List.of(effectLineKeys).stream()
				.map(key -> (Component) Component.translatable(key).withStyle(ChatFormatting.DARK_AQUA))
				.toList();
	}

	@Override
	public void appendHoverText(
			final ItemStack itemStack, final Item.TooltipContext context, final TooltipDisplay display,
			final Consumer<Component> builder, final TooltipFlag tooltipFlag) {
		super.appendHoverText(itemStack, context, display, builder, tooltipFlag);
		for (Component line : this.effectLines) {
			builder.accept(line);
		}
	}
}
