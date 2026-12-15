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
 * Shrine orb (Lonzi 12-15: the old plain rising dots looked "like 1.7.10"). Rising ones circle the pot's axis and spiral up into
 * a narrowing column: soft glowing orbs, a quarter of them 4-point sparkles that twinkle. Colors vary a little toward white,
 * always fully lit. With no upward speed it is a tiny dot that stays put - the dashed line on the ground marking how far a shrine reaches.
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
	private static final float SPARKLE_CHANCE = 0.25F;
	private static final double SPIN = 0.09;           // radians per tick around the pot, the same way for all - a vortex
	private static final double TIGHTEN = 0.982;       // radius multiplier per tick: the orbit narrows into a column
	private static final double MIN_RADIUS = 0.12;
	private static final float WHITEN = 0.35F;         // up to this much of the color is mixed toward white

	private final float swayPhase;
	private final boolean rising;
	private final boolean sparkle;
	private final float baseSize;
	private final double centerX;
	private final double centerZ;
	private double angle;
	private double radius;

	private ShrineOrbParticle(final ClientLevel level, final double x, final double y, final double z, final double angle, final double ya,
			final double radius, final SpriteSet sprites) {
		super(level, x, y, z, 0.0, 0.0, 0.0, sprites.first());
		this.xd = 0.0;
		this.yd = ya; // the Particle constructor adds random noise to velocity, the orbs must rise evenly
		this.zd = 0.0;
		this.gravity = 0.0F;
		this.friction = 1.0F;
		this.hasPhysics = false;
		this.rising = ya > 0.0;
		this.sparkle = this.rising && this.random.nextFloat() < SPARKLE_CHANCE;
		this.setSprite(sprites.get(this.sparkle ? 1 : 0, 1));
		this.centerX = x;
		this.centerZ = z;
		this.angle = angle;
		this.radius = this.rising ? radius : 0.0;
		if (this.rising) {
			this.setPos(x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius);
			this.xo = this.x;
			this.zo = this.z;
		}
		this.quadSize = !this.rising ? RING_SIZE : this.sparkle ? 0.09F + this.random.nextFloat() * 0.05F : 0.07F + this.random.nextFloat() * 0.06F;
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
		if (this.rising) {
			// Next point of the spiral, as a velocity for this tick (move() then puts it exactly there).
			this.angle += SPIN;
			this.radius = Math.max(MIN_RADIUS, this.radius * TIGHTEN);
			this.xd = this.centerX + Math.cos(this.angle) * this.radius - this.x;
			this.zd = this.centerZ + Math.sin(this.angle) * this.radius - this.z;
		}
		super.tick();
		float fadeIn = Math.min(1.0F, this.age / FADE_IN_TICKS);
		float fadeOut = Math.min(1.0F, (this.lifetime - this.age) / FADE_OUT_TICKS);
		float fade = Math.min(fadeIn, fadeOut);
		if (!this.rising) {
			this.setAlpha(fade * RING_ALPHA);
			return;
		}

		float wave = Mth.sin(this.age * (this.sparkle ? 0.6F : 0.45F) + this.swayPhase);
		if (this.sparkle) {
			this.setAlpha(fade);
			this.quadSize = this.baseSize * (0.45F + 0.55F * Math.abs(wave)) * fadeOut; // twinkles: grows and shrinks
		} else {
			this.setAlpha(fade * (1.0F - TWINKLE + TWINKLE * wave));
			this.quadSize = this.baseSize * (0.6F + 0.4F * fadeOut);
		}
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
			ShrineOrbParticle particle = new ShrineOrbParticle(level, x, y, z, xAux, yAux, zAux, this.sprites);
			float white = particle.rising ? random.nextFloat() * WHITEN : 0.0F;
			particle.setColor(Mth.lerp(white, options.getRed(), 1.0F), Mth.lerp(white, options.getGreen(), 1.0F), Mth.lerp(white, options.getBlue(), 1.0F));
			return particle;
		}
	}
}
