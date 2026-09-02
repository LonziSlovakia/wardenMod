package sk.kormos.wardenway.block;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.GlobalPos;

/**
 * Remembers, per player, where they stepped INTO the pocket dimension from, so the return portal
 * can send them back to that exact ancient city instead of the overworld's world spawn (the
 * original simplification - confirmed in-game it landed players "somewhere completely different"
 * from where they started, since world spawn has no relation to wherever their ancient city was).
 *
 * Plain in-memory map, not persisted to disk - doesn't survive a server restart while someone's
 * mid-visit, but for a 2-player LAN world that's an acceptable simplification (falls back to world
 * spawn in that edge case, same as before, rather than crashing or erroring).
 */
public class PortalReturnTracker {
	private static final Map<UUID, GlobalPos> ORIGINS = new HashMap<>();

	public static void rememberOrigin(final UUID playerId, final GlobalPos origin) {
		ORIGINS.put(playerId, origin);
	}

	public static Optional<GlobalPos> getOrigin(final UUID playerId) {
		return Optional.ofNullable(ORIGINS.get(playerId));
	}
}
