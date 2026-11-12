package sk.kormos.wardenway;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Our own sound events. The sounds themselves are vanilla .ogg files, retuned in assets/wardenheart/sounds.json,
 * and in code layered with other vanilla sounds - so they sound like nothing in vanilla, without shipping audio.
 */
public final class ModSounds {
	// Siphoning Table pulling an enchantment out: a draining conduit, under it a slow sculk bloom (SiphoningTableMenu).
	public static final SoundEvent SIPHONING_TABLE_SIPHON = register("block.siphoning_table.siphon");

	private ModSounds() {
	}

	private static SoundEvent register(final String name) {
		Identifier id = WardenHeart.id(name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void initialize() {
	}
}
