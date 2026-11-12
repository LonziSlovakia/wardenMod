package sk.kormos.wardenway.entity;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.mixin.CompoundContainerAccessor;

/**
 * "Chest (Mason, Red)" in the chest's title. The chest remembers it in a persistent attachment holding the
 * belt color id (NO_BELT = a Mason without a belt). Read by ServerPlayerMixin when the window opens.
 */
public final class MasonChestLabel {
	public static final int NO_BELT = -1;
	private static final int LABEL_COLOR = 0x8A8A8A;

	private static final AttachmentType<Integer> MASON_CHEST =
			AttachmentRegistry.createPersistent(WardenHeart.id("mason_chest"), Codec.INT);

	private MasonChestLabel() {
	}

	public static void initialize() {
		// Nothing to do here beyond forcing the attachment above to register during mod init.
	}

	public static void mark(final BlockEntity chest, final int belt) {
		chest.setAttached(MASON_CHEST, belt);
	}

	public static void clear(final BlockEntity chest) {
		chest.removeAttached(MASON_CHEST);
	}

	public static Component decorate(final Component title, final Container container) {
		Integer belt = beltOf(container);
		return belt == null ? title : title.copy().append(label(belt));
	}

	private static Integer beltOf(final Container container) {
		if (container instanceof CompoundContainer compound) {
			CompoundContainerAccessor halves = (CompoundContainerAccessor) compound;
			Integer first = beltOf(halves.wardenheart$first());
			return first != null ? first : beltOf(halves.wardenheart$second());
		}
		return container instanceof BlockEntity chest ? chest.getAttached(MASON_CHEST) : null;
	}

	private static Component label(final int belt) {
		Component mason = belt == NO_BELT
				? Component.translatable("container.wardenheart.mason")
				: Component.translatable("container.wardenheart.mason_colored",
						Component.translatable("color.minecraft." + DyeColor.byId(belt).getName()));
		return Component.literal(" (").append(mason).append(")").withColor(LABEL_COLOR);
	}
}
