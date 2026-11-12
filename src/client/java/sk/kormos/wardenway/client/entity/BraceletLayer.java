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

	// v1.5.2: a thin band (1 px) right at the wrist, just around the arm, in the arm's own coordinates; the charm's stone sticks out on
	// the outer side of the arm, each material its own shape (GEMS: width along the arm's side, height, depth).
	private static final String[] CHARMS = { "copper", "iron", "gold", "diamond" };
	private static final float[][] GEMS = { { 1.6F, 0.8F, 1.0F }, { 1.0F, 1.0F, 1.0F }, { 1.0F, 1.4F, 0.8F }, { 1.2F, 1.2F, 1.2F } };
	private static final float WRIST_Y = 9.0F;

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation snug = new CubeDeformation(0.18F);
		for (boolean right : new boolean[] { true, false }) {
			for (boolean slim : new boolean[] { false, true }) {
				float width = slim ? 3.0F : 4.0F;
				float x0 = right ? -(width - 1.0F) : -1.0F;
				String name = (right ? "right" : "left") + (slim ? "_slim" : "");
				root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 0).addBox(x0, WRIST_Y, -2.0F, width, 1.0F, 4.0F, snug), PartPose.ZERO);
				float outer = right ? x0 - 0.18F : x0 + width + 0.18F; // the outer face of the band
				for (int i = 0; i < CHARMS.length; i++) {
					float[] g = GEMS[i];
					float gx = right ? outer - g[2] : outer;
					root.addOrReplaceChild(name + "_" + CHARMS[i], CubeListBuilder.create().texOffs(0, 6)
							.addBox(gx, WRIST_Y + 0.5F - g[1] / 2.0F, -g[0] / 2.0F, g[2], g[1], g[0]), PartPose.ZERO);
				}
			}
		}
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

	private static ModelPart part(final String name) {
		if (parts == null) {
			parts = Minecraft.getInstance().getEntityModels().bakeLayer(LAYER);
		}
		return parts.getChild(name);
	}

	// Draws the band on the given arm (its pose as it is now) - used by the layer and by the first-person hand.
	public static void submitOn(final ModelPart arm, final boolean right, final boolean slim, final String charm, final PoseStack poseStack,
			final SubmitNodeCollector collector, final int lightCoords) {
		String name = (right ? "right" : "left") + (slim ? "_slim" : "");
		var type = RenderTypes.entityCutout(texture(charm));
		ModelPart band = part(name);
		band.loadPose(arm.storePose());
		collector.submitModelPart(band, poseStack, type, lightCoords, OverlayTexture.NO_OVERLAY, null);
		if (!charm.isEmpty()) {
			ModelPart gem = part(name + "_" + charm);
			gem.loadPose(arm.storePose());
			collector.submitModelPart(gem, poseStack, type, lightCoords, OverlayTexture.NO_OVERLAY, null);
		}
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
