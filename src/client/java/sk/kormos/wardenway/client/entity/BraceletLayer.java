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

	// v1.5.4 Lonzi: a thin band (1 px) on the forearm, 2 px above the hand (at the hand it looked like a boxer's wrap), just around
	// the arm, in the arm's own coordinates. The stone is the very item it was made with (nugget, diamond, scrap) as a tiny 3D model
	// on the outer side of the arm (submitOn).
	private static final float BAND_Y = 7.0F;
	private static final float STONE_SCALE = 0.2F;
	private static final net.minecraft.client.renderer.item.ItemStackRenderState STONE = new net.minecraft.client.renderer.item.ItemStackRenderState();

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeDeformation snug = new CubeDeformation(0.18F);
		for (boolean right : new boolean[] { true, false }) {
			for (boolean slim : new boolean[] { false, true }) {
				float width = slim ? 3.0F : 4.0F;
				float x0 = right ? -(width - 1.0F) : -1.0F;
				root.addOrReplaceChild((right ? "right" : "left") + (slim ? "_slim" : ""),
						CubeListBuilder.create().texOffs(0, 0).addBox(x0, BAND_Y, -2.0F, width, 1.0F, 4.0F, snug), PartPose.ZERO);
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

	// the item each charm was made with
	private static net.minecraft.world.item.ItemStack stoneOf(final String charm) {
		return new net.minecraft.world.item.ItemStack(switch (charm) {
			case "copper" -> net.minecraft.world.item.Items.COPPER_NUGGET;
			case "iron" -> net.minecraft.world.item.Items.IRON_NUGGET;
			case "gold" -> net.minecraft.world.item.Items.GOLD_NUGGET;
			case "diamond" -> net.minecraft.world.item.Items.DIAMOND;
			case "netherite" -> net.minecraft.world.item.Items.NETHERITE_SCRAP;
			case "emerald" -> net.minecraft.world.item.Items.EMERALD;
			case "rosite" -> sk.kormos.wardenway.item.ModItems.ROSITE;
			case "lantern" -> sk.kormos.wardenway.item.ModItems.LANTERN_GEM;
			default -> net.minecraft.world.item.Items.AIR;
		});
	}

	// Draws the band on the given arm (its pose as it is now) and the charm's item on its outer side - used by the layer and by
	// the first-person hand.
	public static void submitOn(final ModelPart arm, final boolean right, final boolean slim, final String charm, final PoseStack poseStack,
			final SubmitNodeCollector collector, final int lightCoords) {
		ModelPart band = part((right ? "right" : "left") + (slim ? "_slim" : ""));
		band.loadPose(arm.storePose());
		collector.submitModelPart(band, poseStack, RenderTypes.entityCutout(texture("")), lightCoords, OverlayTexture.NO_OVERLAY, null);
		if (charm.isEmpty()) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		minecraft.getItemModelResolver().updateForTopItem(STONE, stoneOf(charm), net.minecraft.world.item.ItemDisplayContext.FIXED, minecraft.level, null, 0);
		if (STONE.isEmpty()) {
			return;
		}
		float width = slim ? 3.0F : 4.0F;
		float outer = right ? -(width - 1.0F) - 0.25F : width - 1.0F + 0.25F;
		poseStack.pushPose();
		arm.translateAndRotate(poseStack);
		poseStack.translate(outer / 16.0F, (BAND_Y + 0.5F) / 16.0F, 0.0F);
		poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(right ? -90.0F : 90.0F)); // facing out from the arm
		poseStack.scale(STONE_SCALE, STONE_SCALE, STONE_SCALE);
		STONE.submit(poseStack, collector, lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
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
