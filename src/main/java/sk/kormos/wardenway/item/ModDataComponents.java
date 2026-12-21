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

	// 12-21 Lonzi: the Warden Pickaxe's 3x3 lies upright (0, across where you face) or flat (1, a floor / ceiling); R flips it
	public static final DataComponentType<Integer> TOOL_PLANE = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("tool_plane"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	public static final DataComponentType<Integer> MASON_TIER = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("mason_tier"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	public static final DataComponentType<Boolean> MASON_EXPLORER = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("mason_explorer"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final DataComponentType<Integer> MASON_BELT = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("mason_belt"),
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	// Set once Rosite was worked into a weapon or tool (RositeInfusion); it can't be done twice.
	public static final DataComponentType<Boolean> ROSITE_INFUSED = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("rosite_infused"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	// v1.5: the charm on a Tide Ring ("copper", "iron", "gold", "diamond" - accessory.RingCharm).
	public static final DataComponentType<String> RING_CHARM = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("ring_charm"),
			DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	// A Wisp in a bucket remembers whether its pings were switched off.
	public static final DataComponentType<Boolean> WISP_PINGS_OFF = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("wisp_pings_off"),
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

	public static final DataComponentType<MasonPlan> MASON_PLAN = Registry.register(
			BuiltInRegistries.DATA_COMPONENT_TYPE,
			WardenHeart.id("mason_plan"),
			DataComponentType.<MasonPlan>builder().persistent(MasonPlan.CODEC).networkSynchronized(ByteBufCodecs.fromCodecTrusted(MasonPlan.CODEC)).build());

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and its static TOOL_MODE field) to load.
	}
}
