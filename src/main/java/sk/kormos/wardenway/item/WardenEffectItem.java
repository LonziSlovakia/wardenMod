package sk.kormos.wardenway.item;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Plain Item that additionally prints one or more fixed lore lines describing its passive
 * effect(s) in the hover tooltip - these effects (fall immunity, thorns proc, vampire heal, etc.)
 * aren't real enchantments, so nothing else would ever tell the player about them. Used for both
 * armor and the sword (was named WardenArmorItem originally, renamed once the sword needed it too).
 */
public class WardenEffectItem extends Item {
	private final List<Component> effectLines;

	public WardenEffectItem(Item.Properties properties, String... effectLineKeys) {
		super(properties);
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
