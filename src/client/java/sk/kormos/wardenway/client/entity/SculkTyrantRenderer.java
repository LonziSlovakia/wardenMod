package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkTyrant;

public class SculkTyrantRenderer extends MobRenderer<SculkTyrant, SculkTyrantRenderState, SculkTyrantModel> {
	// 12-22: per variant (SculkTyrantModel.Variant.texture) - Tyrant 3's wider torso has its own skin
	private final Identifier texture;
	// eyes, the chest core and the soul fire - lit steadily while it is awake
	private final RenderType glowCore;
	// 12-20 second round, Lonzi: "sculky nech mu svietia ako collosovi" - the specks in 8 groups, each slowly changing colour at
	// its own time like the Colossus' (tools/texgen/gen_tyrant.py writes them white, the colour is the tint)
	private static final int SPECK_GROUPS = 8;
	private final RenderType[] specks = new RenderType[SPECK_GROUPS];
	private static final int[] PALETTE = { 0x29DFEB, 0x082A30, 0x14B4C8, 0x041C22, 0x78FAFF, 0x0A3A44, 0x50E6F0, 0x05242B };
	private static final int ROAR_COLOUR = 0xDCFFFF; // a roar flares every speck up to this
	private static final float TICKS_PER_COLOUR = 15.0F;
	// 12-20 Lonzi: "trošku väčšieho než warden ale nie ako colossus", second round "ešte trošku väčší" - about 3.5 blocks tall
	// (the hitbox in ModEntities matches)
	public static final float MODEL_SCALE = 1.55F;

	public SculkTyrantRenderer(final EntityRendererProvider.Context context) {
		this(context, SculkTyrantModel.Variant.ONE);
	}

	public SculkTyrantRenderer(final EntityRendererProvider.Context context, final SculkTyrantModel.Variant variant) {
		super(context, new SculkTyrantModel(context.bakeLayer(variant.layer), variant), variant == SculkTyrantModel.Variant.THREE || variant == SculkTyrantModel.Variant.FIVE ? 2.1F : 1.7F);
		String base = "textures/entity/" + variant.texture;
		this.texture = WardenHeart.id(base + ".png");
		this.glowCore = RenderTypes.eyes(WardenHeart.id(base + "_glow.png"));
		for (int i = 0; i < SPECK_GROUPS; i++) {
			this.specks[i] = RenderTypes.eyes(WardenHeart.id(base + "_glow_speck" + i + ".png"));
		}
		this.addLayer(new Glow(this));
	}

	@Override
	public Identifier getTextureLocation(final SculkTyrantRenderState state) {
		return this.texture;
	}

	@Override
	protected void scale(final SculkTyrantRenderState state, final PoseStack poseStack) {
		poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
	}

	@Override
	public SculkTyrantRenderState createRenderState() {
		return new SculkTyrantRenderState();
	}

	@Override
	public void extractRenderState(final SculkTyrant entity, final SculkTyrantRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.awake = entity.isAwake();
		state.action = entity.getAction();
		state.actionTime = entity.getActionTime(partialTicks);
		state.punchLeft = entity.isPunchLeft();
		state.roar = switch (state.action) {
			case SculkTyrant.ROAR -> SculkTyrantModel.roarCurve(state.actionTime, SculkTyrant.ROAR_TICKS);
			case SculkTyrant.WAKE -> state.actionTime < SculkTyrant.WAKE_STAND_TICKS ? 0.0F
					: SculkTyrantModel.roarCurve(state.actionTime - SculkTyrant.WAKE_STAND_TICKS, SculkTyrant.WAKE_TICKS - SculkTyrant.WAKE_STAND_TICKS);
			default -> 0.0F;
		};
	}

	// Asleep nothing glows. Awake: eyes, core and fire steadily, the specks slowly change colour, and in a roar all of them
	// flare up quickly to the brightest.
	private final class Glow extends RenderLayer<SculkTyrantRenderState, SculkTyrantModel> {
		private Glow(final RenderLayerParent<SculkTyrantRenderState, SculkTyrantModel> renderer) {
			super(renderer);
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkTyrantRenderState state,
				final float yRot, final float xRot) {
			if (!state.awake || state.isInvisible) {
				return;
			}
			submitGlow(poseStack, collector, lightCoords, state, SculkTyrantRenderer.this.glowCore, -1);
			for (int i = 0; i < SPECK_GROUPS; i++) {
				float t = state.ageInTicks * (0.85F + 0.04F * i) / TICKS_PER_COLOUR + i * 2.7F;
				submitGlow(poseStack, collector, lightCoords, state, SculkTyrantRenderer.this.specks[i], blend(colourAt(t), ROAR_COLOUR, state.roar));
			}
		}

		private static int colourAt(final float t) {
			int from = Mth.floor(t);
			return blend(PALETTE[Math.floorMod(from, PALETTE.length)], PALETTE[Math.floorMod(from + 1, PALETTE.length)], t - from);
		}

		private static int blend(final int a, final int b, final float k) {
			int r = (int) Mth.lerp(k, (a >> 16) & 0xFF, (b >> 16) & 0xFF);
			int g = (int) Mth.lerp(k, (a >> 8) & 0xFF, (b >> 8) & 0xFF);
			int bl = (int) Mth.lerp(k, a & 0xFF, b & 0xFF);
			return 0xFF000000 | r << 16 | g << 8 | bl;
		}

		private void submitGlow(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkTyrantRenderState state,
				final RenderType type, final int tint) {
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, type, lightCoords, OverlayTexture.NO_OVERLAY, tint, null, state.outlineColor);
		}
	}
}
