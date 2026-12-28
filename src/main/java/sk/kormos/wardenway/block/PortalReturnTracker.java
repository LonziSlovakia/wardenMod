package sk.kormos.wardenway.block;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.Entity;

import sk.kormos.wardenway.WardenHeart;

/**
 * Remembers where each player stepped INTO the Sculk Realm from, so the return portal (and an Echo Pearl) sends them back to
 * that Ancient City instead of the world spawn.
 * 12-28 Lonzi (home server in Docker, restarts): kept with the player's own data (a persistent attachment), so a restart while
 * someone is in the Realm no longer forgets it. Other entities (items, mobs through the portal) only in memory, as before.
 */
public final class PortalReturnTracker {
	private static final AttachmentType<GlobalPos> ORIGIN =
			AttachmentRegistry.<GlobalPos>builder().persistent(GlobalPos.CODEC).copyOnDeath().buildAndRegister(WardenHeart.id("realm_origin"));
	private static final Map<UUID, GlobalPos> OTHERS = new HashMap<>();

	private PortalReturnTracker() {
	}

	// Called at start-up: the attachment must be registered before any player's data is loaded.
	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> OTHERS.clear());   // nothing carries over into another world
	}

	public static void rememberOrigin(final Entity entity, final GlobalPos origin) {
		if (entity instanceof net.minecraft.world.entity.player.Player) {
			entity.setAttached(ORIGIN, origin);
		} else {
			OTHERS.put(entity.getUUID(), origin);
		}
	}

	public static Optional<GlobalPos> getOrigin(final Entity entity) {
		return entity instanceof net.minecraft.world.entity.player.Player ? Optional.ofNullable(entity.getAttached(ORIGIN))
				: Optional.ofNullable(OTHERS.get(entity.getUUID()));
	}
}
