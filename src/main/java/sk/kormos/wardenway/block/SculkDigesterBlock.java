package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Sculk Digester: a sculk block with a mouth on top. Any item that falls in is gone; every ITEMS_PER_ORB
 * items it gives back a little experience. For the piles of cobblestone and dirt nobody needs.
 * No block entity: the count of items toward the next orb is the FILL block state.
 */
public class SculkDigesterBlock extends Block {
	public static final int ITEMS_PER_ORB = 10;
	public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, ITEMS_PER_ORB - 1);
	private static final int XP_PER_ORB = 1;
	private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), Block.box(2.0, 4.0, 2.0, 14.0, 16.0, 14.0), BooleanOp.ONLY_FIRST);

	public SculkDigesterBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FILL, 0));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FILL);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void entityInside(final BlockState state, final Level level, final BlockPos pos, final Entity entity,
			final InsideBlockEffectApplier effectApplier, final boolean isPrecise) {
		if (level instanceof ServerLevel serverLevel && entity instanceof ItemEntity item && item.isAlive()) {
			digest(serverLevel, pos, state, item);
		}
	}

	private static void digest(final ServerLevel level, final BlockPos pos, final BlockState state, final ItemEntity item) {
		int total = state.getValue(FILL) + item.getItem().getCount();
		item.discard();
		level.setBlock(pos, state.setValue(FILL, total % ITEMS_PER_ORB), Block.UPDATE_CLIENTS);

		Vec3 mouth = new Vec3(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, mouth.x, mouth.y, mouth.z, 6, 0.25, 0.1, 0.25, 0.02);
		level.playSound(null, pos, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.BLOCKS, 0.6F, 0.6F + level.getRandom().nextFloat() * 0.3F);
		int orbs = total / ITEMS_PER_ORB;
		if (orbs > 0) {
			ExperienceOrb.award(level, mouth.add(0.0, 0.6, 0.0), orbs * XP_PER_ORB);
			level.sendParticles(ParticleTypes.SCULK_SOUL, mouth.x, mouth.y + 0.4, mouth.z, 4, 0.15, 0.1, 0.15, 0.03);
			level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 0.7F, 1.4F);
		}
	}
}
