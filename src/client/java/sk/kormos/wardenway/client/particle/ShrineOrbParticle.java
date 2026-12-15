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
 * Shrine sparkle (Lonzi 12-15: plain dots looked "like 1.7.10", soft orbs "outdated" - only the 4-point sparkles, bigger, and they
 * rise and die out like the flames of a fire): each starts around the pot, flickers its way up leaning toward the pot's axis,
 * shrinks and fades. Colors vary a little toward white, always fully lit. With no upward speed it is a tiny dot that stays put - the dashed line on the ground marking how far a shrine reaches.
 */
public class ShrineOrbParticle extends SingleQuadParticle {
	private static final float FADE_IN_TICKS = 8.0F;
	private static final float FADE_OUT_TICKS = 18.0F;
	private static final int FULL_BRIGHT = 15728880;
	private static final int RING_LIFETIME = 36;
	private static final float RING_SIZE = 0.06F;
	private static final float RING_ALPHA = 0.7F;
	private static final int FLAME_LIFETIME = 30;
	private static final int FLAME_EXTRA = 25;
	private static final double LEAN = 0.975;          // distance to the pot's axis per tick: the flames lean together over the pot
	private static final double FLICKER = 0.006;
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
		this.sparkle = this.rising;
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
		this.quadSize = !this.rising ? RING_SIZE : 0.22F + this.random.nextFloat() * 0.12F;
		this.lifetime = this.rising ? FLAME_LIFETIME + this.random.nextInt(FLAME_EXTRA) : RING_LIFETIME + this.random.nextInt(RING_LIFETIME / 2);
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
			// Next point: a little closer to the axis, plus a flicker sideways (move() puts it exactly there).
			this.radius *= LEAN;
			this.xd = this.centerX + Math.cos(this.angle) * this.radius - this.x + (this.random.nextDouble() - 0.5) * FLICKER;
			this.zd = this.centerZ + Math.sin(this.angle) * this.radius - this.z + (this.random.nextDouble() - 0.5) * FLICKER;
		}
		super.tick();
		float fadeIn = Math.min(1.0F, this.age / FADE_IN_TICKS);
		float fadeOut = Math.min(1.0F, (this.lifetime - this.age) / FADE_OUT_TICKS);
		float fade = Math.min(fadeIn, fadeOut);
		if (!this.rising) {
			this.setAlpha(fade * RING_ALPHA);
			return;
		}

		// like a flame: shrinks all the way up, fades at the end, a slight twinkle
		float life = (float) this.age / this.lifetime;
		float wave = Mth.sin(this.age * 0.7F + this.swayPhase);
		this.setAlpha(Math.min(fadeIn, Math.min(1.0F, (1.0F - life) * 2.5F)));
		this.quadSize = this.baseSize * (1.0F - life * 0.75F) * (0.85F + 0.15F * wave);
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
