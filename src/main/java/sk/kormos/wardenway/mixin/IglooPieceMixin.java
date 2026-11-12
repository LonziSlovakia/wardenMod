package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.IglooPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import sk.kormos.wardenway.entity.IceWisp;
import sk.kormos.wardenway.entity.ModEntities;

/**
 * In IceWisp.IGLOO_CHANCE of igloo basements an Ice Wisp sits frozen in the middle of the lab, in front of the cells
 * (v1.4 Lonzi: down there, not in the room up top). Right after the basement
 * itself is placed (its position is then on the real ground); only the chunk that holds that spot places it,
 * and the dice are seeded by the igloo's position, so every chunk agrees.
 */
@Mixin(IglooPieces.IglooPiece.class)
public abstract class IglooPieceMixin {
	private static final BlockPos ROOM_CENTRE = new BlockPos(3, 1, 5); // igloo/bottom: free floor, 3 blocks of air above

	@Inject(method = "postProcess", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/world/level/levelgen/structure/TemplateStructurePiece;postProcess(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/core/BlockPos;)V"))
	private void wardenheart$iceWisp(final WorldGenLevel level, final StructureManager structureManager, final ChunkGenerator generator,
			final RandomSource random, final BoundingBox chunkBB, final ChunkPos chunkPos, final BlockPos referencePos, final CallbackInfo ci) {
		TemplateStructurePieceAccessor piece = (TemplateStructurePieceAccessor) this;
		if (!piece.wardenheart$templateName().equals("minecraft:igloo/bottom")) {
			return;
		}
		BlockPos room = piece.wardenheart$templatePosition().offset(StructureTemplate.calculateRelativePosition(piece.wardenheart$placeSettings(), ROOM_CENTRE));
		if (!chunkBB.isInside(room) || RandomSource.create(level.getSeed() ^ room.asLong()).nextFloat() >= IceWisp.IGLOO_CHANCE) {
			return;
		}
		IceWisp wisp = ModEntities.ICE_WISP.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
		if (wisp != null) {
			wisp.snapTo(room.getX() + 0.5, room.getY(), room.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
			level.addFreshEntityWithPassengers(wisp);
		}
	}
}
