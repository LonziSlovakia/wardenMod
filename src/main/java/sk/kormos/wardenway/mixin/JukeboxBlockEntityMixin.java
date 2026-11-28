package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.block.DiscFiveSecret;

// The Disc 5 easter egg, see DiscFiveSecret.
@Mixin(JukeboxBlockEntity.class)
public class JukeboxBlockEntityMixin {
	@Inject(method = "tickWithRecord", at = @At("TAIL"))  // 26.4: one tick for a jukebox with a record, one without
	private static void wardenheart$discFive(final Level level, final BlockPos pos, final BlockState state, final JukeboxBlockEntity jukebox, final CallbackInfo ci) {
		if (level instanceof ServerLevel serverLevel && jukebox.getTheItem().is(Items.MUSIC_DISC_5)) {
			DiscFiveSecret.tick(serverLevel, pos, jukebox);
		}
	}
}
