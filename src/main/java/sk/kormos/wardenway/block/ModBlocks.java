package sk.kormos.wardenway.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {
	public static final Block SIPHONING_TABLE = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.SIPHONING_TABLE,
			new SiphoningTableBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.SIPHONING_TABLE)
					.strength(3.5F)
					.requiresCorrectToolForDrops()
					.sound(SoundType.DEEPSLATE_BRICKS)));

	// Properties mirror vanilla's own Blocks.NETHER_PORTAL registration exactly (verified against
	// decompiled Blocks.java) - noCollision/randomTicks/strength(-1)/lightLevel(11)/GLASS sound
	// are all load-bearing for "feels like a portal", not arbitrary.
	public static final Block ANCIENT_PORTAL = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.ANCIENT_PORTAL,
			new AncientPortalBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.ANCIENT_PORTAL)
					.noCollision()
					.randomTicks()
					.strength(-1.0F)
					.sound(SoundType.GLASS)
					.lightLevel(state -> 11)
					.pushReaction(PushReaction.BLOCK)));

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and SIPHONING_TABLE) to load.
	}
}
