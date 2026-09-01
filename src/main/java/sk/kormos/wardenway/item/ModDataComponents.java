package sk.kormos.wardenway.item;

import com.mojang.serialization.Codec;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

import sk.kormos.wardenway.WardenHeart;

/**
 * Stores the currently-selected area-mining mode (single/3x3/vein/tree capitator) directly on
 * the tool's own ItemStack - so each individual warden tool remembers its own mode, and it
 * survives being dropped/picked back up or moved between inventories, same as durability would.
 */
public class ModDataComponents {
	public static final DataComponentType<Integer> TOOL_MODE = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("tool_mode"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and its static TOOL_MODE field) to load.
	}
}
