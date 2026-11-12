package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;

import sk.kormos.wardenway.entity.MasonChestLabel;

// Adds the grey "(Mason, Red)" after a linked chest's title. Done here because this is the one place that
// sees both the title and the finished menu - double chests have no block entity of their own to hook.
@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
	@WrapOperation(method = "openMenu", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/MenuProvider;getDisplayName()Lnet/minecraft/network/chat/Component;"))
	private Component wardenheart$masonChestTitle(final MenuProvider provider, final Operation<Component> original, @Local final AbstractContainerMenu menu) {
		Component title = original.call(provider);
		return menu instanceof ChestMenu chest ? MasonChestLabel.decorate(title, chest.getContainer()) : title;
	}
}
