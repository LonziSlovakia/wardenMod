package sk.kormos.wardenway.wish;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.item.ModItems;

/**
 * What the Wishing Witch deals in: every item and block a survival player can actually get (Lonzi: "aj tie
 * op, nevadí mi to"). Left out: things that only exist in creative, and three wishes he ruled out.
 * Used on both sides - the server decides, the client only uses it to suggest names while typing.
 */
public final class WishPool {
	// Vanilla ids (without "minecraft:") that can't be obtained in survival, or are empty shells when given as a plain item.
	private static final Set<String> NOT_IN_SURVIVAL = Set.of(
			"air", "bedrock", "barrier", "light", "structure_block", "structure_void", "jigsaw", "debug_stick", "knowledge_book",
			"command_block", "chain_command_block", "repeating_command_block", "command_block_minecart", "end_portal_frame",
			"spawner", "trial_spawner", "vault", "petrified_oak_slab", "player_head", "budding_amethyst", "farmland", "dirt_path",
			"frogspawn", "chorus_plant", "test_block", "test_instance_block", "suspicious_sand", "suspicious_gravel",
			"potion", "splash_potion", "lingering_potion", "tipped_arrow", "written_book", "filled_map", "enchanted_book");

	// Lonzi's exceptions: these can never be wished for (nor asked for).
	private static final Set<Identifier> BANNED = Set.of(
			Identifier.withDefaultNamespace("nether_star"), WardenHeart.id("warden_skull"), WardenHeart.id("warden_heart"));

	private WishPool() {
	}

	// Lonzi: no armor, swords, axes, pickaxes, shovels, hoes or spears as wishes - except chainmail and gold ones -
	// and no Warden Bow (a plain bow is fine). She may still ASK for them as payment.
	private static final List<TagKey<Item>> GEAR = List.of(ItemTags.HEAD_ARMOR, ItemTags.CHEST_ARMOR, ItemTags.LEG_ARMOR, ItemTags.FOOT_ARMOR,
			ItemTags.SWORDS, ItemTags.AXES, ItemTags.PICKAXES, ItemTags.SHOVELS, ItemTags.HOES, ItemTags.SPEARS);

	public static boolean isGrantable(final Item item, final FeatureFlagSet enabledFeatures) {
		return isWishable(item, enabledFeatures) && !isBannedGear(item);
	}

	private static boolean isBannedGear(final Item item) {
		if (item == ModItems.WARDEN_BOW) {
			return true;
		}
		String path = BuiltInRegistries.ITEM.getKey(item).getPath();
		if (path.startsWith("chainmail_") || path.startsWith("golden_")) {
			return false;
		}
		ItemStack stack = new ItemStack(item);
		return GEAR.stream().anyMatch(stack::is);
	}

	public static boolean isWishable(final Item item, final FeatureFlagSet enabledFeatures) {
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return !BANNED.contains(id) && !NOT_IN_SURVIVAL.contains(id.getPath()) && !id.getPath().startsWith("infested_")
				&& !(item instanceof SpawnEggItem) && item.isEnabled(enabledFeatures);
	}

	// The item a typed wish means: its id ("diamond_block"), or its name written out ("Diamond Block"), upper or lower case.
	public static Optional<Item> resolve(final String text, final FeatureFlagSet enabledFeatures) {
		String wanted = normalize(text);
		if (wanted.isEmpty()) {
			return Optional.empty();
		}
		return BuiltInRegistries.ITEM.stream()
				.filter(item -> isGrantable(item, enabledFeatures))
				.filter(item -> BuiltInRegistries.ITEM.getKey(item).getPath().equals(wanted) || normalize(displayName(item)).equals(wanted))
				.findFirst();
	}

	// Items to offer while typing: those whose name starts with the text first, then those that contain it.
	public static List<Item> suggest(final String text, final FeatureFlagSet enabledFeatures, final int limit) {
		String wanted = normalize(text);
		if (wanted.isEmpty()) {
			return List.of();
		}
		List<Item> items = new ArrayList<>(BuiltInRegistries.ITEM.stream()
				.filter(item -> isGrantable(item, enabledFeatures))
				.filter(item -> normalize(displayName(item)).contains(wanted))
				.toList());
		items.sort(Comparator.comparing((Item item) -> !normalize(displayName(item)).startsWith(wanted)).thenComparing(WishPool::displayName));
		return items.subList(0, Math.min(limit, items.size()));
	}

	public static String displayName(final Item item) {
		return new ItemStack(item).getHoverName().getString();
	}

	public static Item randomRequest(final RandomSource random, final FeatureFlagSet enabledFeatures) {
		List<Item> pool = BuiltInRegistries.ITEM.stream().filter(item -> isWishable(item, enabledFeatures)).toList();
		return pool.get(random.nextInt(pool.size()));
	}

	private static String normalize(final String text) {
		String plain = text.trim().toLowerCase(Locale.ROOT).replace("'", "");
		int namespace = plain.indexOf(':');
		return (namespace >= 0 ? plain.substring(namespace + 1) : plain).replace(' ', '_');
	}
}
