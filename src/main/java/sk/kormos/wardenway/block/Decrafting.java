package sk.kormos.wardenway.block;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;

import org.jspecify.annotations.Nullable;

/**
 * 12-21 Lonzi: the Decrafting Table turns any crafting-table recipe around - armor, tools, blocks, everything. Shared by the
 * table (DecraftingTableMenu) and the Autodecrafter.
 *
 * Which recipe: every shaped/shapeless crafting recipe whose result is the item. Of several, the one named like the item
 * (oak_planks for Oak Planks), then the one with the smallest result (an iron ingot -> 9 nuggets, not 9 ingots -> a block),
 * then by name so it never changes.
 * Never turned around (no free items): recipes with the result among their ingredients (Amber clones, template copies),
 * recipes with an ingredient that leaves something in the grid (a cake's milk buckets), special recipes (fireworks, dyed
 * armor...), and items with something inside (a shulker box or bundle with items).
 * Damaged items give back as much as they have durability left, rounded (Lonzi's plan: boots 4 ingots at 50 % -> 2,
 * leggings 7 ingots at 30 % -> 2). Enchantments are lost.
 * 12-21 Lonzi: smithing upgrades too (when there is no crafting recipe) - a Netherite piece gives back the diamond one, the
 * Netherite Ingot and the template; Warden gear the Netherite piece, the Warden Heart and the template. The piece keeps its
 * enchantments, name and trim and the same share of durability; the ingot / Heart and the template only at 50 % or more.
 */
public final class Decrafting {
	// What decrafting one item gives: the 3x3 grid as the recipe lays it out (empty stacks = empty cells), and how many of
	// the item one decraft takes (4 stairs -> 6 planks). grid is null when the stack has fewer than needed.
	public record Result(int needed, ItemStack @Nullable [] grid) {
	}

	private static @Nullable RecipeManager cachedFor;
	private static Map<Item, RecipeHolder<CraftingRecipe>> byResult = Map.of();
	private static Map<Item, SmithingTransformRecipe> smithingByResult = Map.of();

	private Decrafting() {
	}

	// The decraft for this stack, or null when it can't be decrafted at all.
	public static @Nullable Result of(final MinecraftServer server, final ItemStack stack) {
		if (stack.isEmpty() || hasContents(stack)) {
			return null;
		}
		RecipeHolder<CraftingRecipe> holder = recipes(server.getRecipeManager()).get(stack.getItem());
		if (holder == null) {
			SmithingTransformRecipe smithing = smithingByResult.get(stack.getItem());
			return smithing == null ? null : new Result(1, unsmith(smithing, stack));
		}
		int needed = holder.value().assemble(CraftingInput.EMPTY).getCount();
		if (stack.getCount() < needed) {
			return new Result(needed, null);
		}
		ItemStack[] grid = layout(holder.value());
		if (stack.isDamageableItem()) {
			keepShare(grid, (stack.getMaxDamage() - stack.getDamageValue()) / (double) stack.getMaxDamage());
		}
		return new Result(needed, grid);
	}

