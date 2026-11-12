package sk.kormos.wardenway.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * Shrine orb: a small soft ball in the effect's color, always fully lit, rising with a slight sway and a
 * faint twinkle. With no upward speed it is a tiny dot that stays put - the dashed line on the ground
 * marking how far a shrine reaches.
 */
public class ShrineOrbParticle extends SingleQuadParticle {
	private static final int MIN_LIFETIME = 50;
	private static final int EXTRA_LIFETIME = 35;
	private static final float FADE_IN_TICKS = 8.0F;
	private static final float FADE_OUT_TICKS = 18.0F;
	private static final int FULL_BRIGHT = 15728880;
	private static final int RING_LIFETIME = 36;
	private static final float RING_SIZE = 0.06F;
	private static final float RING_ALPHA = 0.7F;
	private static final float TWINKLE = 0.25F;

	private final float swayPhase;
	private final boolean rising;
	private final float baseSize;

	private ShrineOrbParticle(final ClientLevel level, final double x, final double y, final double z, final double ya, final SpriteSet sprites) {
		super(level, x, y, z, 0.0, 0.0, 0.0, sprites.first());
		this.xd = 0.0;
		this.yd = ya; // the Particle constructor adds random noise to velocity, the orbs must rise evenly
		this.zd = 0.0;
		this.gravity = 0.0F;
		this.friction = 1.0F;
		this.hasPhysics = false;
		this.rising = ya > 0.0;
		this.quadSize = this.rising ? 0.06F + this.random.nextFloat() * 0.05F : RING_SIZE;
		this.lifetime = this.rising ? MIN_LIFETIME + this.random.nextInt(EXTRA_LIFETIME) : RING_LIFETIME + this.random.nextInt(RING_LIFETIME / 2);
		this.baseSize = this.quadSize;
		this.swayPhase = this.random.nextFloat() * Mth.TWO_PI;
		this.setAlpha(0.0F);
	}

	@Override
	public SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.TRANSLUCENT;
	}

	@Override
	public void tick() {
		super.tick();
		float fadeIn = Math.min(1.0F, this.age / FADE_IN_TICKS);
		float fadeOut = Math.min(1.0F, (this.lifetime - this.age) / FADE_OUT_TICKS);
		float fade = Math.min(fadeIn, fadeOut);
		if (!this.rising) {
			this.setAlpha(fade * RING_ALPHA);
			return;
		}

		this.xd = Mth.sin(this.age * 0.12F + this.swayPhase) * 0.006;
		this.zd = Mth.cos(this.age * 0.12F + this.swayPhase) * 0.006;
		this.setAlpha(fade * (1.0F - TWINKLE + TWINKLE * Mth.sin(this.age * 0.45F + this.swayPhase)));
		this.quadSize = this.baseSize * (0.6F + 0.4F * fadeOut);
	}

	@Override
	protected int getLightCoords(final float partialTicks) {
		return FULL_BRIGHT;
	}

	public static class Provider implements ParticleProvider<ColorParticleOption> {
		private final SpriteSet sprites;

		public Provider(final SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(final ColorParticleOption options, final ClientLevel level, final double x, final double y, final double z,
				final double xAux, final double yAux, final double zAux, final RandomSource random) {
			ShrineOrbParticle particle = new ShrineOrbParticle(level, x, y, z, yAux, this.sprites);
			particle.setColor(options.getRed(), options.getGreen(), options.getBlue());
			return particle;
		}
	}
}
