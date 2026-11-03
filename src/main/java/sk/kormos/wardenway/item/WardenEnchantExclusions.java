package sk.kormos.wardenway.item;

import java.util.Map;
import java.util.Set;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Real enchantments that would be pointless-or-worse on a given warden item, because it already
 * has the same effect (or better) built in natively:
 *   - Unbreaking/Mending: pointless on ANY warden piece - they're all unbreakable already.
 *   - Thorns on the chestplate, Swift Sneak on the leggings, Feather Falling on the boots,
 *     Respiration on the helmet: each duplicates that piece's own built-in effect
 *     (WardenEffectItem/WardenArmorEffects).
 *
 * Enforced in three places, all using this same table:
 *   - AnvilMenuMixin strips these out of both sides of a combine before compatibility is even
 *     checked (this also makes it hold in creative mode, where vanilla's own
 *     "player.hasInfiniteMaterials() -> compatible = true" escape hatch would otherwise bypass a
 *     simple canEnchant()-level block).
 *   - EnchantmentHelperMixin keeps the enchanting table from ever rolling them.
 *   - SmithingTransformRecipeMixin strips them off when netherite gear (which may already carry
 *     e.g. real Thorns) is upgraded into its warden equivalent.
 */
public class WardenEnchantExclusions {
	private static final Set<ResourceKey<Enchantment>> ALWAYS_BANNED = Set.of(Enchantments.UNBREAKING, Enchantments.MENDING);

	public static final Map<Item, Set<ResourceKey<Enchantment>>> BANNED_PER_ITEM = Map.ofEntries(
			Map.entry(ModItems.WARDEN_PICKAXE, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_AXE, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_SHOVEL, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_HOE, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_SWORD, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_SPEAR, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_BOW, ALWAYS_BANNED),
			Map.entry(ModItems.WARDEN_HELMET, withExtra(Enchantments.RESPIRATION)),
			Map.entry(ModItems.WARDEN_SKULL, withExtra(Enchantments.RESPIRATION)),
			Map.entry(ModItems.WARDEN_CHESTPLATE, withExtra(Enchantments.THORNS)),
			Map.entry(ModItems.WARDEN_LEGGINGS, withExtra(Enchantments.SWIFT_SNEAK)),
			Map.entry(ModItems.WARDEN_BOOTS, withExtra(Enchantments.FEATHER_FALLING))
	);

	private static Set<ResourceKey<Enchantment>> withExtra(ResourceKey<Enchantment> extra) {
		return Set.of(Enchantments.UNBREAKING, Enchantments.MENDING, extra);
	}

	public static boolean isBanned(Item item, Holder<Enchantment> enchantment) {
		Set<ResourceKey<Enchantment>> banned = BANNED_PER_ITEM.get(item);
		return banned != null && banned.stream().anyMatch(enchantment::is);
	}

	public static ItemEnchantments stripBanned(ItemEnchantments enchantments, Item item) {
		Set<ResourceKey<Enchantment>> banned = BANNED_PER_ITEM.get(item);
		if (banned == null || banned.isEmpty()) {
			return enchantments;
		}

		ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
		mutable.removeIf(holder -> banned.stream().anyMatch(holder::is));
		return mutable.toImmutable();
	}
}
