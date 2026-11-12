package sk.kormos.wardenway.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Decides what a lumberjack Mason may cut. The worry is wood the player built with (Lonzi: "pozor aby
 * neskopal drevo zo steny"), so a trunk only counts as a tree when ALL of this holds:
 *   - a known wood type standing upright on dirt, with 1 to 4 roots (2x2 giants have 4),
 *   - at least MIN_NATURAL_LEAVES grown leaves: player-placed leaves are "persistent" and don't count,
 *   - nothing built touches it: planks, stairs, doors, chests, torches... anything not on the natural list.
 *
 * Bamboo and sugar cane count as "trees" too (Lonzi: same way, cut and replant): a stalk at least
 * MIN_BAMBOO / MIN_SUGAR_CANE tall is cut from the top down, base included, and replanted in the same spot.
 *
 * Leaves: each leaf belongs to whichever trunk is closest (walking through leaves), ties go to the other
 * tree. So an isolated tree loses its whole crown and two touching trees are separated cleanly.
 */
public final class MasonTrees {
	private static final int LOG_LIMIT = 256;
	private static final int MAX_ROOTS = 4;
	private static final int LEAF_DEPTH = 7;
	private static final int MIN_NATURAL_LEAVES = 6;
	private static final int MIN_BAMBOO = 6;
	private static final int MIN_SUGAR_CANE = 3;
	private static final int STALK_LIMIT = 32;

	// Mangroves are left out on purpose: their roots make "where it stood" meaningless.
	private static final Map<Block, Block> SAPLINGS = Map.of(
			Blocks.OAK_LOG, Blocks.OAK_SAPLING,
			Blocks.SPRUCE_LOG, Blocks.SPRUCE_SAPLING,
			Blocks.BIRCH_LOG, Blocks.BIRCH_SAPLING,
			Blocks.JUNGLE_LOG, Blocks.JUNGLE_SAPLING,
			Blocks.ACACIA_LOG, Blocks.ACACIA_SAPLING,
			Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_SAPLING,
			Blocks.CHERRY_LOG, Blocks.CHERRY_SAPLING,
			Blocks.PALE_OAK_LOG, Blocks.PALE_OAK_SAPLING);

	public record Tree(Set<BlockPos> logs, Set<BlockPos> leaves, List<BlockPos> roots, Block sapling) {
		// What to break first: the crown from the outside in, then the trunk from the top down.
		public List<BlockPos> cuttingOrder() {
			BlockPos root = this.roots.getFirst();
			List<BlockPos> order = new ArrayList<>(this.leaves);
			Comparator<BlockPos> byDistance = Comparator.comparingDouble(pos -> pos.distSqr(root));
			order.sort(byDistance.reversed());
			List<BlockPos> trunk = new ArrayList<>(this.logs);
			trunk.sort(Comparator.comparingInt((BlockPos pos) -> pos.getY()).reversed());
			order.addAll(trunk);
			return order;
		}
	}

	private MasonTrees() {
	}

	// The cuttable tree rooted inside the box that is nearest to `near`, looking at standing logs on dirt only.
	public static Optional<Tree> findNearest(final ServerLevel level, final BlockPos from, final BlockPos to, final BlockPos near) {
		List<BlockPos> candidates = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			if (isStandingOnDirt(level, pos) || isStalkBase(level, pos)) {
				candidates.add(pos.immutable());
			}
		}

		candidates.sort(Comparator.comparingDouble(pos -> pos.distSqr(near)));
		return candidates.stream().map(pos -> isStalkBase(level, pos) ? findStalk(level, pos) : findTree(level, pos))
				.flatMap(Optional::stream).findFirst();
	}

	// What gets planted back after a stalk: bamboo grows again from a bamboo shoot, sugar cane from itself.
	public static Block plantFor(final Block stalk) {
		return stalk == Blocks.BAMBOO ? Blocks.BAMBOO_SAPLING : stalk;
	}

	// The item the plant is made from (a bamboo shoot has no item of its own - it's planted from Bamboo).
	public static net.minecraft.world.item.Item plantItem(final Block plant) {
		return plant == Blocks.BAMBOO_SAPLING ? net.minecraft.world.item.Items.BAMBOO : plant.asItem();
	}

	private static boolean isStalk(final BlockState state) {
		return state.is(Blocks.BAMBOO) || state.is(Blocks.SUGAR_CANE);
	}

	// The lowest block of a bamboo / sugar cane stalk.
	private static boolean isStalkBase(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return isStalk(state) && !level.getBlockState(pos.below()).is(state.getBlock());
	}

	private static Optional<Tree> findStalk(final ServerLevel level, final BlockPos base) {
		Block stalk = level.getBlockState(base).getBlock();
		Set<BlockPos> blocks = new HashSet<>();
		for (BlockPos pos = base; level.getBlockState(pos).is(stalk) && blocks.size() < STALK_LIMIT; pos = pos.above()) {
			blocks.add(pos.immutable());
		}
		int needed = stalk == Blocks.BAMBOO ? MIN_BAMBOO : MIN_SUGAR_CANE;
		return blocks.size() < needed ? Optional.empty() : Optional.of(new Tree(blocks, Set.of(), List.of(base), plantFor(stalk)));
	}

	private static boolean isStandingOnDirt(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return SAPLINGS.containsKey(state.getBlock())
				&& state.getValue(BlockStateProperties.AXIS) == Axis.Y
				&& level.getBlockState(pos.below()).is(BlockTags.DIRT);
	}

	public static Optional<Tree> findTree(final ServerLevel level, final BlockPos base) {
		if (!isStandingOnDirt(level, base)) {
			return Optional.empty();
		}

		Block wood = level.getBlockState(base).getBlock();
		Set<BlockPos> logs = collectLogs(level, base, wood);
		List<BlockPos> roots = logs.stream().filter(pos -> isStandingOnDirt(level, pos)).toList();
		if (logs.size() >= LOG_LIMIT || roots.size() > MAX_ROOTS || touchesAnythingBuilt(level, logs)) {
			return Optional.empty();
		}

		Set<BlockPos> leaves = ownLeaves(level, logs);
		return leaves.size() < MIN_NATURAL_LEAVES ? Optional.empty() : Optional.of(new Tree(logs, leaves, roots, SAPLINGS.get(wood)));
	}

	// Connected logs of one wood type, diagonals included (oak and acacia branches).
	private static Set<BlockPos> collectLogs(final ServerLevel level, final BlockPos base, final Block wood) {
		Set<BlockPos> logs = new HashSet<>(Set.of(base));
		Deque<BlockPos> queue = new ArrayDeque<>(List.of(base));
		while (!queue.isEmpty() && logs.size() < LOG_LIMIT) {
			BlockPos pos = queue.poll();
			for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				if (level.getBlockState(next).is(wood) && logs.add(next.immutable())) {
					queue.add(next.immutable());
				}
			}
		}
		return logs;
	}

	private static boolean touchesAnythingBuilt(final ServerLevel level, final Set<BlockPos> logs) {
		for (BlockPos log : logs) {
			for (Direction direction : Direction.values()) {
				if (!isNaturalNeighbour(level.getBlockState(log.relative(direction)))) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean isNaturalNeighbour(final BlockState state) {
		return !state.hasBlockEntity() && !state.is(Blocks.TORCH) && !state.is(Blocks.WALL_TORCH) && !state.is(Blocks.LADDER)
				&& (state.canBeReplaced() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(BlockTags.DIRT)
				|| state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL)
				|| state.is(Blocks.COCOA) || state.is(Blocks.VINE) || state.is(Blocks.SNOW) || state.is(Blocks.MOSS_CARPET));
	}

	// Breadth-first from this trunk and from every other trunk at once: a leaf goes to whoever reaches it
	// first. Foreign logs are queued first, so a leaf exactly between two trees stays with the other one.
	private static Set<BlockPos> ownLeaves(final ServerLevel level, final Set<BlockPos> logs) {
		Map<BlockPos, Boolean> owner = new HashMap<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		Map<BlockPos, Integer> depth = new HashMap<>();
		for (BlockPos foreign : foreignLogsAround(level, logs)) {
			owner.put(foreign, false);
			depth.put(foreign, 0);
			queue.add(foreign);
		}
		for (BlockPos log : logs) {
			owner.put(log, true);
			depth.put(log, 0);
			queue.add(log);
		}

		Set<BlockPos> mine = new HashSet<>();
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			if (depth.get(pos) >= LEAF_DEPTH) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				BlockPos next = pos.relative(direction);
				if (!owner.containsKey(next) && isGrownLeaf(level.getBlockState(next))) {
					owner.put(next, owner.get(pos));
					depth.put(next, depth.get(pos) + 1);
					queue.add(next);
					if (owner.get(pos)) {
						mine.add(next);
					}
				}
			}
		}
		return mine;
	}

	private static boolean isGrownLeaf(final BlockState state) {
		return state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
	}

	private static List<BlockPos> foreignLogsAround(final ServerLevel level, final Set<BlockPos> logs) {
		int margin = LEAF_DEPTH * 2;
		BlockPos min = logs.stream().reduce(BlockPos::min).orElseThrow().offset(-margin, -margin, -margin);
		BlockPos max = logs.stream().reduce(BlockPos::max).orElseThrow().offset(margin, margin, margin);
		List<BlockPos> foreign = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			if (!logs.contains(pos) && level.getBlockState(pos).is(BlockTags.LOGS)) {
				foreign.add(pos.immutable());
			}
		}
		return foreign;
	}
}
