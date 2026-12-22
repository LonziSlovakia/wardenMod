package sk.kormos.wardenway.block;

import sk.kormos.wardenway.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.WardenHeart;

/**
 * What a Frozen Cache holds and how far it has melted. Once a second it adds up the heat around it: every heat source
 * within HEAT_RANGE blocks counts 3 / 2 / 1 at a distance of 1 / 2 / 3 (a player holding a torch or lantern, or burning, too), at most
 * MAX_HEAT a second. MELT_POINTS = 90 melts it: a torch right next to it ~30 s, at 3 blocks ~90 s. With no heat but the
 * open sky in daytime it melts by 1 point every SUN_SECONDS (~15 min). The loot is rolled on its first tick in a loaded world
 * (v1.5.1: so it can be seen through the ice; the map points at the shipwreck nearest to it), unless an item was frozen in by hand.
 */
public class FrozenCacheBlockEntity extends BlockEntity {
	public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, WardenHeart.id("frozen_cache"));
	public static final int MELT_POINTS = 90;
	private static final int HEAT_RANGE = 3;
	private static final int MAX_HEAT = 6;
	private static final int SUN_SECONDS = 10;
	private ItemStack item = ItemStack.EMPTY;
	private int melt;
	private boolean rolled; // the loot was rolled (on its first tick in a loaded world), or an item was put in
	private @Nullable Direction face;

	public FrozenCacheBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlocks.FROZEN_CACHE_ENTITY, pos, state);
	}

	public ItemStack getItem() {
		return this.item;
	}

	public int getMelt() {
		return this.melt;
	}

	public @Nullable Direction getFace() {
		return this.face;
	}

	public void setItem(final ItemStack item) {
		this.item = item;
		this.rolled = true;
		changed();
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final FrozenCacheBlockEntity cache) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}
		// v1.5.1 Lonzi: the item is chosen as soon as the cache is in a loaded world, so you can see it through the ice
		if (!cache.rolled) {
			cache.rolled = true;
			if (cache.item.isEmpty()) {
				cache.item = rollLoot(server, pos);
			}
			cache.changed();
		}
		if (level.getGameTime() % 20 != 0) {
			return;
		}
		Heat heat = heatAround(server, pos);
		int gained = heat.points;
		if (gained == 0 && server.isBrightOutside() && server.canSeeSky(pos.above()) && level.getGameTime() % (20 * SUN_SECONDS) == 0) {
			gained = 1;
			heat = new Heat(1, Direction.UP);
		}
		if (gained == 0) {
			return;
		}
		if (cache.melt == 0) {
			cache.face = heat.side;
		}
		cache.melt = Math.min(MELT_POINTS, cache.melt + gained);
		Vec3 side = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(cache.face.getUnitVec3i()).scale(0.55));
		server.sendParticles(ParticleTypes.DRIPPING_WATER, side.x, side.y, side.z, 2, 0.25, 0.25, 0.25, 0.0);
		if (cache.melt >= MELT_POINTS) {
			melted(server, pos, cache, side);
			return;
		}
		int stage = Math.min(3, cache.melt * 4 / MELT_POINTS);
		if (stage != state.getValue(FrozenCacheBlock.MELT)) {
			server.setBlock(pos, state.setValue(FrozenCacheBlock.MELT, stage), 3);
			server.playSound(null, pos, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, 1.0F, 0.8F);
		}
		cache.changed();
	}

	// Fully melted: the item drops where the cache was, the ice is gone (air, not water - no flooded tunnels).
	private static void melted(final ServerLevel level, final BlockPos pos, final FrozenCacheBlockEntity cache, final Vec3 side) {
		ItemStack out = cache.item;
		cache.item = ItemStack.EMPTY;
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		if (!out.isEmpty()) {
			// where the cache was (now air) - not out of the heat's side, it fell into the campfire and burned (v1.5.2)
			Vec3 at = Vec3.atCenterOf(pos);
			net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y - 0.3, at.z, out, 0.0, 0.05, 0.0);
			drop.setDefaultPickUpDelay();
			level.addFreshEntity(drop);
		}
		level.sendParticles(ParticleTypes.SPLASH, side.x, side.y, side.z, 20, 0.3, 0.3, 0.3, 0.1);
		net.minecraft.world.entity.ExperienceOrb.award(level, Vec3.atCenterOf(pos), 3 + level.getRandom().nextInt(5)); // v1.5.5 Lonzi: a little XP
		level.playSound(null, pos, ModSounds.vanilla("block.glass.break"), SoundSource.BLOCKS, 1.0F, 0.7F);
		level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.5F);
	}

	private static ItemStack rollLoot(final ServerLevel level, final BlockPos pos) {
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
		// the shipwreck map is thrown away when no shipwreck is near (inland) - then roll again, so the cache is never empty
		for (int tries = 0; tries < 8; tries++) {
			// v2.0: in 26.4 a map with no structure near comes back as an empty stack in the list (it used to drop out) - skip it,
			// or the cache stayed empty (the full test run caught it)
			List<ItemStack> loot = level.getServer().reloadableRegistries().getLootTable(LOOT).getRandomItems(params);
			for (ItemStack stack : loot) {
				if (!stack.isEmpty()) {
					return stack;
				}
			}
		}
		return new ItemStack(net.minecraft.world.item.Items.EMERALD, 3);
	}

	private record Heat(int points, Direction side) {
	}

	// All the heat within HEAT_RANGE, and the side the strongest comes from (the item comes out there).
	private static Heat heatAround(final ServerLevel level, final BlockPos pos) {
		int points = 0;
		int best = 0;
		Direction side = Direction.UP;
		for (BlockPos at : BlockPos.betweenClosed(pos.offset(-HEAT_RANGE, -HEAT_RANGE, -HEAT_RANGE), pos.offset(HEAT_RANGE, HEAT_RANGE, HEAT_RANGE))) {
			if (isHeat(level.getBlockState(at))) {
				int value = heatAt(pos, at);
				points += value;
				if (value > best) {
					best = value;
					side = sideToward(pos, Vec3.atCenterOf(at));
				}
			}
		}
		for (Player player : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(pos).inflate(HEAT_RANGE + 0.5), Player::isAlive)) {
			if (holdsHeat(player) || player.isOnFire()) { // after v1.6.1, Lonzi: a burning player melts it too
				int value = heatAt(pos, player.blockPosition().above());
				points += value;
				if (value > best) {
					best = value;
					side = sideToward(pos, player.getEyePosition());
				}
			}
		}
		return new Heat(Math.min(MAX_HEAT, points), side);
	}

	private static int heatAt(final BlockPos cache, final BlockPos source) {
		int distance = Math.max(Math.abs(source.getX() - cache.getX()), Math.max(Math.abs(source.getY() - cache.getY()), Math.abs(source.getZ() - cache.getZ())));
		return Math.max(0, HEAT_RANGE + 1 - Math.max(1, distance));
	}

	private static Direction sideToward(final BlockPos pos, final Vec3 target) {
		Vec3 d = target.subtract(Vec3.atCenterOf(pos));
		return Direction.getApproximateNearest(d.x, d.y, d.z);
	}

	public static boolean isHeat(final BlockState state) {
		if (state.is(BlockTags.CAMPFIRES) || state.is(Blocks.FURNACE) || state.is(Blocks.SMOKER) || state.is(Blocks.BLAST_FURNACE)) {
			return state.getValue(BlockStateProperties.LIT);
		}
		return state.is(BlockTags.FIRE) || state.is(BlockTags.LANTERNS) || state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK)
				|| state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.SOUL_TORCH) || state.is(Blocks.SOUL_WALL_TORCH)
				|| state.is(Blocks.COPPER_TORCH) || state.is(Blocks.COPPER_WALL_TORCH);
	}

	private static boolean holdsHeat(final Player player) {
		for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
			if (stack.getItem() instanceof BlockItem blockItem && isHeat(blockItem.getBlock().defaultBlockState())) {
				return true;
			}
		}
		return false;
	}

	private void changed() {
		setChanged();
		if (this.level != null) {
			this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
		}
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		if (!this.item.isEmpty()) {
			output.store("Item", ItemStack.CODEC, this.item);
		}
		output.putInt("Melt", this.melt);
		output.putBoolean("Rolled", this.rolled);
		output.storeNullable("Face", Direction.LEGACY_ID_CODEC, this.face);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.item = input.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.melt = input.getIntOr("Melt", 0);
		this.rolled = input.getBooleanOr("Rolled", false);
		this.face = input.read("Face", Direction.LEGACY_ID_CODEC).orElse(null);
	}

	// The client draws the item coming out (FrozenCacheRenderer) - it needs the item, the melt and the side.
	@Override
	public CompoundTag getUpdateTag(final net.minecraft.core.HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	// Silk Touch: the block item takes the frozen item along (loot_table/blocks/frozen_cache.json copies minecraft:container).
	@Override
	protected void applyImplicitComponents(final DataComponentGetter components) {
		super.applyImplicitComponents(components);
		this.item = components.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
		this.rolled = !this.item.isEmpty();
	}

	@Override
	protected void collectImplicitComponents(final DataComponentMap.Builder components) {
		super.collectImplicitComponents(components);
		if (!this.item.isEmpty()) {
			components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(this.item)));
		}
	}

	@Override
	public void removeComponentsFromTag(final ValueOutput output) {
		output.discard("Item");
	}
}
