package sk.kormos.wardenway.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.client.entity.BraceletLayer;

// v1.5.1: your own Tide Bracelet in first person - on the arm you see when your main hand is empty.
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	@Inject(method = "submitHand", at = @At("TAIL"))  // 26.4: renderHand -> submitHand
	private void wardenheart$braceletInFirstPerson(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords,
			final Identifier skinTexture, final ModelPart arm, final boolean hasSleeve, final CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		String charm = BraceletLayer.worn(minecraft.player.getId());
		PlayerModel model = ((AvatarRenderer<?>) (Object) this).getModel();
		boolean right = arm == model.rightArm;
		boolean mainArm = right == (minecraft.player.getMainArm() == HumanoidArm.RIGHT);
		if (charm != null && mainArm) {
			boolean slim = minecraft.player.getSkin().model() == PlayerModelType.SLIM;
			BraceletLayer.submitOn(arm, right, slim, charm, poseStack, collector, lightCoords);
		}
	}
}
