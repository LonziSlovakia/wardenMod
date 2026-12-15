package sk.kormos.wardenway.client.entity;

import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkColossus;

/** The Realm's boss. Model and textures come from tools/texgen/gen_colossus.py. */
public class SculkColossusRenderer extends MobRenderer<SculkColossus, SculkColossusRenderState, SculkColossusModel> {
	private static final float MODEL_SCALE = 1.5F;
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/sculk_colossus.png");
	private static final RenderType GLOW_CORE = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow_core.png"));
	private static final int SPECK_GROUPS = 8;
	private static final RenderType[] SPECKS = new RenderType[SPECK_GROUPS];
	// the colours a speck goes through, slowly and smoothly - bright and nearly dark in turn (Lonzi 12-15: the specks went only from
	// brightness ~6 to 12 of 15, now from ~2: the dark ones almost melt into the body's own 2-4)
	private static final int[] PALETTE = { 0x29DFEB, 0x082A30, 0x14B4C8, 0x041C22, 0x78FAFF, 0x0A3A44, 0x50E6F0, 0x05242B };
	private static final float TICKS_PER_COLOUR = 15.0F; // v1.5.5 Lonzi: twice as fast - a whole round of 8 colours = 6 s

	static {
		for (int i = 0; i < SPECK_GROUPS; i++) {
			SPECKS[i] = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow_speck" + i + ".png"));
		}
	}

	public SculkColossusRenderer(final EntityRendererProvider.Context context) {
		super(context, new SculkColossusModel(context.bakeLayer(SculkColossusModel.LAYER)), 3.0F);
		this.addLayer(new GlowLayer(this));
	}

	@Override
	public Identifier getTextureLocation(final SculkColossusRenderState state) {
		return TEXTURE;
	}

	@Override
	public SculkColossusRenderState createRenderState() {
		return new SculkColossusRenderState();
	}

	@Override
	public void extractRenderState(final SculkColossus entity, final SculkColossusRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.action = entity.getAction();
		state.actionTime = entity.getActionTime(partialTicks);
	}

	@Override
	protected void scale(final SculkColossusRenderState state, final PoseStack poseStack) {
		poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
	}

	// Eyes, heart and cracks glow steadily; the specks over the body slowly change colour, each group at its own time (v1.5.2 Lonzi).
	private static final class GlowLayer extends EyesLayer<SculkColossusRenderState, SculkColossusModel> {
		private GlowLayer(final RenderLayerParent<SculkColossusRenderState, SculkColossusModel> renderer) {
			super(renderer);
		}

		@Override
		public RenderType renderType() {
			return GLOW_CORE;
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkColossusRenderState state,
				final float yRot, final float xRot) {
			submitGlow(poseStack, collector, lightCoords, state, GLOW_CORE, -1);
			for (int i = 0; i < SPECK_GROUPS; i++) {
				// each group starts at another point of the round, and goes a little faster or slower than the others
				float t = state.ageInTicks * (0.85F + 0.04F * i) / TICKS_PER_COLOUR + i * 2.7F;
				submitGlow(poseStack, collector, lightCoords, state, SPECKS[i], colourAt(t));
			}
		}

		private static int colourAt(final float t) {
			int from = Mth.floor(t);
			float k = t - from;
			int a = PALETTE[Math.floorMod(from, PALETTE.length)];
			int b = PALETTE[Math.floorMod(from + 1, PALETTE.length)];
			int r = (int) Mth.lerp(k, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
			int g = (int) Mth.lerp(k, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
			int bl = (int) Mth.lerp(k, a & 0xFF, b & 0xFF);
			return 0xFF000000 | r << 16 | g << 8 | bl;
		}

		private void submitGlow(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkColossusRenderState state,
				final RenderType type, final int tint) {
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, type, lightCoords, OverlayTexture.NO_OVERLAY, tint, null, state.outlineColor, null);
		}
	}
}
