package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.accessory.BraceletSync;

/**
 * v1.5.1 Lonzi: the Tide Bracelet is worn on the wrist of the main arm - a thin pearly band, the charm as a little stone on it.
 * Third person: this layer on every player. First person: AvatarRendererMixin draws the same band on your own arm.
 * Who wears what comes from BraceletSync (also for your own player, so both views agree).
 */
public class BraceletLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("bracelet"), "main");
	private static final Map<Integer, String> WORN = new HashMap<>();
	private static @Nullable ModelPart parts;

	public BraceletLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	// The band sits around the lower arm, a little wider than the arm (like a sleeve), in the arm's own coordinates.
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation loose = new CubeDeformation(0.32F);
		root.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, 7.5F, -2.0F, 4.0F, 2.0F, 4.0F, loose), PartPose.ZERO);
		root.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, 7.5F, -2.0F, 4.0F, 2.0F, 4.0F, loose), PartPose.ZERO);
		root.addOrReplaceChild("right_slim", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, 7.5F, -2.0F, 3.0F, 2.0F, 4.0F, loose), PartPose.ZERO);
		root.addOrReplaceChild("left_slim", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, 7.5F, -2.0F, 3.0F, 2.0F, 4.0F, loose), PartPose.ZERO);
		return LayerDefinition.create(mesh, 16, 8);
	}

	public static void registerClient() {
		ClientPlayNetworking.registerGlobalReceiver(BraceletSync.Payload.TYPE, (payload, context) -> {
			if (BraceletSync.NONE.equals(payload.state())) {
				WORN.remove(payload.entityId());
			} else {
				WORN.put(payload.entityId(), payload.state());
			}
		});
	}

	public static void clearClient() {
		WORN.clear();
	}

	// null = no bracelet; "" = without a charm.
	public static @Nullable String worn(final int entityId) {
		return WORN.get(entityId);
	}

	public static Identifier texture(final String charm) {
		return WardenHeart.id("textures/entity/bracelet" + (charm.isEmpty() ? "" : "_" + charm) + ".png");
	}

	private static ModelPart part(final boolean right, final boolean slim) {
		if (parts == null) {
			parts = Minecraft.getInstance().getEntityModels().bakeLayer(LAYER);
		}
		return parts.getChild((right ? "right" : "left") + (slim ? "_slim" : ""));
	}

	// Draws the band on the given arm (its pose as it is now) - used by the layer and by the first-person hand.
	public static void submitOn(final ModelPart arm, final boolean right, final boolean slim, final String charm, final PoseStack poseStack,
			final SubmitNodeCollector collector, final int lightCoords) {
		ModelPart band = part(right, slim);
		band.loadPose(arm.storePose());
		collector.submitModelPart(band, poseStack, RenderTypes.entityCutout(texture(charm)), lightCoords, OverlayTexture.NO_OVERLAY, null);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final AvatarRenderState state,
			final float yRot, final float xRot) {
		String charm = worn(state.id);
		if (charm == null || state.isInvisible) {
			return;
		}
		boolean right = state.mainArm == HumanoidArm.RIGHT;
		PlayerModel model = this.getParentModel();
		submitOn(right ? model.rightArm : model.leftArm, right, state.skin.model() == PlayerModelType.SLIM, charm, poseStack, collector, lightCoords);
	}
}