	// Nothing comes out (all damage) counts as "can't".
	public static boolean givesSomething(final @Nullable Result result) {
		if (result == null || result.grid() == null) {
			return false;
		}
		for (ItemStack cell : result.grid()) {
			if (!cell.isEmpty()) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasContents(final ItemStack stack) {
		ItemContainerContents container = stack.get(DataComponents.CONTAINER);
		BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
		return container != null && container.nonEmptyItemCopyStream().findAny().isPresent() || bundle != null && !bundle.isEmpty();
	}

	// The item -> recipe map, rebuilt when the recipes reload (/reload makes a new RecipeManager).
	private static synchronized Map<Item, RecipeHolder<CraftingRecipe>> recipes(final RecipeManager manager) {
		if (manager != cachedFor) {
			Map<Item, RecipeHolder<CraftingRecipe>> map = new HashMap<>();
			Comparator<RecipeHolder<CraftingRecipe>> order = Comparator
					.comparing((RecipeHolder<CraftingRecipe> h) -> !namedLikeResult(h))
					.thenComparingInt(h -> h.value().assemble(CraftingInput.EMPTY).getCount())
					.thenComparing(h -> h.id().identifier().toString());
			for (RecipeHolder<?> any : manager.getRecipes()) {
				if (!(any.value() instanceof ShapedRecipe || any.value() instanceof ShapelessRecipe)) {
					continue;
				}
				@SuppressWarnings("unchecked")
				RecipeHolder<CraftingRecipe> holder = (RecipeHolder<CraftingRecipe>) any;
				ItemStack result = holder.value().assemble(CraftingInput.EMPTY);
				if (result.isEmpty() || !reversible(holder.value(), result.getItem())) {
					continue;
				}
				map.merge(result.getItem(), holder, (a, b) -> order.compare(a, b) <= 0 ? a : b);
			}
			Map<Item, SmithingTransformRecipe> smithing = new HashMap<>();
			for (RecipeHolder<?> any : manager.getRecipes()) {
				if (any.value() instanceof SmithingTransformRecipe recipe) {
					Item base = first(recipe.baseIngredient());
					Item result = base == null ? null : recipe.assemble(new SmithingRecipeInput(ItemStack.EMPTY, new ItemStack(base), ItemStack.EMPTY)).getItem();
					if (result != null && result != base && !map.containsKey(result)) {
						smithing.putIfAbsent(result, recipe);
					}
				}
			}
			byResult = map;
			smithingByResult = smithing;
			cachedFor = manager;
		}
		return byResult;
	}

	private static boolean namedLikeResult(final RecipeHolder<CraftingRecipe> holder) {
		Item result = holder.value().assemble(CraftingInput.EMPTY).getItem();
		return BuiltInRegistries.ITEM.getKey(result).equals(holder.id().identifier());
	}

	private static boolean reversible(final CraftingRecipe recipe, final Item result) {
		for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
			if (ingredient.acceptsItem(result.builtInRegistryHolder())) {
				return false;
			}
			Item item = first(ingredient);
			if (item == null || item.getCraftingRemainder() != null) {
				return false;
			}
		}
		return !recipe.placementInfo().ingredients().isEmpty();
	}

	// For a tag (any planks) the first item of it (oak planks).
	private static @Nullable Item first(final Ingredient ingredient) {
		return ingredient.items().findFirst().map(Holder::value).orElse(null);
	}

	// The ingredients where they sit in the crafting grid (shapeless: in order, row by row).
	private static ItemStack[] layout(final CraftingRecipe recipe) {
		ItemStack[] grid = new ItemStack[9];
		java.util.Arrays.fill(grid, ItemStack.EMPTY);
		if (recipe instanceof ShapedRecipe shaped) {
			List<Optional<Ingredient>> cells = shaped.getIngredients();
			for (int i = 0; i < cells.size(); i++) {
				Item item = cells.get(i).map(Decrafting::first).orElse(null);
				if (item != null) {
					grid[(i / shaped.getWidth()) * 3 + i % shaped.getWidth()] = new ItemStack(item);
				}
			}
		} else {
			List<Ingredient> ingredients = recipe.placementInfo().ingredients();
			for (int i = 0; i < ingredients.size() && i < 9; i++) {
				Item item = first(ingredients.get(i));
				if (item != null) {
					grid[i] = new ItemStack(item);
				}
			}
		}
		return grid;
	}

	// Smithing backwards, in the middle row like the smithing table: template, the piece before the upgrade, the addition.
	private static ItemStack[] unsmith(final SmithingTransformRecipe recipe, final ItemStack stack) {
		ItemStack[] grid = new ItemStack[9];
		java.util.Arrays.fill(grid, ItemStack.EMPTY);
		double share = stack.isDamageableItem() ? (stack.getMaxDamage() - stack.getDamageValue()) / (double) stack.getMaxDamage() : 1.0;
		boolean extras = Math.round(share) >= 1;
		Item base = first(recipe.baseIngredient());
		ItemStack piece = new ItemStack(base);
		for (var type : List.of(DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.TRIM)) {
			copy(stack, piece, type);
		}
		if (piece.isDamageableItem()) {
			piece.setDamageValue(Math.min(piece.getMaxDamage() - 1, (int) Math.round(piece.getMaxDamage() * (1.0 - share))));
		}
		grid[4] = piece;
		if (extras) {
			recipe.templateIngredient().map(Decrafting::first).ifPresent(item -> grid[3] = new ItemStack(item));
			recipe.additionIngredient().map(Decrafting::first).ifPresent(item -> grid[5] = new ItemStack(item));
		}
		return grid;
	}

	private static <T> void copy(final ItemStack from, final ItemStack to, final net.minecraft.core.component.DataComponentType<T> type) {
		T value = from.get(type);
		if (value != null) {
			to.set(type, value);
		}
	}

	// Keeps round(count x share) of each kind of ingredient, empties the rest from the end of the grid.
	private static void keepShare(final ItemStack[] grid, final double share) {
		Map<Item, Integer> total = new HashMap<>();
		for (ItemStack cell : grid) {
			if (!cell.isEmpty()) {
				total.merge(cell.getItem(), 1, Integer::sum);
			}
		}
		Map<Item, Integer> drop = new HashMap<>();
		total.forEach((item, count) -> drop.put(item, count - (int) Math.round(count * share)));
		for (int i = grid.length - 1; i >= 0; i--) {
			if (!grid[i].isEmpty() && drop.getOrDefault(grid[i].getItem(), 0) > 0) {
				drop.merge(grid[i].getItem(), -1, Integer::sum);
				grid[i] = ItemStack.EMPTY;
			}
		}
	}
}
