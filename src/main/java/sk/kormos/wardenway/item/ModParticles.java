package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;

import net.minecraft.core.Registry;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

import sk.kormos.wardenway.WardenHeart;

public class ModParticles {
	// Glowing rising orb of the shrines, the color travels with each particle. Client side: ShrineOrbParticle.
	public static final ParticleType<ColorParticleOption> SHRINE_ORB = Registry.register(
			BuiltInRegistries.PARTICLE_TYPE,
			WardenHeart.id("shrine_orb"),
			FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec));

	private ModParticles() {
	}

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and its static field) to load.
	}
}
