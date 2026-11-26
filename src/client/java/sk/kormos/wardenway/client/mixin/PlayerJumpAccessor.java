package sk.kormos.wardenway.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.entity.player.Player;

// The creative "double-tap jump to fly" timer, see LocalPlayerCloudJumpMixin.
@Mixin(Player.class)
public interface PlayerJumpAccessor {
	@Accessor("jumpTriggerTime")
	void wardenheart$setJumpTriggerTime(int ticks);
}
