package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.entity.TuffMason;

/**
 * 12-21 Lonzi: "Mark with a Plan: forest, field" above the hotbar - only while you look at a Mason that knows a job but has no
 * Plan box for it (TuffMason.getMissingPlans), so it never pops up in the middle of other things.
 */
public final class MasonHints {
	private static final double LOOK_RANGE = 16.0;
	private static final int EVERY_TICKS = 10;   // the action bar line stays ~3 s, refreshed while you keep looking

	private MasonHints() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(MasonHints::tick);
	}

	private static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.isPaused() || mc.gui.screen() != null || player.tickCount % EVERY_TICKS != 0) {
			return;
		}
		TuffMason mason = lookedAt(player);
		if (mason != null && mason.getMissingPlans() != 0) {
			player.sendOverlayMessage(Component.translatable("entity.wardenheart.tuff_mason.missing_plans", jobs(mason.getMissingPlans())));
		}
	}

	// The Mason under the crosshair up to 16 blocks away, not through a wall.
	public static TuffMason lookedAt(final LocalPlayer player) {
		HitResult block = player.pick(LOOK_RANGE, 1.0F, false);
		double reach = block.getType() == HitResult.Type.MISS ? LOOK_RANGE : block.getLocation().distanceTo(player.getEyePosition());
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(reach));
		AABB box = player.getBoundingBox().expandTowards(player.getLookAngle().scale(reach)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box, e -> e instanceof TuffMason m && !m.isInvisible(), reach * reach);
		return hit != null && hit.getEntity() instanceof TuffMason mason ? mason : null;
	}

	// "animal pen, forest, field" from the bits
	private static Component jobs(final int missing) {
		MutableComponent list = Component.empty();
		boolean first = true;
		for (int bit : new int[] { TuffMason.HINT_CHEST, TuffMason.PLAN_ANIMALS, TuffMason.PLAN_TREES, TuffMason.PLAN_FARM,
				TuffMason.PLAN_BUILD, TuffMason.PLAN_MINE }) {   // its chest first
			if ((missing & 1 << bit) != 0) {
				list.append(first ? Component.empty() : Component.literal(", "))
						.append(Component.translatable("entity.wardenheart.tuff_mason.missing_plan." + bit));
				first = false;
			}
		}
		return list;
	}
}
