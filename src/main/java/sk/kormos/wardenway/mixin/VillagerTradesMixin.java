package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.level.Level;

import sk.kormos.wardenway.WardenHeart;

/**
 * Our extra villager trades, on top of vanilla's: when a villager reaches a level, the trade set
 * wardenheart:<profession>/level_<n> (if it exists) adds its offers as well. Vanilla's own sets stay
 * untouched, so we don't push vanilla offers out. "Small chance" trades use a random_chance
 * merchant_predicate in their JSON (data/wardenheart/villager_trade/...).
 */
@Mixin(Villager.class)
public abstract class VillagerTradesMixin extends AbstractVillager {
	private VillagerTradesMixin(final EntityType<? extends AbstractVillager> type, final Level level) {
		super(type, level);
	}

	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void wardenheart$addOwnTrades(final ServerLevel level, final CallbackInfo ci) {
		VillagerData data = ((Villager) (Object) this).getVillagerData();
		Identifier profession = data.profession().unwrapKey().map(ResourceKey::identifier).orElse(null);
		if (profession == null || !profession.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
			return;
		}
		ResourceKey<net.minecraft.world.item.trading.TradeSet> key =
				ResourceKey.create(Registries.TRADE_SET, WardenHeart.id(profession.getPath() + "/level_" + data.level()));
		if (level.registryAccess().lookupOrThrow(Registries.TRADE_SET).get(key).isPresent()) {
			this.addOffersFromTradeSet(level, this.getOffers(), key);
		}
	}
}
