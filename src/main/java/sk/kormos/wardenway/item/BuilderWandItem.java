package sk.kormos.wardenway.item;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import sk.kormos.wardenway.block.PocketDimensionBoss;
import org.jspecify.annotations.Nullable;

/**
 * Builder's Wand (v1.2). No recipe yet on purpose (Lonzi still decides it) - creative / /give only.
 * Modes cycle with the shared G key (ToolModes), Lonzi's order: 1. single (12-20: the default), 2. fill, 3. swap, 4. rotate.
 *   fill   - extends the clicked surface by one layer (connected same blocks, 5x5), material from inventory.
 *   swap   - replaces the connected same blocks (5x5) with the block in the off-hand, gives the old ones back.
 *   rotate - turns one block as if it had been placed differently (stairs: 4 directions, then upside down).
 *   single - (12-20 Lonzi) places one block from the off-hand, like placing it by hand; when the off-hand runs out, the same block
 *            moves in from the inventory or from a bundle, so building goes on without a pause. Nothing is duplicated in survival.
 */
public class BuilderWandItem extends Item {
	private static final int AREA_RADIUS = 2; // 5x5
	private static final int MODE_SINGLE = 0; // 12-20 Lonzi: the default
	private static final int MODE_FILL = 1;
	private static final int MODE_SWAP = 2;
	private static final int MODE_ROTATE = 3;

	public BuilderWandItem(final Item.Properties properties) {
		super(properties);
	}

	// 2026-12 Lonzi: the star on the tip sparkles like a sparkler while the wand is in a hand - purple sparks every 3 ticks,
	// now and then a white one. The server sends them to the OTHER players (at the hand of the body); the holder draws
	// their own on the client (client/WandSparkles), because in first person a spark at the hand sits right in front of the camera.
	@Override
	public void inventoryTick(final ItemStack stack, final ServerLevel level, final Entity owner, final @Nullable EquipmentSlot slot) {
		if ((slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND) || !(owner instanceof Player holder)) {
			return;
		}
		final long time = level.getGameTime();
		if (time % SPARK_TICKS != 0) {
			return;
		}
		final Vec3 tip = handTip(holder, isRightHand(holder, slot == EquipmentSlot.MAINHAND));
		for (final ServerPlayer viewer : level.players()) {
			if (viewer != holder && viewer.distanceToSqr(tip) < SPARK_VIEW_RANGE * SPARK_VIEW_RANGE) {
				level.sendParticles(viewer, ParticleTypes.WITCH, false, false, tip.x, tip.y, tip.z, 1, 0.02, 0.02, 0.02, 0.0);
				if (time % (SPARK_TICKS * 4) == 0) {
					level.sendParticles(viewer, ParticleTypes.FIREWORK, false, false, tip.x, tip.y, tip.z, 1, 0.02, 0.02, 0.02, 0.03);
				}
			}
		}
	}

	public static final int SPARK_TICKS = 3;
	private static final double SPARK_VIEW_RANGE = 48.0;

	// True when the wand is in the right hand (main hand of a right-handed player, or off hand of a left-handed one).
	public static boolean isRightHand(final Player player, final boolean mainHand) {
		return mainHand == (player.getMainArm() == HumanoidArm.RIGHT);
	}

	// Roughly where the star is when someone else looks at the player: in front of the body, at chest height, on the side of the hand.
	public static Vec3 handTip(final Player player, final boolean rightHand) {
		final double yaw = Math.toRadians(player.yBodyRot);
		final double side = rightHand ? 0.38 : -0.38;
		final double forwardX = -Math.sin(yaw), forwardZ = Math.cos(yaw);
		final double rightX = -Math.cos(yaw), rightZ = -Math.sin(yaw);
		return new Vec3(player.getX() + forwardX * 0.5 + rightX * side, player.getEyeY() - 0.45, player.getZ() + forwardZ * 0.5 + rightZ * side);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
			return InteractionResult.SUCCESS;
		}

