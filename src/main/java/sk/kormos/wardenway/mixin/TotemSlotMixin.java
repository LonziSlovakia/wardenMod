package sk.kormos.wardenway.mixin;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sk.kormos.wardenway.accessory.AccessoryContainer;

// v1.5: a Totem of Undying in the totem slot saves the player like one in hand would (a totem in hand is used first).
@Mixin(LivingEntity.class)
public abstract class TotemSlotMixin {
	@Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
	private void wardenheart$totemSlot(final DamageSource killingDamage, final CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (cir.getReturnValueZ() || !(self instanceof Player player) || killingDamage.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return;
		}
		ItemStack totem = AccessoryContainer.of(player).getItem(AccessoryContainer.TOTEM);
		DeathProtection protection = totem.get(DataComponents.DEATH_PROTECTION);
		if (protection == null) {
			return;
		}
		ItemStack used = totem.copy();
		totem.shrink(1);
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.awardStat(Stats.ITEM_USED.get(used.getItem()));
			CriteriaTriggers.USED_TOTEM.trigger(serverPlayer, used);
			used.causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
		}
		player.setHealth(1.0F);
		protection.applyEffects(used, player);
		player.level().broadcastEntityEvent(player, (byte) 35);
		cir.setReturnValue(true);
	}
}
