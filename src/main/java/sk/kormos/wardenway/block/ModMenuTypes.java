package sk.kormos.wardenway.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.wish.WishMenu;

public class ModMenuTypes {
	public static final MenuType<SiphoningTableMenu> SIPHONING_TABLE = Registry.register(
			BuiltInRegistries.MENU,
			WardenHeart.id("siphoning_table"),
			new MenuType<>(SiphoningTableMenu::new, FeatureFlags.VANILLA_SET));

	public static final MenuType<WishMenu> WISH = Registry.register(
			BuiltInRegistries.MENU,
			WardenHeart.id("wish"),
			new MenuType<>(WishMenu::new, FeatureFlags.VANILLA_SET));

	public static final MenuType<DecraftingTableMenu> DECRAFTING_TABLE = Registry.register(
			BuiltInRegistries.MENU,
			WardenHeart.id("decrafting_table"),
			new MenuType<>(DecraftingTableMenu::new, FeatureFlags.VANILLA_SET));

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and SIPHONING_TABLE) to load.
	}
}
