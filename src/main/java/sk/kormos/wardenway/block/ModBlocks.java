package sk.kormos.wardenway.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and SIPHONING_TABLE) to load.
	}
}
