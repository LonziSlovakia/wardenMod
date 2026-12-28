package sk.kormos.wardenway.mixin;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.TransportItemsBetweenContainers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.golem.GolemSorting;

// 12-28 Lonzi: the Copper Golem's sorting rules (GolemSorting) hooked into vanilla's item transport behaviour. Only golems that
// carry the sorting state (CopperGolemMixin) are touched; any other user of the behaviour stays vanilla.
@Mixin(TransportItemsBetweenContainers.class)
public abstract class TransportItemsMixin {
	@Shadow
	@Final
	private Predicate<BlockState> sourceBlockType;

	@Shadow
	@Final
	private Predicate<BlockState> destinationBlockType;

	@Shadow
	protected abstract void clearMemoriesAfterMatchingTargetFound(PathfinderMob mob);

	@Shadow
	protected abstract void stopTargetingCurrentTarget(PathfinderMob mob);

	// Storing: unfull stacks of the item first, then next to its row; while carrying it back: the copper chest's last empty slot.
	@Inject(method = "addItemsToContainer", at = @At("HEAD"), cancellable = true)
	private static void wardenheart$store(final PathfinderMob mob, final Container container, final CallbackInfoReturnable<ItemStack> cir) {
		if (mob instanceof GolemSorting.Golem golem) {
			cir.setReturnValue(GolemSorting.store(mob, golem, container));
		}
	}

	// With an item in hand: chests and Brick Chests; then Brick Chests; then chests; carrying it back: copper chests.
	@Inject(method = "isWantedBlock", at = @At("HEAD"), cancellable = true)
	private void wardenheart$wanted(final PathfinderMob mob, final BlockState state, final CallbackInfoReturnable<Boolean> cir) {
		if (mob instanceof GolemSorting.Golem golem && !mob.getMainHandItem().isEmpty()) {
			cir.setReturnValue(GolemSorting.wants(golem, state, this.destinationBlockType.test(state), this.sourceBlockType.test(state)));
		}
	}

	// ... and whether the chest it reached takes the item (GolemSorting.takes).
	@Inject(method = "matchesLeavingItemsRequirement", at = @At("HEAD"), cancellable = true)
	private static void wardenheart$takes(final PathfinderMob mob, final Container container, final CallbackInfoReturnable<Boolean> cir) {
		if (mob instanceof GolemSorting.Golem golem && !mob.getMainHandItem().isEmpty()) {
			Boolean takes = GolemSorting.takes(golem, container, mob.getMainHandItem());
			if (takes != null) {
				cir.setReturnValue(takes);
			}
		}
	}

	// No chest takes what it holds: instead of holding it and waiting, it tries a Brick Chest, an empty chest, then carries it back (a copper
	// chest with no room either: vanilla's rest, then it looks again).
	@Inject(method = "enterCooldownAfterNoMatchingTargetFound", at = @At("HEAD"), cancellable = true)
	private void wardenheart$nextPhase(final PathfinderMob mob, final CallbackInfo ci) {
		if (mob instanceof GolemSorting.Golem golem && !golem.wardenheart$isReturning() && !mob.getMainHandItem().isEmpty()) {
			this.stopTargetingCurrentTarget(mob);
			GolemSorting.nextPhase(mob, golem);
			ci.cancel();
		}
	}

	// Taking from a copper chest: not always the first slot (GolemSorting.take).
	@Inject(method = "pickUpItems", at = @At("HEAD"), cancellable = true)
	private void wardenheart$take(final PathfinderMob mob, final Container container, final CallbackInfo ci) {
		if (mob instanceof GolemSorting.Golem golem) {
			golem.wardenheart$setPhase(GolemSorting.SORTING);
			mob.setItemSlot(EquipmentSlot.MAINHAND, GolemSorting.take(golem, container));
			mob.setGuaranteedDrop(EquipmentSlot.MAINHAND);
			container.setChanged();
			this.clearMemoriesAfterMatchingTargetFound(mob);
			ci.cancel();
		}
	}
}
