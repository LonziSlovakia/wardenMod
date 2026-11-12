package sk.kormos.wardenway.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

// Moves a slot after it was made (the creative screen hides the accessory slots, CreativeInventoryMixin).
@Mixin(Slot.class)
public interface SlotAccessor {
	@Mutable
	@Accessor("x")
	void wardenheart$setX(int x);

	@Mutable
	@Accessor("y")
	void wardenheart$setY(int y);
}