		int mode = context.getItemInHand().getOrDefault(ModDataComponents.TOOL_MODE, 0);
		if (mode == MODE_SINGLE) {
			return single(player, context) != 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL; // vanilla placement checks it all
		}
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!player.mayBuild() || !level.mayInteract(player, pos) || state.getDestroySpeed(level, pos) < 0.0F) {
			return InteractionResult.FAIL;
		}

		int changed = switch (mode) {
			case MODE_FILL -> fill(level, player, pos, state, context.getClickedFace());
			case MODE_SWAP -> swap(level, player, pos, state, context.getClickedFace());
			default -> rotate(level, pos, state);
		};
		if (changed > 0) {
			BlockState sound = level.getBlockState(pos);
			sound.getSounds(level).placeSound().ifPresent(place -> level.playSound(null, pos, place, SoundSource.BLOCKS, 1.0F, 1.0F));
		}
		return changed > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
	}

	// Places the off-hand block as if the player had right-clicked with it (vanilla BlockItem: orientation, one item used),
	// then refills an emptied off-hand with the same block. -1 = placed.
	// BlockItem plays the place sound for everyone BUT the player (their client plays it when they place by hand) - here the
	// client doesn't know about it, so the player gets the sound sent on its own (12-20 Lonzi: Single mode was silent).
	private static int single(final ServerPlayer player, final UseOnContext context) {
		ItemStack offhand = player.getOffhandItem();
		if (!(offhand.getItem() instanceof BlockItem)) {
			player.sendOverlayMessage(Component.translatable("wardenheart.wand.no_offhand"));
			return 0;
		}
		ItemStack kind = offhand.copyWithCount(1);
		BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
		BlockPos target = new net.minecraft.world.item.context.BlockPlaceContext(new UseOnContext(player, InteractionHand.OFF_HAND, hit)).getClickedPos();
		InteractionResult result = offhand.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, hit));
		if (result.consumesAction()) {
			net.minecraft.world.level.block.sounds.BlockSoundSet sounds = player.level().getBlockState(target).getSounds(player.level());
			sounds.placeSound().ifPresent(place -> player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(place,
					SoundSource.BLOCKS, target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5, (sounds.volume() + 1.0F) / 2.0F,
					sounds.pitch() * 0.8F, player.getRandom().nextLong())));
		}
		if (player.getOffhandItem().isEmpty()) {
			refillOffhand(player, kind);
		}
		return result.consumesAction() ? -1 : 0;
	}

	// The same block (same components) from the main inventory, else out of a bundle in the inventory.
	private static void refillOffhand(final ServerPlayer player, final ItemStack kind) {
		net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
		for (int slot = 0; slot < net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE; slot++) {
			ItemStack stack = inventory.getItem(slot);
			if (ItemStack.isSameItemSameComponents(stack, kind)) {
				player.setItemInHand(InteractionHand.OFF_HAND, stack.copy());
				inventory.setItem(slot, ItemStack.EMPTY);
				return;
			}
		}
		for (int slot = 0; slot < net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE; slot++) {
			ItemStack bundle = inventory.getItem(slot);
			BundleContents contents = bundle.get(DataComponents.BUNDLE_CONTENTS);
			if (contents == null) {
				continue;
			}
			List<ItemStack> items = new ArrayList<>(contents.itemCopies().toList());
			for (int i = 0; i < items.size(); i++) {
				if (ItemStack.isSameItemSameComponents(items.get(i), kind)) {
					ItemStack taken = items.remove(i);
					bundle.set(DataComponents.BUNDLE_CONTENTS, contents.copyWithContents(items.stream()));
					player.setItemInHand(InteractionHand.OFF_HAND, taken);
					return;
				}
			}
		}
	}

	private static int fill(final ServerLevel level, final ServerPlayer player, final BlockPos origin, final BlockState state, final Direction face) {
		Item material = state.getBlock().asItem();
		if (material == Items.AIR) {
			return 0;
		}

		int available = countItem(player, material);
		int placed = 0;
		for (BlockPos pos : connectedSurface(level, origin, state.getBlock(), face)) {
			BlockPos target = pos.relative(face);
			if (placed < available && canFill(level, target, state)) {
				level.setBlock(target, Block.updateFromNeighbourShapes(state, level, target), 3);
				sparkle(level, target);
				placed++;
			}
		}

		removeItem(player, material, placed);
		if (placed == 0 && available == 0) {
			player.sendOverlayMessage(Component.translatable("wardenheart.wand.no_material", material.getName(new ItemStack(material))));
		}
		return placed;
	}

	private static void sparkle(final ServerLevel level, final BlockPos pos) {
		level.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 1, 0.3, 0.0, 0.3, 0.0);
	}

	private static boolean canFill(final ServerLevel level, final BlockPos target, final BlockState state) {
		return level.getBlockState(target).canBeReplaced()
				&& state.canSurvive(level, target)
				&& level.isUnobstructed(state, target, CollisionContext.empty());
	}

	private static int swap(final ServerLevel level, final ServerPlayer player, final BlockPos origin, final BlockState state, final Direction face) {
		if (!(player.getOffhandItem().getItem() instanceof BlockItem replacement)) {
			player.sendOverlayMessage(Component.translatable("wardenheart.wand.no_offhand"));
			return 0;
		}

		Block newBlock = replacement.getBlock();
		int available = countItem(player, replacement);
		int swapped = 0;
		for (BlockPos pos : connectedSurface(level, origin, state.getBlock(), face)) {
			if (swapped < available && newBlock != state.getBlock() && canSwap(level, pos)) {
				BlockState old = level.getBlockState(pos);
				level.setBlock(pos, Block.updateFromNeighbourShapes(copyProperties(old, newBlock.defaultBlockState()), level, pos), 3);
				giveBack(player, old);
				sparkle(level, pos);
				swapped++;
			}
		}

		removeItem(player, replacement, swapped);
		return swapped;
	}

	// Never: block entities (contents would vanish), unbreakables, Reinforced Deepslate (it is gated
	// behind the Warden Pickaxe) and blocks of a running boss phase (the fight would never register them).
	private static boolean canSwap(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.hasBlockEntity()
				&& state.getDestroySpeed(level, pos) >= 0.0F
				&& !state.is(Blocks.REINFORCED_DEEPSLATE)
				&& !PocketDimensionBoss.getRemainingPhaseBlocks().contains(pos)
				&& !PocketDimensionBoss.isHoeProtected(pos);
	}

	// Keeps orientation when swapping alike blocks, e.g. stairs for stairs.
	private static BlockState copyProperties(final BlockState from, final BlockState to) {
		BlockState result = to;
		for (Property<?> property : from.getProperties()) {
			if (result.hasProperty(property)) {
				result = copyProperty(from, result, property);
			}
		}
		return result;
	}

	private static <T extends Comparable<T>> BlockState copyProperty(final BlockState from, final BlockState to, final Property<T> property) {
		return to.setValue(property, from.getValue(property));
	}

	private static void giveBack(final ServerPlayer player, final BlockState old) {
		ItemStack stack = new ItemStack(old.getBlock().asItem());
		if (!stack.isEmpty() && !player.hasInfiniteMaterials() && !player.getInventory().add(stack)) {
			dropInFront(player, stack);
		}
	}

	// A torch (or anything else that hangs on a wall) turned toward thin air would just vanish - so it drops
	// as an item instead. A ladder skips the sides it can't hang on and turns to the next one that holds.
	private static int rotate(final ServerLevel level, final BlockPos pos, final BlockState state) {
		BlockState rotated = rotated(state);
		if (rotated == state) {
			return 0;
		}

		if (state.is(Blocks.LADDER)) {
			for (int i = 0; i < 3 && !rotated.canSurvive(level, pos); i++) {
				rotated = rotated(rotated);
			}
			if (rotated == state || !rotated.canSurvive(level, pos)) {
				return 0;
			}
		}

		BlockState placed = Block.updateFromNeighbourShapes(rotated, level, pos);
		if (!rotated.canSurvive(level, pos) || placed.isAir()) {
			level.destroyBlock(pos, true);
			return 1;
		}
		level.setBlock(pos, placed, 3);
		return 1;
	}

	// The next orientation of a block, the same state when it can't turn (or is one half of a door/bed/double chest).
	public static BlockState rotated(final BlockState state) {
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) || state.hasProperty(BlockStateProperties.BED_PART)
				|| (state.hasProperty(BlockStateProperties.CHEST_TYPE) && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE)) {
			return state;
		}
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
			return flipSlab(state);
		}
		if (state.hasProperty(BlockStateProperties.AXIS)) {
			return state.cycle(BlockStateProperties.AXIS);
		}
		if (state.hasProperty(BlockStateProperties.FACING)) {
			return state.cycle(BlockStateProperties.FACING);
		}
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && state.hasProperty(BlockStateProperties.HALF)) {
			return rotateWithHalf(state);
		}
		return state.rotate(Rotation.CLOCKWISE_90);
	}

	private static BlockState flipSlab(final BlockState state) {
		return switch (state.getValue(BlockStateProperties.SLAB_TYPE)) {
			case TOP -> state.setValue(BlockStateProperties.SLAB_TYPE, SlabType.BOTTOM);
			case BOTTOM -> state.setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
			default -> state;
		};
	}

	// Stairs/trapdoors: 4 directions, then upside down and the same 4 again = all 8 ways to place them.
	private static BlockState rotateWithHalf(final BlockState state) {
		BlockState turned = state.rotate(Rotation.CLOCKWISE_90);
		if (turned.getValue(BlockStateProperties.HORIZONTAL_FACING) != Direction.NORTH) {
			return turned;
		}
		Half half = turned.getValue(BlockStateProperties.HALF);
		return turned.setValue(BlockStateProperties.HALF, half == Half.TOP ? Half.BOTTOM : Half.TOP);
	}

	// Blocks of the same type connected to origin, in the plane of the clicked face, within AREA_RADIUS.
	private static List<BlockPos> connectedSurface(final ServerLevel level, final BlockPos origin, final Block block, final Direction face) {
		List<Direction> sides = new ArrayList<>();
		for (Direction direction : Direction.values()) {
			if (direction.getAxis() != face.getAxis()) {
				sides.add(direction);
			}
		}

		List<BlockPos> found = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>(Set.of(origin));
		Deque<BlockPos> queue = new ArrayDeque<>(List.of(origin));
		while (!queue.isEmpty()) {
			BlockPos pos = queue.poll();
			found.add(pos);
			for (Direction side : sides) {
				BlockPos next = pos.relative(side);
				if (isInArea(origin, next) && seen.add(next) && level.getBlockState(next).is(block)) {
					queue.add(next);
				}
			}
		}
		return found;
	}

	private static boolean isInArea(final BlockPos origin, final BlockPos pos) {
		return Math.abs(pos.getX() - origin.getX()) <= AREA_RADIUS
				&& Math.abs(pos.getY() - origin.getY()) <= AREA_RADIUS
				&& Math.abs(pos.getZ() - origin.getZ()) <= AREA_RADIUS;
	}

	private static int countItem(final Player player, final Item item) {
		if (player.hasInfiniteMaterials()) {
			return Integer.MAX_VALUE;
		}

		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(item)) {
				count += stack.getCount();
			}
		}
		return count;
	}

	private static void removeItem(final Player player, final Item item, final int amount) {
		if (player.hasInfiniteMaterials()) {
			return;
		}

		int left = amount;
		for (int slot = 0; slot < player.getInventory().getContainerSize() && left > 0; slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(item)) {
				int taken = Math.min(left, stack.getCount());
				stack.shrink(taken);
				left -= taken;
			}
		}
	}

	// In front of the player, like a dropped item (26.4's Player.drop also swings the arm).
	private static void dropInFront(final net.minecraft.world.entity.player.Player player, final net.minecraft.world.item.ItemStack stack) {
		net.minecraft.world.entity.item.ItemEntity entity = player.createItemStackToDrop(stack, false, false);
		if (entity != null) {
			player.level().addFreshEntity(entity);
		}
	}
}
