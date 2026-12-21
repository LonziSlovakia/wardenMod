package sk.kormos.wardenway.item;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

import sk.kormos.wardenway.WardenHeart;

/**
 * 12-21 Lonzi: an Amber clone of something that stacks to 1 (the Warden Heart: 8 Amber around it -> 2 Hearts). Two Hearts
 * can't be one result, so the result is one Heart and the original stays in the grid (like vanilla's book copying).
 * JSON like a shaped recipe: "pattern", "key", "result" - type wardenheart:crafting_amber_keep.
 */
public class AmberKeepRecipe extends CustomRecipe {
	public static final MapCodec<AmberKeepRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result))
			.apply(i, AmberKeepRecipe::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, AmberKeepRecipe> STREAM_CODEC = StreamCodec.composite(
			ShapedRecipePattern.STREAM_CODEC, r -> r.pattern,
			ItemStackTemplate.STREAM_CODEC, r -> r.result,
			AmberKeepRecipe::new);
	public static final RecipeSerializer<AmberKeepRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

	private final ShapedRecipePattern pattern;
	private final ItemStackTemplate result;

	public AmberKeepRecipe(final ShapedRecipePattern pattern, final ItemStackTemplate result) {
		this.pattern = pattern;
		this.result = result;
	}

	public static void register() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, WardenHeart.id("crafting_amber_keep"), SERIALIZER);
	}

	@Override
	public boolean matches(final CraftingInput input, final Level level) {
		return this.pattern.matches(input);
	}

	@Override
	public ItemStack assemble(final CraftingInput input) {
		return this.result.create();
	}

	@Override
	public NonNullList<ItemStack> getRemainingItems(final CraftingInput input) {
		NonNullList<ItemStack> left = NonNullList.withSize(input.size(), ItemStack.EMPTY);
		for (int slot = 0; slot < input.size(); slot++) {
			if (input.getItem(slot).is(this.result.item())) {
				left.set(slot, input.getItem(slot).copyWithCount(1));
			}
		}
		return left;
	}

	@Override
	public RecipeSerializer<AmberKeepRecipe> getSerializer() {
		return SERIALIZER;
	}
}
