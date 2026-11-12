package sk.kormos.wardenway.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import sk.kormos.wardenway.item.ModItems;
import sk.kormos.wardenway.item.RositeInfusion;

// Rosite + a weapon/tool on the anvil, see RositeInfusion. A separate recipe placed before vanilla's own logic.
@Mixin(AnvilMenu.class)
public abstract class AnvilRositeMixin extends ItemCombinerMenu {
	@Shadow
	@Final
	private DataSlot cost;

	@Shadow
	private int repairItemCountCost;

	private AnvilRositeMixin(final @Nullable MenuType<?> type, final int id, final Inventory inventory, final ContainerLevelAccess access,
			final ItemCombinerMenuSlotDefinition slots) {
		super(type, id, inventory, access, slots);
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void wardenheart$rosite(final CallbackInfo ci) {
		ItemStack input = this.inputSlots.getItem(0);
		if (this.inputSlots.getItem(1).is(ModItems.ROSITE) && RositeInfusion.canInfuse(input)) {
			this.resultSlots.setItem(0, RositeInfusion.infuse(input));
			this.cost.set(RositeInfusion.ANVIL_LEVEL_COST);
			this.repairItemCountCost = 1; // uses up one Rosite, the rest of the stack stays
			this.broadcastChanges();
			ci.cancel();
		}
	}
}
