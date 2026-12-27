package sk.kormos.wardenway.client.entity;

import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.state.CushionRenderState;
import net.minecraft.client.model.object.cushion.CushionModel;
import java.util.List;
import java.util.stream.IntStream;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.MasonChestLabel;
import sk.kormos.wardenway.entity.TuffMason;

public class TuffMasonRenderer extends MobRenderer<TuffMason, TuffMasonRenderState, TuffMasonModel> {
	// One skin per tier, the head cover tells them apart: tuff, gold, copper, diamond, sulfur, netherite, rosite (fighter).
	private static final List<Identifier> SKINS = IntStream.rangeClosed(TuffMason.TIER_NONE, TuffMason.TIER_FIGHTER)
			.mapToObj(tier -> WardenHeart.id("textures/entity/tuff_mason_t" + tier + ".png")).toList();

	// the vanilla cushion, only drawn under a sleeping Mason (no entity in the world)
	private final CushionModel cushionModel;
	private final CushionRenderState cushionState = new CushionRenderState();

	public TuffMasonRenderer(final EntityRendererProvider.Context context) {
		super(context, new TuffMasonModel(context.bakeLayer(TuffMasonModel.LAYER)), 0.4F);
		this.cushionModel = new CushionModel(context.bakeLayer(ModelLayers.CUSHION));
		this.addLayer(new MasonBeltLayer(this));
		this.addLayer(new ItemInHandLayer<>(this));   // the fighter's sword (right) and bow (left)
	}

	@Override
	public Identifier getTextureLocation(final TuffMasonRenderState state) {
		return SKINS.get(Math.clamp(state.tier, TuffMason.TIER_NONE, TuffMason.TIER_FIGHTER));
	}

	@Override
	public TuffMasonRenderState createRenderState() {
		return new TuffMasonRenderState();
	}

	// The small item above its head that shows what it's doing (TuffMason.ACT_*); a barrier = something is missing.
	// items only; ItemStacks are made on first render (a static ItemStack crashes the renderer reload: "Components not bound yet")
	private static final Item[] ACTIVITY_ITEMS = {
			Items.AIR, Items.IRON_PICKAXE, Items.BRICKS, Items.WHEAT,
			Items.COPPER_AXE, Items.OAK_SAPLING, Items.CHEST, Items.BONE_MEAL,
			Items.GOLDEN_CARROT, Items.BARRIER, Items.COOKED_PORKCHOP };
	private static ItemStack[] activityIcons;

	private static ItemStack activityIcon(int activity) {
		if (activity < 0 || activity >= ACTIVITY_ITEMS.length) return ItemStack.EMPTY;
		if (activityIcons == null) {
			activityIcons = new ItemStack[ACTIVITY_ITEMS.length];
			for (int i = 0; i < ACTIVITY_ITEMS.length; i++) activityIcons[i] = new ItemStack(ACTIVITY_ITEMS[i]);
		}
		return activityIcons[activity];
	}
	private static final double ICON_DISTANCE_SQ = 24.0 * 24.0;

	@Override
	public void submit(final TuffMasonRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		if (state.isInvisible) {
			return; // away on an expedition (MasonExpedition): not even the compass in its hand
		}
		if (state.cushion) {   // drawn like CushionRenderer draws a cushion standing where the Mason sits
			poseStack.pushPose();
			poseStack.rotateDegrees(Axis.YP, 180.0F - state.bodyRot);
			poseStack.rotateDegrees(Axis.XP, 180.0F);
			poseStack.translate(0.0, -0.25, 0.0);
			Identifier texture = Identifier.withDefaultNamespace("textures/entity/cushion/" + state.cushionColor.getName() + "_cushion.png");
			collector.submitModel(this.cushionModel, this.cushionState, poseStack, this.cushionModel.renderType(texture), state.lightCoords,
					OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
		if (state.activityIcon.isEmpty() || state.distanceToCameraSq > ICON_DISTANCE_SQ || state.isInvisible) {
			return;
		}
		poseStack.pushPose();
		float bob = Mth.sin(state.ageInTicks * 0.12F) * 0.04F;
		poseStack.translate(0.0F, state.boundingBoxHeight + 0.45F + bob, 0.0F);
		poseStack.rotate(camera.orientation);
		poseStack.scale(0.7F, 0.7F, 0.7F);
		state.activityIcon.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}

	@Override
	public void extractRenderState(final TuffMason entity, final TuffMasonRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		int activity = entity.getActivity();
		ItemStack icon = activityIcon(activity);
		this.itemModelResolver.updateForLiving(state.activityIcon, icon, ItemDisplayContext.GROUND, entity);
		state.tier = entity.getTier();
		state.load = entity.getLoad();
		state.sitting = entity.isPassenger() || entity.isAsleep();
		state.asleep = entity.isAsleep() || entity.isHungry();
		state.cushion = entity.isAsleep();
		state.cushionColor = entity.getBelt() == MasonChestLabel.NO_BELT ? DyeColor.WHITE : DyeColor.byId(entity.getBelt());
		ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
		state.beltColor = entity.getBelt() == MasonChestLabel.NO_BELT ? null : DyeColor.byId(entity.getBelt());
	}
}
